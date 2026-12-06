# Tests des règles de sécurité

Ces scripts exercent `firestore.rules` contre l'**émulateur Firestore local**.
Aucune donnée de production n'est touchée.

## Lancer l'émulateur

Le CLI Firebase exige un JDK **21 ou plus**. Si `JAVA_HOME` pointe ailleurs,
il faut le forcer pour cette commande :

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot"
firebase emulators:start --only firestore --project covoitfsm
```

## Lancer les tests

```powershell
python tests\regles\suite_regles.py
python tests\regles\annulation_conducteur.py
python tests\regles\course_derniere_place.py
python tests\regles\contact_telephone.py
```

`suite_regles.py` couvre la lecture, la réservation, l'annulation et les abus.
`annulation_conducteur.py` couvre l'annulation d'un trajet par son conducteur
(F9) et l'irréversibilité des statuts.
`course_derniere_place.py` démontre qu'avec une seule place et deux passagers
partis de la même lecture, un seul peut valider.
`contact_telephone.py` couvre **qui peut lire le numéro du conducteur** (F10) :
son dernier cas, « le passager après annulation », est celui qui renvoyait 200
avant la décision **D21**. C'est lui qui dit si les règles chargées par
l'émulateur sont bien les nouvelles.

Les scripts se lancent dans n'importe quel ordre : chacun resème ce dont il a
besoin.

## Pourquoi l'émulateur plutôt que la production

En production, un refus se résume à « Missing or insufficient permissions ».
L'émulateur, lui, donne la ligne et la cause — par exemple
`evaluation error at L240:22 for 'get', Null value error`, qui a permis de
trouver en quelques secondes un défaut cherché en vain pendant longtemps.
