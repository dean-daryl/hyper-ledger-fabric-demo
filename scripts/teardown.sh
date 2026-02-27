#!/bin/bash
# =============================================================================
# teardown.sh
# Stops the Fabric network and cleans up all generated files.
# =============================================================================

PROJECT_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TEST_NETWORK="$PROJECT_ROOT/fabric-samples/test-network"

echo "Stopping Fabric network and cleaning up..."
cd "$TEST_NETWORK"
./network.sh down

# Remove generated connection profiles and channel artifacts
rm -f "$PROJECT_ROOT/network/connection-profiles/"*.json
rm -f "$PROJECT_ROOT/network/configtx/"*.block
rm -f "$PROJECT_ROOT"/*.tar.gz

echo "Done. Network stopped and cleaned."
