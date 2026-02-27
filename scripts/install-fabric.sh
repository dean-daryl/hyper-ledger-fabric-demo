#!/bin/bash
# =============================================================================
# install-fabric.sh
# Downloads Go, Hyperledger Fabric binaries, Docker images, and fabric-samples.
# Run this ONCE before anything else.
# =============================================================================

set -e  # Stop immediately if any command fails

FABRIC_VERSION="2.5.9"
CA_VERSION="1.5.12"
PROJECT_ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo "=============================================="
echo " Hyperledger Fabric - Prerequisites Installer"
echo "=============================================="
echo ""

# ─── 1. Check Docker ────────────────────────────────────────────────────────
echo "[1/4] Checking Docker..."
if ! command -v docker &>/dev/null; then
  echo "ERROR: Docker is not installed. Please install Docker Desktop first."
  echo "  → https://www.docker.com/products/docker-desktop/"
  exit 1
fi
if ! docker info &>/dev/null; then
  echo "ERROR: Docker is not running. Please start Docker Desktop."
  exit 1
fi
echo "  ✓ Docker $(docker --version | cut -d' ' -f3 | tr -d ',')"

# ─── 2. Install Go ──────────────────────────────────────────────────────────
echo ""
echo "[2/4] Checking Go..."
if command -v go &>/dev/null; then
  echo "  ✓ Go already installed: $(go version)"
else
  echo "  Go not found. Installing Go 1.22..."
  if [[ "$(uname -m)" == "arm64" ]]; then
    GO_ARCH="arm64"
  else
    GO_ARCH="amd64"
  fi
  GO_PKG="go1.22.5.darwin-${GO_ARCH}.pkg"
  curl -fsSL "https://go.dev/dl/${GO_PKG}" -o "/tmp/${GO_PKG}"
  sudo installer -pkg "/tmp/${GO_PKG}" -target /
  export PATH=$PATH:/usr/local/go/bin
  echo "  ✓ Go installed. Add this to your ~/.zshrc:"
  echo "    export PATH=\$PATH:/usr/local/go/bin"
fi

# ─── 3. Clone fabric-samples & download Fabric binaries ─────────────────────
echo ""
echo "[3/4] Setting up Hyperledger Fabric..."

FABRIC_DIR="$PROJECT_ROOT/fabric-samples"

if [ -d "$FABRIC_DIR" ]; then
  echo "  ✓ fabric-samples already exists, skipping clone."
else
  echo "  Cloning fabric-samples..."
  git clone --depth 1 \
    https://github.com/hyperledger/fabric-samples.git \
    "$FABRIC_DIR"
fi

echo "  Downloading Fabric ${FABRIC_VERSION} binaries and Docker images..."
echo "  (This may take several minutes on first run)"

cd "$FABRIC_DIR"
curl -sSLO https://raw.githubusercontent.com/hyperledger/fabric/main/scripts/install-fabric.sh
chmod +x install-fabric.sh
./install-fabric.sh --fabric-version ${FABRIC_VERSION} --ca-version ${CA_VERSION} docker binary

echo "  ✓ Fabric binaries and Docker images ready"

# Add Fabric binaries to PATH
FABRIC_BIN="$FABRIC_DIR/bin"
if ! echo "$PATH" | grep -q "$FABRIC_BIN"; then
  echo ""
  echo "  IMPORTANT: Add Fabric binaries to your PATH by running:"
  echo "    export PATH=\$PATH:$FABRIC_BIN"
  echo "  Or add it permanently to ~/.zshrc"
fi

# ─── 4. Pre-fetch Java chaincode dependencies ───────────────────────────────
echo ""
echo "[4/4] Installing chaincode dependencies..."
cd "$PROJECT_ROOT/chaincode/certificate-contract"
mvn dependency:resolve -q
echo "  ✓ Chaincode dependencies installed"

echo ""
echo "=============================================="
echo " Installation Complete!"
echo "=============================================="
echo ""
echo "Next step: run ./scripts/start-network.sh"
echo ""
