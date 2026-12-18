# Logging Library

Java library for cryptographic, auditable logging.

It guarantees that once a log is written, it cannot be modified without the tampering being detectable, using SHA-256 hash chaining, a Merkle tree, and RFC 3161 certified timestamps.

## Why this project?

In a government context, an audit log must be able to prove to a third party that its content has not been altered after the fact. This library addresses that need with three complementary integrity mechanisms:

| Mechanism | Role |
|---|---|
| **Hash chaining** | Each log includes the hash of the previous log (`previousHash`), so modifying one log invalidates all the following ones. |
| **Merkle tree** | A global fingerprint (`merkleRoot`) summarizes all the logs; an inclusion proof (`MerkleProof`) makes it possible to verify a log in `O(log n)` without recomputing the whole tree. |
| **RFC 3161** | A trusted third party (TSA - Time Stamp Authority) certifies that the log existed at a precise moment, guaranteeing temporal non-repudiation. |

## Architecture - 2 Maven modules

```
logging-library/            (parent pom.xml, packaging "pom")
├── logging-core/           → core library (hashing, Merkle, RFC 3161, storage, service)
└── audit-cli/              → Picocli CLI (create logs, audit, generate reports)
```

- **logging-core** is a library dependency, meant to be integrated into an application (see the [integration guide](docs/guide-integration.md)).
- **audit-cli** is a command-line tool packaged as an executable fat-jar, intended for auditors (see the [CLI guide](docs/guide-audit-cli.md)).

Details on packages and design patterns: [logging-core/README.md](logging-core/README.md).
Details on CLI commands: [audit-cli/README.md](audit-cli/README.md).

## Lifecycle of a log

```
LoggingService.log(level, source, message)
   │
   ├─► 1. Create a LogEntry (id, timestamp, previousHash = last known hash)
   ├─► 2. Compute contentHash = SHA256(entry.toHashableString())
   ├─► 3. (optional) Obtain a certified timestampToken via RFC3161Service
   ├─► 4. Add contentHash to the Merkle tree, generate merkleProof + merkleRoot
   └─► 5. Save the complete entry via LogStorage (PostgreSQL)
```

The audit (`AuditVerifier`) reverses the process: it reloads each log, recomputes its hash, verifies the Merkle proof, and produces a `TamperingReport` (`SECURE` / `SUSPECT` / `COMPROMISED`).

## Requirements

- Java 17
- Maven 3.8+
- PostgreSQL (the only storage backend currently implemented - MongoDB is planned in `StorageType` but not implemented)

## Quick start

```bash
# Full build (both modules)
mvn clean install

# Run the CLI (fat-jar in audit-cli/target/)
java -jar audit-cli/target/audit-cli.jar log --source AUTH "User logged in"
java -jar audit-cli/target/audit-cli.jar audit-all
```

## Documentation

| Document | Audience |
|---|---|
| [logging-core/README.md](logging-core/README.md) | Developers - packages, interfaces, patterns |
| [audit-cli/README.md](audit-cli/README.md) | Auditors / DevOps - CLI commands |
| [docs/guide-integration.md](docs/guide-integration.md) | Developers integrating the library into an app |
| [docs/guide-audit-cli.md](docs/guide-audit-cli.md) | Auditors using the CLI day to day |
| [docs/exemples/](docs/exemples/) | Standalone Java code examples |

## Author

Asmae Jarmouni - Software Engineer.
