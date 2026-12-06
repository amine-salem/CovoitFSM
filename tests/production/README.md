# Un second client pour le projet réel

Ces scripts parlent à la **vraie** base Firestore, pas à l'émulateur. Ils
existent pour une raison précise : les tests multi-utilisateurs du Milestone 10
demandent deux utilisateurs en même temps, or cette machine n'a **qu'un
émulateur Android**, et la session qui y est connectée appartient à un compte
dont le mot de passe n'est pas noté.

Le second utilisateur est donc un script. Il se connecte pour de vrai, obtient
un vrai jeton, et **les règles de sécurité s'appliquent à lui exactement comme
à l'application**. Rien ici ne contourne quoi que ce soit : il n'y a aucun
compte de service et aucun SDK admin, seulement un utilisateur ordinaire qui
fait ce qu'un utilisateur ordinaire peut faire.

Deux choses que ce dispositif prouve et qu'aucun écran ne peut prouver :

- les règles **en production**, et pas seulement sur l'émulateur ;
- la **propagation temps réel** sur un seul appareil : l'écriture arrive
  d'ailleurs pendant que l'écran reste ouvert.

## Secrets

- La **clé API** est lue dans `app/google-services.json` à l'exécution. Ce
  fichier est déjà ignoré par Git.
- Les **mots de passe** viennent de `tests/comptes.local.md`, ignoré par Git
  (`*.local.md`), au même titre que `local.properties`.
- Donc **aucun secret n'est écrit dans ces scripts**, et ils peuvent être
  commités. C'est volontaire : ce sont des outils de vérification qui doivent
  survivre au milestone.

## Les scripts

```powershell
python tests\production\preparer_comptes.py
python tests\production\scenario_cascade.py reserver "Portail M10 A"
python tests\production\scenario_cascade.py verifier "Portail M10 A"
python tests\production\scenario_contact.py publier
python tests\production\scenario_contact.py prouver
```

- **`client_production.py`** — la couche commune : authentification REST,
  lecture, `commit`, et des aides pour construire des documents Firestore.
  N'est pas exécutable seul.
- **`preparer_comptes.py`** — crée (ou reconnecte) les deux comptes de test et
  réécrit leurs documents de profil. Idempotent.
- **`scenario_cascade.py`** — joue le passager pendant que l'écran joue le
  conducteur, pour la **cascade d'annulation avec un passager** (F9) : le
  chemin `WriteBatch` que les règles ne peuvent pas garantir (D18) et qui
  n'avait jamais tourné avec une réservation à annuler.
- **`scenario_contact.py`** — publie un trajet jetable puis prouve **D7 puis
  D21 en production** : téléphone refusé avant réservation, lisible avec une
  réservation confirmée, refusé de nouveau après annulation.

## Pourquoi un trajet jetable

Une annulation est **irréversible** : les règles refusent `annulée` →
`confirmée` et l'identifiant d'une réservation est déterministe (D8). Rejouer
« contact après annulation » sur une vraie réservation la détruirait pour de
bon. Chaque scénario publie donc son propre trajet, reconnaissable à son point
de rencontre (`Portail M10 A`, `Portail M10 B`).

## Ce qu'ils laissent dans la base

Des trajets annulés et des réservations annulées, que les règles interdisent de
supprimer. C'est assumé : ils font l'historique, et ils servent d'exemples
d'état « Annulé » dans « Mes trajets » et « Mes réservations ».
