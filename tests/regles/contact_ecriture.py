"""WHO MAY WRITE the driver's phone -- trajets/{id}/prive/contact.

Milestone 9 covered who may READ that document. Nobody had checked who may
WRITE it, and the Milestone 10 re-reading found this: the create/update rule
only asks that the writer claims THEMSELVES as conducteurId. It never asks
whether they are the driver of that trip. So any signed-in student could
overwrite any trip's phone with their own number -- and a passenger would then
call it.

The first case below is the hole. Against the old rule it returns 200; the
point of the fix is to make it 403 without breaking the publication batch,
which writes the trip and its contact document together and therefore cannot
look the trip up with get().

Run the emulator first:
  firebase emulators:start --only firestore --project covoitfsm
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from essai_regles import (CONDUCTEUR, DOCS, PASSAGER, PID, TRAJET, appel,
                          commit, i, jeton, s, semer)

AUTRE = "conducteur-2"
TRAJET_NEUF = "trajet-publie-essai"
ORPHELIN = "trajet-qui-n-existe-pas"

total = {"ok": 0, "ko": 0}


def verifier(libelle, attendu, code):
    bon = code == attendu
    total["ok" if bon else "ko"] += 1
    marque = "OK " if bon else "ECHEC"
    print(f"  [{marque}] {libelle:<50} {attendu} -> {code}")


def code_de(reponse):
    """commit() d'essai_regles rend (code, corps) : ne garder que le code.

    Ce detail a deja fait mentir un harnais de ce projet. Une fonction nommee
    plutot qu'un [0] disperse, pour que l'erreur ne se reproduise pas en
    silence.
    """
    return reponse[0]


def doc(chemin):
    return f"projects/{PID}/databases/(default)/documents/{chemin}"


def ecriture_contact(trajet_id, cid, tel="00000000"):
    return {"update": {
        "name": doc(f"trajets/{trajet_id}/prive/contact"),
        "fields": {"conducteurId": s(cid), "telephoneConducteur": s(tel)}}}


def ecriture_trajet(trajet_id, cid):
    return {"update": {"name": doc(f"trajets/{trajet_id}"), "fields": {
        "conducteurId": s(cid), "villeDepart": s("Monastir"),
        "villeArrivee": s("Sousse"),
        "dateHeure": {"timestampValue": "2027-07-01T08:00:00Z"},
        "placesTotal": i(3), "placesRestantes": i(3),
        "prixParPlace": {"doubleValue": 10}, "pointRencontre": s("FSM"),
        "statut": s("actif")}}}


semer()
# Le contact du trajet semé, posé en 'owner' : c'est l'état de départ, pas un
# cas de test.
appel("PATCH", f"{DOCS}/trajets/{TRAJET}/prive/contact", {"fields": {
    "conducteurId": s(CONDUCTEUR), "telephoneConducteur": s("98765432")}}, "owner")
# Un trajet publie d'un essai precedent fausserait le cas "publication".
appel("DELETE", f"{DOCS}/trajets/{TRAJET_NEUF}/prive/contact", None, "owner")
appel("DELETE", f"{DOCS}/trajets/{TRAJET_NEUF}", None, "owner")
appel("DELETE", f"{DOCS}/trajets/{ORPHELIN}/prive/contact", None, "owner")
print("trajet et contact semes")
print("")

print("LE TROU  (403 attendu ; l'ancienne regle rendait 200)")
verifier("un tiers ecrase le telephone du trajet d'autrui", 403,
         code_de(commit([ecriture_contact(TRAJET, PASSAGER)], PASSAGER)))
verifier("... et sur un trajet qui n'existe pas", 403,
         code_de(commit([ecriture_contact(ORPHELIN, PASSAGER)], PASSAGER)))

print("")
print("DEJA REFUSE AVANT  (non-regression)")
verifier("ecrire un contact au nom d'un autre", 403,
         code_de(commit([ecriture_contact(TRAJET, CONDUCTEUR)], PASSAGER)))

print("")
print("DOIT RESTER AUTORISE")
verifier("le conducteur met a jour son propre contact", 200,
         code_de(commit([ecriture_contact(TRAJET, CONDUCTEUR, "98765432")], CONDUCTEUR)))
# Le cas qui rend la correction delicate : dans un WriteBatch, chaque ecriture
# est evaluee contre l'etat AVANT le lot, donc le trajet n'existe pas encore
# quand la regle du contact s'execute. Un get() echouerait ; getAfter() lit
# l'etat d'apres le commit.
verifier("publication : trajet + contact dans un seul lot", 200,
         code_de(commit([ecriture_trajet(TRAJET_NEUF, AUTRE),
                 ecriture_contact(TRAJET_NEUF, AUTRE, "55667788")], AUTRE)))

print("")
print(f"{total['ok']} ok, {total['ko']} echec(s)")
sys.exit(1 if total["ko"] else 0)
