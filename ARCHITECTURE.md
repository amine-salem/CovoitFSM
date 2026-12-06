# Architecture — CovoitFSM

Application Android de covoiturage étudiant (Faculté des Sciences de Monastir).
Java + XML + Firebase, sans serveur applicatif.

---

## 1. Vue d'ensemble

```
+------------------------------------------------------------------+
|  UI layer — 8 Activities + leurs layouts XML                     |
|  affiche l'état · collecte la saisie · n'importe AUCUNE classe   |
|  Firebase                                                        |
+--------------A---------------------------------+-----------------+
      observe  |  LiveData<Resource<T>>          |  appels de méthode
               |                                 v
+--------------+------------------------------------------------- -+
|  ViewModel layer — un par écran                                  |
|  détient l'état de l'écran · survit à la rotation                |
|  jamais de View, jamais de Context                               |
+--------------A---------------------------------+-----------------+
               |                                 v
+--------------+---------------------------------------------------+
|  Repository layer — SEUL endroit qui importe Firebase            |
|  AuthRepository · UtilisateurRepository ·                        |
|  TrajetRepository · ReservationRepository                        |
|  requêtes · transactions · mapping snapshot <-> modèle           |
+--------------A---------------------------------+-----------------+
               |  snapshots, Task<T>             |  appels SDK
               |                                 v
+------------------------------------------------------------------+
|  Firebase : Authentication (identité) · Cloud Firestore (données) |
+----------------------------+-------------------------------------+
                             |  chaque requête traverse...
                             v
              +-------------------------------+
              |   Firestore Security Rules    |  <- la vraie frontière
              |   exécutées chez Google       |     de sécurité
              +-------------------------------+
```

Le diagramme se lit de haut en bas comme le **sens des dépendances** : chaque
couche ne connaît que celle juste en dessous. L'interface ignore l'existence de
Firebase. C'est la propriété la plus utile du design : on peut changer un
repository, ou tester un écran, sans toucher au reste.

## 2. Responsabilités

| Couche | Fait | Ne doit jamais faire |
|---|---|---|
| Activity + XML | Gonfler les vues, lire les `EditText`, afficher chargement / vide / erreur / succès, `startActivity`, ouvrir le composeur | Appeler Firestore, décider une règle métier, stocker des données qui doivent survivre à la rotation |
| ViewModel | Détenir l'état de l'écran, exposer du `LiveData`, appeler les repositories, traduire les résultats en `Resource` | Détenir une `View`, une `Activity` ou un `Context` (fuite mémoire + non testable) |
| Repository | Construire les requêtes, exécuter les transactions, convertir `DocumentSnapshot` vers modèle, exposer des types sans Firebase | Connaître l'UI, afficher un `Toast`, formater du texte français |
| Security rules | **Imposer** propriété, autorisation et validation | — |

### Où est la logique métier ?

Volontairement pas un package. Elle a trois domiciles :

1. **`util/Validation.java`** — retour immédiat à l'utilisateur : champs
   obligatoires, date future, 1 à 6 places, prix >= 0.
2. **Les transactions** (repository) — les règles de disponibilité de places,
   qui ne peuvent être décidées qu'atomiquement sur des données vivantes.
3. **Les security rules** — les mêmes règles, imposées là où un client
   malveillant ne peut pas les contourner.

Un package `domain/` ne contenant que des classes de passe-plat serait de la
sur-ingénierie. On extraira une classe quand une règle le méritera vraiment.

### Conventions de nommage

- **Français** pour tout ce qui porte un sens métier : classes du modèle
  (`Trajet`, `Reservation`, `Utilisateur`), champs (`villeDepart`,
  `placesRestantes`), méthodes métier (`estReservable`), messages
  utilisateur. Les noms de champs Firestore sont imposés par le cahier des
  charges et ne doivent jamais être traduits.
- **Anglais** pour les noms de patrons techniques reconnaissables
  (`Resource`, `ViewModel`, `Repository`), afin que la documentation Android
  et les recherches en ligne restent exploitables.
- Les classes utilitaires ont un constructeur privé et ne sont jamais
  instanciées.
- L'instant courant est **toujours passé en paramètre**, jamais lu via
  `new Date()` à l'intérieur d'une règle métier : une méthode qui lit
  l'horloge ne peut pas être testée de façon reproductible.

## 3. Structure du projet

```
CovoitFSM/
├── .gitignore  .gitattributes
├── ARCHITECTURE.md  DECISIONS.md  PROGRESS.md  GIT_WORKFLOW.md
├── firestore.rules                 <- versionné avec l'application
├── gradlew  gradlew.bat  gradle/   <- le wrapper, committé
├── local.properties                <- JAMAIS committé (chemin du SDK)
└── app/
    ├── google-services.json        <- JAMAIS committé (voir DECISIONS D6)
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/tn/fsm/covoitfsm/
        │   ├── CovoitApp.java              Application : config Firestore
        │   ├── ui/
        │   │   ├── auth/         LoginActivity, RegisterActivity, AuthViewModel
        │   │   ├── trajets/      TrajetDetailActivity, PublierTrajetActivity,
        │   │   │                 MesTrajetsActivity, TrajetAdapter, + leurs VM
        │   │   ├── reservations/ MesReservationsActivity, ReservationAdapter, VM
        │   │   ├── profil/       ProfilActivity, ProfilViewModel
        │   │   └── common/       Resource.java
        │   ├── data/
        │   │   ├── model/        Utilisateur, Trajet, Reservation
        │   │   ├── repository/   Auth-, Utilisateur-, Trajet-, ReservationRepository
        │   │   └── firestore/    DocumentLiveData, Reponse, CheminsFirestore
        │   └── util/             Validation, DateUtils, Villes
        └── res/layout/  activity_login.xml ... item_trajet.xml
```

## 4. Modèle de données Firestore

```
users/{uid}
    nom              string     nom complet
    ville            string     ville d'origine
    dateInscription  timestamp

users/{uid}/prive/contact
    telephone        string     copie maître, lisible par le propriétaire seul

trajets/{id}
    conducteurId     string     uid du conducteur
    villeDepart      string
    villeArrivee     string
    dateHeure        timestamp  date et heure de départ
    placesTotal      number     1 à 6
    placesRestantes  number     écrit UNIQUEMENT par une transaction
    prixParPlace     number     TND, >= 0
    pointRencontre   string
    statut           string     "actif" | "annulé"   (voir DECISIONS D11)

trajets/{id}/prive/contact
    telephoneConducteur  string  écrit par le conducteur à la publication
    conducteurId         string  voir ci-dessous : nécessaire, pas redondant

reservations/{trajetId}_{passagerId}      <- identifiant DÉTERMINISTE
    trajetId          string
    passagerId        string
    conducteurId      string     recopié du trajet (voir ci-dessous)
    statut            string     "confirmée" | "annulée"
    dateReservation   timestamp
    telephonePassager string     écrit par le passager à la réservation
```

**Pourquoi `conducteurId` est dupliqué ici** alors qu'il vit déjà dans le
trajet : le conducteur liste ses passagers par une **requête**, et une règle de
sécurité ne sait pas requêter. Sans ce champ, la règle de lecture devrait faire
un `get()` sur le trajet pour **chaque** document renvoyé — or Firestore
plafonne les accès documentaires d'une règle à 10 pour une lecture simple et 20
pour une requête entière. Au-delà, la requête est refusée, pas ralentie. La
règle de création impose `conducteurId == trajet.conducteurId`, donc la copie
ne peut pas mentir. Même motif que `ContactTrajet.conducteurId`.

Les noms et significations des champs du cahier des charges sont conservés.
Les deux ajouts (sous-collections `prive/contact`, identifiant déterministe)
sont justifiés dans `DECISIONS.md` (D7, D8).

### Pourquoi `conducteurId` est dupliqué sur le contact du trajet

Le trajet parent porte déjà `conducteurId`, donc le répéter semble inutile. La
raison tient au fonctionnement des règles : dans un `WriteBatch`, **chaque
écriture est évaluée contre l'état antérieur au lot**. Quand la règle du
sous-document s'exécute, le trajet parent n'existe pas encore, et un
`get(/trajets/{id})` échouerait systématiquement.

En portant `conducteurId`, le document se valide tout seul :
`request.resource.data.conducteurId == request.auth.uid`. C'est une duplication
assumée, imposée par le moteur de règles et non par le modèle métier.

## 5. Le parcours d'une réservation

Le passager appuie sur « Réserver » dans `TrajetDetailActivity` :

```
Activity    -> viewModel.reserver(trajetId)
ViewModel   -> Resource.loading()   (bouton désactivé, spinner)
            -> reservationRepository.reserver(trajetId, uid)
Repository  -> db.runTransaction(transaction -> { ... })
```

Dans la transaction, **toutes les lectures d'abord, puis les écritures**
(Firestore l'exige) :

1. **Lire** `trajets/{trajetId}` : refuser si absent, `statut != "actif"`,
   `dateHeure` passée, `placesRestantes < 1`, ou `conducteurId == uid`.
2. **Lire** `reservations/{trajetId}_{uid}` : refuser si déjà `"confirmée"`.
3. **Écrire** la réservation (`statut: "confirmée"`, `dateReservation`,
   `telephonePassager`).
4. **Écrire** `placesRestantes = placesRestantes - 1`.

### Pourquoi cela empêche la surréservation

Une transaction Firestore utilise un **contrôle de concurrence optimiste**, pas
un verrou. Quand le bloc lit un document, le SDK retient sa version. Au commit,
les écritures partent **accompagnées de ces versions**, et le serveur ne valide
que si rien n'a changé entre-temps. Sinon il refuse et le SDK **ré-exécute tout
le bloc** sur des données fraîches (nombre d'essais borné ; 5 par défaut dans le
SDK Android, configurable via `TransactionOptions`).

Deux passagers pour la dernière place :

| | Passager A | Passager B |
|---|---|---|
| lit `placesRestantes` | `1` | `1` |
| décide | écrire `0` | écrire `0` |
| commit | OK, version concordante | REFUSÉ, version périmée |
| ré-essai | — | relit `0`, notre contrôle lève, « Plus de places disponibles » |

Le point décisif : **le contrôle et le décrément sont dans la même unité
atomique**. En deux opérations séparées (lire, puis écrire `-1`), les deux
passagers liraient `1`, écriraient `0`, et on aurait deux réservations pour une
place sans aucune erreur. Ce bug est invisible en test mono-utilisateur.

C'est aussi pourquoi **rien** en dehors de la transaction n'écrit
`placesRestantes`.

**Annulation** : même mécanisme en miroir — lire la réservation et le trajet,
vérifier que l'appelant possède la réservation et qu'elle est `"confirmée"`,
puis `statut = "annulée"` et `placesRestantes + 1` (jamais au-dessus de
`placesTotal`).

**Annulation d'un trajet par le conducteur (F9)** : `statut = "annulé"` sur le
trajet **et** toutes ses réservations `"confirmée"` vers `"annulée"`, dans un
seul `WriteBatch` atomique.

Un `WriteBatch` et non une transaction, et ce n'est pas un choix de confort :
une transaction Firestore ne lit que des documents **désignés par référence**,
jamais une requête. Or la liste des réservations à annuler n'est connaissable
que par requête. Le batch donne ce qui compte — l'atomicité des écritures, donc
jamais un trajet annulé dont des passagers se croient encore attendus. Ce qu'il
ne donne pas : la requête est **hors** du lot, donc un passager qui réserve
entre la requête et le commit garde une réservation confirmée. L'annulation est
idempotente, et l'interface fait primer le statut du trajet sur celui de la
réservation. Voir **D18**.

## 6. Temps réel

```
Firestore --onEvent(snapshot)--> DocumentLiveData --setValue--> Activity.observe
```

`DocumentLiveData` est une petite sous-classe de `LiveData` qui enregistre
`addSnapshotListener` dans **`onActive()`** et appelle `registration.remove()`
dans **`onInactive()`**. Un `LiveData` est actif tant que l'Activity qui
l'observe est entre `onStart()` et `onStop()`.

Il publie une `Reponse<T>` à trois états : **présent**, **absent** ou
**erreur**. « Absent » n'est pas une erreur — un document qui n'existe pas est
une réponse valide, et c'est ainsi qu'on détecte un compte sans profil.

Quand un écran a besoin de plusieurs documents, c'est le ViewModel qui les
recombine avec un `MediatorLiveData`, et non l'Activity : le profil étudiant
tient dans deux documents (public et privé) que l'utilisateur doit voir comme
un seul formulaire.

Ce seul mécanisme résout deux problèmes de cycle de vie :

- **Fuites de listeners** — la durée de vie du listener est liée
  structurellement à la visibilité de l'écran. On ne peut pas oublier de le
  retirer, puisqu'on ne le retire jamais à la main.
- **Livraison à une vue morte** — `LiveData` n'appelle pas un observateur dont
  le cycle de vie est arrêté.

Combiné au `ViewModel` qui survit à la rotation, tourner le téléphone ne
relance pas la requête et ne perd pas l'état.

## 7. Sécurité

```
users/{uid}                  read: authentifié        write: son propre uid
users/{uid}/prive/contact    read+write: son propre uid     <- téléphone maître
trajets/{id}                 read: authentifié        create: conducteurId == uid
                             update: conducteur -> statut "annulé" seulement
                                     autre -> placesRestantes, borné, avec une
                                     modification de réservation concordante
                             delete: jamais (admin via console)
trajets/{id}/prive/contact   read: conducteur, OU exists(reservations/{id}_{uid})
reservations/{trajetId}_{passagerId}
                             read: ce passager, OU le conducteur (champ conducteurId)
                             create: passagerId == uid, trajet actif, places > 0,
                                     conducteurId == celui du trajet
                             update: -> "annulée" seulement, et soit par le
                                     passager (place rendue), soit par le
                                     conducteur SI le trajet devient "annulé"
                                     dans le même commit (getAfter)
```

**Les règles ne sont pas des filtres**, et c'est une contrainte de conception,
pas une anecdote. Sur la lecture d'un seul document, `resource.data` est le
document réel ; sur une **requête**, Firestore évalue la règle contre les
**contraintes de la requête**, donc `resource.data` ne contient que les champs
filtrés. Lire un autre champ ne renvoie pas `false` : cela lève une erreur
d'évaluation qui refuse la requête entière. D'où deux obligations permanentes :
`resource.data.get(champ, '')` dans les règles, et **toute requête filtre sur
le champ qui l'autorise** (`passagerId` pour « Mes réservations »,
`conducteurId` pour la liste des passagers). Voir **D19**.

### Validation côté client vs security rules

Les deux valident les mêmes choses pour des raisons totalement différentes :

- `Validation.java` existe pour que **l'utilisateur** ait une erreur immédiate
  en français au lieu d'un aller-retour réseau. C'est une **courtoisie**.
  N'importe qui peut la contourner : le SDK Firebase est une bibliothèque
  publique, 20 lignes suffisent pour appeler Firestore sans interface.
- Les security rules s'exécutent **sur les serveurs de Google**, dans le chemin
  de la requête, hors d'atteinte du client. Elles sont la **seule** protection.

D'où la règle : tout invariant qui compte doit être exprimé dans les rules,
même si l'interface l'empêche déjà. L'interface est pour les humains, les rules
sont pour les attaquants.

Note importante : les rules **ne peuvent pas exécuter de requête**, seulement
`get()` et `exists()` sur un chemin exact. C'est la raison de l'identifiant
déterministe des réservations (D8).

## 8. Versions

| Élément | Version | Vérifié |
|---|---|---|
| Android Gradle Plugin | 9.5.0 | version embarquée dans Android Studio AI-262 |
| Gradle | 9.6.0 | minimum documenté pour AGP 9.5 |
| JDK | 17 minimum | Temurin 21 (terminal), JBR 25 (Studio) |
| compileSdk | 37 | seule plateforme installée, maximum d'AGP 9.5 |
| targetSdk | 36 | conforme au cahier des charges |
| minSdk | 26 | cahier des charges (Android 8.0) |
| SDK Build Tools | 36.0.0 | minimum documenté pour AGP 9.5 |
| appcompat / material / constraintlayout | 1.8.0 / 1.14.0 / 2.2.2 | lues sur le dépôt Maven Google |
