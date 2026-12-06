# Journal des décisions — CovoitFSM

Chaque décision importante, avec les options envisagées et le raisonnement.
On ne re-discute pas une décision enregistrée ici ; on l'amende explicitement.

Format : **Décision / Options / Choix / Raisonnement / Compromis / Statut**

---

## D1 — Architecture : couches simples ou MVVM ?

- **Options** : (a) les Activities appellent les repositories directement avec
  des callbacks ; (b) MVVM léger : `ViewModel` + `LiveData`, sans framework
  d'injection ni classes « use case » ; (c) Clean Architecture complète avec
  Hilt et use cases.
- **Choix** : **(b) MVVM léger.**
- **Raisonnement** : les deux problèmes qui font vraiment mal dans une
  application Firestore sont la **rotation** (requête relancée, état perdu) et
  les **fuites de listeners**. `ViewModel` + `LiveData` sensible au cycle de vie
  les corrigent structurellement, et non en se souvenant d'être prudent.
  (c) serait de la sur-ingénierie pour un projet étudiant.
- **Compromis** : un concept de plus à apprendre avant le premier écran, plus la
  dépendance `androidx.lifecycle`. L'option (a) démarre plus vite mais fait
  réécrire le même code de nettoyage huit fois.
- **Statut** : approuvée le 2026-11-30.

## D2 — compileSdk / targetSdk / minSdk

- **Options** : (a) utiliser `android-37.0`, déjà installé ; (b) télécharger
  l'API 36 et s'aligner strictement sur le cahier des charges.
- **Choix** : **compileSdk 37, targetSdk 36, minSdk 26.**
- **Raisonnement** : seul `android-37.0` est installé, et le SDK ne dispose pas
  de `cmdline-tools`, donc aucune plateforme ne peut être installée depuis le
  terminal. `targetSdk` n'est qu'une déclaration de manifeste et ne nécessite
  aucun téléchargement : on respecte donc la promesse « API 36 » du cahier des
  charges sans étape manuelle. API 37 est exactement le maximum documenté
  d'AGP 9.5.
- **Compromis** : `compileSdk` est 37 et non 36. Pour s'aligner, installer
  l'API 36 via le SDK Manager et changer une ligne de `app/build.gradle.kts`.
- **Statut** : approuvée le 2026-11-30, amendée le même jour (voir ci-dessus :
  l'option (b) avait été approuvée, puis écartée faute de `cmdline-tools`).

## D3 — Types de retour des repositories

- **Options** : (a) exposer les types Firebase (`Task<T>`, `Query`) jusqu'à
  l'Activity ; (b) `LiveData<Resource<T>>` en lecture et `Task<Void>` en
  écriture ; (c) une interface de callback par repository.
- **Choix** : **(b)**, avec une petite classe `Resource<T>` portant
  `{ LOADING | SUCCESS | ERROR }` + données + message.
- **Raisonnement** : les états chargement / vide / succès / erreur sont exigés.
  Sans `Resource`, cela devient trois booléens dispersés par écran plus une
  chaîne d'erreur nullable, et les états se désynchronisent.
- **Compromis** : une classe de plus. En échange, tous les écrans traitent
  l'état de façon identique.
- **Statut** : approuvée le 2026-11-30.

## D4 — Stratégie de branches Git

- **Choix** : `main` toujours compilable ; une branche `feature/*` par
  milestone, créée **au démarrage** de ce milestone, fusionnée avec
  `git merge --no-ff` puis supprimée.
- **Raisonnement** : `--no-ff` garde un commit de fusion visible par
  fonctionnalité, donc `git log --graph` raconte l'histoire du projet — utile à
  la soutenance. Les branches créées à la demande font que `git branch` reflète
  toujours la réalité.
- **Compromis** : historique un peu plus chargé qu'avec des fusions
  fast-forward.
- **Statut** : approuvée le 2026-11-30. Détails dans `GIT_WORKFLOW.md`.

## D5 — Dépôt distant

- **Choix** : GitHub, dépôt **privé**, créé avec `gh` **après** le premier
  commit local.
- **Raisonnement** : voir `git remote add` et `push -u` avec du contenu réel
  plutôt qu'un dépôt vide ; un dépôt privé évite les questions de publication
  de travaux notés. On pourra le rendre public à la soutenance.
- **Statut** : approuvée le 2026-11-30.

## D6 — `google-services.json` : committé ou ignoré ?

- **Options** : (a) le committer ; (b) l'ignorer et documenter sa régénération.
- **Choix** : **(b) ignoré.**
- **Raisonnement** : ce n'est pas un secret au sens d'un mot de passe — il est
  embarqué dans l'APK et la vraie protection reste les security rules. Mais il
  identifie **votre** projet Firebase, et le committer dans un dépôt qui peut
  devenir public invite des inconnus à consommer votre quota gratuit. L'ignorer
  force aussi à documenter correctement la configuration Firebase.
- **Compromis** : un `git clone` neuf ne compile pas avant d'avoir retéléchargé
  le fichier depuis la console Firebase. À documenter dans `ARCHITECTURE.md`.
- **Statut** : approuvée le 2026-11-30.

## D7 — Où stocker les numéros de téléphone

- **Problème** : les security rules Firestore autorisent la lecture **par
  document, pas par champ**. L'exigence « le téléphone n'est visible qu'après
  réservation » est donc **impossible à imposer** si `telephone` se trouve dans
  `users/{uid}` à côté de `nom` et `ville`, comme le propose le cahier des
  charges.
- **Options** : (a) garder la structure du cahier des charges et masquer le
  champ dans l'interface ; (b) copier le téléphone dans la réservation au
  moment de réserver ; (c) document public + sous-document privé.
- **Choix** : **chaque partie copie son propre numéro dans un document dont les
  lecteurs sont déjà les bonnes personnes.**
  - `users/{uid}/prive/contact.telephone` — copie maître, propriétaire seul.
  - `trajets/{id}/prive/contact.telephoneConducteur` — écrit par le
    **conducteur** à la publication ; lisible par qui possède une réservation.
  - `reservations/{...}.telephonePassager` — écrit par le **passager** à la
    réservation ; lisible par ce passager et le conducteur du trajet.
- **Raisonnement** : l'option (a) n'est pas de la sécurité, n'importe quel
  étudiant lit le document complet avec le SDK. L'option (b) telle quelle est
  **irréalisable** : c'est le passager qui crée la réservation, il devrait donc
  **écrire** le numéro du conducteur alors qu'il n'a pas le droit de le **lire**
  — pour copier une valeur il faut d'abord pouvoir la lire. Faire copier à
  chacun son propre numéro supprime la boucle, et couvre F10 dans les **deux**
  sens (le conducteur doit aussi appeler ses passagers).
- **Compromis** : le numéro est stocké en plusieurs endroits. Modifier son
  numéro dans `ProfilActivity` laisse les copies des trajets déjà publiés
  périmées. La copie maître reste `users/{uid}/prive/contact` et un conducteur
  peut légitimement rafraîchir ses propres trajets actifs — travail à planifier,
  pas gratuit.
- **Statut** : approuvée le 2026-11-30. Écart documenté par rapport au modèle de
  données du cahier des charges ; les noms de champs sont inchangés.

## D8 — Identifiant déterministe des réservations

- **Choix** : `reservations/{trajetId}_{passagerId}` au lieu d'un identifiant
  auto-généré.
- **Raisonnement** : les security rules **ne savent pas exécuter de requête** ;
  elles ne peuvent que vérifier un chemin exact avec `exists()` / `get()`. Sans
  identifiant déterministe, la règle qui protège le téléphone du conducteur est
  inexprimable. Effet de bord gratuit : une double réservation par le même
  passager devient structurellement impossible (collision d'identifiant).
- **Compromis** : un passager ne peut réserver qu'une place par trajet — ce qui
  correspond à F6 (« réserver **une** place »).
- **Statut** : approuvée le 2026-11-30.

## D9 — Annulation d'un trajet avec réservations confirmées (F9)

- **Options** : (a) trajet `annulé`, réservations inchangées ; (b) cascade
  atomique ; (c) interdire l'annulation s'il existe des réservations.
- **Choix** : **(b)** — trajet vers `annulé` et toutes ses réservations
  `confirmée` vers `annulée`, dans un seul `WriteBatch`.
- **Raisonnement** : une seule source de vérité, les passagers voient l'état
  réel dans « Mes réservations », et le batch est atomique donc jamais
  à moitié appliqué.
- **Compromis** : `annulée` signifie alors à la fois « le passager a annulé » et
  « le conducteur a annulé le trajet ». Si l'interface doit les distinguer, il
  faudra une valeur supplémentaire.
- **Statut** : approuvée le 2026-11-30.

## D10 — Modification d'un trajet

- **Choix** : **pas de modification dans le MVP.** Le conducteur annule et
  republie.
- **Raisonnement** : la table des acteurs du cahier des charges mentionne
  « modifier », mais la modification **ne fait pas partie des dix
  fonctionnalités MVP** (F3 publie, F9 annule). Conséquence très utile : la
  seule mise à jour qu'un conducteur peut faire sur un trajet est de passer
  `statut` à `annulé`, ce qui rend les security rules nettement plus strictes.
- **Compromis** : une faute de frappe dans le point de rencontre oblige à
  annuler les réservations existantes.
- **Statut** : approuvée le 2026-11-30.

## D11 — Qui termine un trajet ?

- **Problème** : sans serveur ni tâche planifiée, rien ne peut faire passer un
  trajet à `terminé` quand son heure de départ est dépassée.
- **Options** : (a) dériver de la date ; (b) le conducteur marque le trajet
  terminé ; (c) écriture paresseuse par le premier client qui lit le trajet.
- **Choix** : **(a) dérivé de `dateHeure`, jamais stocké.** Les recherches
  filtrent `statut == "actif"` **ET** `dateHeure > maintenant` ; l'interface
  affiche « terminé » comme libellé calculé.
- **Raisonnement** : (c) obligerait les rules à laisser n'importe qui écrire
  dans le trajet d'autrui — exactement le trou qu'on veut fermer. (b) dépend de
  la mémoire du conducteur, donc le filtre de date reste nécessaire de toute
  façon : on se retrouverait avec les deux mécanismes.
- **Compromis** : le champ stocké ne contient donc que `actif` ou `annulé` —
  écart documenté par rapport aux trois valeurs du cahier des charges, la
  troisième étant calculée. Nécessite un index composite Firestore.
- **Statut** : approuvée le 2026-11-30.

## D12 — Configuration du projet Firebase

- **Projet** : `covoitfsm` (identifiant permanent).
- **Google Analytics** : **désactivé**. Il ajoute des SDK et des obligations de
  consentement dont un MVP n'a aucun besoin, et l'activer imposait d'accepter
  en plus les conditions Google Analytics.
- **Cloud Firestore, édition Standard** : l'édition Enterprise est payante et
  n'apporte rien ici.
- **Emplacement : `europe-west8` (Milan)** — **permanent, non modifiable**.
  C'est la région Firestore la plus proche de la Tunisie (Tunis–Milan environ
  600 km, contre environ 1 600 km pour la Belgique). L'écart réel se compte en
  dizaines de millisecondes : le choix est défendable, pas décisif.
- **Règles de départ : mode production** (`allow read, write: if false`).
  Le mode test ouvrirait la base à tout le monde pendant 30 jours. Les vraies
  règles arrivent au Milestone 10 ; d'ici là, tout est refusé, ce qui est la
  bonne valeur par défaut.
- **Sauvegardes planifiées** : non activées, elles exigent le plan payant
  Blaze. Le projet reste sur le plan gratuit Spark.
- **Authentification** : fournisseur `Email/Password` activé. Le lien par email
  sans mot de passe reste désactivé : F1 demande email **et** mot de passe.

**Conséquence utile pour tester** : avec des règles en mode production, une
lecture depuis l'application doit renvoyer `PERMISSION_DENIED`. C'est le
résultat **attendu** et il prouve trois choses d'un coup — la requête est
partie, elle a trouvé le bon projet, et les règles sont appliquées. Une erreur
`UNAVAILABLE` signifierait au contraire un problème de réseau ou de
configuration.

**Statut** : appliquée le 2026-11-30.

## D13 — Deux types de résultat : `Reponse` et `Resource`

- **Problème** : `Resource<T>` vit dans `ui.common` et transporte un
  identifiant `R.string`, donc un choix d'affichage. Si `DocumentLiveData`
  l'utilisait, la couche **données** dépendrait de la couche **interface** —
  l'inverse exact du sens des dépendances de `ARCHITECTURE.md`.
- **Options** : (a) déplacer `Resource` dans un package neutre ; (b) laisser la
  couche données renvoyer un type à elle, traduit par le ViewModel.
- **Choix** : **(b)**. `data.firestore.Reponse<T>` est neutre — données,
  absence, ou exception brute. Le ViewModel le traduit en `Resource<T>`.
- **Raisonnement** : un repository n'a pas à décider quel texte français
  l'utilisateur verra. L'option (a) aurait mis une classe portant des
  `R.string` dans un package neutre, ce qui déplace le problème sans le régler.
- **Compromis** : deux types au lieu d'un, et une conversion à écrire dans
  chaque ViewModel. En échange, la règle de dépendance tient vraiment.
- **Statut** : appliquée le 2026-12-05.

## D14 — `TraducteurErreur`, un seul endroit qui connaît les exceptions Firebase

- **Choix** : extraire la traduction exception Firebase → message français dans
  `ui.common.TraducteurErreur`, utilisée par tous les ViewModels.
- **Raisonnement** : `ProfilViewModel` avait besoin des mêmes traductions que
  `AuthViewModel`. Dupliquer garantissait qu'un jour les deux écrans diraient
  des choses différentes pour la même panne.
- **Compromis assumé** : cette classe importe des types Firebase alors qu'elle
  est dans `ui`. La règle « l'UI ignore Firebase » vise les **Activities** ;
  choisir un message est une décision d'interface, et concentrer cette
  connaissance dans un fichier vaut mieux que l'éparpiller.
- **Statut** : appliquée le 2026-12-05.

## D15 — Bornes de validation dupliquées entre client et règles

- **Constat** : `Validation.NOM_MIN/NOM_MAX` (3 et 60) répètent les bornes
  écrites dans `firestore.rules`. C'est une duplication réelle, et rien ne
  l'empêche de diverger.
- **Choix** : l'assumer et la documenter des deux côtés plutôt que de
  supprimer l'une des deux.
- **Raisonnement** : les deux contrôles ont des rôles différents (D7, section
  « validation vs règles »). Supprimer le contrôle client donnerait un refus
  serveur incompréhensible ; supprimer la règle rendrait la limite
  contournable. Les garder alignés est une servitude, pas un défaut de
  conception.
- **Statut** : appliquée le 2026-12-05.

## D16 — Les règles se testent sur l'émulateur local, pas en production

- **Problème** : en production, un refus se résume à « Missing or insufficient
  permissions ». Aucune ligne, aucune cause. Isoler la condition fautive
  supposait de déployer des règles affaiblies sur la base réelle.
- **Choix** : **Firebase Local Emulator Suite** (`firebase emulators:start
  --only firestore`), avec une suite de tests en Python dans `tests/regles/`.
- **Raisonnement** : l'émulateur fait tourner le vrai moteur de règles et
  donne la ligne ET la cause. Le défaut qui bloquait toute réservation a été
  trouvé en une exécution :
  `evaluation error at L240:22 for 'get', Null value error`. Affaiblir des
  règles en production pour déboguer plus vite est exactement le raccourci à
  ne pas prendre.
- **Compromis** : le CLI Firebase exige un JDK **21 ou plus**, alors que
  `JAVA_HOME` pointe ici sur un JDK 17. Il faut le forcer pour cette commande
  (voir `tests/regles/README.md`).
- **Statut** : appliquée le 2026-12-06.

## D17 — Deux défauts de règles trouvés grâce à l'émulateur

**a) Lire un document absent fait ÉCHOUER la règle, pas renvoyer false.**
La règle de lecture faisait `resource.data.passagerId`. Sur un document
inexistant, `resource` vaut null et l'expression lève une erreur : la lecture
est refusée. Or la transaction de réservation LIT la réservation avant de la
créer — donc toute première réservation était refusée. Le cas « absent » est
désormais traité à part, et n'est autorisé que sur un identifiant se terminant
par l'uid de l'appelant, pour qu'on ne puisse pas sonder les réservations
d'autrui.

**b) Une place pouvait être décomptée plusieurs fois.**
La règle du trajet exigeait « une réservation confirmée existe après le
commit » — vrai aussi pour quelqu'un qui en avait déjà une. Un passager ayant
réservé une fois pouvait donc décrémenter les places autant qu'il voulait.
La règle exige maintenant une **transition** : pas de réservation avant et
confirmée après pour décompter, confirmée avant et annulée après pour rendre.
`exists()` est obligatoire avant `get()`, pour la même raison qu'en (a).

- **Statut** : corrigés et vérifiés le 2026-12-06, 9 cas sur 9.

## D18 — Ce que la cascade d'annulation ne peut pas garantir (D9 à l'épreuve)

- **Problème** : D9 a tranché pour une cascade atomique. En l'implémentant, deux
  limites sont apparues, et aucune n'est contournable sans serveur.
- **Limite 1 — les règles ne peuvent pas EXIGER la cascade.** Une règle de
  sécurité ne sait pas énumérer une collection. Elle peut donc interdire au
  conducteur d'annuler une réservation isolément (c'est fait : la règle exige
  via `getAfter()` que le trajet devienne `annulé` dans le même commit), mais
  rien n'empêche d'annuler le trajet en laissant des réservations
  `confirmée`. La cascade est une garantie **du client**, pas des règles.
- **Limite 2 — la requête n'est pas dans le lot.** Un `WriteBatch` est atomique
  pour ses écritures, mais la liste des réservations à annuler vient d'une
  requête exécutée **avant** le commit. Un passager qui réserve entre les deux
  garde une réservation confirmée sur un trajet annulé.
- **Pourquoi pas une transaction** : une transaction Firestore ne lit que des
  documents **désignés par référence**, jamais une requête. Elle ne peut donc
  pas exprimer cette opération du tout. Ce n'est pas un compromis de confort,
  c'est une impossibilité.
- **Conséquences assumées** : l'annulation est **idempotente**, donc la relancer
  rattrape une réservation arrivée en retard. Et l'interface ne fait pas
  confiance aux deux statuts séparément : dans « Mes réservations », un trajet
  `annulé` prime sur une réservation restée `confirmée`, sinon le passager irait
  attendre un trajet qui n'aura pas lieu.
- **Statut** : appliquée et testée le 2026-12-06. Le test
  `tests/regles/annulation_conducteur.py` **affirme la limite** au lieu de la
  passer sous silence.

## D19 — « Les règles ne sont pas des filtres » : une requête doit filtrer sur le champ qui l'autorise

- **Problème** : la liste des passagers d'un trajet était refusée alors que la
  lecture du même document, un par un, passait. L'émulateur a nommé la cause :
  `Property passagerId is undefined on object. for 'list'`.
- **Cause** : sur la lecture d'un **seul** document, `resource.data` est le
  document réel. Sur une **requête**, Firestore ne lit pas les documents pour
  décider : il évalue la règle contre les **contraintes de la requête**.
  `resource.data` ne contient donc que les champs filtrés, et lire tout autre
  champ ne renvoie pas `false` — cela lève une erreur d'évaluation, qui refuse
  la requête **entière**.
- **Choix** : deux mesures, indissociables.
  1. Dans les règles, `resource.data.get(champ, '')` et jamais `.champ`, pour
     qu'un champ non contraint vaille `''` au lieu de faire exploser la règle.
  2. Côté client, **toute requête filtre sur le champ qui l'autorise** :
     `passagerId` pour « Mes réservations », `conducteurId` pour la liste des
     passagers. Ce filtre n'est pas une commodité, c'est une condition de
     validité.
- **Compromis** : la requête des passagers porte trois égalités
  (`conducteurId`, `trajetId`, `statut`) là où deux auraient suffi
  fonctionnellement, et exige donc son index composite. Le code le dit
  explicitement, sans quoi quelqu'un retirerait un jour le filtre « inutile »
  et casserait l'écran.
- **À noter** : ce filtre n'affaiblit rien. Un étudiant qui interroge avec
  `conducteurId == son propre uid` obtient une réponse **autorisée mais vide**.
  Autorisé ne veut pas dire qu'il voit quelque chose.
- **Statut** : appliquée le 2026-12-06, et vérifiée dans les deux sens (requête
  sans le filtre → refusée ; requête d'un inconnu se déclarant conducteur →
  refusée).

## D20 — Le trajet d'une réservation : écouté, pas recopié

- **Problème** : une réservation ne porte que `trajetId`. « Mes réservations »
  a besoin des villes et de l'heure de départ, qui vivent dans le trajet.
- **Options** : (a) recopier un résumé du trajet dans la réservation, comme on
  l'a fait pour `conducteurId` ; (b) écouter chaque trajet et recombiner dans le
  ViewModel avec un `MediatorLiveData`.
- **Choix** : **(b)**.
- **Raisonnement** : les deux cas ressemblants sont en fait opposés.
  `conducteurId` **ne change jamais**, donc le recopier est sans risque — et
  nécessaire, puisque les règles ne savent pas requêter (voir D19). L'état d'un
  trajet, lui, **change** : et le seul état que cet écran doit absolument
  montrer juste est « ce trajet a été annulé ». Une copie figée afficherait
  précisément l'information périmée que l'utilisateur a besoin de voir changer.
- **Compromis** : un listener Firestore par trajet distinct. Acceptable pour les
  réservations d'un seul étudiant, à revoir pour une liste de grande taille. Les
  sources sont **retirées** quand elles ne servent plus, et le
  `MediatorLiveData` n'écoute que lorsqu'il est lui-même observé : les listeners
  s'arrêtent donc quand l'écran passe en arrière-plan.
- **Statut** : appliquée le 2026-12-06. Même schéma réutilisé pour les noms des
  passagers, qui vivent dans `users/{uid}` et non dans la réservation.

---

## D21 — Le numéro du conducteur : réservation **confirmée**, pas « réservation »

- **Problème** : la règle de lecture de `trajets/{id}/prive/contact` demandait
  seulement `exists(reservations/{trajetId}_{uid})`. Or annuler **ne supprime
  pas** la réservation : la suppression est interdite et l'identifiant est
  déterministe (D8), donc le document reste, avec le statut `annulée`. Un
  passager ayant annulé gardait ainsi le droit de lire le numéro du conducteur.
  L'écran, lui, le cachait déjà.
- **Options** : (a) garder `exists()` et documenter la limite, l'interface
  filtrant seule sur `confirmée` ; (b) exiger le statut dans la règle, ce qui
  impose un `get()` en plus de l'`exists()`.
- **Choix** : **(b)**, en réutilisant `jeReservaisDeja()` — déjà écrite et
  éprouvée pour le décrément des places.
- **Raisonnement** : « le numéro n'est visible qu'après réservation » est l'un
  des deux points techniques non négociables du module. Un filtre d'interface
  n'est pas une protection : le SDK Firebase est une bibliothèque publique, et
  une vingtaine de lignes suffisent pour lire le document sans passer par
  l'application. Si la règle autorise, le numéro est accessible — que l'écran
  l'affiche ou non. La même logique que pour `Validation` : l'écran est un
  confort, la règle est la sécurité.
- **Compromis** : un accès documentaire de plus dans la règle (`get` après
  `exists`). Le plafond est de 10 accès pour une lecture de document : on en
  utilise 2. Et l'ordre compte — `exists()` d'abord, car un `get()` sur un
  document absent **lève une erreur** au lieu de renvoyer `false`.
- **Statut** : appliquée le 2026-12-06, vérifiée sur l'émulateur par
  `tests/regles/contact_telephone.py` (7 cas sur 7). Le cas « passager après
  annulation » renvoyait 200 avant ce changement, 403 après : c'est lui qui
  prouve que la règle déployée est bien la nouvelle.

---

## D22 — Le contact d'un trajet doit appartenir à ce trajet

- **Problème** : trouvé à la relecture du Milestone 10. La règle
  `create, update` de `trajets/{id}/prive/contact` demandait seulement que
  l'auteur se déclare **lui-même** `conducteurId`. Elle ne demandait jamais
  qu'il soit le conducteur de **CE** trajet. N'importe quel étudiant connecté
  pouvait donc écraser le téléphone de n'importe quel trajet par le sien — et
  un passager l'aurait appelé. L'écran n'y voyait rien : il affiche ce
  document.
- **Options** : (a) un `get()` sur le trajet parent ; (b) un `getAfter()` sur le
  trajet parent ; (c) ne rien faire, en comptant sur le fait qu'un identifiant
  de trajet est difficile à deviner.
- **Choix** : **(b)**.
- **Raisonnement** : (a) est **impossible**, et c'est tout l'intérêt du cas. À
  la publication, le trajet et son contact s'écrivent dans le **même lot**, et
  chaque écriture d'un lot est évaluée contre l'état d'**avant** : un `get()`
  ne verrait pas encore le trajet et refuserait toute publication. `getAfter()`
  lit l'état d'après le commit, donc les deux écritures se valident ensemble —
  le même outil que pour lier une réservation au décrément des places (D9).
  (c) n'est pas une protection : la recherche renvoie les trajets à tout
  étudiant connecté, identifiants compris.
- **Compromis** : un accès documentaire de plus (plafond de 10 pour l'écriture
  d'un document : on en utilise 1). Effet de bord **voulu** : on ne peut plus
  déposer un contact orphelin en embuscade sur un identifiant de trajet
  inexistant, puisque `getAfter()` ne rend rien et que la règle échoue.
- **Statut** : appliquée le 2026-12-06, prouvée par
  `tests/regles/contact_ecriture.py` — 5 cas, dont le trou lui-même, qui
  renvoyait **200** avant et **403** après, et la publication en un lot, qui
  devait continuer à passer. **Pas encore déployée** : voir `PROGRESS.md`.

---

## Défauts adoptés sans décision formelle

Points mineurs, tranchés par défaut raisonnable et documentés ici.

| Point | Défaut retenu | Base |
|---|---|---|
| Réserver son propre trajet | Interdit (rules + bouton masqué) | hypothèse |
| Plusieurs places pour un passager | Non, une seule | F6 « réserver une place » |
| Vérification de l'adresse email | Hors MVP | O6 est une option du cahier des charges |
| Statuts de réservation | `confirmée` / `annulée` uniquement | modèle de données |
| Liste des villes | `Spinner` alimenté par une `string-array`, pas de saisie libre | Firestore filtre sur égalité exacte : « sousse » et « Sousse » ne renverraient rien |
| Hors connexion | Le cache Firestore sert les **lectures** ; une **transaction échoue** sans réseau, donc réserver affiche une erreur explicite en français | sémantique des transactions Firestore |
| Icône de lancement | Icône système par défaut pour l'instant, à soigner au Milestone 11 | choix de périmètre |
