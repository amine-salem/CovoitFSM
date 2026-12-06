"""Deux passagers, UNE seule place, la meme lecture : un seul peut gagner.

Une transaction Firestore est un controle de concurrence OPTIMISTE : elle
retient la version de chaque document lu et ne valide que si cette version n'a
pas bouge. On reproduit exactement ce mecanisme avec la precondition
updateTime, ce qui rend le scenario deterministe au lieu de dependre du
hasard d'un vrai parallelisme.

Les deux passagers lisent la meme version V1 (une place restante). A commite
en premier. B commite ensuite AVEC LA MEME VERSION V1, comme le ferait une
transaction partie de cette lecture. Son commit doit etre refuse.

Tourne contre l'emulateur local : la production n'est pas touchee.
"""
import json
import sys

import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from essai_regles import CONDUCTEUR, DOCS, PID, TRAJET, appel, i, jeton, s

A, B = "passager-a", "passager-b"
NOM = f"projects/{PID}/databases/(default)/documents"


def preparer():
    appel("PATCH", f"{DOCS}/trajets/{TRAJET}", {"fields": {
        "conducteurId": s(CONDUCTEUR), "villeDepart": s("Monastir"),
        "villeArrivee": s("Tunis"),
        "dateHeure": {"timestampValue": "2027-06-01T08:00:00Z"},
        "placesTotal": i(2), "placesRestantes": i(1),
        "prixParPlace": {"doubleValue": 18}, "pointRencontre": s("FSM"),
        "statut": s("actif")}}, "owner")
    for uid in (A, B):
        appel("DELETE", f"{DOCS}/reservations/{TRAJET}_{uid}", None, "owner")
        appel("PATCH", f"{DOCS}/users/{uid}/prive/contact",
              {"fields": {"telephone": s("55443322")}}, "owner")


def lire():
    code, body = appel("GET", f"{DOCS}/trajets/{TRAJET}", None, "owner")
    d = json.loads(body)
    return int(d["fields"]["placesRestantes"]["integerValue"]), d["updateTime"]


def reserver(uid, restantes_lues, version_lue):
    """Le commit qu'une transaction partie de cette lecture enverrait."""
    writes = [
        {"update": {"name": f"{NOM}/reservations/{TRAJET}_{uid}",
                    "fields": {"trajetId": s(TRAJET), "passagerId": s(uid),
                               # Depuis le Milestone 8, la regle de creation
                               # exige ce champ, recopie du trajet.
                               "conducteurId": s(CONDUCTEUR),
                               "statut": s("confirm\u00e9e"),
                               "dateReservation": {"timestampValue": "2026-12-06T12:00:00Z"},
                               "telephonePassager": s("55443322")}},
         "currentDocument": {"exists": False}},
        {"update": {"name": f"{NOM}/trajets/{TRAJET}",
                    "fields": {"placesRestantes": i(restantes_lues - 1)}},
         "updateMask": {"fieldPaths": ["placesRestantes"]},
         # LE point du test : « n'applique ceci que si le trajet est toujours
         # dans la version que j'ai lue ».
         "currentDocument": {"updateTime": version_lue}},
    ]
    code, body = appel("POST", f"{DOCS}:commit", {"writes": writes}, jeton(uid))
    statut = json.loads(body).get("error", {}).get("status", "") if code != 200 else "REUSSI"
    return code, statut


preparer()
restantes, version = lire()
print(f"Les deux passagers lisent le meme etat : {restantes} place, version {version[-10:]}\n")

cA, sA = reserver(A, restantes, version)
print(f"  passager-a commite en premier      -> HTTP {cA} {sA}")

cB, sB = reserver(B, restantes, version)   # meme version lue : lecture perimee
print(f"  passager-b commite avec la meme     -> HTTP {cB} {sB}")

restantes_fin, _ = lire()
confirmees = 0
for uid in (A, B):
    c, b = appel("GET", f"{DOCS}/reservations/{TRAJET}_{uid}", None, "owner")
    if c == 200 and json.loads(b)["fields"]["statut"]["stringValue"] == "confirm\u00e9e":
        confirmees += 1

print(f"\n  places restantes au final : {restantes_fin}")
print(f"  reservations confirmees   : {confirmees}")

ok = cA == 200 and cB != 200 and restantes_fin == 0 and confirmees == 1
if ok:
    verdict = ("PAS DE SURRESERVATION : une place, un seul gagnant, "
               "le second refuse sur version perimee.")
elif cA != 200:
    # Distinguer ce cas est essentiel. Quatre harnais de test ont deja deforme
    # leurs entrees dans ce projet : un PREMIER commit refuse veut dire que le
    # scenario n'a pas eu lieu, PAS que la surreservation est possible.
    # Confondre les deux envoie chercher un bug qui n'existe pas.
    verdict = (f"TEST NON CONCLUANT : le premier commit a ete refuse "
               f"(HTTP {cA} {sA}). Le scenario n'a pas eu lieu -- verifier le "
               f"harnais avant d'accuser les regles.")
elif confirmees > 1:
    verdict = "PROBLEME : surreservation possible !"
else:
    verdict = (f"PROBLEME : etat final inattendu ({restantes_fin} place(s), "
               f"{confirmees} confirmee(s)).")
print()
print("==> " + verdict)
sys.exit(0 if ok else 1)
