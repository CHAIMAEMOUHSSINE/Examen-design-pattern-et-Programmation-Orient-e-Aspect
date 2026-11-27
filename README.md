# Examen Design Patterns et Programmation Orientée Aspect

Solution de l'examen **3 GLSID — Pr. M. Youssfi** : agents, transactions, design patterns et aspects techniques.

**[Rapport PDF : réponses aux questions 1 à 6, UML et code source](RAPPORT.pdf)**

Un seul projet Maven, package racine `chaimae.net`, Java 21 / AspectJ.

## Compiler, tester et exécuter

Prérequis : **JDK 21 ou supérieur** et accès Internet au premier lancement. Maven 3.9.9 est téléchargé par le Wrapper.

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd compile exec:java
```

Sous Linux/macOS :

```sh
sh mvnw clean verify
sh mvnw compile exec:java
```

**58 tests réussis**, sans échec, erreur ni test ignoré :

| Suite | Tests |
| --- | ---: |
| TransactionTest | 13 |
| AgentTest | 13 |
| ContainerTest | 8 |
| CacheTest | 10 |
| AspectsTest | 14 |

Les aspects sont réellement tissés à la compilation et dans les tests par AspectJ 1.9.27. Aucun serveur Spring ni agent JVM n'est nécessaire.

## Réponses à l'examen

| Question | Implémentation |
| --- | --- |
| 1. Structure statique | Deux diagrammes UML et justification dans le rapport |
| 2. Transaction | Objet immuable, constructeur privé et `Transaction.Builder` |
| 3. Agent | **Observer** et **Strategy** : Default, Scoring, History |
| 4. Container | **Singleton**, `HashMap<String, Agent>`, CRUD, HDMI et **Adapter** VGA |
| 5. Autres patterns | Command, Factory Method, Decorator et Composite proposés dans le rapport |
| 6a. Journalisation | `@Log` : durée réelle et statut, y compris en cas d'échec |
| 6b. Cache | `@Cachable` sur `Agent.largestTransaction()`, invalidation par version |
| 6c. Sécurité | `@SecuredBy(roles={...})`, authentification et contrôle des rôles |

## Comportements retenus

- Montant strictement positif en `BigDecimal`, date en `LocalDate`, id unique par agent et nom unique dans le conteneur.
- Une **vente ajoute** au score ; un **achat retranche**.
- Une notification contient le nom source et la transaction. Elle n'ajoute pas de transaction propre à l'observateur et n'est pas rediffusée.
- Les souscriptions sont dédupliquées ; supprimer un agent déconnecte ses relations dans les deux sens.
- Le changement de stratégie concerne les notifications futures, sans rejouer le passé.
- Le maximum est un `Optional<Transaction>` : vide si aucune transaction, première ajoutée en cas d'égalité de montant.
- Une défaillance `RuntimeException` d'un observateur est enregistrée sans empêcher les autres notifications.
- Les afficheurs HDMI/VGA simulent une sortie textuelle, pas du matériel vidéo réel.

### Aspects et cache

Ordre : **Logging → Security → Cache → méthode métier**. Un résultat en cache ne contourne jamais l'autorisation.

Le cache distingue l'identité de l'objet, la méthode et sa version. Un ajout accepté invalide le maximum ; un doublon rejeté ne change pas la version. Les résultats vides sont mémorisés, les exceptions ne le sont pas. Les anciennes versions sont remplacées. Les clés sont faibles, et le calcul est synchronisé avec les mutations.

`@Cachable` est volontairement réservé aux méthodes **sans arguments** d'un objet `Versioned`. Les stratégies de confiance et les notifications ne modifient pas les transactions propres de l'observateur.

### Rôles et démonstration

| Rôle | Autorisations |
| --- | --- |
| `ADMIN` | Administration du conteneur et opérations métier |
| `TRADER` | Transactions, stratégies, abonnements et lecture |
| `READER` | Lecture et affichage uniquement |

La démonstration crée les comptes fictifs `admin` et `lecteur`, avec le mot de passe `Demo-2026!`. Elle montre le score `100.25`, deux événements historiques, un cache hit, l'invalidation après ajout, l'adaptateur VGA et le refus d'écriture d'un lecteur.

L'authentification utilise PBKDF2-HMAC-SHA256 (210 000 itérations, sel aléatoire, hash de 256 bits), une comparaison constante du hash et un contexte par thread. Un échec de connexion efface la session précédente. L'inscription relève du bootstrap de confiance, pas d'une API publique d'attribution des rôles.

**Limites :** application pédagogique en mémoire, sans persistance ni service réseau. Stratégies et afficheurs sont des extensions de confiance. Aucun ordre global des notifications concurrentes ni rollback distribué n'est garanti. Les comptes de démonstration ne sont pas des secrets de production.

## Organisation

```text
pom.xml                         Un seul module Maven
src/main/java/chaimae/net/       Modèle, patterns, annotations, aspects et démonstration
src/test/java/chaimae/net/tests/ Tests JUnit 5, y compris les aspects tissés
RAPPORT.pdf                     Réponses, UML et annexe du code de l'application
```

Les changements préparés sont publiés par de **vrais pushes programmés toutes les 20 minutes** pendant ce travail, sans commit vide ni date rétroactive. La programmation s'arrête après la publication finale.
