# Hyperledger Fabric — Certificate Demo

A proof-of-concept showing how multiple organisations can issue and verify
academic certificates on a shared, tamper-proof blockchain.

---

## Architecture

```
┌──────────────────────────────────────────────────────────────┐
│                  HYPERLEDGER FABRIC NETWORK                   │
│                                                              │
│  Org1 = UniversityA  ──┐                                     │
│  Org2 = UniversityB  ──┼──► publiccerts channel              │
│  Org3 = Ministry     ──┘     ALL 3 orgs can read/write       │
│                                                              │
│  Org1 = UniversityA  ──┐                                     │
│  Org2 = UniversityB  ──┴──► unichannel                       │
│                              Ministry CANNOT access this     │
└──────────────────────────────────────────────────────────────┘
                   ▲
                   │ gRPC (TLS)
                   ▼
        ┌─────────────────────┐
        │   Spring Boot App   │  :8080
        │   REST API          │
        └─────────────────────┘
```

### Two Channels Explained

| Channel | Members | Purpose |
|---|---|---|
| `publiccerts` | Org1, Org2, Org3 | Official certificates, visible to Ministry |
| `unichannel` | Org1, Org2 only | Internal university records, Ministry has zero access |

### Why This Matters

- On `publiccerts`, the Ministry (Org3) can verify that a degree is genuine
- On `unichannel`, universities can record internal data that the Ministry
  simply cannot read — it's not a permissions thing, the channel doesn't
  even exist from Org3's perspective

---

## Project Structure

```
fabric-demo-project/
├── scripts/
│   ├── install-fabric.sh          # Step 1: Install Go + Fabric binaries
│   ├── start-network.sh           # Step 2: Start the blockchain network
│   ├── generate-connection-profiles.sh  # (called by start-network.sh)
│   ├── deploy-chaincode.sh        # Step 3: Deploy the smart contract
│   └── teardown.sh                # Stop and clean up
│
├── chaincode/certificate-contract/  # Java smart contract
│   ├── pom.xml
│   └── src/main/java/com/demo/fabric/chaincode/
│       ├── Certificate.java           # Data model stored on blockchain
│       └── CertificateContract.java   # The smart contract (business logic)
│
├── spring-app/                      # Spring Boot REST API
│   ├── pom.xml
│   └── src/main/java/com/demo/fabric/
│       ├── FabricDemoApplication.java
│       ├── config/FabricGatewayConfig.java   # Fabric connection setup
│       ├── controller/CertificateController.java  # REST endpoints
│       ├── service/CertificateService.java   # Blockchain calls
│       └── model/                            # Request/response objects
│
└── network/
    ├── configtx/                    # Channel transaction config
    └── connection-profiles/         # Generated after start-network.sh
```

---

## Prerequisites

- **Docker Desktop** (running) — https://www.docker.com/products/docker-desktop/
- **Java 17+** — `java -version`
- **Maven 3.8+** — `mvn -version`

---

## Step-by-Step Setup

### Step 1 — Install Fabric

```bash
./scripts/install-fabric.sh
```

This will:
- Install Go (if not already installed)
- Clone `fabric-samples` (Hyperledger's official starter kit)
- Download Fabric 2.5 binaries and Docker images

After it finishes, add Fabric binaries to your PATH:
```bash
export PATH=$PATH:$(pwd)/fabric-samples/bin
# Add this line to ~/.zshrc to make it permanent
```

---

### Step 2 — Start the Network

```bash
./scripts/start-network.sh
```

This starts:
- 3 peer nodes (one per org)
- 1 orderer node (sequences all transactions)
- 3 Certificate Authority nodes (manage org identities)
- Creates `publiccerts` channel (all 3 orgs)
- Creates `unichannel` (Org1 + Org2 only)

To confirm it's running:
```bash
docker ps
# You should see: peer0.org1, peer0.org2, peer0.org3, orderer, ca_org1, etc.
```

---

### Step 3 — Deploy the Smart Contract

```bash
./scripts/deploy-chaincode.sh
```

This:
1. Builds the Java chaincode into a fat JAR
2. Packages it as a `.tar.gz`
3. Installs it on all peer nodes
4. Each org "approves" the chaincode (majority sign-off required)
5. Commits the chaincode to both channels

---

### Step 4 — Start the Spring Boot App

```bash
cd spring-app
mvn spring-boot:run
```

API available at: http://localhost:8080

---

## API Reference

All endpoints accept `?channel=publiccerts` (default) or `?channel=unichannel`.

### Issue a Certificate

```bash
curl -X POST "http://localhost:8080/api/certificates?channel=publiccerts" \
  -H "Content-Type: application/json" \
  -d '{
    "certificateId": "CERT-001",
    "studentName":   "Alice Smith",
    "degree":        "BSc Computer Science",
    "issuingOrg":    "UniversityA",
    "issueDate":     "2024-06-15"
  }'
```

### Verify a Certificate (Ministry calls this)

```bash
curl "http://localhost:8080/api/certificates/CERT-001/verify?channel=publiccerts"
```

Response:
```json
{
  "certificateId": "CERT-001",
  "valid": true,
  "status": "ACTIVE",
  "studentName": "Alice Smith",
  "degree": "BSc Computer Science",
  "issuingOrg": "UniversityA"
}
```

### List All Certificates

```bash
curl "http://localhost:8080/api/certificates?channel=publiccerts"
```

### List by Organisation

```bash
curl "http://localhost:8080/api/certificates/org/UniversityA?channel=publiccerts"
```

### Revoke a Certificate

```bash
curl -X DELETE "http://localhost:8080/api/certificates/CERT-001/revoke?channel=publiccerts"
```

### Issue on Private Channel (Org3 cannot see this)

```bash
curl -X POST "http://localhost:8080/api/certificates?channel=unichannel" \
  -H "Content-Type: application/json" \
  -d '{
    "certificateId": "INTERNAL-001",
    "studentName":   "Bob Jones",
    "degree":        "Internal Academic Record",
    "issuingOrg":    "UniversityB",
    "issueDate":     "2024-06-15"
  }'
```

---

## How to Connect as a Different Org

Edit `spring-app/src/main/resources/application.yml`:

```yaml
# To act as Org2 (UniversityB):
fabric:
  peer:
    endpoint: "localhost:9051"
    hostname: "peer0.org2.example.com"
  org:
    mspid: "Org2MSP"

# To act as Org3 (Ministry) — note: cannot access unichannel:
fabric:
  peer:
    endpoint: "localhost:11051"
    hostname: "peer0.org3.example.com"
  org:
    mspid: "Org3MSP"
```

> If Org3 tries to call unichannel endpoints, Fabric will reject the request —
> the private channel access control is working as intended.

---

## Teardown

```bash
./scripts/teardown.sh
```

---

## Key Concepts

| Term | Plain English |
|---|---|
| **Peer** | A server run by each org holding a copy of the ledger |
| **Orderer** | Neutral server that sequences all transactions |
| **Channel** | A separate ledger — orgs not on the channel cannot see it at all |
| **Chaincode** | Smart contract — Java code that runs on the blockchain |
| **MSP** | The identity/certificate system per org |
| **evaluateTransaction** | Read-only blockchain query (fast, no consensus) |
| **submitTransaction** | Write to blockchain (requires endorsement + consensus) |
