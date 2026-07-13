# Guide d'intégration - développeurs

Ce guide explique comment intégrer `logging-core` dans une application Java pour y ajouter une journalisation cryptographiquement vérifiable.

## 1. Ajouter la dépendance

Depuis un dépôt local (après `mvn install` du projet) :

```xml
<dependency>
    <groupId>com.optimgov</groupId>
    <artifactId>logging-core</artifactId>
    <version>1.0.0</version>
</dependency>
```

Prérequis : Java 17, une base PostgreSQL accessible.

## 2. Configurer la bibliothèque

Toute la configuration passe par `LoggingConfig`, construit avec un `Builder` :

```java
LoggingConfig config = LoggingConfig.builder()
    .storageType(StorageType.POSTGRESQL)
    .databaseUrl("jdbc:postgresql://localhost:5432/audit_db")   // requis
    .databaseUser("logs_user")
    .databasePassword("changeme")                               // requis
    .enableTimestamping(true)                                   // active RFC 3161
    .tsaServerUrl("https://timestamp.sectigo.com")
    .enableMerkleTree(true)
    .build();
```

`databaseUrl` et `databasePassword` sont obligatoires : `build()` lève une `IllegalArgumentException` s'ils manquent. Si `enableTimestamping` est `true` sans `tsaServerUrl`, l'horodatage RFC 3161 reste désactivé (`isTimestampingEnabled()` vérifie les deux).

> `StorageType.MONGODB` existe dans l'enum mais n'est pas implémenté - l'utiliser lève `UnsupportedOperationException` à la construction du service.

## 3. Initialiser le service

```java
LoggingService loggingService = new LoggingService(config);
```

À la construction, `LoggingService` :
1. Crée le `LogStorage` correspondant (PostgreSQL) et initialise le schéma.
2. Instancie `SHA256CryptoEngine` et, si activé, `DefaultRFC3161Service`.
3. Recharge la chaîne de hash existante depuis la base (`lastHash`, `logHashes`) pour garantir la continuité du chaînage même entre deux exécutions de l'application.

## 4. Écrire des logs

```java
loggingService.log("INFO", "com.example.auth", "User login successful");
loggingService.log("ERROR", "com.example.payment", "Payment declined: insufficient funds");
```

Chaque appel :
- calcule `contentHash` (SHA-256 de `id|timestamp|level|source|message|previousHash`),
- obtient un timestamp certifié RFC 3161 si activé (échec non bloquant),
- met à jour l'arbre de Merkle et génère une preuve d'inclusion,
- persiste l'entrée complète en base.

```java
String racineMerkle = loggingService.getMerkleRoot();       // empreinte globale actuelle
int nombreLogs = loggingService.getMerkleTreeSize();
```

## 5. Gestion des exceptions

`LoggingService(config)` et `log(...)` déclarent `throws Exception` — dans une application réelle, encapsuler dans des exceptions métier plutôt que de propager `Exception` brut :

```java
try {
    loggingService.log("INFO", "AUTH", "User login");
} catch (CryptoException e) {
    // échec de hachage — situation anormale, à investiguer
} catch (Exception e) {
    // échec de connexion BD ou autre — dépend du contexte applicatif
}
```

Une indisponibilité du TSA (RFC 3161) **n'interrompt pas** l'écriture du log : elle est loguée en `WARN` et le log est sauvegardé sans `timestampToken`.

## 6. Vérifier l'intégrité programmatiquement

Sans passer par le CLI, on peut auditer directement depuis le code applicatif :

```java
LogStorage storage = new PostgreSQLStorage(dbUrl, dbUser, dbPassword);
AuditVerifier verifier = new AuditVerifier(storage);

VerificationResult result = verifier.verify(logId);
if (!result.isValid()) {
    // result.getStatus() : HASH_MISMATCH, MERKLE_INVALID, MISSING_LOG, ERROR
}

TamperingReport report = verifier.auditAll();
// report.getAuditStatus() : SECURE / SUSPECT / COMPROMISED
```

Voir [docs/exemples/](exemples/) pour des programmes complets prêts à l'emploi.

## Bonnes pratiques

- **Pool de connexions** : `PostgreSQLStorage` utilise déjà HikariCP en interne (pool max 10, idle min 2) - ne pas créer une instance par log, réutiliser un seul `LoggingService`/`LogStorage` par application.
- **TSA** : préférer un TSA de production stable (ex. Sectigo) plutôt que `freetsa.org` en environnement sensible ; prévoir que les appels TSA peuvent ajouter de la latence (timeout interne de 30s).
- **Secrets** : ne jamais coder en dur `databasePassword` - l'injecter via variables d'environnement ou un gestionnaire de secrets.
- **Une seule instance `LoggingService` par processus** : le chaînage de hash (`lastHash`) est maintenu en mémoire ; des instances concurrentes non synchronisées sur la même base peuvent produire des `previousHash` incohérents.
