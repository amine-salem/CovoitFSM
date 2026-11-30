# Avancement — CovoitFSM

Mis à jour à la fin de chaque milestone.

---

## État actuel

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
| 1 | Fondations : structure, dépendances, navigation initiale | à faire |
| 2 | Firebase : projet, connexion, premier test Firestore | à faire |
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
