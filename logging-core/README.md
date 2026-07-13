# logging-core

Bibliothèque cœur de journalisation cryptographique. Fournit `LoggingService`, le point d'entrée principal, qui orchestre le hachage, l'horodatage certifié, l'arbre de Merkle et le stockage.

## Les 8 packages

```
com.optimgov.logging
├── model      → LogEntry (l'entité log)
├── crypto     → CryptoEngine + SHA256CryptoEngine (hachage)
├── rfc3161    → RFC3161Service + DefaultRFC3161Service (horodatage certifié)
├── merkle     → MerkleTree, MerkleTreeBuilder, MerkleTreeNode, MerkleProof
├── storage    → LogStorage + PostgreSQLStorage (persistance)
├── audit      → AuditVerifier, VerificationResult, TamperingReport
├── config     → LoggingConfig, StorageType
└── service    → LoggingService (façade / orchestrateur)
```

### `model` - l'entité log

`LogEntry` représente une entrée de log immuable et chaînée : `id`, `timestamp`, `level`, `source`, `message`, `previousHash`, `contentHash`, `merkleRoot`, `merkleProof`, et les champs RFC 3161 (`rfc3161Timestamp`, `timestampToken`).

Deux méthodes clés définissent ce qui est haché :
- `toHashableString()` → `id|timestamp|level|source|message|previousHash` (utilisée pour `contentHash`)
- `toMerkleString()` → `id|contentHash|merkleProof` (représentation pour le Merkle tree)

### `crypto` - hachage

```java
public interface CryptoEngine {
    String hash(String input) throws CryptoException;
}
```

Implémentation : **`SHA256CryptoEngine`** - hachage SHA-256 déterministe (`MessageDigest`), retourne 64 caractères hexadécimaux.

### `rfc3161` - horodatage certifié (TSA)

```java
public interface RFC3161Service {
    String getTimestamp(String contentHash) throws RFC3161Exception;
    boolean verifyTimestamp(String contentHash, String timestampToken) throws RFC3161Exception;
}
```

Implémentation : **`DefaultRFC3161Service`** - construit une requête RFC 3161 conforme avec BouncyCastle (`TimeStampRequestGenerator`, `TSPAlgorithms.SHA256`), l'envoie en HTTP POST à un TSA (ex. `https://timestamp.sectigo.com`, `http://freetsa.org/tsc`), parse la réponse (`TimeStampResponse`) et encode le token en Base64.

Si `getTimestamp()` échoue, `LoggingService` continue sans timestamp (le log n'est pas bloqué par une indisponibilité du TSA).

### `merkle` - preuve d'intégrité globale

- **`MerkleTreeBuilder`** - construit l'arbre de bas en haut : crée une feuille par `contentHash`, combine les nœuds deux par deux (`hash(left + right)`) niveau par niveau jusqu'à une racine unique. Un nombre impair de nœuds fait remonter le dernier directement.
- **`MerkleTreeNode`** - nœud binaire (`hash`, `left`, `right`, `parent`, `level`), avec `isLeaf()`, `isRoot()`, `getSibling()`.
- **`MerkleProof`** - preuve d'inclusion : chemin de `ProofNode` (hash du frère + position `LEFT`/`RIGHT`) permettant de recalculer la racine en `O(log n)` sans l'arbre entier. Sa méthode `verify(logHash)` recombine le chemin et compare au `expectedRootHash`.
- **`MerkleTree`** - **façade** qui expose une API simple (`build()`, `generateProof()`, `getRootHash()`) au-dessus de `MerkleTreeBuilder` et `MerkleTreeNode`.

### `storage` - persistance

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

Implémentation : **`PostgreSQLStorage`** - utilise HikariCP pour le pooling de connexions (pool max 10, idle min 2). `MongoDB` est listé dans `StorageType` mais **non implémenté** (`LoggingService` lève `UnsupportedOperationException`).

### `audit` - vérification et détection de falsification

**`AuditVerifier`** recharge un log, recalcule son hash, vérifie sa preuve Merkle, et produit :
- **`VerificationResult`** - résultat par log, avec un statut (`VALID`, `HASH_MISMATCH`, `MERKLE_INVALID`, `MISSING_LOG`, `ERROR`).
- **`TamperingReport`** - rapport agrégé sur plusieurs logs, avec un état global (`SECURE`, `SUSPECT` si <10% d'anomalies, `COMPROMISED` sinon).

Méthodes principales : `verify(logId)`, `auditAll()`, `auditBySource(source)`.

### `config` - configuration

**`LoggingConfig`** (via son `Builder`) configure le stockage (`storageType`, `databaseUrl`, `databaseUser`, `databasePassword`), l'horodatage (`enableTimestamping`, `tsaServerUrl`) et le Merkle tree (`enableMerkleTree`). `databaseUrl` et `databasePassword` sont obligatoires — `build()` lève `IllegalArgumentException` sinon.

**`StorageType`** - enum `POSTGRESQL` / `MONGODB`.

### `service` - le point d'entrée

**`LoggingService`** est la façade principale : son constructeur initialise le storage, le moteur crypto, le service RFC 3161 (si activé) et recharge la chaîne de hash existante depuis la BD (pour préserver le chaînage entre exécutions du CLI). Sa méthode `log(level, source, message)` exécute les 5 étapes du flux de vie d'un log (voir [README racine](../README.md)).

## Patterns de conception

| Pattern | Où | Pourquoi |
|---|---|---|
| **Strategy** | `CryptoEngine`, `RFC3161Service`, `LogStorage` | Chaque interface a une implémentation interchangeable ; `LoggingService.initializeStorage()` sélectionne l'implémentation de stockage selon `StorageType`. |
| **Builder** | `LoggingConfig.Builder` (manuel, avec validation), `LogEntry`/`MerkleProof`/`MerkleTreeNode`/`VerificationResult`/`TamperingReport` (Lombok `@Builder`) | Construction lisible d'objets à nombreux champs optionnels, avec validation centralisée dans `build()`. |
| **Facade** | `LoggingService` (orchestre crypto + RFC3161 + Merkle + storage derrière `log()`), `MerkleTree` (masque `MerkleTreeBuilder`/`MerkleTreeNode`) | Simplifie l'utilisation d'un sous-système à plusieurs composants. |

## Dépendances principales

- BouncyCastle (`bcprov`, `bcpkix`, TSP) - cryptographie et RFC 3161
- HikariCP - pool de connexions PostgreSQL
- Apache HttpClient5 - appels HTTP vers le TSA
- Lombok - réduction du boilerplate (`@Data`, `@Builder`, `@Slf4j`)
- SLF4J + Logback - journalisation interne
