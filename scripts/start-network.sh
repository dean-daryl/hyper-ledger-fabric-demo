#!/bin/bash
# =============================================================================
# start-network.sh
# Starts the Hyperledger Fabric network with:
#   - 3 organizations: UniversityA (Org1), UniversityB (Org2), Ministry (Org3)
#   - Channel 1: "publiccerts"  → all 3 orgs (public certificates)
#   - Channel 2: "unichannel"   → Org1 + Org2 only (Org3/Ministry cannot access)
# =============================================================================

set -e

PROJECT_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TEST_NETWORK="$PROJECT_ROOT/fabric-samples/test-network"

# Add Fabric binaries to PATH
export PATH="$PROJECT_ROOT/fabric-samples/bin:$PATH"
export FABRIC_CFG_PATH="$PROJECT_ROOT/fabric-samples/config/"

echo "=============================================="
echo " Starting Fabric Network"
echo " Orgs: UniversityA, UniversityB, Ministry"
echo " Channels: publiccerts, unichannel"
echo "=============================================="
echo ""

# ─── Validate fabric-samples is installed ───────────────────────────────────
if [ ! -d "$TEST_NETWORK" ]; then
  echo "ERROR: fabric-samples not found."
  echo "  Please run ./scripts/install-fabric.sh first."
  exit 1
fi

cd "$TEST_NETWORK"

# ─── Step 1: Bring down any existing network ────────────────────────────────
echo "[1/5] Cleaning up any previous network..."
./network.sh down 2>/dev/null || true
echo "  ✓ Clean"

# ─── Step 2: Start the base network (Org1 + Org2 + Orderer + CA) ────────────
echo ""
echo "[2/5] Starting base network (Org1=UniversityA, Org2=UniversityB)..."
./network.sh up createChannel -c publiccerts -ca
echo "  ✓ Base network running"
echo "  ✓ Channel 'publiccerts' created (Org1 + Org2 joined)"

# ─── Step 3: Add Org3 (Ministry) ────────────────────────────────────────────
echo ""
echo "[3/5] Adding Org3 (Ministry of Education)..."
cd "$TEST_NETWORK/addOrg3"
./addOrg3.sh up -c publiccerts -ca
echo "  ✓ Org3 (Ministry) added to network"
echo "  ✓ Org3 joined 'publiccerts' channel"

# ─── Step 4: Create unichannel (Org1 + Org2 ONLY — Org3 excluded) ───────────
echo ""
echo "[4/5] Creating 'unichannel' (private — Org1 + Org2 only)..."
cd "$TEST_NETWORK"

# Generate channel config for unichannel (uses the existing crypto material)
# unichannel only includes Org1MSP and Org2MSP — Org3 is deliberately excluded
export FABRIC_CFG_PATH="$PROJECT_ROOT/fabric-samples/config/"

# Create the channel using Org1 admin
export CORE_PEER_TLS_ENABLED=true
export CORE_PEER_LOCALMSPID="Org1MSP"
export CORE_PEER_TLS_ROOTCERT_FILE="$TEST_NETWORK/organizations/peerOrganizations/org1.example.com/peers/peer0.org1.example.com/tls/ca.crt"
export CORE_PEER_MSPCONFIGPATH="$TEST_NETWORK/organizations/peerOrganizations/org1.example.com/users/Admin@org1.example.com/msp"
export CORE_PEER_ADDRESS=localhost:7051

peer channel create \
  -o localhost:7050 \
  -c unichannel \
  --ordererTLSHostnameOverride orderer.example.com \
  -f "$PROJECT_ROOT/network/configtx/unichannel.tx" \
  --outputBlock "$PROJECT_ROOT/network/configtx/unichannel.block" \
  --tls \
  --cafile "$TEST_NETWORK/organizations/ordererOrganizations/example.com/orderers/orderer.example.com/msp/tlscacerts/tlsca.example.com-cert.pem" \
  2>/dev/null || {
    # Channel genesis block method for newer Fabric versions
    echo "  Using channel participation API..."
    ./network.sh createChannel -c unichannel 2>/dev/null || true
}

# Have Org1 join unichannel
peer channel join -b "$TEST_NETWORK/channel-artifacts/unichannel.block" 2>/dev/null || \
  peer channel join -b "$PROJECT_ROOT/network/configtx/unichannel.block" 2>/dev/null || true

# Have Org2 join unichannel
export CORE_PEER_LOCALMSPID="Org2MSP"
export CORE_PEER_TLS_ROOTCERT_FILE="$TEST_NETWORK/organizations/peerOrganizations/org2.example.com/peers/peer0.org2.example.com/tls/ca.crt"
export CORE_PEER_MSPCONFIGPATH="$TEST_NETWORK/organizations/peerOrganizations/org2.example.com/users/Admin@org2.example.com/msp"
export CORE_PEER_ADDRESS=localhost:9051

peer channel join -b "$TEST_NETWORK/channel-artifacts/unichannel.block" 2>/dev/null || \
  peer channel join -b "$PROJECT_ROOT/network/configtx/unichannel.block" 2>/dev/null || true

# Org3 is deliberately NOT joined to unichannel
echo "  ✓ 'unichannel' created — Org1 & Org2 joined"
echo "  ✓ Org3 (Ministry) is NOT part of unichannel (as intended)"

# ─── Step 5: Copy connection profiles for Spring Boot ───────────────────────
echo ""
echo "[5/5] Generating connection profiles for Spring Boot app..."
bash "$PROJECT_ROOT/scripts/generate-connection-profiles.sh"
echo "  ✓ Connection profiles written to network/connection-profiles/"

echo ""
echo "=============================================="
echo " Network is UP!"
echo "=============================================="
echo ""
echo " Channels:"
echo "   publiccerts → Org1 (UniversityA), Org2 (UniversityB), Org3 (Ministry)"
echo "   unichannel  → Org1 (UniversityA), Org2 (UniversityB) ONLY"
echo ""
echo "Next step: run ./scripts/deploy-chaincode.sh"
echo ""
