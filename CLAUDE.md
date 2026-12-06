# CovoitFSM — point d'entrée de session

Ce fichier est lu automatiquement au démarrage de chaque session Claude Code.
Il **indexe** : le détail vit dans les documents cités, pas ici.

| Document | Contenu |
|---|---|
| `ARCHITECTURE.md` | couches, modèle de données, transaction de réservation, temps réel, sécurité, versions |
| `DECISIONS.md` | **D1 à D17**, chacune avec options, raisonnement et compromis |
| `PROGRESS.md` | tableau des milestones + journal daté, pannes comprises |
| `GIT_WORKFLOW.md` | branches, conventions de commit, commandes |
| `tests/regles/README.md` | lancer la suite de tests des règles sur l'émulateur |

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
- **Milestones 0 à 7 terminés**, 8 à 11 restants.
- Compilation et tests : `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`
  → **26 tests unitaires**.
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
- **Interface** : `adb shell uiautomator dump /sdcard/ui.xml` pour obtenir les
  positions exactes. Ne jamais deviner des coordonnées sur une capture.
- Les listes déroulantes de `Spinner` **ignorent les taps scriptés**. Utiliser
  le pavé directionnel : tap sur le spinner, puis `KEYCODE_DPAD_DOWN` × n, puis
  `KEYCODE_ENTER`.
- `adb shell am force-stop` avant de relancer, sinon `onCreate()` n'est pas
  rejoué et on teste l'ancien état.
- `addOnFailureListener(this, …)` est lié à l'Activity : il ne délivre rien
  tant que l'écran est arrêté. Un émulateur en veille ressemble alors à un
  callback qui ne part jamais.

**Leçon transversale** : quatre harnais de test ont déformé silencieusement
leurs entrées dans ce projet. Vérifier l'outil avant d'accuser le code.

## 8. Données de test dans Firebase

- Comptes : `etudiant.test@fsm.tn`, `conducteur.test@fsm.tn`, et le compte
  personnel `aminesalem223@gmail.com` (profil « saif »).
  **Les mots de passe ne sont pas notés ici** — les réinitialiser depuis la
  console Firebase si besoin.
- Trajets : `test-ok-1` (Monastir → Sfax, janvier 2027) et `test-resa-1`
  (Monastir → Tunis, février 2027, 2 places, conduit par `conducteur.test`).

## 9. Reste ouvert

- **Test sur appareil réel** — exigé par le cahier des charges, reporté deux
  fois. Créneau logique : avec les tests multi-utilisateurs du Milestone 10,
  qui demandent de toute façon deux appareils.
- Icône de lancement par défaut (Milestone 11).
- Le téléphone du profil « saif » n'a pas été revérifié après une fausse alerte
  de suppression (rien n'avait été perdu).
- Les branches de fonctionnalité sont conservées, pas supprimées.

## 10. Prochaine étape

**Milestone 8** — « Mes trajets » et « Mes réservations », liste des passagers,
annulation d'un trajet par le conducteur. L'annulation est une **cascade
atomique** (D9) : le trajet passe à `annulé` et toutes ses réservations
confirmées à `annulée`, dans un seul `WriteBatch`. L'index
`conducteurId + dateHeure DESC` est déjà déclaré dans
`firestore.indexes.json`.

Conception déjà arrêtée pour ce milestone, à reprendre telle quelle :

- **Ajouter `conducteurId` au document de réservation**, recopié depuis le
  trajet à la création et validé par la règle
  (`request.resource.data.conducteurId == trajetAvant().conducteurId`).
  Raison : le conducteur liste ses passagers avec `where trajetId == X`, et
  sans ce champ la règle de lecture devrait faire un `get()` sur le trajet
  pour **chaque** document renvoyé — coûteux, et limité par le quota d'accès
  documentaire des règles. Même motif que `ContactTrajet.conducteurId` (M5).
  Les documents existants n'ont pas ce champ : lire avec
  `resource.data.get('conducteurId', '')` pour ne pas les casser.
- **Règles à étendre** : `trajets` update autorise aussi le conducteur à
  passer `statut` de `actif` à `annulé` (et rien d'autre) ; `reservations`
  update autorise le conducteur à passer une réservation à `annulée`
  **uniquement si** le trajet devient `annulé` dans le même commit
  (`getAfter`), pour qu'il ne puisse pas éjecter un passager isolément.
- **Index à déclarer** : `reservations` sur `passagerId + dateReservation DESC`
  (« Mes réservations ») et sur `trajetId + statut` (liste des passagers).
- Écrire et vérifier les règles sur l'émulateur **avant** le code d'écran,
  comme aux Milestones 5 et 7 : la boucle de retour est en secondes.

Ensuite : **M9** contact et composeur téléphonique — désormais débloqué,
puisqu'une réservation confirmée existe pour que le `exists()` des règles ait
quelque chose à trouver ; **M10** relecture des règles et tests
multi-utilisateurs ; **M11** finalisation du MVP.
