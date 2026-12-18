# audit-cli

Command-line tool (Picocli) for creating logs and auditing their integrity, packaged as an executable fat-jar via `logging-core`.

## Build

```bash
mvn clean package
# Produces: audit-cli/target/audit-cli.jar (name set by maven-shade-plugin)
```

The main class is `com.optimgov.logging.cli.AuditCli`.

## Two execution modes

**Direct mode** - arguments are passed on the command line:

```bash
java -jar audit-cli.jar <command> [options]
```

**Interactive mode** - with no arguments, an `audit>` shell starts:

```bash
java -jar audit-cli.jar
```
```
╔═══════════════════════════════════════════════════╗
║   Auditable Logging System                        ║
║   Version: 1.0.0                                  ║
╠═══════════════════════════════════════════════════╣
║  Available commands:                              ║
║    help                → general help             ║
║    log --help          → log command help         ║
║    audit-all --help    → global audit help        ║
║    audit-source --help → per-source audit help    ║
║    verify --help       → verification help        ║
║    exit / quit         → quit                     ║
╚═══════════════════════════════════════════════════╝

audit> log --source AUTH "User logged in"
```

The shell splits the line while respecting double quotes (e.g. `"a message with spaces"`).

## Commands

All commands accept `-u/--url`, `-U/--user`, `-P/--password` for the PostgreSQL connection (defaults: `jdbc:postgresql://localhost:5432/audit_db`, `postgres`, `postgres`).

### `log` - create a log

```bash
java -jar audit-cli.jar log --level INFO --source AUTH "User logged in"
```

| Option | Default | Description |
|---|---|---|
| `-l, --level` | `INFO` | Level (INFO, WARN, ERROR) |
| `-s, --source` | `CLI` | Source component (e.g. AUTH, DATABASE) |
| *(positional parameter)* | — | Log message (required) |

RFC 3161 timestamping is enabled by default (TSA: `https://timestamp.sectigo.com`).

Output:
```
✅ Log created successfully!
   Level: INFO
   Source: AUTH
   Message: User logged in
```

### `verify` - verify a specific log

```bash
java -jar audit-cli.jar verify <log-id>
```

Recomputes the log's hash and verifies its Merkle proof. Output:
```
╔════════════════════════════════════════╗
║         VERIFICATION RESULT             ║
╚════════════════════════════════════════╝

Log ID: 550e8400-e29b-41d4-a716-446655440000
Result: ✅ VALID
Status: VALID
Stored hash: a7f3e2d1...
Recomputed hash: a7f3e2d1...
```

### `audit-all` - full audit

```bash
java -jar audit-cli.jar audit-all
```

Verifies all logs in the database and displays a global report (total verified, valid/invalid, integrity %, `SECURE`/`SUSPECT`/`COMPROMISED` state, duration), with details of each invalid log if there are any.

### `audit-source` - audit a source

```bash
java -jar audit-cli.jar audit-source AUTH
```

Same report as `audit-all`, filtered on a given source (e.g. `AUTH`, `DATABASE`).

## See also

[CLI usage guide for auditors](../docs/guide-audit-cli.md) - practical scenarios and report interpretation.