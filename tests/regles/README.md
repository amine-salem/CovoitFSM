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
python tests\regles\course_derniere_place.py
```

`suite_regles.py` couvre la lecture, la réservation, l'annulation et les abus.
`course_derniere_place.py` démontre qu'avec une seule place et deux passagers
partis de la même lecture, un seul peut valider.

## Pourquoi l'émulateur plutôt que la production

En production, un refus se résume à « Missing or insufficient permissions ».
L'émulateur, lui, donne la ligne et la cause — par exemple
`evaluation error at L240:22 for 'get', Null value error`, qui a permis de
trouver en quelques secondes un défaut cherché en vain pendant longtemps.
