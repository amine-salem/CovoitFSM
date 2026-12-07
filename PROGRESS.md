# Avancement — CovoitFSM

Mis à jour à la fin de chaque milestone.

---

## État actuel

**Milestone 11 — en cours, 2026-12-06. La soutenance a lieu le 7 ou le
8 décembre 2026.**

> **Note on language.** The user asked on 2026-12-07 for the project's
> documents in English. This block and the 2026-12-07 journal entry are in
> English; **the dated entries before that date are still in French**, as is the
> rest of this file. The application's interface stays in French — a
> specification constraint.

Three written deliverables, deliberately **separate**: `COMPRENDRE.md` (the
project explained, to answer the questions), a set of **12 slides** in English
(published artifact), and `SOUTENANCE.md` (the click-by-click demo script, the
accounts, the forbidden actions, plan B).

**The F10 gap is closed**: on the driver's side, a passenger's line now opens
the dialer. F10 asked for "call the driver **or the passenger**"; only the
passenger half worked.

**The rules are deployed and the D22 hole is closed in production** — verified
2026-12-07, see the entry of that date.

**The backup video exists**: three clips in `demo-secours/` (ignored by Git).

**Left to close M11**: the real-device test, the launcher icon, resetting the
"amine" account's password, refreshing `ARCHITECTURE.md`, and translating this
file and the code comments.

---

**Milestone 10 — terminé le 2026-12-06, hors test sur appareil réel.**

La relecture des règles a trouvé un **trou de sécurité** : n'importe quel
étudiant connecté pouvait écraser le téléphone de n'importe quel trajet par le
sien (**D22**). Corrigé et prouvé sur l'émulateur — **mais le déploiement
n'est pas fait** : la production tourne encore avec la règle perméable.

La cascade d'annulation **avec un passager** est enfin vérifiée dans
l'application, et **D21 est prouvée en production**. Le temps réel de F6 a été
observé sur un seul appareil, grâce à un second client qui est un script
authentifié.

**À faire pour clore** : `firebase deploy --only firestore:rules`.
**Toujours ouvert** : le test sur appareil réel, exigé par le cahier des
charges.

**Prochain : Milestone 11 — finalisation du MVP, icône, documentation,
soutenance.**

---

**Milestone 9 — terminé le 2026-12-06.**

Le passager voit le numéro du conducteur une fois sa réservation confirmée, et
un appui ouvre le composeur, numéro prérempli. La règle de lecture du contact
a été **resserrée** : elle exige désormais une réservation **confirmée**, pas
seulement l'existence d'une réservation (**D21**) — un passager qui avait
annulé pouvait encore lire le numéro.

Vérifié : 32 tests unitaires, 7 cas de règles sur l'émulateur, règles
déployées en production, et le parcours fait dans l'application sur
l'émulateur Android.

**Prochain : Milestone 10 — relecture des règles, tests multi-utilisateurs,
test sur appareil réel.**

---

**Milestone 8 — terminé le 2026-12-06.**

« Mes trajets » et « Mes réservations » fonctionnent, le conducteur voit ses
passagers avec leur numéro, et l'annulation d'un trajet en cascade est
vérifiée. Les huit Activities du cahier des charges existent désormais.

Un défaut de règles a été trouvé en route, et c'est le plus instructif du
projet jusqu'ici : **les règles ne sont pas des filtres** (D19). La liste des
passagers était refusée alors que la lecture du même document un par un
passait. L'émulateur a donné la cause mot pour mot
(`Property passagerId is undefined on object. for 'list'`) ; la production
n'aurait dit que « Missing or insufficient permissions ».

**Prochain : Milestone 9 — contact et composeur téléphonique (F10).**

---

**Milestone 7 — terminé le 2026-12-06.**

Réservation et annulation fonctionnent de bout en bout, places restantes mises
à jour en direct. Les règles sont vérifiées par une suite automatisée sur
l'émulateur local, et la surréservation est démontrée impossible.

**Prochain : Milestone 8 — mes trajets, mes réservations, passagers.** *(fait)*

---

**Milestone 6 — terminé le 2026-12-05.**

Recherche, liste et détail des trajets. Les cinq index composites sont
déployés et chaque forme de requête est vérifiée. Deux défauts d'affichage
trouvés et corrigés en cours de route, dont un qui touchait **tous** les
écrans sans qu'on l'ait remarqué.

**Prochain : Milestone 7 — réservation (transaction).**

---

**Milestone 5 — terminé le 2026-12-05.**

Publication d'un trajet fonctionnelle. Les règles `trajets` sont déployées et
vérifiées par quatorze cas. Un trajet publié depuis l'application contient bien
`placesRestantes == placesTotal`, et son téléphone de conducteur est
inaccessible à un autre étudiant sans réservation.

**Prochain : Milestone 6 — recherche et liste des trajets.**

---

**Milestone 4 — terminé le 2026-12-05.**

Écran de profil fonctionnel : les deux documents (profil public et contact
privé) sont lus en temps réel et présentés comme un seul formulaire, et la
modification les réécrit atomiquement. `DocumentLiveData` est en place, donc le
mécanisme temps réel dont dépend l'affichage des places restantes (F6) est déjà
construit et éprouvé.

**Prochain : Milestone 5 — publication d'un trajet.**

---

**Milestone 3 — terminé le 2026-11-30.**

Inscription, connexion et déconnexion fonctionnent de bout en bout sur
l'émulateur. Les règles de sécurité `users/` sont déployées et vérifiées par
sept cas de test. Le profil public et le contact privé sont bien créés en deux
documents distincts.

**Prochain : Milestone 4 — profil étudiant.**

---

**Milestone 2 — terminé le 2026-11-30.**

Projet Firebase `covoitfsm` créé, application Android enregistrée sous
`tn.fsm.covoitfsm`, authentification Email/Password activée, base Cloud
Firestore créée à Milan en mode production. L'application compile avec Firebase
et atteint réellement le serveur : la lecture revient en `PERMISSION_DENIED`,
ce qui est le résultat attendu tant que les règles ne sont pas écrites.

**Prochain : Milestone 3 — authentification.**

---

**Milestone 1 — terminé le 2026-11-30.**

Fondations en place : `Resource<T>`, les trois modèles, les chemins Firestore,
la validation des saisies, la liste des villes et les messages d'erreur
français. 20 tests unitaires passent sur la JVM, sans émulateur ni réseau.
Aucune dépendance Firebase n'est encore ajoutée — c'est voulu, pour que ces
briques soient vérifiées isolément.

**Prochain : Milestone 2 — Firebase.**

---

**Milestone 0 — terminé le 2026-11-30.**

Projet Android créé à la main (sans l'assistant d'Android Studio), avec des
versions vérifiées sur la documentation officielle et sur le dépôt Maven de
Google plutôt que supposées. L'application compile, s'installe et se lance sur
l'émulateur. Dépôt Git initialisé, trois commits sur `main`.

**Prochain : Milestone 1 — fondations.**

---

## Milestones

| # | Milestone | État |
|---|---|---|
| 0 | Environnement, dépôt Git, application vide | **terminé** |
| 1 | Fondations : structure, dépendances, modèles, validation | **terminé** |
| 2 | Firebase : projet, connexion, premier test Firestore | **terminé** |
| 3 | Authentification : inscription, connexion, déconnexion, état | **terminé** |
| 4 | Profil étudiant : affichage et modification | **terminé** |
| 5 | Publication d'un trajet : écran, validation, écriture | **terminé** |
| 6 | Recherche de trajets : filtres, RecyclerView, détail | **terminé** |
| 7 | Réservations : transaction, temps réel, annulation | **terminé** |
| 8 | Mes trajets / mes réservations, passagers, annulation conducteur | **terminé** |
| 9 | Contact : récupération autorisée du numéro, composeur | **terminé** |
| 10 | Security rules et tests multi-utilisateurs | **terminé** (hors appareil réel) |
| 11 | Finalisation MVP, icône, documentation, soutenance | **en cours** |

Les fonctionnalités optionnelles (O1 à O6) ne commencent qu'après le MVP.

---

## Journal

### Milestone 11 — the deploy and the translations — 2026-12-07

**The rules are deployed.** The D22 fix is in production. Verified by replaying
the attack rather than by trusting the CLI's output:

```
python tests\production\scenario_contact.py attaque
  [OK ] overwrite another driver's trip phone number    403 -> 403
  [OK ] the real driver still writes                    200 -> 200
```

Both halves matter. The first is the hole closing: the same call returned
`403 -> 200` on 2026-12-06, so this is the one proving the deployed rule really
is the repository's. The second is the check that the fix did not break
publication — `getAfter()` was chosen over `get()` precisely so that a trip and
its contact, written in a single batch, validate together (D22).

**The documents are translated into English**, because the user said on
2026-12-07 that they do not read French well, and a document they cannot read
cannot do its job the day before a defense. Translated: `COMPRENDRE.md`,
`SOUTENANCE.md`, the 12 slides, `DECISIONS.md` and `CLAUDE.md`.

**What stays in French, and these are not preferences**: the application's
interface (an explicit specification constraint, "Interface en français"), the
Firestore field names (same source), and the commit messages — a grader reads
the history. The dated journal entries before today stay in French too: they
record what was observed on the day, and rewriting them would change a record
into a reconstruction.

**Still in French, translation pending**: this file's earlier entries,
`ARCHITECTURE.md` (which also still describes the state at M4), `GIT_WORKFLOW.md`
and the code comments across the 38 Java files.

**Still not done**: the real-device test, the launcher icon, resetting the
"amine" account's password.

---

### Milestone 11 — 2026-12-06

**Préparation de la soutenance, et l'écart F10 comblé.**

**Trois livrables, séparés exprès.** La demande était explicite : la
compréhension du projet ne doit pas être mélangée avec la présentation.

- **`COMPRENDRE.md`** — pour l'auteur. Les trois couches et la règle qui les
  tient, le parcours d'une réservation classe par classe, les trois domiciles
  de la logique métier, le modèle de données, les deux points non négociables,
  le temps réel, les 14 décisions en une ligne chacune, ce que le projet ne
  fait pas, ce qui est prouvé et ce qui ne l'est pas, et neuf questions
  probables avec leurs réponses. On ne le projette pas, on le lit.
- **Les slides** — pour la salle. 12 slides en français, schémas plutôt que
  texte projeté, notes de présentateur sur chacune. Les slides 7, 8 et 9
  (la course à la dernière place, qui lit / qui écrit le téléphone, « les
  règles ne sont pas des filtres ») sont celles que les autres candidats
  n'auront pas.
- **`SOUTENANCE.md`** — la logistique. Le script clic par clic avec les deux
  trajets jetables à publier, le moment où montrer le temps réel, les
  interdits (ne pas annuler la réservation de `test-resa-1`, ne pas se
  déconnecter d'« amine » sans avoir réinitialisé son mot de passe), et un
  tableau de plan B.

**L'écart F10, trouvé en relisant le cahier des charges.** F10 dit « appeler le
conducteur **ou le passager** ». Côté passager, le numéro du conducteur était
cliquable depuis le M9 ; côté conducteur, `ligneTexte()` fabriquait un
`TextView` nu, donc le numéro du passager était **affiché mais inerte**. La
moitié conducteur de la fonctionnalité la plus facile à vérifier manquait.

Corrigé par `lignePassager()`, qui réutilise `Telephone.numeroAppelable()` et
`ouvrirComposeur()`, tous deux écrits au M9 : aucune logique nouvelle. Sans
numéro exploitable, la ligne reste du texte — un tap qui ne fait rien se lit
comme une panne.

**Pourquoi aucun équivalent de `rendreTelephoneInerte()` ici**, alors que la
ligne du conducteur en a besoin : `texteTelephone` est une vue **unique** du
layout, réutilisée à chaque changement d'état, donc un `OnClickListener`
oublié y survivrait à la perte des droits. La liste des passagers est au
contraire **vidée et reconstruite** à chaque émission : les vues sont neuves, et
aucun listener ne peut survivre à un passager qui disparaît. La différence est
écrite dans le code, sinon quelqu'un « harmonisera » les deux un jour.

**Vérification exécutée**, et non supposée :

- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` → APK produit,
  **32 tests, 0 échec**.
- Trajet jetable publié depuis l'application (Monastir → Siliana, point de
  rencontre « Portail test F10 »), puis réservé par
  `scenario_cascade.py reserver` sous l'identité de `m10.passager`.
- L'écran du conducteur, resté ouvert, est passé à **« 2 places restantes sur
  3 »** et le passager est apparu — le temps réel de F6, encore une fois, sur
  un seul appareil.
- `uiautomator dump` sur la ligne du passager :
  `text="Passager M10 — 22000002 (appuyez pour appeler)"` **et
  `clickable="true"`**. La cliquabilité est *vérifiée*, pas supposée.
- Tap sur la ligne, puis `adb logcat -s ActivityTaskManager` :
  `START u0 {act=android.intent.action.DIAL dat=tel:xxxxxxxx ...} from uid
  (tn.fsm.covoitfsm)`, et le composeur passe au premier plan. (Le numéro est
  masqué par logcat lui-même, pas par l'application.)

**Le trou de D22 est toujours ouvert en production.**
`python tests\production\scenario_contact.py attaque` → **`403 -> 200`**. Le
script a remis le numéro légitime en place derrière lui. Le déploiement reste
la première chose à faire : `firebase deploy --only firestore:rules`.

**Note sur les données de test** : une réservation `confirmée` de
`m10.passager` a été posée sur `test-ok-1` (Monastir → Sfax, janvier 2027) en
cherchant d'abord un trajet avec passager ; elle y reste, inoffensive, et
`test-ok-1` affiche donc « 3 places restantes sur 4 ». Le compte connecté sur
l'émulateur est bien « amine » — mais son uid n'est **pas** celui du profil
« Mohamed Amine Salem », qui conduit `test-ok-1` et le trajet vers Béja : ce
sont **deux comptes distincts**, ce que la section 8 de `CLAUDE.md` laissait
croire confondus.

**Toujours pas fait** : la vidéo de secours, le test sur appareil réel, l'icône
de lancement, `ARCHITECTURE.md`.

---

### Milestone 10 — 2026-12-06

**Relecture des règles et tests multi-utilisateurs.** Milestone sans
fonctionnalité : il ne produit pas du code, il produit de la **confiance**, et
la trace de ce qui n'en mérite pas.

Deux contraintes de la machine ont décidé de la méthode : un seul AVD, et une
session connectée (profil « amine ») dont le mot de passe n'est pas noté. D'où
le dispositif : **l'écran joue un utilisateur, un script authentifié joue
l'autre** (`tests/production/`). Le script n'a aucun privilège : pas de compte
de service, pas de SDK admin, les mêmes règles que l'application.

#### Le trou trouvé à la relecture (D22)

Personne n'avait jamais regardé **qui peut ÉCRIRE** le téléphone du
conducteur. M9 avait traité qui peut le lire. La règle d'écriture demandait
seulement que l'auteur se déclare lui-même `conducteurId` — jamais qu'il soit
le conducteur de ce trajet-là. **N'importe quel étudiant connecté pouvait
écraser le numéro de n'importe quel trajet par le sien, et un passager
l'aurait appelé.**

Le test a été écrit avant la correction, et il a bien rendu **200** : le trou
était réel, pas théorique. La correction est un `getAfter()` sur le trajet
parent (D22) — `get()` aurait cassé la publication, qui écrit le trajet et son
contact dans le même lot.

C'est la **troisième** fois que la relecture trouve ce qu'aucun test ne
cherchait (D17, D21, D22). Aucune n'a été trouvée par un test qui échouait.

Au passage, le harnais de ce nouveau test a d'abord menti : il comparait le
tuple `(code, corps)` au code attendu, donc **tout** était « échec », y
compris ce qui marchait. Sixième harnais de ce projet à déformer ses propres
entrées. D'où la fonction nommée `code_de()` plutôt qu'un `[0]` dispersé.

#### Scénario A — la cascade avec un passager, enfin vérifiée

Le `WriteBatch` de D9 n'avait jamais tourné avec une réservation à annuler.
« amine » publie un trajet (Monastir → Gafsa, 2 places), le script réserve, et
**l'écran du conducteur reste ouvert**.

| Vérification | Résultat |
|---|---|
| publication depuis l'application (F3) | trajet visible dans la recherche |
| « 2 places restantes sur 2 » → « 1 place restante sur 2 », **sans toucher à l'écran** | F6 temps réel, observé |
| la liste des passagers apparaît : « Passager M10 — 22000002 » | F8, et le numéro est bien celui du passager |
| annulation du trajet → « Annulé », bouton disparu, liste vide | l'écran se repeint seul |
| la réservation du passager est passée `annulée` | **cascade vérifiée** |
| le trajet annulé disparaît de la recherche | filtre `statut == actif` |

La liste des passagers qui se vide **est** la cascade vue de l'écran : elle
filtre sur `statut == confirmée`.

#### Scénario B — le téléphone, en production

Le script publie un trajet jetable avec un numéro reconnaissable
(`21000001`), et « amine » joue le passager à l'écran.

| Vérification | Résultat |
|---|---|
| avant réservation : phrase masquée, `clickable=false` | conforme |
| le nom du conducteur, lu d'un profil écrit par le script | « Conducteur M10 » |
| après réservation : « Téléphone du conducteur : **21000001** » | le bon numéro, pas « un » numéro |
| après annulation : phrase masquée de nouveau, non cliquable | conforme |

Puis la preuve que M9 avait laissée ouverte, côté règles **de production**
(`scenario_contact.py prouver`, 6 cas sur 6) : lecture du contact **403** avant
de réserver, **200** avec une réservation confirmée et le bon numéro, **403**
de nouveau après annulation. **D21 n'est plus seulement vraie sur
l'émulateur.**

#### Ce que le temps réel laisse dans le logcat

L'annulation d'une réservation laisse **un** `PERMISSION_DENIED` dans le
logcat, et c'est attendu : la règle retire l'accès au contact dès que le statut
passe à `annulée`, alors que l'écouteur Firestore est encore en place
l'instant d'après. L'écran, lui, fait ce qu'il faut — il remet la phrase
masquée.

Le commentaire écrit au M9 affirmait qu'un tel refus « signifie que la règle et
l'écran ne sont plus d'accord ». C'était faux, et l'expérience l'a montré : le
message a été réécrit pour dire la vérité. La trace reste — un refus
**durable**, lui, serait un vrai désaccord.

#### Règles : 41 cas sur l'émulateur

`suite_regles` 9/9, `annulation_conducteur` 20/20, `contact_telephone` 7/7,
`contact_ecriture` 5/5, plus `course_derniere_place` (pas de surréservation).
Les quatre suites préexistantes restent vertes **après** la correction D22 —
vérifié, parce qu'une règle touchée qui « n'a rien à voir » est exactement le
genre d'hypothèse qui coûte cher.

#### Ce qui n'est PAS prouvé

- **Le déploiement de D22 n'a pas eu lieu.** La production tourne encore avec
  la règle perméable : le trou est colmaté dans le dépôt, pas chez Google.
  `firebase deploy --only firestore:rules` reste à lancer.
- **Le test sur appareil réel**, exigé par le cahier des charges, reste à
  faire. Il a été explicitement écarté de ce milestone.
- La cascade n'a été vérifiée qu'avec **un** passager. Rien ne distingue un
  passager de trois dans le code, mais ce n'est pas la même phrase que
  « vérifié ».
- Les trajets A et B restent en base, annulés : les règles interdisent de les
  supprimer.

---

### Milestone 9 — 2026-12-06

**Contact du conducteur et composeur téléphonique (F10).**

La moitié du travail était déjà faite sans qu'on l'ait prévu : le numéro du
**passager** s'affiche au conducteur depuis le Milestone 8, et la règle de
lecture de `trajets/{id}/prive/contact` existe depuis le Milestone 5. Il
manquait le sens inverse.

#### Le défaut trouvé en relisant la règle (D21)

La règle autorisait la lecture sur un simple `exists()` de la réservation. Mais
annuler ne supprime pas la réservation — D8 impose un identifiant déterministe
et la suppression est interdite — elle passe le statut à `annulée`. **Un
passager qui avait annulé pouvait donc encore lire le numéro du conducteur**,
même si l'écran ne le montrait plus.

La correction tient en une ligne, et elle réutilise `jeReservaisDeja()`, écrite
au Milestone 7 pour le décrément des places : `exists()` **puis**
`get(...).data.statut == 'confirmée'`.

Leçon : c'est la **deuxième** fois dans ce projet qu'un écran correct cachait
une règle trop permissive. Un écran n'est jamais une protection.

#### Règles vérifiées — 7 cas sur 7

`tests/regles/contact_telephone.py`

| Cas | Attendu | Obtenu |
|---|---|---|
| le conducteur lit son propre contact | 200 | 200 |
| un étudiant connecté sans réservation | 403 | 403 |
| le passager, avant de réserver | 403 | 403 |
| non connecté | 403 | 403 |
| le passager, réservation **confirmée** | 200 | 200 |
| un tiers, pendant ce temps | 403 | 403 |
| le passager **après annulation** | **403** | **403** |

La dernière ligne est la vérification qui compte : avec l'ancienne règle, elle
renvoyait 200. Les trois suites existantes (`suite_regles`,
`annulation_conducteur`, `course_derniere_place`) restent vertes — vérifié, pas
supposé.

#### Deux pièges Android, évités exprès

- `ACTION_DIAL` et non `ACTION_CALL` : DIAL ouvre le composeur, laisse
  l'utilisateur décider et ne demande **aucune permission**. `ACTION_CALL`
  appellerait directement et exigerait `CALL_PHONE`, hors cahier des charges.
- **Pas de `resolveActivity()`** avant le `startActivity()`. Depuis Android 11,
  la visibilité des paquets le fait renvoyer `null` sans déclaration
  `<queries>` dans le manifeste : on conclurait à tort qu'aucun composeur
  n'existe. On tente, et on rattrape `ActivityNotFoundException`.

Et un piège de cet écran-là : `majAction()` est rappelée à chaque changement
d'état, donc un `OnClickListener` laissé en place composerait un numéro auquel
l'utilisateur n'a plus droit. Toutes les branches passent par
`rendreTelephoneInerte()`.

#### Pourquoi le ViewModel n'écoute pas toujours le contact

Le listener n'est attaché que si la réservation est confirmée. L'écouter « au
cas où » ferait apparaître une erreur de permission pour le cas le plus
courant — un étudiant qui regarde un trajet avant de réserver. Même schéma
que `monTrajetId` au Milestone 8, `distinctUntilChanged` compris.

#### Vérifié dans l'application

Règles déployées (`firebase deploy --only firestore:rules`), puis parcours sur
l'émulateur Android avec le compte étudiant de test, qui a une réservation
confirmée sur `test-resa-1` :

| Vérification | Résultat |
|---|---|
| trajet non réservé : phrase masquée, et `clickable=false` | conforme |
| réservation confirmée : « Téléphone du conducteur : 20304050 » | conforme |
| appui → `START act=android.intent.action.DIAL dat=tel:…` | conforme |
| le composeur s'ouvre, numéro prérempli, **aucun appel passé** | conforme |

La non-cliquabilité vient de `uiautomator`, pas d'une lecture d'écran : c'est
l'attribut réel de la vue.

#### Ce qui n'a PAS été rejoué en production, et pourquoi

Le cas « après annulation » n'a pas été rejoué dans l'application. Annuler
cette réservation serait **irréversible** : les règles refusent le retour de
`annulée` à `confirmée` et l'identifiant est déterministe (D8), donc le même
compte ne pourrait plus jamais réserver ce trajet — on détruirait la seule
réservation confirmée de la base, celle dont M10 et la soutenance ont besoin.

Ce cas est couvert ailleurs, par construction :

- côté règles, c'est le septième cas de `contact_telephone.py` (403) ;
- côté écran, la branche d'affichage est **la même** que celle du visiteur sans
  réservation, vérifiée ci-dessus — `majAction()` ne distingue pas « jamais
  réservé » de « plus réservé », les deux passent par `masquerTelephone()`.

---

### Milestone 8 — 2026-12-06

**Mes trajets, mes réservations, passagers, annulation du trajet (F8, F9).**

Ordre de travail : les règles et les index d'abord, prouvés sur l'émulateur,
puis le code d'écran. C'est ce qui a permis de trouver le défaut ci-dessous en
quelques secondes au lieu de le chercher à travers l'interface.

#### `conducteurId` recopié sur la réservation

Le conducteur liste ses passagers avec `where trajetId == X`. L'ancienne règle
de lecture retrouvait le conducteur par un `get()` sur le trajet, **par
document renvoyé**. Firestore plafonne les accès documentaires d'une règle à 10
pour une lecture simple et **20 pour une requête entière** : au-delà de vingt
réservations, la requête n'aurait pas été lente, elle aurait été **refusée**.
Le champ est donc recopié à la création, et la règle impose
`conducteurId == trajet.conducteurId` — non falsifiable, et de fait obligatoire
(un champ absent fait échouer la comparaison, pas la rendre fausse).

#### Le défaut : les règles ne sont pas des filtres

La requête des passagers revenait en 403 alors que la lecture du **même
document**, un par un, revenait en 200. Quatre secondes d'émulateur ont donné
la cause exacte :

```
Property passagerId is undefined on object. for 'list' @ L312
```

Sur une requête, Firestore n'évalue pas la règle contre les documents mais
contre les **contraintes de la requête**. `resource.data` ne contient que les
champs filtrés ; lire un autre champ lève une erreur d'évaluation, qui refuse
la requête entière. Deux corrections, détaillées en **D19** : `get(champ, '')`
partout dans les règles, et **toute requête filtre sur le champ qui
l'autorise**.

#### Règles vérifiées — 20 cas sur 20

`tests/regles/annulation_conducteur.py`

| Cas | Attendu | Obtenu |
|---|---|---|
| conducteur : requête sur ses passagers | 200 | 200 |
| conducteur : lit la réservation de son passager | 200 | 200 |
| inconnu : lit cette réservation | 403 | 403 |
| conducteur **sans** le filtre `conducteurId` | 403 | 403 |
| inconnu se déclarant conducteur | 403 | 403 |
| inconnu sur son propre `conducteurId` | 200, **0 document** | 200, 0 |
| **conducteur : éjecter un passager, trajet toujours actif** | **403** | **403** |
| conducteur : changer la ville de départ | 403 | 403 |
| conducteur : annuler + modifier la ville dans le même commit | 403 | 403 |
| un passager annule le trajet | 403 | 403 |
| un inconnu annule le trajet | 403 | 403 |
| un inconnu annule la réservation | 403 | 403 |
| conducteur : trajet `annulé` + réservation `annulée`, un commit | 200 | 200 |
| conducteur : trajet `annulé` → `actif` | 403 | 403 |
| conducteur : réservation `annulée` → `confirmée` | 403 | 403 |
| passager : réservation `annulée` → `confirmée` | 403 | 403 |
| passager : `conducteurId` falsifié à la création | 403 | 403 |
| passager : `conducteurId` correct + décrément | 200 | 200 |
| passager : annulation + place rendue (non-régression) | 200 | 200 |
| conducteur : annuler le trajet **seul** | 200 | 200 |

Le dernier cas **affirme une limite** au lieu de la cacher : une règle ne sait
pas énumérer une collection, donc la cascade complète ne peut pas être exigée
par les règles. Voir **D18**.

Les deux suites antérieures passent toujours : `suite_regles.py` 9/9 et
`course_derniere_place.py` (surréservation toujours impossible). La seconde a
d'abord échoué — son harnais écrivait une réservation **sans** `conducteurId`,
donc la règle de création la refusait. Son verdict distingue maintenant
« premier commit refusé » de « surréservation possible » : les confondre
envoyait chercher un bug qui n'existait pas, et c'est le cinquième harnais de
ce projet à déformer ses propres entrées.

#### Vérification dans l'application, sur l'émulateur Android

| Étape | Résultat |
|---|---|
| menu → « Mes trajets » | le trajet publié par le compte connecté, seul |
| ordre de la liste | `dateHeure DESC` : janvier 2027 avant décembre 2026 |
| menu → « Mes réservations » | la réservation de M7, « Réservation annulée », avec ses villes et sa date |
| ouvrir son propre trajet | « Passagers », « Aucun passager pour le moment », « Annuler ce trajet » |
| ouvrir le trajet d'un autre | **aucun** bloc conducteur, numéro toujours masqué |
| « Annuler ce trajet » | dialogue de confirmation, texte explicite sur le caractère définitif |
| après confirmation | statut passé à « Annulé » **en direct**, bouton disparu, sans rafraîchissement |
| retour à « Mes trajets » | le trajet annulé y figure, marqué « Annulé » ; l'autre non |
| retour à la recherche | le trajet annulé a **disparu** (filtre `statut == actif`) |

#### Deux points secondaires réglés en passant

- **Le compteur de passagers est masqué quand la liste est vide**, au lieu
  d'afficher « 0 passager ». Au passage, cela évite un faux pas visible :
  Android choisit la forme du pluriel selon la langue de **l'appareil**, pas
  celle des chaînes. L'émulateur est en `en-US`, donc zéro prenait la forme
  `other` et l'interface française affichait « 0 passagers ».
- **Le bloc du conducteur est remis à `GONE` explicitement** pour tout autre
  visiteur, et sur l'écran d'erreur. Les vues sont réutilisées, pas
  reconstruites.

#### Reste ouvert

**La cascade avec au moins un passager n'a pas été vérifiée dans
l'application.** Au niveau des règles, elle l'est (cas 13 ci-dessus, avec une
vraie réservation confirmée) ; mais le chemin `WriteBatch` du code n'a été
exercé qu'avec zéro passager, parce qu'il faut deux comptes et que les mots de
passe des comptes de test ne sont pas notés. C'est exactement l'objet du test
multi-utilisateurs du Milestone 10.

Aucune réservation `confirmée` n'existe en production (les deux trajets de test
affichent toutes leurs places), donc la réservation antérieure à ce milestone,
qui n'a pas de `conducteurId`, n'a **pas** besoin d'être complétée : elle est
`annulée`, et la liste des passagers filtre sur `statut == confirmée`.

28 tests unitaires (26 avant), dont les bornes de `Trajet.estAnnulable`.

---

### Milestone 7 — 2026-12-06

Branche `feature/reservations`. **La pièce maîtresse du projet.**

**Vérifié sur l'émulateur Android, de bout en bout**

- Réservation : « 2 places restantes sur 2 » devient « 1 place restante sur 2 »
  en direct, le bouton passe à « Annuler ma réservation », aucun
  `PERMISSION_DENIED`.
- Annulation : retour à 2 places, `statut = annulée` dans Firestore, téléphone
  du passager conservé.
- Le singulier français est correct (« 1 place restante »), via `plurals`.

**Pas de surréservation — démontré, pas supposé**

Deux passagers partis de la MÊME lecture (une place restante) : le premier
valide, le second est refusé. État final : 0 place, 1 réservation confirmée.
Le second est d'ailleurs rejeté deux fois plutôt qu'une — la précondition de
version échoue, ET l'arithmétique de la règle (`-1`) ne tient plus.

**Le défaut qui a tout bloqué, et comment il a été trouvé**

Toute première réservation était refusée. En production, le message se limite
à « Missing or insufficient permissions » : aucune ligne, aucune cause. Quatre
pistes ont été éliminées une à une (encodage du shell, encodage de `javac`,
octets du fichier de règles, état du trajet) — chacune plausible, aucune
coupable.

L'émulateur local a donné la réponse en une exécution :

```
evaluation error at L240:22 for 'get', Null value error
```

La règle de lecture faisait `resource.data.passagerId`. Sur un document
**inexistant**, `resource` vaut null : l'expression ne renvoie pas false, elle
**échoue**, et la lecture est refusée. Or la transaction lit la réservation
avant de la créer. Voir D17.

Au passage, la même séance a révélé un second défaut, que rien dans
l'application n'aurait signalé : un passager déjà inscrit pouvait décompter
les places autant de fois qu'il voulait. La règle exige maintenant une
**transition** d'état, pas seulement un état final.

**Leçon de méthode.** Trois harnais de test avaient déjà déformé silencieusement
leurs entrées dans ce projet (la virgule avalée par `adb`, `UID` en lecture
seule dans bash, l'UTF-8 du shell). Ici, c'est l'inverse : l'outil était bon,
mais trop pauvre en diagnostic. Un refus sans explication coûte plus cher
qu'un échec bruyant.

**Ajouté au dépôt** : `tests/regles/`, une suite exécutable contre
l'émulateur — 9 cas pour la réservation et l'annulation, plus la démonstration
de la course à la dernière place. Elle resservira au Milestone 10.

---

### Milestone 6 — 2026-12-05

Branche `feature/trip-search`.

**Index composites.** Une requête Firestore sans index ne ralentit pas : elle
**échoue**. Les filtres étant facultatifs, il existe quatre formes de requête,
donc quatre index — plus un pour « mes trajets » (Milestone 8). Ils sont
déclarés dans `firestore.indexes.json` et déployés depuis le dépôt, comme les
règles.

Les cinq formes vérifiées par requêtes REST structurées :

| Requête | Résultats |
|---|---|
| sans filtre | 3 |
| ville de départ seule | 3 |
| ville d'arrivée seule (Sfax) | 2 — Ben Arous correctement exclu |
| départ + arrivée | 2 |
| arrivée sans correspondance (Tozeur) | 0, et non une erreur |

**Écrit**

- `QueryLiveData` — équivalent de `DocumentLiveData` pour une collection.
  Quand un passager réservera (M7), la liste des autres se mettra à jour
  seule.
- `TrajetRepository.rechercher` — ajoute toujours `statut == actif` et
  `dateHeure > maintenant`. C'est la décision D11 rendue concrète : « terminé »
  n'étant jamais stocké, un trajet déjà parti est exclu par la requête.
- `RechercheViewModel` — les filtres sont eux-mêmes un `LiveData`, et
  `switchMap` abandonne la requête précédente. Sans cela, chaque recherche
  laisserait un listener Firestore actif derrière elle.
- `TrajetAdapter` + `item_trajet.xml`, pluriels français dans `plurals.xml`.
- `MainActivity` devient l'écran de recherche ; les actions secondaires
  passent dans le menu de la barre d'outils.
- `TrajetDetailActivity` (F5) — affiche le nom du conducteur, lu dans son
  profil public, et dit explicitement que le téléphone ne sera visible
  qu'après réservation.

**Deux défauts trouvés en regardant l'écran, pas les logs**

1. **Barre de filtres invisible, cachée derrière la barre d'outils.** Cause
   réelle : depuis Android 15, une application visant un SDK récent est
   dessinée **bord à bord** — sa fenêtre occupe tout l'écran, barres système
   comprises. Sans traitement des marges, le haut du contenu passe dessous.
   Le défaut touchait **tous** les écrans ; il était invisible sur le profil
   parce que son titre interne, masqué lui aussi, faisait doublon avec celui
   de la barre d'outils. Corrigé une fois pour toutes par `ui/common/Bords`.
   Première hypothèse — un `match_parent` fautif dans un `LinearLayout` — était
   **fausse** : le correctif n'a rien changé aux positions mesurées, ce qui a
   permis de l'écarter au lieu de s'y accrocher.
2. **Bouton de filtre par date vide.** Son libellé est écrit par un
   observateur de `jourChoisi`, un `LiveData` sans valeur initiale — donc
   jamais notifié. Un `LiveData` vide ne déclenche rien ; il faut lui donner
   une valeur, fût-elle nulle.

**Filtre par ville vérifié depuis l'interface — 2026-12-06**

Les taps scriptés n'atteignent pas la fenêtre pop-up d'un `Spinner`. La
navigation au **pavé directionnel** y arrive, elle :
`input tap` sur le spinner, puis `KEYCODE_DPAD_DOWN` autant de fois que
nécessaire, puis `KEYCODE_ENTER`. À retenir pour les écrans suivants.

| Étape | Résultat |
|---|---|
| sans filtre | 1 trajet |
| arrivée = Bizerte (choisie à l'écran) | 0 trajet + « Aucun trajet ne correspond à votre recherche » |
| arrivée = Nabeul (choisie à l'écran) | 0 trajet |
| retour à « Toutes les villes » | 1 trajet de nouveau |

Le filtre part donc bien de l'écran jusqu'à la requête, et son retrait rétablit
les résultats. Le cas d'un filtre qui **correspond** (arrivée = Sfax → 2
résultats) reste couvert par les requêtes REST : c'est le même chemin de code.

**D11 confirmée toute seule.** Au lancement du 6 décembre, la liste ne montrait
plus qu'un trajet au lieu de trois : les deux trajets du 6 décembre à 08:00
étaient passés, et `dateHeure > maintenant` les a écartés sans que rien ni
personne n'ait eu à écrire « terminé ». C'est exactement le comportement visé,
observé par accident — la meilleure sorte de confirmation.

---

### Milestone 5 — 2026-12-05

Branche `feature/trip-publication`.

**Règles `trajets` écrites AVANT le code**, déployées, puis éprouvées par REST.
Quatorze cas, dont sept refus où chaque requête ne casse qu'une seule règle :

| Cas | Attendu | Obtenu |
|---|---|---|
| trajet valide | 200 | 200 |
| `conducteurId` est quelqu'un d'autre | 403 | 403 |
| `placesRestantes != placesTotal` | 403 | 403 |
| `placesTotal = 7` | 403 | 403 |
| date déjà passée | 403 | 403 |
| ville de départ == ville d'arrivée | 403 | 403 |
| prix négatif | 403 | 403 |
| `statut` autre que `actif` | 403 | 403 |
| lire la liste des trajets | 200 | 200 |
| modifier un trajet | 403 | 403 |
| supprimer un trajet | 403 | 403 |
| écrire son contact de trajet | 200 | 200 |
| lire son contact de trajet | 200 | 200 |
| écrire en se faisant passer pour un autre | 403 | 403 |

Écrire les règles d'abord change la boucle de retour : chaque cas se vérifie en
quelques secondes par REST, au lieu d'exiger un écran, une compilation, une
installation et une saisie à l'émulateur.

**Écrit**

- `TrajetRepository.publier` — lit le téléphone du conducteur dans son propre
  profil, puis écrit trajet + contact dans un `WriteBatch`. C'est ce qui rend
  la décision D7 réalisable : **chacun copie son propre numéro**. Un passager
  ne pourrait pas écrire celui du conducteur, puisqu'il n'a pas le droit de le
  lire.
- Publication refusée si le conducteur n'a pas de numéro : mieux vaut un
  message clair qu'un trajet que personne ne pourra joindre (F10 cassé sans
  avertissement).
- `ContactTrajet` porte `conducteurId` — duplication imposée par le moteur de
  règles, expliquée dans `ARCHITECTURE.md`.
- `PublierTrajetViewModel` détient la date choisie : dans un champ d'Activity,
  une rotation d'écran l'effacerait.
- `Validation.nombreEntier` / `nombreDecimal`, avec acceptation de la virgule
  française.

**Vérifié sur l'émulateur**

- Trajet publié : Monastir → Sfax, 2026-12-06 08:00 (heure locale), 4/4 places,
  `statut` `actif`, aucun `PERMISSION_DENIED`.
- Un **autre** étudiant reçoit 403 en lisant le téléphone du conducteur, faute
  de réservation. C'est l'exigence centrale du cahier des charges vérifiée en
  pratique, pas seulement sur le papier.
- 25 tests unitaires passent.

**Défaut de méthode à noter** : `adb input text` avale la virgule, donc
« 12,500 » est devenu `12500`. Le test manuel n'a donc jamais exercé le
séparateur décimal français. La conversion a été déplacée dans `Validation` et
couverte par des tests unitaires — un outil de test qui déforme silencieusement
l'entrée est pire qu'un test absent.

**Données de test laissées en place** : le trajet `test-ok-1` (créé par REST)
et le trajet publié depuis l'application serviront de jeu d'essai au
Milestone 6.

---

### Dette technique soldée — 2026-12-05

`firebase login` effectué, puis
`firebase deploy --only firestore:rules --project covoitfsm`.

Les règles déployées sont désormais **le fichier `firestore.rules` du dépôt**,
commentaires français compris, et non plus la version saisie au clavier dans la
console. Le dépôt redevient la source de vérité : une règle se modifie en
éditant le fichier, en le committant, puis en le déployant.

Au passage, la CLI **compile** les règles avant de les envoyer
(« rules file firestore.rules compiled successfully »). Une faute de syntaxe
est donc attrapée avant le déploiement, ce que le copier-coller dans la console
ne garantissait pas.

**Huit cas revérifiés après déploiement**, dont un nouveau : modifier
`dateInscription` est refusé (403). L'immuabilité de ce champ est donc prouvée
directement, et non plus déduite du fait qu'une mise à jour normale passe.

| Cas | Attendu | Obtenu |
|---|---|---|
| lire son propre profil | 404 | 404 |
| créer son propre profil | 200 | 200 |
| écrire son contact privé | 200 | 200 |
| écrire le profil d'autrui | 403 | 403 |
| lire le contact privé d'autrui | 403 | 403 |
| lire `trajets` | 403 | 403 |
| supprimer son profil | 403 | 403 |
| **modifier `dateInscription`** | **403** | **403** |

**Reste ouvert** : le test sur **appareil réel** exigé par le cahier des
charges. Reporté volontairement ; à faire avant la soutenance, et de
préférence avant le Milestone 7, puisque c'est la transaction de réservation
qui souffrira le plus d'un vrai réseau (latence, coupures).

---

### Milestone 4 — 2026-12-05

Branche `feature/profile`.

**Écrit**

- `data/firestore/DocumentLiveData` — un document Firestore observé en temps
  réel. Le listener est enregistré dans `onActive()` et retiré dans
  `onInactive()`, donc sa durée de vie est liée structurellement à la
  visibilité de l'écran : la fuite de listener devient impossible, elle n'est
  pas seulement « évitée avec discipline ».
- `data/firestore/Reponse<T>` — résultat neutre à trois états (présent, absent,
  erreur). Voir D13 : la couche données ne doit pas dépendre de `ui.common`.
- `ui/common/TraducteurErreur` — extrait d'`AuthViewModel` (D14).
- `ProfilViewModel` — recombine les deux documents avec un `MediatorLiveData`.
- `ProfilActivity` + `activity_profil.xml`, 8e écran du cahier des charges.
- `Validation.nomValide` avec `NOM_MIN`/`NOM_MAX` alignés sur les règles (D15).

**Vérifié sur l'émulateur**

- L'écran affiche `nom` et `ville` (depuis `users/{uid}`) et `telephone`
  (depuis `users/{uid}/prive/contact`) comme un seul formulaire ; le `Spinner`
  se positionne correctement sur la ville enregistrée.
- Modification de `nom` **et** `telephone` en une sauvegarde : les deux
  documents sont à jour, aucun `PERMISSION_DENIED`.
- **`dateInscription` est resté identique** (`2026-11-30T22:00:15.300Z`) alors
  que `updateTime` est passé au 2026-12-05. C'est la preuve que `update()` et
  non `set()` était le bon choix : `set()` aurait effacé le champ et la règle
  `request.resource.data.dateInscription == resource.data.dateInscription`
  aurait refusé l'écriture.
- Nom trop court (« Al ») → « Le nom doit contenir entre 3 et 60 caractères »,
  **zéro** écriture tentée, document inchangé.
- 22 tests unitaires passent.

**Points de conception notés**

- Les champs ne sont pré-remplis qu'une seule fois. Le profil étant observé en
  temps réel, recopier chaque mise à jour dans les champs effacerait la saisie
  en cours de l'utilisateur.
- Une erreur sur le contact privé n'est pas bloquante : on affiche le profil
  avec un téléphone vide plutôt que de refuser l'écran entier pour un champ.
- Le cas « compte sans profil », laissé ouvert au Milestone 3, est désormais
  détecté et affiché (`Reponse.ABSENT`).

---

### Milestone 3 — 2026-11-30

Branche `feature/authentication`.

**Correction de feuille de route** : les règles de sécurité étaient prévues au
Milestone 10. C'était une erreur — l'inscription écrit dans `users/{uid}`, donc
rien ne peut fonctionner sans elles. Les règles accompagnent désormais la
fonctionnalité qu'elles protègent ; le Milestone 10 devient relecture et tests
adverses.

**Écrit**

- `firestore.rules` — règles `users/` et `users/{uid}/prive/contact`.
- `AuthRepository`, `UtilisateurRepository` (profil + contact en un seul
  `WriteBatch`, `serverTimestamp` pour la date d'inscription).
- `AuthViewModel`, `LoginActivity`, `RegisterActivity`.
- `MainActivity` devient l'aiguillage d'authentification ; le diagnostic du
  Milestone 2 est supprimé.
- `Resource` transporte un identifiant `R.string` au lieu d'un texte, pour que
  le ViewModel choisisse le message sans jamais détenir de `Context`.

**Vérifié sur l'émulateur, de bout en bout**

- Lancement non connecté → `LoginActivity`.
- Inscription → `MainActivity`, aucun `PERMISSION_DENIED`.
- `users/{uid}` contient `nom`, `ville`, `dateInscription` ; le téléphone est
  bien dans `users/{uid}/prive/contact` et nulle part ailleurs.
- `dateInscription` correspond au `createTime` du document à la milliseconde :
  c'est bien le serveur qui a daté, pas l'appareil.
- Déconnexion → `LoginActivity` ; reconnexion → `MainActivity`.
- Mauvais mot de passe → « Email ou mot de passe incorrect ».
- Champ vide → « Ce champ est obligatoire », avec **zéro appel réseau** : la
  validation côté client court-circuite avant Firebase.

**Règles vérifiées par sept cas (API REST, indépendamment de l'application)**

| Cas | Attendu | Obtenu |
|---|---|---|
| lire son propre profil | 404 (autorisé, absent) | 404 |
| créer son propre profil | 200 | 200 |
| écrire son contact privé | 200 | 200 |
| écrire le profil d'autrui | 403 | 403 |
| lire `trajets` | 403 | 403 |
| supprimer son profil | 403 | 403 |
| lire le contact privé d'autrui | 403 | 403 |

**Pièges rencontrés**

- Le presse-papiers n'est PAS partagé avec le panneau navigateur intégré :
  `Ctrl+V` n'y fait rien, silencieusement. Quatre tentatives de publication des
  règles ont ainsi « réussi » sans rien changer.
- `UID` est une variable **en lecture seule** dans bash : l'affecter échoue en
  silence et laisse la valeur du système. Un test a ainsi visé le mauvais
  document.
- Git Bash réécrit les chemins de type `/sdcard/...` ; il faut
  `MSYS_NO_PATHCONV=1` pour `adb shell`.
- La console Firebase ne charge pas ses appels d'API dans un panneau étroit :
  l'éditeur de règles apparaissait vide alors que des règles existaient.

**À finir** — ~~écart entre les règles déployées et le fichier du dépôt~~
**résolu le 2026-12-05** (voir ci-dessous).

---

### Milestone 2 — 2026-11-30

Branche `feature/firebase`.

**Console Firebase** — voir D12 pour le détail et les raisons.

**Code**

- Plugin `com.google.gms.google-services` 4.6.0 et BOM Firebase 35.2.0. Le BOM
  ne télécharge rien : il impose des versions cohérentes entre `firebase-auth`
  et `firebase-firestore`, qui sont donc déclarés **sans** version.
- `@DocumentId` sur `Utilisateur.uid`, `Trajet.id` et `Reservation.id` — dette
  annoncée au Milestone 1, maintenant réglée.
- `CovoitApp` : configuration du cache persistant Firestore, dans la classe
  `Application` et non dans une Activity, qui rejouerait la configuration à
  chaque rotation.
- Permissions `INTERNET` et `ACCESS_NETWORK_STATE` déclarées explicitement.
- `MainActivity` : test de connexion temporaire, lecture forcée sur
  `Source.SERVER` pour que le cache local ne puisse pas faire « réussir » un
  test qui n'a touché aucun réseau.

**Vérifié**

- `:app:assembleDebug` + `:app:testDebugUnitTest` : **BUILD SUCCESSFUL**, aucun
  avertissement. AGP 9.5 et google-services 4.6.0 fonctionnent ensemble, ce qui
  n'était pas documenté.
- Les 20 tests unitaires passent toujours : Firebase n'a rien cassé dans la
  couche de logique pure.
- APK : 13,4 Mo contre 6,7 Mo avant Firebase.
- Sur l'émulateur, écran et logcat concordent :
  `PERMISSION_DENIED: Missing or insufficient permissions`. La requête a donc
  atteint Milan, trouvé le projet, et les règles l'ont refusée.

**Deux pièges rencontrés, à connaître**

- `adb install` puis `am start` sur une application **déjà lancée** ne rejoue
  pas `onCreate()` : le diagnostic ne s'exécutait pas. Il faut
  `adb shell am force-stop` avant.
- `addOnFailureListener(this, ...)` est la variante **liée à l'Activity** : elle
  ne délivre rien tant que l'Activity est arrêtée. Écran de l'émulateur en
  veille = aucun callback, et un log absent qui ressemble à un bug.

---

### Milestone 1 — 2026-11-30

Branche `feature/foundations`.

**Ajouté**

- `androidx.lifecycle` 2.11.1 (ViewModel + LiveData), version lue sur le dépôt
  Maven de Google. Rien d'autre : `RecyclerView` attend le Milestone 6, quand
  il servira réellement.
- `ui/common/Resource.java` — immuable, un seul champ d'état fait foi, donc
  « chargement » et « erreur » ne peuvent pas être vrais en même temps.
  `estVide()` distingue « aucun résultat » (un succès) d'une erreur.
- `data/model/` — `Utilisateur`, `Trajet`, `Reservation`. Noms de champs
  identiques au cahier des charges. `java.util.Date` plutôt que
  `com.google.firebase.Timestamp` : Firestore convertit automatiquement, et
  cela garde le modèle compilable sans dépendance Firebase.
- `data/firestore/CheminsFirestore.java` — constantes de chemins et de champs.
  Nommée ainsi pour ne pas masquer `java.util.Collections`.
- `util/Validation.java` — Java pur, sans `Context` ni API Android. En
  particulier `android.util.Patterns.EMAIL_ADDRESS` est évité : il vaut `null`
  dans un test JVM.
- `res/values/villes.xml` — liste fermée des 24 villes, source unique.
- `res/values/erreurs.xml` — messages d'erreur français.

**Vérifié**

- `:app:assembleDebug` + `:app:testDebugUnitTest` : **BUILD SUCCESSFUL**.
- **20 tests, 0 échec, 0 erreur** — `ValidationTest` 14, `TrajetTest` 3,
  `ReservationTest` 3. Les tests portent surtout sur les bornes (0/1 et 6/7
  places, prix 0 et -0,001, date exactement égale à maintenant).
- D11 et D8 sont couverts par des tests : état « terminé » dérivé de la date,
  et identifiant de réservation déterministe.

**Non fait volontairement**

- Aucun écran ni navigation : les huit Activities arrivent avec leurs
  fonctionnalités (M3 à M8), pas en coquilles vides.
- Les champs `id` / `uid` des modèles devront être annotés `@DocumentId` au
  Milestone 2, sinon Firestore les écrirait en double comme champs ordinaires.

---

### Milestone 0 — 2026-11-30

**Découverte de l'environnement (lecture seule)**

Déjà installé : Android Studio `AI-262.10968.63`, JBR 25, Temurin 21,
SDK Android avec `android-37.0`, build-tools `36.0.0`, platform-tools,
émulateur + image `android-37.0 google_apis_playstore x86_64`,
AVD `Medium_Phone_API_37.0`, Git `2.47.0.windows.2`, GitHub CLI `2.102.0`
authentifié.

Manquant ou corrigé :

- `git config --global user.name` valait `target` — **corrigé** avant le premier
  commit (l'auteur est inscrit définitivement dans chaque objet commit).
- Pas de `cmdline-tools` dans le SDK, donc ni `sdkmanager` ni `avdmanager` en
  ligne de commande. Conséquence directe sur D2.
- Pas de plateforme API 36. Voir D2.
- Aucun projet Android ni dépôt Git nulle part.
- Deux JDK différents (Studio 25, terminal 21) ; les deux dépassent le minimum
  17 d'AGP 9.5.

**Vérifications faites sur la documentation officielle** (AGP 9.5) :
Gradle minimum `9.6.0`, JDK minimum `17`, build-tools minimum `36.0.0`,
niveau d'API maximum `37`. La documentation ne précise **pas** de `compileSdk`
minimum ni de `minSdk` minimum pour AGP 9.x.

**Clarification des besoins** : décisions D7 à D11 enregistrées.

**Architecture** : MVVM léger, approuvée (D1).

**Réalisation**

- Identité Git corrigée avant tout commit.
- Projet écrit à la main : `settings.gradle.kts`, `build.gradle.kts`, catalogue
  de versions, module `app`, `MainActivity`, layout, thème, chaînes françaises.
- Wrapper Gradle 9.6.0 installé et committé.
- **Panne rencontrée et corrigée** : `local.properties` avait été écrit avec des
  antislashs simples (`C\:\Users\...`). Le parseur de fichiers `.properties` de
  Java supprime ces antislashs, le chemin du SDK devenait donc
  `C:UsersSalemAppDataLocalAndroidSdk`, d'où l'erreur Windows « syntaxe du nom
  de fichier, de répertoire ou de volume incorrecte » sur
  `:app:compileDebugJavaWithJavac`. Corrigé en écrivant le chemin avec des
  barres obliques, que Java accepte sans échappement.
- `:app:assembleDebug` : **BUILD SUCCESSFUL**, APK de 6,7 Mo.
- Installé et lancé sur l'AVD `Medium_Phone_API_37.0` (API 37) : `MainActivity`
  au premier plan, aucun crash dans logcat, accents français corrects.

---

## Ce qui reste à vérifier

- ~~**Déployer les règles**~~ — fait le 2026-12-07, D22 est en production.
- Lancement sur un **appareil réel** (le cahier des charges l'exige) — seul
  l'émulateur a été utilisé pour l'instant.
- Alignement du JDK entre Studio et le terminal, pour éviter « ça compile dans
  Studio mais pas en ligne de commande ».
