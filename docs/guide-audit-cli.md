# CLI Usage Guide - Auditors

This guide is for people responsible for verifying log integrity (internal auditors, security team, DevOps), without necessarily having to read the Java code.

## Installation

```bash
mvn clean package -pl audit-cli -am
```

The executable binary is located at `audit-cli/target/audit-cli.jar`. It bundles all its dependencies (fat-jar).

```bash
java -jar audit-cli/target/audit-cli.jar --help
```

By default, the CLI connects to `jdbc:postgresql://localhost:5432/audit_db` with the user `postgres`. Adjust with `-u`, `-U`, `-P` depending on the environment (see [audit-cli/README.md](../audit-cli/README.md)).

## Interactive mode

For exploratory use, launching without arguments opens a dedicated shell:

```bash
java -jar audit-cli.jar
audit> audit-all
audit> verify 550e8400-e29b-41d4-a716-446655440000
audit> exit
```

## Typical audit scenarios

### Scenario 1 - Verify a suspicious log

An incident is reported on a specific log (identified by its `logId`, for example found in application logs or an alert):

```bash
java -jar audit-cli.jar verify 550e8400-e29b-41d4-a716-446655440000
```

Read the `Result` field:
- **✅ VALID** - the stored hash matches the recomputed hash, and the Merkle proof is consistent. The log has not been altered.
- **❌ INVALID** - see `Status` for the precise cause:
  - `HASH_MISMATCH` → the log content was modified after being written.
  - `MERKLE_INVALID` → the inclusion proof in the Merkle tree is missing or inconsistent.
  - `MISSING_LOG` → the identifier does not match any log in the database (deletion?).
  - `ERROR` → technical error during verification (see `Details`).

### Scenario 2 - Full periodic audit

For a global security review (e.g. quarterly audit):

```bash
java -jar audit-cli.jar audit-all
```

```
╔════════════════════════════════════════════╗
║           GLOBAL AUDIT REPORT               ║
╚════════════════════════════════════════════╝

📊 STATISTICS:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Total logs verified : 12450
Valid logs          : 12450 ✅
Invalid logs        : 0 ❌
Integrity           : 100.0%
State               : ✅ SECURE - All logs are intact
Duration            : 2140 ms
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

✅ All logs are intact - No anomalies detected!
```

If anomalies exist, the report lists each invalid log with its ID, its status, and the stored/recomputed hashes (first 16 characters) for investigation.

### Scenario 3 - Targeted audit by source

To focus on a specific component (e.g. after an incident on the authentication module):

```bash
java -jar audit-cli.jar audit-source AUTH
```

Same report format as `audit-all`, restricted to logs whose `source` field matches exactly (e.g. `AUTH`, `DATABASE`, `PAYMENT`).

## Interpreting the global state (`AuditStatus`)

| State | Meaning | Recommended action |
|---|---|---|
| **SECURE** | 0 anomalies detected | No action - log is intact |
| **SUSPECT** | Less than 10% of logs invalid | Investigate the listed logs individually - targeted tampering possible |
| **COMPROMISED** | 10% or more of logs invalid | Security alert - mass tampering or system problem (e.g. corrupted database migration, Merkle tree not rebuilt) |

The integrity percentage (`Integrity`) is computed as `valid logs / total × 100`.

## Create a test log

To validate a configuration or reproduce a scenario:

```bash
java -jar audit-cli.jar log --level INFO --source TEST "Validation log"
```

## Common troubleshooting

- **`❌ Error: ...` on connection** → check `-u/-U/-P` and that PostgreSQL is started and reachable.
- **`MERKLE_INVALID` report on old logs** → can happen if the Merkle tree was not rebuilt after a maintenance operation on the database (import/export); distinguish it from real tampering by cross-checking with `HASH_MISMATCH`.
- **Missing log (`MISSING_LOG`)** → check that no manual deletion took place in the database; any direct deletion (outside the `LoggingService` path) breaks the chaining and must be documented.