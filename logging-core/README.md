# logging-core

Core library for cryptographic logging. Provides `LoggingService`, the main entry point, which orchestrates hashing, certified timestamping, the Merkle tree, and storage.

## The 8 packages

```
com.example.logging
├── model      → LogEntry (the log entity)
├── crypto     → CryptoEngine + SHA256CryptoEngine (hashing)
├── rfc3161    → RFC3161Service + DefaultRFC3161Service (certified timestamping)
├── merkle     → MerkleTree, MerkleTreeBuilder, MerkleTreeNode, MerkleProof
├── storage    → LogStorage + PostgreSQLStorage (persistence)
├── audit      → AuditVerifier, VerificationResult, TamperingReport
├── config     → LoggingConfig, StorageType
└── service    → LoggingService (facade / orchestrator)
```

### `model` - the log entity

`LogEntry` represents an immutable, chained log entry: `id`, `timestamp`, `level`, `source`, `message`, `previousHash`, `contentHash`, `merkleRoot`, `merkleProof`, and the RFC 3161 fields (`rfc3161Timestamp`, `timestampToken`).

Two key methods define what gets hashed:
- `toHashableString()` → `id|timestamp|level|source|message|previousHash` (used for `contentHash`)
- `toMerkleString()` → `id|contentHash|merkleProof` (representation used for the Merkle tree)

### `crypto` - hashing

```java
public interface CryptoEngine {
    String hash(String input) throws CryptoException;
}
```

Implementation: **`SHA256CryptoEngine`** - deterministic SHA-256 hashing (`MessageDigest`), returns 64 hexadecimal characters.

### `rfc3161` - certified timestamping (TSA)

```java
public interface RFC3161Service {
    String getTimestamp(String contentHash) throws RFC3161Exception;
    boolean verifyTimestamp(String contentHash, String timestampToken) throws RFC3161Exception;
}
```

Implementation: **`DefaultRFC3161Service`** - builds a compliant RFC 3161 request with BouncyCastle (`TimeStampRequestGenerator`, `TSPAlgorithms.SHA256`), sends it via HTTP POST to a TSA (e.g. `https://timestamp.sectigo.com`, `http://freetsa.org/tsc`), parses the response (`TimeStampResponse`), and encodes the token in Base64.

If `getTimestamp()` fails, `LoggingService` continues without a timestamp (the log is not blocked by a TSA outage).

### `merkle` - global integrity proof

- **`MerkleTreeBuilder`** - builds the tree bottom-up: creates one leaf per `contentHash`, combines nodes two by two (`hash(left + right)`) level by level until a single root remains. With an odd number of nodes, the last one is promoted directly to the next level.
- **`MerkleTreeNode`** - binary node (`hash`, `left`, `right`, `parent`, `level`), with `isLeaf()`, `isRoot()`, `getSibling()`.
- **`MerkleProof`** - inclusion proof: a path of `ProofNode` (sibling hash + `LEFT`/`RIGHT` position) that lets you recompute the root in `O(log n)` without the whole tree. Its `verify(logHash)` method recombines the path and compares it to `expectedRootHash`.
- **`MerkleTree`** - **facade** exposing a simple API (`build()`, `generateProof()`, `getRootHash()`) on top of `MerkleTreeBuilder` and `MerkleTreeNode`.

### `storage` - persistence

```java
public interface LogStorage {
    void initializeSchema() throws Exception;
    void save(LogEntry entry) throws Exception;
    void updateTimestampToken(String logId, String token);
    Optional<LogEntry> findById(String id) throws Exception;
    List<LogEntry> findAll() throws Exception;
    List<LogEntry> findBySource(String source) throws Exception;
    long count() throws Exception;
}
```

Implementation: **`PostgreSQLStorage`** - uses HikariCP for connection pooling (max pool size 10, min idle 2). `MongoDB` is listed in `StorageType` but **not implemented** (`LoggingService` throws `UnsupportedOperationException`).

### `audit` - verification and tampering detection

**`AuditVerifier`** reloads a log, recomputes its hash, verifies its Merkle proof, and produces:
- **`VerificationResult`** - per-log result, with a status (`VALID`, `HASH_MISMATCH`, `MERKLE_INVALID`, `MISSING_LOG`, `ERROR`).
- **`TamperingReport`** - aggregated report over several logs, with a global state (`SECURE`, `SUSPECT` if <10% anomalies, `COMPROMISED` otherwise).

Main methods: `verify(logId)`, `auditAll()`, `auditBySource(source)`.

### `config` - configuration

**`LoggingConfig`** (via its `Builder`) configures storage (`storageType`, `databaseUrl`, `databaseUser`, `databasePassword`), timestamping (`enableTimestamping`, `tsaServerUrl`), and the Merkle tree (`enableMerkleTree`). `databaseUrl` and `databasePassword` are required - `build()` throws `IllegalArgumentException` otherwise.

**`StorageType`** - enum `POSTGRESQL` / `MONGODB`.

### `service` - the entry point

**`LoggingService`** is the main facade: its constructor initializes the storage, the crypto engine, the RFC 3161 service (if enabled), and reloads the existing hash chain from the database (to preserve chaining across CLI runs). Its `log(level, source, message)` method runs the 5 steps of the log lifecycle (see the [root README](../README.md)).

## Design patterns

| Pattern | Where | Why |
|---|---|---|
| **Strategy** | `CryptoEngine`, `RFC3161Service`, `LogStorage` | Each interface has an interchangeable implementation; `LoggingService.initializeStorage()` selects the storage implementation based on `StorageType`. |
| **Builder** | `LoggingConfig.Builder` (manual, with validation), `LogEntry`/`MerkleProof`/`MerkleTreeNode`/`VerificationResult`/`TamperingReport` (Lombok `@Builder`) | Readable construction of objects with many optional fields, with centralized validation in `build()`. |
| **Facade** | `LoggingService` (orchestrates crypto + RFC3161 + Merkle + storage behind `log()`), `MerkleTree` (hides `MerkleTreeBuilder`/`MerkleTreeNode`) | Simplifies the use of a subsystem made of several components. |

## Main dependencies

- BouncyCastle (`bcprov`, `bcpkix`, TSP) - cryptography and RFC 3161
- HikariCP - PostgreSQL connection pool
- Apache HttpClient5 - HTTP calls to the TSA
- Lombok - boilerplate reduction (`@Data`, `@Builder`, `@Slf4j`)
- SLF4J + Logback - internal logging