# Logging Library - OptimGov

Bibliothèque Java de journalisation cryptographique et auditable, développée dans le cadre d'un PFE (École des sciences de l'information(ESI) Rabat) chez **OptimGov**.

Elle garantit qu'un log, une fois écrit, ne peut pas être modifié sans que la falsification soit détectable - via chaînage de hash SHA-256, un arbre de Merkle et un horodatage certifié RFC 3161.

## Pourquoi ce projet ?

Dans un contexte gouvernemental, un journal d'audit doit pouvoir prouver, devant un tiers, que son contenu n'a pas été altéré après coup. Cette bibliothèque répond à ce besoin avec trois mécanismes d'intégrité complémentaires :

| Mécanisme | Rôle                                                                                                                                                                           |
|---|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Chaînage de hash** | Chaque log inclut le hash du log précédent (`previousHash`) → modifier un log invalide tous les suivants.                                                                      |
| **Arbre de Merkle** | Une empreinte globale (`merkleRoot`) résume l'ensemble des logs ; une preuve d'inclusion (`MerkleProof`) permet de vérifier un log en `O(log n)` sans recalculer tout l'arbre. |
| **RFC 3161** | Un tiers de confiance (TSA - Time Stamp Authority) certifie l'existence du log à un instant précis, garantissant la non-répudiation temporelle.                                |

## Architecture - 2 modules Maven

```
logging-library/            (pom.xml parent, packaging "pom")
├── logging-core/           → bibliothèque cœur (hachage, Merkle, RFC 3161, stockage, service)
└── audit-cli/               → CLI Picocli (créer des logs, auditer, générer des rapports)
```

- **logging-core** est une dépendance de bibliothèque, à intégrer dans une application (voir le [guide d'intégration](docs/guide-integration.md)).
- **audit-cli** est un outil en ligne de commande packagé en fat-jar exécutable, destiné aux auditeurs (voir le [guide CLI](docs/guide-audit-cli.md)).

Détail des packages et des patterns de conception : [logging-core/README.md](logging-core/README.md).
Détail des commandes CLI : [audit-cli/README.md](audit-cli/README.md).

## Flux de vie d'un log

```
LoggingService.log(level, source, message)
   │
   ├─► 1. Créer un LogEntry (id, timestamp, previousHash = dernier hash connu)
   ├─► 2. Calculer contentHash = SHA256(entry.toHashableString())
   ├─► 3. (optionnel) Obtenir un timestampToken certifié via RFC3161Service
   ├─► 4. Ajouter contentHash à l'arbre de Merkle, générer merkleProof + merkleRoot
   └─► 5. Sauvegarder l'entrée complète via LogStorage (PostgreSQL)
```

L'audit (`AuditVerifier`) inverse le processus : il recharge chaque log, recalcule son hash, vérifie la preuve Merkle, et produit un `TamperingReport` (`SECURE` / `SUSPECT` / `COMPROMISED`).

## Prérequis

- Java 17
- Maven 3.8+
- PostgreSQL (le seul backend de stockage implémenté actuellement - MongoDB est prévu dans `StorageType` mais non implémenté)

## Démarrage rapide

```bash
# Build complet (les deux modules)
mvn clean install

# Lancer le CLI (fat-jar dans audit-cli/target/)
java -jar audit-cli/target/audit-cli.jar log --source AUTH "User logged in"
java -jar audit-cli/target/audit-cli.jar audit-all
```

## Documentation

| Document | Public                                              |
|---|-----------------------------------------------------|
| [logging-core/README.md](logging-core/README.md) | Développeurs - packages, interfaces, patterns       |
| [audit-cli/README.md](audit-cli/README.md) | Auditeurs / DevOps - commandes CLI                  |
| [docs/guide-integration.md](docs/guide-integration.md) | Développeurs intégrant la bibliothèque dans une app |
| [docs/guide-audit-cli.md](docs/guide-audit-cli.md) | Auditeurs utilisant le CLI au quotidien             |
| [docs/exemples/](docs/exemples/) | Exemples de code Java autonomes                     |

## Auteure

Asmae Jarmouni - Ingénieure ESI Rabat, PFE chez OptimGov.
