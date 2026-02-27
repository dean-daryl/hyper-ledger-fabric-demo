#!/bin/bash
# =============================================================================
# deploy-chaincode.sh
# Packages, installs, and commits the Java CertificateContract chaincode
# to both channels:
#   - publiccerts  (Org1, Org2, Org3)
#   - unichannel   (Org1, Org2 only)
# =============================================================================

set -e

PROJECT_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TEST_NETWORK="$PROJECT_ROOT/fabric-samples/test-network"
CHAINCODE_DIR="$PROJECT_ROOT/chaincode/certificate-contract"

export PATH="$PROJECT_ROOT/fabric-samples/bin:$PATH"
export FABRIC_CFG_PATH="$PROJECT_ROOT/fabric-samples/config/"

CC_NAME="certificate"
CC_VERSION="1.0"
CC_SEQUENCE="1"
CC_LABEL="${CC_NAME}_${CC_VERSION}"

echo "=============================================="
echo " Deploying Certificate Chaincode (Java)"
echo " Contract: CertificateContract"
echo " Channels: publiccerts, unichannel"
echo "=============================================="
echo ""

# ─── Helper: set Org1 environment ───────────────────────────────────────────
setOrg1() {
  export CORE_PEER_TLS_ENABLED=true
  export CORE_PEER_LOCALMSPID="Org1MSP"
  export CORE_PEER_TLS_ROOTCERT_FILE="$TEST_NETWORK/organizations/peerOrganizations/org1.example.com/peers/peer0.org1.example.com/tls/ca.crt"
  export CORE_PEER_MSPCONFIGPATH="$TEST_NETWORK/organizations/peerOrganizations/org1.example.com/users/Admin@org1.example.com/msp"
  export CORE_PEER_ADDRESS=localhost:7051
}

# ─── Helper: set Org2 environment ───────────────────────────────────────────
setOrg2() {
  export CORE_PEER_TLS_ENABLED=true
  export CORE_PEER_LOCALMSPID="Org2MSP"
  export CORE_PEER_TLS_ROOTCERT_FILE="$TEST_NETWORK/organizations/peerOrganizations/org2.example.com/peers/peer0.org2.example.com/tls/ca.crt"
  export CORE_PEER_MSPCONFIGPATH="$TEST_NETWORK/organizations/peerOrganizations/org2.example.com/users/Admin@org2.example.com/msp"
  export CORE_PEER_ADDRESS=localhost:9051
}

# ─── Helper: set Org3 environment ───────────────────────────────────────────
setOrg3() {
  export CORE_PEER_TLS_ENABLED=true
  export CORE_PEER_LOCALMSPID="Org3MSP"
  export CORE_PEER_TLS_ROOTCERT_FILE="$TEST_NETWORK/organizations/peerOrganizations/org3.example.com/peers/peer0.org3.example.com/tls/ca.crt"
  export CORE_PEER_MSPCONFIGPATH="$TEST_NETWORK/organizations/peerOrganizations/org3.example.com/users/Admin@org3.example.com/msp"
  export CORE_PEER_ADDRESS=localhost:11051
}

ORDERER_CA="$TEST_NETWORK/organizations/ordererOrganizations/example.com/orderers/orderer.example.com/msp/tlscacerts/tlsca.example.com-cert.pem"
ORDERER_ADDR="localhost:7050"
ORDERER_OVERRIDE="orderer.example.com"

# ─── Step 1: Build the Java chaincode ───────────────────────────────────────
echo "[1/6] Building Java chaincode with Maven..."
cd "$CHAINCODE_DIR"
mvn clean package -DskipTests -q
echo "  ✓ Chaincode JAR built: target/chaincode.jar"

# ─── Step 2: Package the chaincode ──────────────────────────────────────────
echo ""
echo "[2/6] Packaging chaincode..."
cd "$PROJECT_ROOT"

peer lifecycle chaincode package "${CC_LABEL}.tar.gz" \
  --path "$CHAINCODE_DIR" \
  --lang java \
  --label "$CC_LABEL"

echo "  ✓ Packaged: ${CC_LABEL}.tar.gz"

# ─── Step 3: Install on all peers ───────────────────────────────────────────
echo ""
echo "[3/6] Installing chaincode on all peers..."

setOrg1
peer lifecycle chaincode install "${CC_LABEL}.tar.gz"
echo "  ✓ Installed on Org1 peer"

setOrg2
peer lifecycle chaincode install "${CC_LABEL}.tar.gz"
echo "  ✓ Installed on Org2 peer"

setOrg3
peer lifecycle chaincode install "${CC_LABEL}.tar.gz"
echo "  ✓ Installed on Org3 peer"

# Get the installed package ID
setOrg1
PACKAGE_ID=$(peer lifecycle chaincode queryinstalled \
  | grep "$CC_LABEL" \
  | awk '{print $3}' \
  | tr -d ',')
echo "  Package ID: $PACKAGE_ID"

# ─── Step 4: Approve for publiccerts (all 3 orgs) ───────────────────────────
echo ""
echo "[4/6] Approving chaincode for 'publiccerts' channel..."

for setOrg in setOrg1 setOrg2 setOrg3; do
  $setOrg
  peer lifecycle chaincode approveformyorg \
    -o "$ORDERER_ADDR" \
    --ordererTLSHostnameOverride "$ORDERER_OVERRIDE" \
    --channelID publiccerts \
    --name "$CC_NAME" \
    --version "$CC_VERSION" \
    --package-id "$PACKAGE_ID" \
    --sequence "$CC_SEQUENCE" \
    --tls \
    --cafile "$ORDERER_CA"
  echo "  ✓ Approved by $setOrg"
done

# Commit to publiccerts
peer lifecycle chaincode commit \
  -o "$ORDERER_ADDR" \
  --ordererTLSHostnameOverride "$ORDERER_OVERRIDE" \
  --channelID publiccerts \
  --name "$CC_NAME" \
  --version "$CC_VERSION" \
  --sequence "$CC_SEQUENCE" \
  --tls \
  --cafile "$ORDERER_CA" \
  --peerAddresses localhost:7051 \
  --tlsRootCertFiles "$TEST_NETWORK/organizations/peerOrganizations/org1.example.com/peers/peer0.org1.example.com/tls/ca.crt" \
  --peerAddresses localhost:9051 \
  --tlsRootCertFiles "$TEST_NETWORK/organizations/peerOrganizations/org2.example.com/peers/peer0.org2.example.com/tls/ca.crt" \
  --peerAddresses localhost:11051 \
  --tlsRootCertFiles "$TEST_NETWORK/organizations/peerOrganizations/org3.example.com/peers/peer0.org3.example.com/tls/ca.crt"

echo "  ✓ Chaincode committed to 'publiccerts'"

# ─── Step 5: Approve for unichannel (Org1 + Org2 ONLY) ──────────────────────
echo ""
echo "[5/6] Approving chaincode for 'unichannel' (Org1+Org2 only)..."

for setOrg in setOrg1 setOrg2; do
  $setOrg
  peer lifecycle chaincode approveformyorg \
    -o "$ORDERER_ADDR" \
    --ordererTLSHostnameOverride "$ORDERER_OVERRIDE" \
    --channelID unichannel \
    --name "$CC_NAME" \
    --version "$CC_VERSION" \
    --package-id "$PACKAGE_ID" \
    --sequence "$CC_SEQUENCE" \
    --tls \
    --cafile "$ORDERER_CA"
  echo "  ✓ Approved by $setOrg (unichannel)"
done

# Commit to unichannel
setOrg1
peer lifecycle chaincode commit \
  -o "$ORDERER_ADDR" \
  --ordererTLSHostnameOverride "$ORDERER_OVERRIDE" \
  --channelID unichannel \
  --name "$CC_NAME" \
  --version "$CC_VERSION" \
  --sequence "$CC_SEQUENCE" \
  --tls \
  --cafile "$ORDERER_CA" \
  --peerAddresses localhost:7051 \
  --tlsRootCertFiles "$TEST_NETWORK/organizations/peerOrganizations/org1.example.com/peers/peer0.org1.example.com/tls/ca.crt" \
  --peerAddresses localhost:9051 \
  --tlsRootCertFiles "$TEST_NETWORK/organizations/peerOrganizations/org2.example.com/peers/peer0.org2.example.com/tls/ca.crt"

echo "  ✓ Chaincode committed to 'unichannel'"

# ─── Step 6: Verify ─────────────────────────────────────────────────────────
echo ""
echo "[6/6] Verifying deployment..."

setOrg1
peer lifecycle chaincode querycommitted \
  --channelID publiccerts \
  --name "$CC_NAME" \
  --output json 2>/dev/null | grep -o '"version":"[^"]*"' || true

echo ""
echo "=============================================="
echo " Chaincode Deployed Successfully!"
echo "=============================================="
echo ""
echo "Next step: run ./scripts/start-spring-app.sh"
echo "  OR: cd spring-app && mvn spring-boot:run"
echo ""
