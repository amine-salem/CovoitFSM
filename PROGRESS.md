# Avancement — CovoitFSM

Mis à jour à la fin de chaque milestone.

---

## État actuel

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
| 3 | Authentification : inscription, connexion, déconnexion, état | à faire |
| 4 | Profil étudiant : affichage et modification | à faire |
| 5 | Publication d'un trajet : écran, validation, écriture | à faire |
| 6 | Recherche de trajets : filtres, RecyclerView, détail | à faire |
| 7 | Réservations : transaction, temps réel, annulation | à faire |
| 8 | Mes trajets / mes réservations, passagers, annulation conducteur | à faire |
| 9 | Contact : récupération autorisée du numéro, composeur | à faire |
| 10 | Security rules et tests multi-utilisateurs | à faire |
| 11 | Finalisation MVP, icône, documentation, soutenance | à faire |

Les fonctionnalités optionnelles (O1 à O6) ne commencent qu'après le MVP.

---

## Journal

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

- Lancement sur un **appareil réel** (le cahier des charges l'exige) — seul
  l'émulateur a été utilisé pour l'instant.
- Alignement du JDK entre Studio et le terminal, pour éviter « ça compile dans
  Studio mais pas en ligne de commande ».
