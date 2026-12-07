# CovoitFSM — point d'entrée de session

Ce fichier est lu automatiquement au démarrage de chaque session Claude Code.
Il **indexe** : le détail vit dans les documents cités, pas ici.

| Document | Contenu |
|---|---|
| `COMPRENDRE.md` | **le projet expliqué pour la soutenance** : couches, parcours d'une réservation, modèle de données, les deux points non négociables, limites assumées, questions probables. **En anglais** : ce document est pour l'auteur, pas pour le correcteur (voir §2) |
| `SOUTENANCE.md` | la logistique de la démonstration : script clic par clic, comptes, interdits, plan B. **En anglais**, avec les phrases à dire conservées en français |
| `ARCHITECTURE.md` | couches, modèle de données, transaction de réservation, temps réel, sécurité, versions (⚠️ décrit l'état du M4) |
| `DECISIONS.md` | **D1 à D22**, chacune avec options, raisonnement et compromis |
| `PROGRESS.md` | tableau des milestones + journal daté, pannes comprises |
| `GIT_WORKFLOW.md` | branches, conventions de commit, commandes |
| `tests/regles/README.md` | lancer les suites de règles sur l'émulateur |
| `tests/production/README.md` | le second client authentifié, pour les tests à deux utilisateurs |

---

## 1. Le projet

Application Android de covoiturage pour les étudiants de la **Faculté des
Sciences de Monastir**. Projet individuel du module *Développement mobile*,
livré pour la fin du semestre. Le MVP (F1 à F10) passe avant toute
fonctionnalité optionnelle ; les options ne commencent qu'après le
13 décembre 2026.

Le cahier des charges est le PDF dans `~/Downloads`. Son en-tête de page dit
« Application Traiteur » : c'est un reste du modèle de document, sans rapport.

**Contraintes imposées par le module, pas des préférences** — elles sont
notées :

- **Java** pour le comportement, **XML** pour la présentation. Ni Kotlin, ni
  Compose.
- **Firebase Authentication** + **Cloud Firestore**, aucun serveur à écrire.
- Interface **en français**, `minSdk 26`.
- Les **noms de champs Firestore sont ceux du cahier des charges**
  (`villeDepart`, `placesRestantes`, `conducteurId`…). On ne les traduit pas.

Toute entorse à ces points se discute avec l'utilisateur avant d'être codée.

## 2. Méthode de travail

Un milestone à la fois. Pour chacun : annoncer l'objectif → expliquer la
conception **avant** de toucher aux fichiers → implémenter → expliquer le
raisonnement d'ingénierie → donner les commandes exactes de vérification →
point Git.

**Langue : elle suit le PUBLIC, pas le type de fichier.** L'utilisateur a dit le
2026-12-07 qu'il ne comprend pas bien le français. Donc ce qui est écrit **pour
lui** est en anglais (`COMPRENDRE.md`, `SOUTENANCE.md`, la conversation), et ce
qu'un **correcteur, un jury ou un utilisateur** voit reste en français : ce
fichier, `PROGRESS.md`, `DECISIONS.md`, les commentaires du code, l'interface de
l'application et les slides — le module note le français.

- Petits commits, préfixes conventionnels (`feat`, `fix`, `docs`, `chore`,
  `refactor`, `test`).
- Une branche `feature/*` par milestone, fusionnée avec `git merge --no-ff`.
- **Ne jamais affirmer que quelque chose marche sans l'avoir exécuté.**
- Deux questions de clarification au maximum à la fois.
- Les décisions s'écrivent Décision / Options / Recommandation / Raisonnement /
  Compromis, et finissent dans `DECISIONS.md`.

L'utilisateur est débutant en Android : expliquer les concepts avant de s'en
servir, et viser qu'il comprenne, pas seulement que le code tourne.

## 3. Où on en est

- `main` propre et poussée sur `github.com/amine-salem/CovoitFSM` (privé).
- **Milestones 0 à 10 terminés** (M10 hors test sur appareil réel), 11 restant.
- ⚠️ **Les règles du dépôt sont EN AVANCE sur la production** : la correction
  **D22** n'est pas déployée. `firebase deploy --only firestore:rules`.
- Les **8 Activities** du cahier des charges existent.
- Compilation et tests : `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`
  → **32 tests unitaires**.
- Projet Firebase `covoitfsm`, Firestore en **europe-west8 (Milan)**, règles en
  mode production.
- Règles et index se déploient **depuis le dépôt** :
  `firebase deploy --only firestore:rules`.

## 4. Architecture, en bref

```
Activities + XML  →  ViewModel  →  Repository  →  Firebase
```

Les dépendances ne vont que dans ce sens. **Une Activity n'importe aucune
classe Firebase.**

- `ui/common/Resource<T>` — état d'écran (chargement / succès / erreur), porte
  un identifiant `R.string`, pas un texte. Le ViewModel choisit le message sans
  jamais détenir de `Context`.
- `data/firestore/Reponse<T>` — résultat de la couche données (présent /
  absent / erreur), neutre. Deux types distincts, volontairement : voir **D13**.
- `DocumentLiveData` / `QueryLiveData` — enregistrent le listener dans
  `onActive()`, le retirent dans `onInactive()`. La fuite de listener devient
  impossible par construction, pas par discipline.
- `ui/common/TraducteurErreur` — le seul endroit qui connaît les types
  d'exception Firebase.
- La logique métier a trois domiciles : `util/Validation` (confort
  utilisateur), les transactions (cohérence), les **security rules** (la seule
  vraie protection).

## 5. Les décisions structurantes

Toutes dans `DECISIONS.md`. Celles qui portent le reste :

- **D7 — téléphones.** Chacun copie **son propre** numéro dans un
  sous-document privé. Un passager ne peut pas écrire le numéro du conducteur,
  puisqu'il n'a pas le droit de le lire. Les règles autorisent la lecture
  document par document, jamais champ par champ.
- **D8 — identifiant de réservation `{trajetId}_{passagerId}`.** Les règles ne
  savent pas requêter, seulement `exists()` / `get()` sur un chemin exact. Effet
  gratuit : double réservation impossible.
- **D11 — `terminé` n'est jamais stocké.** Sans serveur, rien ne pourrait
  l'écrire au bon moment ; les recherches filtrent `dateHeure > maintenant`.
- **D10 — pas de modification de trajet dans le MVP**, ce qui garde les règles
  du trajet très strictes.
- **D16 / D17 — les règles se testent sur l'émulateur local**, et les deux
  défauts qu'il a révélés.
- **D19 — les règles ne sont pas des filtres.** Sur une requête, Firestore
  évalue la règle contre les **contraintes de la requête**, pas contre les
  documents : `resource.data` ne contient que les champs filtrés, et lire un
  autre champ **fait échouer** la règle. Donc `get(champ, '')` dans les règles,
  et **toute requête filtre sur le champ qui l'autorise**. À ne jamais
  « simplifier » en retirant un filtre qui a l'air redondant.
- **D18 — la cascade d'annulation a des limites, assumées.** Les règles ne
  savent pas énumérer une collection, donc elles ne peuvent pas exiger la
  cascade ; et la requête qui liste les réservations est hors du `WriteBatch`.
  Une transaction serait impossible : elle ne lit que des références.
- **D20 — le trajet d'une réservation est écouté, pas recopié**, à l'inverse de
  `conducteurId` : ce qui change ne se duplique pas.
- **D21 — le numéro du conducteur exige une réservation `confirmée`**, pas un
  simple `exists()` : annuler ne supprime pas la réservation (D8), donc
  l'ancienne règle laissait lire le numéro après annulation.
- **D22 — le contact d'un trajet doit appartenir à ce trajet.** La règle
  d'écriture ne demandait que « je me déclare conducteurId » : tout étudiant
  connecté pouvait écraser le téléphone de n'importe quel trajet. Corrigé par
  un `getAfter()` sur le trajet parent — `get()` casserait la publication, qui
  écrit les deux documents dans un seul lot.

## 6. Pièges de l'environnement (ceux qui ont coûté cher)

- **La CLI Firebase exige un JDK ≥ 21**, or `JAVA_HOME` pointe sur un JDK 17.
  À forcer pour ces commandes :
  `$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot"`
- **Le port 8080 est déjà pris** sur cette machine : l'émulateur Firestore
  tourne sur **8099** (voir `firebase.json`).
- Git Bash réécrit les chemins `/sdcard/...` → `MSYS_NO_PATHCONV=1` pour
  `adb shell`.
- `UID` est une variable **en lecture seule** dans bash : l'affecter échoue en
  silence et laisse la valeur du système.
- Le shell déforme le non-ASCII. Envoyer les accents en `\u00e9` dans le JSON,
  et préférer Python (`PYTHONIOENCODING=utf-8`) à curl dès qu'il y a un accent.
- `adb shell input text` **avale les virgules**.
- **Android 15 dessine bord à bord** : le contenu passe sous les barres
  système. Chaque écran appelle `Bords.appliquer(findViewById(R.id.racine))`.
  Tout nouvel écran doit le faire aussi.

## 7. Techniques de test qui marchent

- **Règles** : `firebase emulators:start --only firestore --project covoitfsm`,
  puis `python tests\regles\suite_regles.py` et `course_derniere_place.py`.
  En production, un refus se résume à « Missing or insufficient permissions » ;
  l'émulateur donne **la ligne et la cause**. C'est ainsi que les défauts de
  D17 ont été trouvés, après que quatre hypothèses plausibles eurent été
  éliminées en vain.
- **Un refus de requête ne se diagnostique pas comme un refus de lecture.** Si
  la lecture d'un document passe mais que la requête qui le renvoie échoue,
  c'est D19 : chercher un champ lu par la règle mais non filtré par la requête.
  L'émulateur le nomme (`Property X is undefined on object. for 'list'`).
- **Deux utilisateurs avec un seul émulateur** : `tests/production/` — l'écran
  joue un utilisateur, un **script authentifié** joue l'autre (Auth REST +
  Firestore REST, aucun privilège particulier). C'est aussi la seule façon de
  **voir** le temps réel de F6 sur un appareil unique : l'écriture arrive
  d'ailleurs pendant que l'écran reste ouvert.
- `uiautomator dump` donne aussi `clickable`, donc la non-cliquabilité d'une
  vue se **vérifie** au lieu de se supposer.
- **Interface** : `adb shell uiautomator dump /sdcard/ui.xml` pour obtenir les
  positions exactes. Ne jamais deviner des coordonnées sur une capture.
- Les listes déroulantes de `Spinner` **ignorent les taps scriptés**. Utiliser
  le pavé directionnel : tap sur le spinner, puis `KEYCODE_DPAD_DOWN` × n, puis
  `KEYCODE_ENTER`. Et **plusieurs `KEYCODE_DPAD_DOWN` dans une seule commande
  `adb` se perdent en route** (huit demandés, six reçus) : vérifier la valeur
  choisie au lieu de compter sur le nombre de touches.
- **Annuler une réservation laisse un `PERMISSION_DENIED` dans le logcat**, et
  c'est normal : la règle retire l'accès au contact (D21) dès que le statut
  passe à `annulée`, alors que l'écouteur Firestore est encore en place
  l'instant d'après. Un refus **durable** serait, lui, un vrai désaccord entre
  la règle et l'écran.
- `adb shell am force-stop` avant de relancer, sinon `onCreate()` n'est pas
  rejoué et on teste l'ancien état.
- `addOnFailureListener(this, …)` est lié à l'Activity : il ne délivre rien
  tant que l'écran est arrêté. Un émulateur en veille ressemble alors à un
  callback qui ne part jamais.

- **Le pluriel suit la langue de l'APPAREIL, pas celle des chaînes.** L'émulateur
  est en `en-US`, donc zéro prend la forme `other` et une interface française
  affiche « 0 passagers ». Ne pas conclure à un défaut de ressource.

**Leçon transversale** : **cinq** harnais de test ont déformé silencieusement
leurs entrées dans ce projet — le dernier en date annonçait « surréservation
possible » alors que son propre premier commit avait été refusé. Vérifier
l'outil avant d'accuser le code, et faire dire au harnais *laquelle* des deux
choses a échoué.

## 8. Données de test dans Firebase

- Comptes : `m10.conducteur@fsm.tn` et `m10.passager@fsm.tn`, créés au
  Milestone 10, **mots de passe dans `tests/comptes.local.md`** (ignoré par
  Git). Ce sont les seuls dont on puisse se reconnecter à volonté ; leurs
  téléphones, `21000001` et `22000002`, sont volontairement reconnaissables.
- Les anciens : `etudiant.test@fsm.tn`, `conducteur.test@fsm.tn`, et le compte
  dont le profil s'appelle « amine » (téléphone 92336348), qui est la session
  connectée sur l'émulateur. **Leurs mots de passe ne sont pas notés** — donc
  **ne pas se déconnecter de « amine »** sans l'avoir réinitialisé depuis la
  console.
- ⚠️ **« amine » et « Mohamed Amine Salem » sont DEUX comptes distincts**
  (vérifié au M11). « amine » est la session de l'émulateur et ne conduit que
  le Gafsa annulé et le « Portail test F10 » ; « Mohamed Amine Salem »
  (uid `wIvTQtrH…`) conduit `test-ok-1` et le trajet vers Béja. Un détail de
  trajet qui propose « Réserver une place » au lieu de la liste des passagers
  n'est donc pas un défaut : c'est l'autre compte.
- Trajet **« Portail test F10 »** (Monastir → Siliana, 7 décembre 2026,
  conduit par « amine »), avec une réservation **confirmée** de
  `m10.passager` : c'est lui qui a servi à vérifier la moitié conducteur de
  F10. Jetable, mais sa date passe le 7 décembre.
- `test-ok-1` porte désormais une réservation **confirmée** de `m10.passager`,
  d'où « 3 places restantes sur 4 ». Inoffensive, mais `m10.passager` ne peut
  plus jamais réserver ce trajet (D8).
- Trajets : `test-ok-1` (Monastir → Sfax, janvier 2027, conduit par le compte
  personnel), `test-resa-1` (Monastir → Tunis, février 2027, 2 places, conduit
  par `conducteur.test`), et un **Monastir → Béja du 7 décembre 2026, déjà
  `annulé`** — publié puis annulé pour vérifier F9. Il est invisible dans la
  recherche et sert d'exemple d'état « Annulé » dans « Mes trajets ». Les règles
  interdisent la suppression, donc il reste.
- **Une réservation `confirmée` existe** sur `test-resa-1` (compte étudiant de
  test), d'où « 1 place restante sur 2 ». **Ne pas l'annuler** : les règles
  refusent le retour de `annulée` à `confirmée` et l'identifiant est
  déterministe (D8), donc le même compte ne pourrait plus jamais réserver ce
  trajet. C'est elle qui permet de montrer F10, et elle sert à M10.
- Un trajet **Monastir → Béja du 7 décembre 2026 est actif** (conduit par le
  profil « Mohamed Amine Salem », 4 places) : c'est lui qui sert d'exemple de
  trajet non réservé. L'ancien Béja annulé reste en base, invisible à la
  recherche.
- Les deux trajets du Milestone 10, reconnaissables à leur point de rencontre,
  sont **jetables et déjà consommés** : « Portail M10 A » (Monastir → Gafsa,
  annulé avec sa cascade) et « Portail M10 B » (Monastir → Sousse, actif, avec
  deux réservations annulées). Les règles interdisent de les supprimer. Pour un
  nouvel essai, republier — une réservation annulée ne redevient jamais
  confirmée (D8).
- L'autre réservation, celle de M7, est `annulée` et n'a pas de `conducteurId`
  — sans conséquence : la liste des passagers filtre sur `statut == confirmée`.

## 9. Reste ouvert

- ⚠️ **La correction D22 n'est pas déployée.** Le trou est colmaté dans le
  dépôt, pas chez Google : `firebase deploy --only firestore:rules`.
- **Test sur appareil réel** — exigé par le cahier des charges, reporté trois
  fois, et écarté explicitement du Milestone 10. À faire au Milestone 11.
- La cascade n'a été vérifiée qu'avec **un** passager (M10). Rien ne distingue
  un passager de trois dans le code, mais ce n'est pas la même phrase que
  « vérifié ».
- Icône de lancement par défaut (Milestone 11).
- Le téléphone du profil « saif » n'a pas été revérifié après une fausse alerte
  de suppression (rien n'avait été perdu).
- Les branches de fonctionnalité sont conservées, pas supprimées.

## 10. Prochaine étape

**D'abord, en une commande** : déployer les règles. La correction **D22** ferme
un trou par lequel n'importe quel étudiant connecté peut écraser le téléphone
de n'importe quel trajet, et elle n'est pas en production.

```
firebase deploy --only firestore:rules
```

Puis **Milestone 11** — la soutenance, en mode urgence (elle a lieu le
7 ou le 8 décembre 2026) :

- ✅ `COMPRENDRE.md` — le projet expliqué, pour répondre aux questions.
- ✅ Les slides de soutenance, 12 slides en français (artefact publié).
- ✅ `SOUTENANCE.md` — le script de démonstration et les interdits.
- ☐ **La vidéo de démonstration de secours** (`adb shell screenrecord`),
  prévue par le §9 du cahier des charges contre une panne de réseau.
- ✅ **L'écart F10 est comblé** : `lignePassager()` dans
  `TrajetDetailActivity` rend la ligne d'un passager cliquable et ouvre le
  composeur. Vérifié par `uiautomator dump` (`clickable="true"`) puis par
  l'intent `ACTION_DIAL` dans `adb logcat -s ActivityTaskManager`.
- ☐ **Le test sur appareil réel**, exigé par le cahier des charges et reporté
  trois fois.
- ☐ Icône de lancement (l'icône système par défaut est encore en place).
- ☐ `ARCHITECTURE.md` décrit l'état du M4 ; `COMPRENDRE.md` le remplace pour
  la soutenance, mais il reste à rafraîchir.
- ☐ Réinitialiser le mot de passe du compte « amine » depuis la console
  Firebase : il n'est pas noté, et la démonstration a besoin de se
  déconnecter (voir `SOUTENANCE.md` §0).

Les fonctionnalités optionnelles **O1 à O6** ne commencent qu'après, et
seulement si le MVP est livré.
