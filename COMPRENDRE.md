# Comprendre CovoitFSM

**À lire d'un bout à l'autre une fois (vingt minutes), à relire en cinq avant
la soutenance.** Ce document n'est pas projeté : il sert à **répondre aux
questions**. Les slides racontent, celui-ci explique.

Il remplace `ARCHITECTURE.md` pour cet usage — `ARCHITECTURE.md` décrit l'état
du Milestone 4 et a pris du retard.

---

## 1. Ce que fait l'application, en une phrase

Un étudiant de la FSM publie un trajet qu'il va faire en voiture ; d'autres
étudiants le cherchent, réservent une place, et les deux parties obtiennent le
numéro de téléphone de l'autre — **mais seulement après la réservation**.

Tout tient dans **trois collections Firestore** et **huit écrans**. Il n'y a
**aucun serveur** : l'application parle directement à Firebase, et c'est
Firebase qui décide ce qui est permis.

---

## 2. Les trois couches, et la règle qui les tient

```
Activities + XML   →   ViewModel   →   Repository   →   Firebase
   (ce qu'on voit)    (ce qu'on sait)  (ce qu'on lit)
```

Les flèches ne vont que dans **un seul sens**. La règle concrète, celle qui se
vérifie en trois secondes devant un jury :

> **Aucune Activity n'importe une classe Firebase.**

Ce que chaque couche sait, et surtout ce qu'elle **ignore** :

| Couche | Elle sait | Elle ignore |
|---|---|---|
| **Activity** (`ui/...Activity`) | afficher des vues, réagir aux clics, lire un `Resource` | que Firestore existe ; comment on écrit un document |
| **ViewModel** | l'état de l'écran, quel message français afficher | ce qu'est une vue ; elle ne détient **aucun `Context`** |
| **Repository** (`data/repository`) | collections, transactions, lots d'écriture | quel texte l'utilisateur verra |
| **Firebase** | stocker, et **refuser** | tout le reste |

### Pourquoi ce n'est pas de la décoration

Deux problèmes font vraiment mal dans une application Firestore, et ce sont les
deux que ces couches règlent **par construction** (D1) :

1. **La rotation de l'écran.** Android détruit et recrée l'Activity. Sans
   `ViewModel`, la requête repart et l'état est perdu. Le `ViewModel` survit à
   la rotation ; l'écran se reconnecte à un état déjà là.
2. **Les fuites de listeners.** Un écouteur Firestore oublié continue de
   recevoir des données pour un écran détruit. `DocumentLiveData` et
   `QueryLiveData` posent l'écouteur dans `onActive()` et le retirent dans
   `onInactive()` : la fuite devient **impossible**, pas « évitée si on y
   pense ».

### Les deux types de résultat, et pourquoi il y en a deux (D13)

C'est la question piège la plus probable, parce que ça ressemble à de la
duplication.

- `data/firestore/Reponse<T>` — résultat de la couche **données** : présent,
  absent, ou erreur brute. **Neutre**, aucun texte.
- `ui/common/Resource<T>` — état d'**écran** : chargement, succès, erreur, et
  il porte un **identifiant `R.string`**, donc un choix d'affichage.

Si `DocumentLiveData` renvoyait `Resource`, la couche **données** dépendrait de
la couche **interface** : exactement l'inverse du sens des flèches. Un
repository n'a pas à décider quelle phrase française l'utilisateur lira. Le
ViewModel traduit l'un en l'autre — et `ui/common/TraducteurErreur` est le
**seul** endroit du projet qui connaisse les types d'exception Firebase (D14).

---

## 3. Le trajet d'une réservation, de bout en bout

C'est la question la plus probable de l'enseignante : *« montre-moi ce qui se
passe quand on clique sur Réserver »*. La réponse, classe par classe :

1. **`TrajetDetailActivity`** — l'utilisateur tape « Réserver ». L'Activity ne
   fait qu'une chose : `viewModel.reserver()`. Elle ne sait pas ce qu'est une
   transaction.
2. **`TrajetDetailViewModel`** — appelle `ReservationRepository.reserver()` et
   publie `Resource.chargement()` : le bouton se désactive, l'écran dit
   « en cours ».
3. **`ReservationRepository.reserver()`** — lit d'abord **le téléphone du
   passager** dans `users/{uid}/prive/contact`. Pourquoi avant et pas dedans ?
   Parce qu'une transaction Firestore impose **toutes les lectures avant toute
   écriture**, et ce document n'a rien à voir avec le compteur de places. Pas
   de numéro → `TelephoneManquantException`, et on s'arrête là : sans numéro, le
   conducteur ne pourrait pas joindre son passager, donc F10 serait cassé en
   silence.
4. **La transaction** (`executerReservation`) — dans l'ordre :
   - **lectures** : le trajet, puis la réservation `{trajetId}_{passagerId}` ;
   - **contrôles** : le trajet existe, il est `actif` et pas encore passé, ce
     n'est pas mon propre trajet, je n'ai pas déjà une réservation confirmée,
     et **il reste au moins une place** ;
   - **écritures** : la réservation (`statut = confirmée`) **et**
     `placesRestantes - 1`, dans la **même** transaction.
5. **Les security rules** rejouent leur propre version de ces contrôles, côté
   Google. Si elles refusent, rien n'est écrit.
6. **Le retour** — le `Task` réussit ou échoue ; le ViewModel transforme
   l'exception en `Resource.erreur(R.string.…)` ; l'Activity affiche la phrase.
7. **Et sans que personne ne recharge** : l'écran du **conducteur**, resté
   ouvert ailleurs, voit `placesRestantes` passer de 2 à 1 et le passager
   apparaître dans sa liste. C'est l'écouteur temps réel, pas un rafraîchissement.

---

## 4. Les trois domiciles de la logique métier

La même règle est parfois écrite **deux fois** dans ce projet. Ce n'est pas un
oubli, et savoir le dire est la différence entre « j'ai copié » et « j'ai
compris ».

| Où | Rôle | Ce qui se passe si on l'enlève |
|---|---|---|
| **`util/Validation`** | confort utilisateur | l'utilisateur reçoit un refus serveur incompréhensible au lieu d'un message sous le champ |
| **Les transactions** (`ReservationRepository`) | cohérence | deux passagers obtiennent la même place, **sans aucune erreur** |
| **Les security rules** (`firestore.rules`) | **la seule vraie protection** | n'importe qui lit ou écrit ce qu'il veut avec vingt lignes de SDK |

La phrase à retenir, et à dire telle quelle :

> **L'écran est un confort. La règle est la sécurité.**

Le SDK Firebase est une bibliothèque publique. Si la règle autorise, la donnée
est accessible — que l'écran l'affiche ou non. Masquer un champ dans
l'interface n'est pas de la sécurité (c'est tout le raisonnement de D7 et D21).

Les bornes de `Validation` (nom entre 3 et 60 caractères) répètent celles des
règles. **C'est une duplication réelle**, assumée et documentée des deux côtés
(D15) : supprimer le contrôle client dégrade les messages, supprimer la règle
rend la limite contournable. C'est une servitude, pas un défaut.

---

## 5. Le modèle de données

**Trois collections**, plus **deux sous-documents privés** :

```
users/{uid}                     nom, ville, dateInscription          lisible par tout connecté
  └── prive/contact             telephone                            propriétaire SEUL

trajets/{trajetId}              conducteurId, villeDepart,           lisible par tout connecté
                                villeArrivee, dateHeure,
                                placesTotal, placesRestantes,
                                prixParPlace, pointRencontre,
                                statut  ("actif" | "annulé")
  └── prive/contact             conducteurId, telephoneConducteur    conducteur + passager CONFIRMÉ

reservations/{trajetId}_{passagerId}
                                trajetId, passagerId, conducteurId,  passager + conducteur du trajet
                                statut ("confirmée" | "annulée"),
                                dateReservation, telephonePassager
```

Les **noms de champs sont ceux du cahier des charges** — on ne les traduit pas,
c'est une contrainte du module.

### Pourquoi le téléphone n'est pas dans le profil (D7)

Parce que **les règles Firestore autorisent la lecture document par document,
jamais champ par champ.** Si `telephone` était dans `users/{uid}` à côté de
`nom` et `ville` — comme le propose le cahier des charges — alors « le
téléphone n'est visible qu'après réservation » serait **impossible à
imposer** : autoriser la lecture du profil autoriserait la lecture du numéro.

La solution tient en une phrase : **chacun recopie son propre numéro dans un
document dont les lecteurs sont déjà les bonnes personnes.**

- le conducteur écrit son numéro dans `trajets/{id}/prive/contact` à la
  publication ;
- le passager écrit le sien dans la réservation ;
- `users/{uid}/prive/contact` reste la copie maître, privée.

Et pourquoi ne pas simplement copier le numéro du conducteur dans la
réservation ? Parce que c'est le **passager** qui crée la réservation : il
devrait **écrire** un numéro qu'il n'a pas encore le droit de **lire**. Pour
copier une valeur, il faut d'abord pouvoir la lire. Faire recopier à chacun son
propre numéro supprime la boucle — et couvre F10 dans les **deux** sens.

**Le compromis, à dire avant qu'on le trouve** : le numéro est stocké en
plusieurs endroits. Changer son numéro dans le profil laisse périmées les
copies des trajets déjà publiés. La copie maître reste le profil ; rafraîchir
ses trajets actifs est un travail à planifier, pas gratuit.

### Pourquoi l'identifiant de réservation n'est pas auto-généré (D8)

`reservations/{trajetId}_{passagerId}` est **déterministe**, et c'est ce qui
rend la protection du téléphone **exprimable** : une règle de sécurité **ne
sait pas exécuter de requête**. Elle ne peut que vérifier un **chemin exact**
avec `exists()` ou `get()`. Avec un identifiant aléatoire, la règle « ce
passager a-t-il réservé ce trajet ? » serait inécrivable.

Effet de bord gratuit : deux réservations du même passager sur le même trajet
**collisionnent**, donc c'est structurellement impossible. Ce qui correspond
exactement à F6, « réserver **une** place ».

---

## 6. Les deux points non négociables du module

Le cahier des charges en désigne deux. Voici comment chacun tient.

### a) On ne peut pas surréserver — la transaction

Le scénario qui casse tout code naïf : il reste **une** place, deux passagers
tapent « Réserver » en même temps.

```
        naïvement (deux écritures)              avec une transaction
   A lit placesRestantes = 1               A lit (version 7)
   B lit placesRestantes = 1               B lit (version 7)
   A écrit 0        ✅                      A valide  → version 8        ✅
   B écrit 0        ✅  ← même place !       B : « version 7 périmée »
                                               → Firestore RÉ-EXÉCUTE le bloc
                                               → relit 0 place
                                               → PlusDePlaceException    ❌ refusé
```

Firestore utilise un **contrôle de concurrence optimiste** : la transaction
retient la version de chaque document lu et ne valide que si rien n'a bougé.
Sinon elle **ré-exécute tout le bloc** sur des données fraîches — et notre
contrôle `placesRestantes <= 0`, qui est **dans** la transaction, rejette
proprement le second.

Les règles le vérifient aussi, de leur côté, et **plus finement qu'au premier
essai** : elles exigent une **transition** (pas de réservation avant,
`confirmée` après) et non la simple existence d'une réservation confirmée.
Sinon un passager déjà inscrit pouvait décrémenter les places autant de fois
qu'il voulait — c'est le défaut **D17b**, trouvé sur l'émulateur.

C'est prouvé, pas supposé : `tests/regles/course_derniere_place.py`.

### b) Le téléphone n'est visible qu'après réservation

Trois verrous empilés, du moins au plus solide :

1. **Le document** (D7) — le numéro vit dans un sous-document séparé, parce
   qu'une règle ne filtre pas les champs.
2. **La règle de lecture** (D21) — elle n'exige pas « une réservation
   existe », elle exige une réservation **`confirmée`** :

   ```
   allow read: if estProprietaire(resource.data.conducteurId)
               || (estConnecte() && jeReservaisDeja());
   ```

   `jeReservaisDeja()` fait `exists()` **puis** `get(...).statut == 'confirmée'`.
   Pourquoi ? Parce qu'**annuler ne supprime pas la réservation** : la
   suppression est interdite et l'identifiant est déterministe, donc le
   document reste avec le statut `annulée`. Un `exists()` seul laissait un
   passager ayant annulé **continuer à lire le numéro du conducteur**.
   L'écran, lui, le cachait déjà — ce qui est précisément la différence entre
   un écran et une protection.

3. **La règle d'écriture** (D22) — elle exige que le contact appartienne
   **à ce trajet** :

   ```
   allow create, update: if estProprietaire(request.resource.data.conducteurId)
                         && request.resource.data.keys()
                              .hasOnly(['conducteurId', 'telephoneConducteur'])
                         && getAfter(.../trajets/$(trajetId))
                              .data.conducteurId == request.resource.data.conducteurId;
   ```

   Avant cette correction, la règle demandait seulement que l'auteur se
   déclare **lui-même** `conducteurId`, jamais qu'il soit le conducteur de
   **ce** trajet : n'importe quel étudiant connecté pouvait écraser le
   téléphone de n'importe quel trajet par le sien, et un passager l'aurait
   appelé.

   **Pourquoi `getAfter()` et pas `get()`** — c'est le détail qui vaut le
   détour : à la publication, le trajet et son contact s'écrivent dans **un
   seul lot**, et chaque écriture d'un lot est évaluée contre l'état
   d'**avant**. Un `get()` ne verrait pas encore le trajet et refuserait
   **toute publication**. `getAfter()` lit l'état d'après le commit, donc les
   deux écritures se valident ensemble.

**L'ordre compte** : `exists()` **avant** `get()`. Un `get()` sur un document
absent **lève une erreur** au lieu de renvoyer `false`, et une règle qui lève
une erreur **refuse**. C'est le défaut **D17a**, qui bloquait toute première
réservation.

---

## 7. Le temps réel

```java
// DocumentLiveData / QueryLiveData
onActive()    → addSnapshotListener(...)   // quelqu'un regarde
onInactive()  → listener.remove()          // plus personne ne regarde
```

`LiveData` sait quand il est **observé** par un écran vivant. L'écouteur
Firestore est donc posé à l'arrivée sur l'écran et retiré quand l'écran passe
en arrière-plan — **sans une ligne de nettoyage dans les Activities**.

C'est le même principe que les couches : on ne demande pas au développeur
d'être discipliné, on rend la faute impossible.

Conséquence visible à la démo : l'écran du conducteur se met à jour **pendant**
qu'un passager réserve depuis ailleurs. Rien à recharger, aucun bouton.

Et un cas voisin (D20) : « Mes réservations » a besoin des villes du trajet,
qui ne sont pas dans la réservation. On **écoute** chaque trajet et on
recombine dans un `MediatorLiveData`, au lieu de recopier un résumé figé.
Pourquoi l'inverse de `conducteurId`, qu'on recopie ? Parce que
`conducteurId` **ne change jamais**, alors que le statut d'un trajet **change**
— et le seul état que cet écran doit absolument montrer juste est « ce trajet a
été annulé ». Une copie figée afficherait exactement l'information périmée que
l'utilisateur a besoin de voir changer. **Ce qui change ne se duplique pas.**

---

## 8. La leçon la plus transférable : « les règles ne sont pas des filtres » (D19)

Symptôme : lire les réservations **une par une** passait ; la **requête** qui
les listait était refusée. L'émulateur a nommé la cause :

```
Property passagerId is undefined on object. for 'list'
```

Explication : sur la lecture d'**un seul** document, `resource.data` est le
document réel. Sur une **requête**, Firestore **ne lit pas les documents** pour
décider — il évalue la règle contre les **contraintes de la requête**. Donc
`resource.data` ne contient que les champs **filtrés**, et lire un autre champ
ne renvoie pas `false` : cela **lève une erreur**, qui refuse la requête
**entière**.

Deux conséquences, indissociables :

1. Dans les règles : `resource.data.get('champ', '')`, **jamais** `.champ`.
2. Côté client : **toute requête filtre sur le champ qui l'autorise** —
   `passagerId` pour « Mes réservations », `conducteurId` pour la liste des
   passagers. **Ce filtre n'est pas une commodité, c'est une condition de
   validité.** À ne jamais « simplifier » parce qu'il a l'air redondant.

Et une objection à désamorcer : ce filtre n'affaiblit **rien**. Un étudiant qui
interroge avec `conducteurId == son propre uid` obtient une réponse
**autorisée mais vide**. *Autorisé ne veut pas dire qu'il voit quelque chose.*

---

## 9. Les décisions qui portent le reste

Une ligne chacune. Le détail est dans `DECISIONS.md`.

| | Décision | Pourquoi, en une phrase |
|---|---|---|
| **D1** | MVVM léger (`ViewModel` + `LiveData`), pas de Hilt | règle la rotation et les fuites par construction ; Clean Architecture complète serait de la sur-ingénierie |
| **D7** | téléphones dans des sous-documents privés | les règles n'autorisent pas champ par champ |
| **D8** | identifiant de réservation `{trajetId}_{passagerId}` | une règle ne sait pas requêter, seulement vérifier un chemin exact |
| **D9** | annuler un trajet annule ses réservations, en un seul lot | une seule source de vérité, et un lot n'est jamais à moitié appliqué |
| **D10** | pas de modification de trajet dans le MVP | la seule mise à jour possible devient « passer à annulé », donc des règles très strictes |
| **D11** | `terminé` n'est jamais stocké, il est **calculé** | sans serveur, rien ne pourrait l'écrire au bon moment |
| **D13** | deux types, `Reponse` et `Resource` | sinon la couche données dépendrait de l'interface |
| **D16** | les règles se testent sur l'**émulateur**, pas en production | la production dit « insufficient permissions » ; l'émulateur donne la **ligne** et la **cause** |
| **D17** | deux défauts trouvés ainsi | (a) `get()` sur un document absent **échoue** ; (b) une place pouvait être décomptée plusieurs fois |
| **D18** | la cascade est une garantie du **client**, pas des règles | une règle ne sait pas énumérer une collection |
| **D19** | une requête doit filtrer sur le champ qui l'autorise | sur une requête, la règle est évaluée contre les contraintes, pas contre les documents |
| **D20** | le trajet d'une réservation est **écouté**, pas recopié | ce qui change ne se duplique pas |
| **D21** | lire le numéro exige une réservation **`confirmée`** | annuler ne supprime pas la réservation |
| **D22** | le contact d'un trajet doit appartenir **à ce trajet** | sinon tout étudiant connecté écrasait n'importe quel téléphone |

---

## 10. Ce que le projet ne fait pas — et pourquoi c'est un choix

Dire ces limites **avant** qu'on les trouve change complètement leur effet.

- **On ne modifie pas un trajet** (D10). Le conducteur annule et republie.
  Ce n'est pas dans les dix fonctionnalités du MVP (F3 publie, F9 annule), et
  s'en priver rend les règles du trajet nettement plus strictes.
- **Le statut `terminé` n'existe pas en base** (D11). Il est **dérivé** de
  `dateHeure` : les recherches filtrent `statut == "actif"` **et**
  `dateHeure > maintenant`, et l'interface affiche « terminé » comme libellé
  calculé. L'alternative — laisser le premier client qui lit le trajet écrire
  son statut — obligerait les règles à autoriser l'écriture dans le trajet
  d'autrui : exactement le trou qu'on ferme.
- **La cascade d'annulation a deux limites assumées** (D18), et aucune n'est
  contournable sans serveur :
  1. **les règles ne peuvent pas EXIGER la cascade** — elles ne savent pas
     énumérer une collection. Elles interdisent bien au conducteur d'annuler
     une réservation **isolément** (via `getAfter()`, le trajet doit devenir
     `annulé` dans le même commit), mais rien n'empêche d'annuler le trajet en
     laissant des réservations `confirmée` ;
  2. **la requête est hors du lot** — un `WriteBatch` est atomique pour ses
     écritures, mais la liste des réservations à annuler vient d'une requête
     exécutée **avant** le commit. Une transaction ne pourrait pas faire mieux :
     elle ne lit que des documents **désignés par référence**, jamais une
     requête. Ce n'est pas un compromis de confort, c'est une impossibilité.

  D'où deux garde-fous : l'annulation est **idempotente** (la relancer rattrape
  une réservation arrivée en retard), et « Mes réservations » fait primer un
  trajet `annulé` sur une réservation restée `confirmée` — sinon le passager
  irait attendre un trajet qui n'aura pas lieu.
- **Hors connexion** : le cache Firestore sert les **lectures**, mais une
  **transaction échoue** sans réseau. Réserver affiche donc une erreur
  explicite en français. Ce n'est pas un oubli, c'est la sémantique des
  transactions Firestore.
- **Pas de vérification d'email, pas de notifications, pas de messagerie,
  pas de carte** : ce sont les options **O1 à O6** du cahier des charges, et
  elles ne commencent qu'après le MVP. Le MVP d'abord **était** la mesure de
  risque.
- **Icône de lancement** : encore l'icône système par défaut.
- **Test sur smartphone réel** : exigé par le §4 du cahier des charges, pas
  encore fait. Tout a été vérifié sur l'émulateur AVD.

---

## 11. Comment on sait que ça marche

Ne jamais dire « ça marche » : dire **ce qui a été exécuté**.

| Preuve | Ce qu'elle couvre |
|---|---|
| **32 tests unitaires** (`.\gradlew.bat :app:testDebugUnitTest`) | `Validation`, `Telephone`, les modèles — la logique pure, sans Android |
| **41 cas de règles** sur l'émulateur Firestore (`tests/regles/`) | qui peut lire quoi, qui peut écrire quoi, et la course à la dernière place |
| **Scénarios à deux utilisateurs** (`tests/production/`) | la cascade d'annulation avec un vrai passager, et D21 **en production** (403 → 200 → 403) |
| **Parcours manuels sur l'AVD** | les huit écrans, et le temps réel observé à l'œil |

**La méthode qui a tout débloqué** (D16) : les règles se testent sur
l'**émulateur local**. En production, un refus se résume à « Missing or
insufficient permissions » — aucune ligne, aucune cause. L'émulateur fait
tourner le vrai moteur de règles et donne la ligne **et** la cause. Le défaut
qui bloquait toute réservation a été trouvé en une exécution :
`evaluation error at L240:22 for 'get', Null value error`, après que quatre
hypothèses plausibles eurent été éliminées en vain.

**Le test à deux utilisateurs avec un seul émulateur** : l'écran joue un
utilisateur, un **script authentifié** (Auth REST + Firestore REST, sans aucun
privilège particulier) joue l'autre. C'est aussi la seule façon de **voir** le
temps réel sur un appareil unique : l'écriture arrive d'ailleurs pendant que
l'écran reste ouvert.

**Ce qui n'est pas prouvé**, et qu'il faut dire tel quel :

- la cascade n'a été vérifiée qu'avec **un** passager ; rien dans le code ne
  distingue un passager de trois, mais ce n'est pas la même phrase que
  « vérifié » ;
- aucun test **instrumenté** (Espresso) : les parcours d'écran ont été joués à
  la main et via `adb`, pas automatisés ;
- pas de test sur appareil réel.

**Et une leçon qui vaut d'être racontée** : **cinq** harnais de test ont
silencieusement déformé leurs propres entrées dans ce projet. Le dernier
annonçait « surréservation possible » alors que son propre premier commit avait
été refusé. D'où la règle : **vérifier l'outil avant d'accuser le code**, et
faire dire au harnais *laquelle* des deux choses a échoué.

---

## 12. Les questions probables, et quoi répondre

**« Pourquoi Java et pas Kotlin ? »**
Contrainte du module : Java pour le comportement, XML pour la présentation.
Ni Kotlin, ni Compose. Ce n'était pas un choix.

**« Pourquoi aucun serveur ? »**
Firebase Authentication pour l'identité, Cloud Firestore pour les données, et
les **security rules** tiennent le rôle que tiendrait un backend : elles
s'exécutent chez Google, à chaque requête, et l'application ne peut pas les
contourner. Le prix à payer est que la logique exprimable est limitée — pas de
boucle, pas de requête, un plafond d'accès documentaires (10 pour une lecture,
20 par requête). Plusieurs décisions du projet (D8, D11, D18) existent
uniquement à cause de ces limites.

**« Qu'est-ce qu'une transaction, concrètement ? »**
Un bloc « lire, décider, écrire » que Firestore **ré-exécute** si l'un des
documents lus a changé entre-temps. Sans elle, deux passagers lisent « 1 place »
et écrivent tous les deux « 0 » **sans aucune erreur** — un bug invisible en
test mono-utilisateur, et garanti le jour de la démonstration.

**« Pourquoi deux classes de résultat ? »**
Voir §2 : `Resource` porte un `R.string`, donc un choix d'interface. La mettre
dans la couche données inverserait le sens des dépendances.

**« Comment prouvez-vous qu'on ne surbooke pas ? »**
Deux fois. Dans le code, le contrôle est **dans** la transaction. Dans les
règles, le décrément n'est permis que lié à une **transition** de réservation
dans le **même** commit. Et c'est exécuté :
`tests/regles/course_derniere_place.py`.

**« Comment empêchez-vous un passager de lire un numéro sans réserver ? »**
Le numéro est dans un **document séparé** (les règles ne filtrent pas les
champs), et la règle exige une réservation **`confirmée`**, pas seulement
existante — parce qu'annuler ne supprime pas la réservation. Vérifié en
production : refusé, autorisé après réservation, refusé à nouveau après
annulation.

**« Et un bug que vous avez trouvé vous-même ? »**
Trois, tous dans les règles, et **aucun** trouvé par un test qui échouait : par
relecture. D17 (deux défauts), D21 (le numéro lisible après annulation),
D22 (n'importe qui pouvait écraser le téléphone d'un trajet). Chaque fois : un
test qui **échoue d'abord**, puis la correction, puis toutes les suites
relancées.

**« Qu'est-ce que vous n'avez pas fait ? »**
§10, dans l'ordre : pas de modification de trajet, pas d'options O1–O6, la
cascade garantie par le client et non par les règles, l'icône par défaut, et
pas de test sur appareil réel.

**« F10 marche-t-il dans les deux sens ? »**
Oui. Le passager tape le numéro du conducteur, le conducteur tape la ligne d'un
passager, et les deux ouvrent le composeur — `ACTION_DIAL`, pas `ACTION_CALL` :
DIAL ouvre le composeur et laisse l'utilisateur décider, **sans aucune
permission**. `ACTION_CALL` appellerait directement et exigerait
`CALL_PHONE`, que le cahier des charges ne demande pas.

**« Si vous recommenciez ? »**
Les règles d'abord, les écrans après. Les trois défauts corrigés tard
(D17, D21, D22) tenaient tous à des propriétés du moteur de règles —
`get()` qui échoue sur un document absent, une requête évaluée contre ses
contraintes — qu'un écran ne révèle jamais. Et l'émulateur **dès le premier
jour** : quatre hypothèses éliminées en vain avant de l'installer, puis la
cause nommée en une exécution.
