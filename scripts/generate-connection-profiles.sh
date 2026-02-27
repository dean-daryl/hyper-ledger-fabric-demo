#!/bin/bash
# =============================================================================
# generate-connection-profiles.sh
# Generates JSON connection profiles for each org so the Spring Boot app
# knows how to connect to each peer/orderer.
# Called automatically by start-network.sh
# =============================================================================

PROJECT_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TEST_NETWORK="$PROJECT_ROOT/fabric-samples/test-network"
OUTPUT_DIR="$PROJECT_ROOT/network/connection-profiles"
ORG_DIR="$TEST_NETWORK/organizations/peerOrganizations"
ORDERER_DIR="$TEST_NETWORK/organizations/ordererOrganizations/example.com"

mkdir -p "$OUTPUT_DIR"

# Helper: base64-encode a file (cross-platform)
b64() { base64 -i "$1" | tr -d '\n'; }

# ─── Org1 (UniversityA) connection profile ──────────────────────────────────
ORG1_DIR="$ORG_DIR/org1.example.com"
cat > "$OUTPUT_DIR/connection-org1.json" << EOF
{
  "name": "test-network-org1",
  "version": "1.0.0",
  "client": {
    "organization": "Org1",
    "connection": { "timeout": { "peer": { "endorser": "300" } } }
  },
  "organizations": {
    "Org1": {
      "mspid": "Org1MSP",
      "peers": ["peer0.org1.example.com"],
      "certificateAuthorities": ["ca.org1.example.com"]
    }
  },
  "peers": {
    "peer0.org1.example.com": {
      "url": "grpcs://localhost:7051",
      "tlsCACerts": {
        "pem": "$(b64 "$ORG1_DIR/peers/peer0.org1.example.com/tls/ca.crt")"
      },
      "grpcOptions": {
        "ssl-target-name-override": "peer0.org1.example.com",
        "hostnameOverride": "peer0.org1.example.com"
      }
    }
  },
  "certificateAuthorities": {
    "ca.org1.example.com": {
      "url": "https://localhost:7054",
      "caName": "ca-org1",
      "tlsCACerts": {
        "pem": ["$(b64 "$ORG1_DIR/ca/ca.org1.example.com-cert.pem")"]
      },
      "registrar": [{ "enrollId": "admin", "enrollSecret": "adminpw" }]
    }
  }
}
EOF

# ─── Org2 (UniversityB) connection profile ──────────────────────────────────
ORG2_DIR="$ORG_DIR/org2.example.com"
cat > "$OUTPUT_DIR/connection-org2.json" << EOF
{
  "name": "test-network-org2",
  "version": "1.0.0",
  "client": {
    "organization": "Org2",
    "connection": { "timeout": { "peer": { "endorser": "300" } } }
  },
  "organizations": {
    "Org2": {
      "mspid": "Org2MSP",
      "peers": ["peer0.org2.example.com"],
      "certificateAuthorities": ["ca.org2.example.com"]
    }
  },
  "peers": {
    "peer0.org2.example.com": {
      "url": "grpcs://localhost:9051",
      "tlsCACerts": {
        "pem": "$(b64 "$ORG2_DIR/peers/peer0.org2.example.com/tls/ca.crt")"
      },
      "grpcOptions": {
        "ssl-target-name-override": "peer0.org2.example.com",
        "hostnameOverride": "peer0.org2.example.com"
      }
    }
  },
  "certificateAuthorities": {
    "ca.org2.example.com": {
      "url": "https://localhost:8054",
      "caName": "ca-org2",
      "tlsCACerts": {
        "pem": ["$(b64 "$ORG2_DIR/ca/ca.org2.example.com-cert.pem")"]
      },
      "registrar": [{ "enrollId": "admin", "enrollSecret": "adminpw" }]
    }
  }
}
EOF

# ─── Org3 (Ministry) connection profile ─────────────────────────────────────
ORG3_DIR="$ORG_DIR/org3.example.com"
if [ -d "$ORG3_DIR" ]; then
cat > "$OUTPUT_DIR/connection-org3.json" << EOF
{
  "name": "test-network-org3",
  "version": "1.0.0",
  "client": {
    "organization": "Org3",
    "connection": { "timeout": { "peer": { "endorser": "300" } } }
  },
  "organizations": {
    "Org3": {
      "mspid": "Org3MSP",
      "peers": ["peer0.org3.example.com"],
      "certificateAuthorities": ["ca.org3.example.com"]
    }
  },
  "peers": {
    "peer0.org3.example.com": {
      "url": "grpcs://localhost:11051",
      "tlsCACerts": {
        "pem": "$(b64 "$ORG3_DIR/peers/peer0.org3.example.com/tls/ca.crt")"
      },
      "grpcOptions": {
        "ssl-target-name-override": "peer0.org3.example.com",
        "hostnameOverride": "peer0.org3.example.com"
      }
    }
  },
  "certificateAuthorities": {
    "ca.org3.example.com": {
      "url": "https://localhost:11054",
      "caName": "ca-org3",
      "tlsCACerts": {
        "pem": ["$(b64 "$ORG3_DIR/ca/ca.org3.example.com-cert.pem")"]
      },
      "registrar": [{ "enrollId": "admin", "enrollSecret": "adminpw" }]
    }
  }
}
EOF
fi

echo "  Connection profiles written to: $OUTPUT_DIR/"
