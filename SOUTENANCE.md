# Soutenance — la logistique

À garder ouvert sur un second écran ou un téléphone. Ce document ne contient
aucune explication : les explications sont dans `COMPRENDRE.md`, le récit est
dans les slides. Ici, seulement **quoi cliquer, dans quel ordre, et ce qu'il ne
faut pas toucher**.

---

## 0. Avant d'entrer dans la salle

| | À faire | Pourquoi |
|---|---|---|
| ☐ | **Déployer les règles** (ci-dessous) | la correction D22 n'est pas en production |
| ☐ | Émulateur démarré, application installée, **réseau actif** | une transaction échoue hors connexion |
| ☐ | **Publier le trajet B** depuis l'application (voir §1) | il faut un trajet à trouver dans la recherche |
| ☐ | `tests/comptes.local.md` ouvert | les mots de passe des deux comptes |
| ☐ | Un terminal ouvert dans `C:\Projects\CovoitFSM` | pour le second client, au §3 |
| ☐ | **La vidéo de secours accessible** | prévue par le §9 du cahier des charges |
| ☐ | Le parcours **joué en entier une fois** | c'est ce qui évite l'écran vide devant l'enseignante |

### Le déploiement des règles — à faire en premier

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot"
```

```powershell
firebase deploy --only firestore:rules
```

Puis la **preuve**, parce que le message de la CLI n'en est pas une :

```powershell
python tests\production\scenario_contact.py attaque
```

Attendu : **`403 -> 403`**. Si c'est `200`, les règles ne sont pas déployées et
le trou de D22 est toujours ouvert en production.

### Le compte « amine » — à régler avant, pas pendant

La session actuellement connectée sur l'émulateur est le compte dont le profil
s'appelle **« amine »**, et **son mot de passe n'est pas noté**. Or la
démonstration a besoin de se déconnecter pour montrer F1 et pour changer
d'utilisateur.

**Avant la soutenance** : réinitialise son mot de passe depuis la console
Firebase (Authentication → l'utilisateur → Reset password), ou accepte de
perdre l'accès à ce compte. Ses trajets restent en base et restent visibles
dans la recherche dans les deux cas — c'est seulement la connexion qui serait
perdue.

Toute la démonstration se joue avec **`m10.conducteur@fsm.tn`** et
**`m10.passager@fsm.tn`**, dont les mots de passe sont notés.

---

## 1. Les deux trajets de la démonstration

| | Point de rencontre | Rôle |
|---|---|---|
| **A** | `Portail FSM A` | publié **en direct** au §2 ; sert au temps réel (§3) et à l'annulation en cascade (§6) |
| **B** | `Portail FSM B` | publié **avant** la soutenance ; sert à la réservation faite à la main (§4) |

Les deux : **Monastir → Sousse**, une date en **2027** (jamais une date proche —
la recherche filtre `dateHeure > maintenant`, donc un trajet du jour peut
disparaître entre la répétition et la soutenance), **3 places**, prix libre.

> **Les trajets sont consommables.** Une réservation annulée ne redevient
> jamais confirmée (D8), et les règles interdisent la suppression. Après une
> répétition complète, **republie A et B** avec des points de rencontre
> différents (`Portail FSM A2`, `B2`) avant la vraie soutenance.

---

## 2. Conducteur — F1, F2, F3, F8

Connecté en **`m10.conducteur@fsm.tn`**.

1. **L'écran de connexion** — « F1 : inscription et connexion par email et mot
   de passe, Firebase Authentication. » Se connecter.
2. **Profil** (F2) — nom, ville, téléphone. Dire : « le téléphone est ici pour
   son propriétaire seul ; il ne vit pas dans le profil public. »
3. **Publier un trajet** (F3) — Monastir → Sousse, date en 2027, 3 places,
   prix, point de rencontre **`Portail FSM A`**.
   - Les villes sont des **listes déroulantes**, pas de la saisie libre :
     Firestore filtre sur l'égalité exacte, « sousse » et « Sousse » ne
     renverraient rien.
4. **Mes trajets** (F8) — le trajet apparaît. L'ouvrir.
5. **Rester sur l'écran de détail du trajet A.** Ne pas en sortir : c'est lui
   qui va bouger tout seul.

---

## 3. Le moment temps réel — à ne pas manquer

L'écran du conducteur **reste ouvert** pendant que le second utilisateur
réserve depuis ailleurs. Dans le terminal :

```powershell
python tests\production\scenario_cascade.py reserver "Portail FSM A"
```

Ce que la salle voit, **sans qu'on touche au téléphone** :

- **3 places → 2** ;
- **le passager apparaît** dans la liste des passagers (F9).

Ce qu'il faut dire : « c'est un **second client authentifié** —
l'authentification REST et Firestore REST, sans aucun privilège particulier.
Les règles de sécurité le traitent exactement comme l'application. C'est aussi
la seule façon de montrer le temps réel avec un seul appareil. »

Puis, toujours côté conducteur : **taper la ligne du passager** → le composeur
s'ouvre avec son numéro (F10, moitié conducteur). Dire : « F10 demande
d'appeler le conducteur **ou le passager** — les deux sens fonctionnent, et le
numéro du passager vient de sa propre réservation, que je suis l'un des deux
seuls à pouvoir lire. »

---

## 4. Passager — F4, F5, F6, F10, F7

Se déconnecter, se connecter en **`m10.passager@fsm.tn`**.

6. **Rechercher** (F4) — Monastir → Sousse, la date de 2027. Les deux trajets
   apparaissent. Dire : « les trajets passés et annulés n'apparaissent pas —
   le statut `terminé` n'est pas stocké, il est calculé. »
7. **Ouvrir le trajet B** (F5) — conducteur, places restantes, prix, point de
   rencontre. **Le numéro du conducteur n'est pas là.** Le montrer, c'est le
   moment le plus important de la démonstration.
8. **Réserver** (F6) — **compter les actions à voix haute** : le cahier des
   charges en autorise trois au maximum depuis la recherche.
9. **Le numéro du conducteur apparaît** (F10). Le taper → **le composeur
   téléphonique s'ouvre** avec le numéro pré-rempli. Revenir avec « retour ».
10. **Annuler la réservation** (F7) — la place est rendue, et **le numéro
    disparaît**. Dire : « annuler ne supprime pas la réservation, elle passe au
    statut `annulée` — et la règle exige une réservation **confirmée**, pas une
    réservation. C'est le défaut D21. »

> **Un `PERMISSION_DENIED` apparaît dans le logcat juste après l'annulation, et
> c'est normal** : la règle retire l'accès au contact à l'instant où le statut
> change, alors que l'écouteur Firestore est encore en place. Si quelqu'un
> regarde le logcat, c'est la réponse.

---

## 5. Si on demande une preuve de la sécurité

Deux commandes, toutes les deux rapides, dans le terminal déjà ouvert :

```powershell
python tests\production\scenario_contact.py attaque
```

→ `403 -> 403` : un étudiant connecté ne peut pas écraser le téléphone d'un
trajet qui n'est pas le sien (D22), et le vrai conducteur peut toujours écrire
le sien.

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

→ 32 tests. À ne lancer que si on a le temps : la première exécution est lente.

Les 41 cas de règles ont besoin de l'émulateur Firestore et d'un JDK 21 : **ne
pas les lancer en direct**, les montrer dans `tests/regles/`.

---

## 6. La fin — F9, l'annulation en cascade

Se reconnecter en **`m10.conducteur@fsm.tn`**, ouvrir le trajet **A** (celui
qui a un passager confirmé), et **annuler le trajet**.

```powershell
python tests\production\scenario_cascade.py verifier "Portail FSM A"
```

→ le trajet est `annulé` **et** la réservation du passager avec. Dire : « c'est
le client qui garantit la cascade dans un seul lot d'écritures, pas les règles
— une règle ne sait pas énumérer une collection. C'est une limite assumée et
documentée, pas un oubli. »

---

## 7. Ce qu'il ne faut pas faire

| ⛔ | Pourquoi |
|---|---|
| **Ne pas annuler la réservation confirmée de `test-resa-1`** | les règles refusent le retour de `annulée` à `confirmée` et l'identifiant est déterministe : le même compte ne pourrait plus jamais réserver ce trajet |
| **Ne pas se déconnecter du compte « amine » sans avoir réinitialisé son mot de passe** | il n'est pas noté ; voir §0 |
| **Ne pas rejouer une réservation déjà annulée** | même raison (D8) : republier un trajet neuf à la place |
| **Ne pas couper le réseau pour « montrer le hors connexion »** | le cache sert les lectures, mais une **transaction échoue** : réserver afficherait une erreur |
| **Ne pas lancer `firebase deploy` pendant la démonstration** | il faut forcer `JAVA_HOME` et ça prend du temps |
| **Ne pas improviser une suppression** | les règles interdisent toute suppression ; le refus serait visible |

---

## 8. Plan B

| Panne | Réponse |
|---|---|
| **Pas de réseau** | la **vidéo de secours** — c'est exactement la mesure prévue au §9 du cahier des charges |
| **L'émulateur ne démarre pas** | la vidéo, puis les slides techniques (7, 8, 9) qui ne dépendent pas de la démonstration |
| **Un écran vide ou une erreur** | la dire à voix haute, passer à l'étape suivante, et y revenir après. Ne jamais cliquer trois fois en silence |
| **Le trajet A ou B a disparu de la recherche** | sa date est passée : republier avec une date de 2027 |
| **Une question sans réponse** | « je ne l'ai pas vérifié » est une réponse. `COMPRENDRE.md` §10 et §11 disent déjà ce qui n'est pas prouvé |

---

## 9. Les questions — où est la réponse

Tout est dans **`COMPRENDRE.md`**, dans cet ordre :

| Question | Section |
|---|---|
| « montrez-moi ce qui se passe quand on réserve » | §3 |
| « pourquoi deux classes de résultat ? » | §2 |
| « pourquoi le téléphone n'est pas dans le profil ? » | §5 |
| « comment prouvez-vous qu'on ne surbooke pas ? » | §6a |
| « qu'est-ce qu'une transaction ? » | §12 |
| « pourquoi Java ? pourquoi aucun serveur ? » | §12 |
| « qu'est-ce que vous n'avez pas fait ? » | §10 |
| « un bug que vous avez trouvé vous-même ? » | §12 |
