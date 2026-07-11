# audit-cli

Outil en ligne de commande (Picocli) pour créer des logs et auditer leur intégrité, packagé en fat-jar exécutable via `logging-core`.

## Build

```bash
mvn clean package
# Produit : audit-cli/target/audit-cli.jar (nom fixé par maven-shade-plugin)
```

La classe principale est `com.optimgov.logging.cli.AuditCli`.

## Deux modes d'exécution

**Mode direct** — les arguments sont passés en ligne de commande :

```bash
java -jar audit-cli.jar <commande> [options]
```

**Mode interactif** — sans argument, un shell `audit>` se lance :

```bash
java -jar audit-cli.jar
```
```
╔═══════════════════════════════════════════════════╗
║   Système de Journalisation Auditable             ║
║   Version: 1.0.0                                  ║
╠═══════════════════════════════════════════════════╣
║  Commandes disponibles:                           ║
║    help                → aide générale            ║
║    log --help          → aide commande log        ║
║    audit-all --help    → aide audit global        ║
║    audit-source --help → aide audit par source    ║
║    verify --help       → aide vérification        ║
║    exit / quit         → quitter                  ║
╚═══════════════════════════════════════════════════╝

audit> log --source AUTH "User logged in"
```

Le shell découpe la ligne en respectant les guillemets doubles (ex. `"un message avec espaces"`).

## Commandes

Toutes les commandes acceptent `-u/--url`, `-U/--user`, `-P/--password` pour la connexion PostgreSQL (défauts : `jdbc:postgresql://localhost:5432/audit_db`, `postgres`, `postgres`).

### `log` — créer un log

```bash
java -jar audit-cli.jar log --level INFO --source AUTH "User logged in"
```

| Option | Défaut | Description |
|---|---|---|
| `-l, --level` | `INFO` | Niveau (INFO, WARN, ERROR) |
| `-s, --source` | `CLI` | Composant source (ex. AUTH, DATABASE) |
| *(paramètre positionnel)* | — | Message du log (requis) |

Active l'horodatage RFC 3161 par défaut (TSA : `https://timestamp.sectigo.com`).

Sortie :
```
✅ Log créé avec succès!
   Niveau: INFO
   Source: AUTH
   Message: User logged in
```

### `verify` — vérifier un log spécifique

```bash
java -jar audit-cli.jar verify <log-id>
```

Recalcule le hash du log et vérifie sa preuve Merkle. Sortie :
```
╔════════════════════════════════════════╗
║       RÉSULTAT DE VÉRIFICATION          ║
╚════════════════════════════════════════╝

Log ID: 550e8400-e29b-41d4-a716-446655440000
Statut: ✅ VALIDE
Status: VALID
Hash stocké: a7f3e2d1...
Hash recalculé: a7f3e2d1...
```

### `audit-all` — audit complet

```bash
java -jar audit-cli.jar audit-all
```

Vérifie tous les logs de la base et affiche un rapport global (total vérifié, valides/invalides, % d'intégrité, état `SECURE`/`SUSPECT`/`COMPROMISED`, durée), avec le détail de chaque log invalide s'il y en a.

### `audit-source` — audit d'une source

```bash
java -jar audit-cli.jar audit-source AUTH
```

Même rapport que `audit-all`, filtré sur une source donnée (ex. `AUTH`, `DATABASE`).

## Voir aussi

[Guide d'utilisation du CLI pour les auditeurs](../docs/guide-audit-cli.md) — scénarios pratiques et interprétation des rapports.
