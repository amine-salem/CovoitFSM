# Workflow Git — CovoitFSM

Objectif : pouvoir reproduire seul le workflow, pas seulement l'exécuter.

---

## 1. Stratégie de branches

| Branche | Rôle |
|---|---|
| `main` | Application stable et compilable. On n'y développe pas directement. |
| `feature/authentication` | F1 — inscription, connexion, déconnexion |
| `feature/profile` | F2 — profil étudiant |
| `feature/trip-publication` | F3 — publication d'un trajet |
| `feature/trip-search` | F4, F5 — recherche et détail |
| `feature/reservations` | F6, F7 — réservation et annulation |
| `feature/security` | F10 + règles Firestore |

**Les branches sont créées au moment où le travail commence**, jamais toutes
d'avance : `git branch` doit toujours refléter la réalité du projet.

### Qu'est-ce qu'une branche ?

Un **pointeur mobile vers un commit**. Rien n'est copié : créer une branche
coûte l'écriture d'un fichier de 41 octets. Travailler sur une branche permet
de laisser `main` dans un état qui compile pendant que du code à moitié écrit
existe ailleurs.

### Quand fusionner ?

Quand la fonctionnalité est terminée **et** que l'application compile et se
lance. Pas « quand le code est écrit ».

### En cas de conflit

Git marque les zones en désaccord avec `<<<<<<<`, `=======`, `>>>>>>>`. On
**lit** les deux versions, on décide, on supprime les marqueurs, puis
`git add` le fichier et `git commit`. Jamais de résolution automatique sans
avoir lu ce qui change.

---

## 2. Convention de commits

Un commit = **une unité logique de travail**.

| Préfixe | Usage |
|---|---|
| `feat` | nouvelle fonctionnalité visible par l'utilisateur |
| `fix` | correction de bug |
| `docs` | documentation uniquement |
| `chore` | outillage, configuration, dépendances |
| `refactor` | restructuration sans changement de comportement |
| `test` | ajout ou modification de tests |

Exemples réels pour ce projet :

```
chore: initialize Android project with Gradle wrapper
docs: document architecture and decision log
feat: implement student registration
feat: add trip publication form with validation
feat: implement transactional seat reservation
fix: prevent duplicate passenger reservations
test: add concurrent reservation scenario
```

À ne pas faire : `update`, `fix bug`, `wip`, ou un commit qui mélange
l'authentification et la mise en page.

---

## 3. Les commandes, et ce qu'elles font vraiment

### Inspecter

```powershell
git status
```
Ce qui est modifié, mis en scène (*staged*), ou non suivi. À lancer avant
chaque commit, sans exception.

```powershell
git diff
```
Les modifications **non encore mises en scène**, ligne par ligne.

```powershell
git diff --staged
```
Les modifications **qui partiront dans le prochain commit**. C'est celle-ci
qu'on relit avant de committer.

```powershell
git log --oneline --graph --all
```
L'historique sous forme de graphe, toutes branches confondues.

### Enregistrer

```powershell
git add <fichier>
```
Met en scène un fichier. La *staging area* existe pour construire un commit
délibérément, fichier par fichier, au lieu de tout jeter dedans.

```powershell
git commit -m "feat: ..."
```
Crée un commit : un instantané complet du projet, pas un diff, avec l'auteur,
la date et le parent.

### Naviguer

```powershell
git branch
```
Liste les branches locales ; `*` marque la branche courante.

```powershell
git switch -c feature/authentication
```
Crée une branche et s'y place. `-c` = *create*.

```powershell
git switch main
```
Revient sur `main`.

```powershell
git merge --no-ff feature/authentication
```
Fusionne la branche dans la branche courante en forçant un commit de fusion.

```powershell
git stash
```
Met de côté temporairement des modifications non committées, pour changer de
branche sans les perdre. `git stash pop` les restitue.

### Synchroniser

```powershell
git remote -v
```
Les dépôts distants connus. `origin` est le nom conventionnel du principal.

```powershell
git push -u origin main
```
Envoie `main` vers `origin`. `-u` mémorise le lien pour que `git push` seul
suffise ensuite.

```powershell
git fetch
```
Récupère ce qui existe sur le distant **sans** toucher au travail local.

```powershell
git pull
```
`fetch` **puis** fusion dans la branche courante. En cas de doute, préférer
`fetch` puis regarder, puis fusionner.

---

## 4. Le cycle de travail d'un milestone

```powershell
git switch main
```

```powershell
git switch -c feature/authentication
```

Écrire le code, puis relire avant d'enregistrer :

```powershell
git status; git diff
```

```powershell
git add app/src/main/java/tn/fsm/covoitfsm/ui/auth/
```

```powershell
git diff --staged
```

```powershell
git commit -m "feat: implement student registration"
```

Quand la fonctionnalité est terminée et que l'application se lance :

```powershell
git switch main; git merge --no-ff feature/authentication
```

```powershell
git push
```

---

## 5. Règles de sécurité

Opérations jamais exécutées sans accord explicite :

- `git reset --hard` — détruit les modifications non committées.
- `git clean -fd` — supprime les fichiers non suivis.
- `git push --force` — réécrit l'historique distant.
- Suppression de branche.
- Réécriture d'un historique déjà partagé.

Ne jamais committer : `local.properties`, `google-services.json`, un keystore
(`*.jks`), une clé de compte de service Firebase, un fichier `.env`.
Tous sont déjà couverts par `.gitignore` — mais `.gitignore` n'agit que sur les
fichiers **non encore suivis**, donc la vigilance reste nécessaire.

---

## 6. Pourquoi `.gitattributes` plutôt que `core.autocrlf`

`core.autocrlf` est un réglage **de la machine** : il ne voyage pas avec le
projet, donc deux développeurs peuvent produire des diffs différents sur le
même fichier. `.gitattributes` est **versionné avec le dépôt** : la règle
s'applique à tout le monde, y compris à une intégration continue.

Notre règle : tout est stocké en LF dans le dépôt, sauf `*.bat` / `*.cmd` qui
restent en CRLF (sinon `cmd.exe` peut mal les lire) et `gradlew` qui reste en LF
(sinon Git Bash refuse de l'exécuter).
