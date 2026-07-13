# Guide d'utilisation du CLI - auditeurs

Ce guide s'adresse aux personnes chargées de vérifier l'intégrité des journaux (auditeurs internes, équipe sécurité, DevOps), sans nécessairement lire le code Java.

## Installation

```bash
mvn clean package -pl audit-cli -am
```

Le binaire exécutable se trouve dans `audit-cli/target/audit-cli.jar`. Il embarque toutes ses dépendances (fat-jar).

```bash
java -jar audit-cli/target/audit-cli.jar --help
```

Par défaut, le CLI se connecte à `jdbc:postgresql://localhost:5432/audit_db` avec l'utilisateur `postgres`. Adapter avec `-u`, `-U`, `-P` selon l'environnement (voir [audit-cli/README.md](../audit-cli/README.md)).

## Mode interactif

Pour un usage exploratoire, lancer sans argument ouvre un shell dédié :

```bash
java -jar audit-cli.jar
audit> audit-all
audit> verify 550e8400-e29b-41d4-a716-446655440000
audit> exit
```

## Scénarios d'audit typiques

### Scénario 1 - Vérifier un log suspect

Un incident est signalé sur un log précis (identifié par son `logId`, par exemple retrouvé dans les logs applicatifs ou une alerte) :

```bash
java -jar audit-cli.jar verify 550e8400-e29b-41d4-a716-446655440000
```

Lire le champ `Statut` :
- **✅ VALIDE** - le hash stocké correspond au hash recalculé, et la preuve Merkle est cohérente. Le log n'a pas été altéré.
- **❌ INVALIDE** - voir `Status` pour la cause précise :
  - `HASH_MISMATCH` → le contenu du log a été modifié après écriture.
  - `MERKLE_INVALID` → la preuve d'inclusion dans l'arbre de Merkle est absente ou incohérente.
  - `MISSING_LOG` → l'identifiant ne correspond à aucun log en base (suppression ?).
  - `ERROR` → erreur technique pendant la vérification (voir `Détails`).

### Scénario 2 - Audit périodique complet

Pour une revue de sécurité globale (ex. audit trimestriel) :

```bash
java -jar audit-cli.jar audit-all
```

```
╔════════════════════════════════════════════╗
║        RAPPORT D'AUDIT GLOBAL               ║
╚════════════════════════════════════════════╝

📊 STATISTIQUES:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Total logs vérifiés : 12450
Logs valides        : 12450 ✅
Logs invalides      : 0 ❌
Intégrité           : 100.0%
État                : ✅ SECURE - Tous les logs sont intègres
Durée               : 2140 ms
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

✅ Tous les logs sont intègres - Aucune anomalie détectée!
```

Si des anomalies existent, le rapport liste chaque log invalide avec son ID, son statut, et les hashes stocké/recalculé (16 premiers caractères) pour investigation.

### Scénario 3 - Audit ciblé par source

Pour se concentrer sur un composant précis (ex. après un incident sur le module d'authentification) :

```bash
java -jar audit-cli.jar audit-source AUTH
```

Même format de rapport que `audit-all`, restreint aux logs dont le champ `source` correspond exactement (ex. `AUTH`, `DATABASE`, `PAYMENT`).

## Interpréter l'état global (`AuditStatus`)

| État | Signification | Action recommandée                                                                                                        |
|---|---|---------------------------------------------------------------------------------------------------------------------------|
| **SECURE** | 0 anomalie détectée | Aucune action - journal intègre                                                                                           |
| **SUSPECT** | Moins de 10% des logs invalides | Investiguer les logs listés individuellement - falsification ciblée possible                                              |
| **COMPROMISED** | 10% ou plus des logs invalides | Alerte sécurité - falsification massive ou problème système (ex. migration de BD corrompue, arbre Merkle non reconstruit) |

Le pourcentage d'intégrité (`Intégrité`) est calculé comme `logs valides / total × 100`.

## Créer un log de test

Pour valider une configuration ou reproduire un scénario :

```bash
java -jar audit-cli.jar log --level INFO --source TEST "Log de validation"
```

## Dépannage courant

- **`❌ Erreur: ...` de connexion** → vérifier `-u/-U/-P` et que PostgreSQL est démarré et accessible.
- **Rapport `MERKLE_INVALID` sur d'anciens logs** → peut survenir si l'arbre de Merkle n'a pas été reconstruit après une opération de maintenance sur la base (import/export) ; distinguer d'une falsification réelle en croisant avec `HASH_MISMATCH`.
- **Log absent (`MISSING_LOG`)** → vérifier qu'aucune suppression manuelle en base n'a eu lieu ; toute suppression directe (hors du chemin `LoggingService`) casse le chaînage et doit être documentée.
