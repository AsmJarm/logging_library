# Integration Guide - Developers

This guide explains how to integrate `logging-core` into a Java application to add cryptographically verifiable logging.

## 1. Add the dependency

From a local repository (after running `mvn install` on the project):

```xml
<dependency>
    <groupId>com.example</groupId>
    <artifactId>logging-core</artifactId>
    <version>1.0.0</version>
</dependency>
```

Requirements: Java 17, an accessible PostgreSQL database.

## 2. Configure the library

All configuration goes through `LoggingConfig`, built with a `Builder`:

```java
LoggingConfig config = LoggingConfig.builder()
    .storageType(StorageType.POSTGRESQL)
    .databaseUrl("jdbc:postgresql://localhost:5432/audit_db")   // required
    .databaseUser("logs_user")
    .databasePassword("changeme")                               // required
    .enableTimestamping(true)                                   // enables RFC 3161
    .tsaServerUrl("https://timestamp.sectigo.com")
    .enableMerkleTree(true)
    .build();
```

`databaseUrl` and `databasePassword` are required: `build()` throws an `IllegalArgumentException` if they are missing. If `enableTimestamping` is `true` without a `tsaServerUrl`, RFC 3161 timestamping stays disabled (`isTimestampingEnabled()` checks both).

> `StorageType.MONGODB` exists in the enum but is not implemented - using it throws `UnsupportedOperationException` when the service is constructed.

## 3. Initialize the service

```java
LoggingService loggingService = new LoggingService(config);
```

On construction, `LoggingService`:
1. Creates the matching `LogStorage` (PostgreSQL) and initializes the schema.
2. Instantiates `SHA256CryptoEngine` and, if enabled, `DefaultRFC3161Service`.
3. Reloads the existing hash chain from the database (`lastHash`, `logHashes`) to guarantee chaining continuity even between two runs of the application.

## 4. Write logs

```java
loggingService.log("INFO", "com.example.auth", "User login successful");
loggingService.log("ERROR", "com.example.payment", "Payment declined: insufficient funds");
```

Each call:
- computes `contentHash` (SHA-256 of `id|timestamp|level|source|message|previousHash`),
- obtains a certified RFC 3161 timestamp if enabled (a failure is non-blocking),
- updates the Merkle tree and generates an inclusion proof,
- persists the complete entry in the database.

```java
String merkleRoot = loggingService.getMerkleRoot();       // current global fingerprint
int logCount = loggingService.getMerkleTreeSize();
```

## 5. Exception handling

`LoggingService(config)` and `log(...)` declare `throws Exception`. In a real application, wrap them in domain-specific exceptions rather than propagating a raw `Exception`:

```java
try {
    loggingService.log("INFO", "AUTH", "User login");
} catch (CryptoException e) {
    // hashing failure - abnormal situation, needs investigation
} catch (Exception e) {
    // database connection failure or other - depends on the application context
}
```

A TSA (RFC 3161) outage **does not interrupt** log writing: it is logged at `WARN` level and the log is saved without a `timestampToken`.

## 6. Verify integrity programmatically

Without going through the CLI, you can audit directly from application code:

```java
LogStorage storage = new PostgreSQLStorage(dbUrl, dbUser, dbPassword);
AuditVerifier verifier = new AuditVerifier(storage);

VerificationResult result = verifier.verify(logId);
if (!result.isValid()) {
    // result.getStatus(): HASH_MISMATCH, MERKLE_INVALID, MISSING_LOG, ERROR
}

TamperingReport report = verifier.auditAll();
// report.getAuditStatus(): SECURE / SUSPECT / COMPROMISED
```

See [docs/exemples/](exemples/) for complete, ready-to-use programs.

## Best practices

- **Connection pool**: `PostgreSQLStorage` already uses HikariCP internally (max pool size 10, min idle 2) - do not create one instance per log; reuse a single `LoggingService`/`LogStorage` per application.
- **TSA**: prefer a stable production TSA (e.g. Sectigo) over `freetsa.org` in sensitive environments; keep in mind that TSA calls can add latency (internal timeout of 30s).
- **Secrets**: never hardcode `databasePassword` - inject it through environment variables or a secrets manager.
- **One `LoggingService` instance per process**: the hash chain (`lastHash`) is kept in memory; concurrent, unsynchronized instances on the same database can produce inconsistent `previousHash` values.