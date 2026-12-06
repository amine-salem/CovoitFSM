"""Contact rules (F10, decisions D7 and D21) against the LOCAL emulator.

The driver's phone lives in trajets/{id}/prive/contact. Who may READ it is the
whole point of F10, and the rule changed at Milestone 9: an exists() on the
reservation is not enough, because cancelling does not delete the reservation
document (D8 forbids deletion) -- it only sets statut to "annulee". The last
case below is the one that used to return 200.

Run the emulator first:
  firebase emulators:start --only firestore --project covoitfsm
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from essai_regles import (ANNULEE, CONDUCTEUR, CONFIRMEE, DOCS, PASSAGER, RESA,
                          appel, jeton, s, semer, semer_resa)

AUTRE = "autre-uid"
CONTACT = f"{DOCS}/trajets/trajet-essai/prive/contact"
TELEPHONE = "98765432"

total = {"ok": 0, "ko": 0}


def verifier(libelle, attendu, code):
    bon = code == attendu
    total["ok" if bon else "ko"] += 1
    marque = "OK " if bon else "ECHEC"
    print(f"  [{marque}] {libelle:<46} {attendu} -> {code}")


def lire(uid=None):
    """GET on the contact document, as uid (or unauthenticated)."""
    return appel("GET", CONTACT, None, jeton(uid) if uid else None)[0]


def sans_reservation():
    appel("DELETE", f"{DOCS}/reservations/{RESA}", None, "owner")


semer()
# Seeded as 'owner', which bypasses the rules entirely -- this is the setup,
# not a test of the write rule (suite_regles.py covers writes).
appel("PATCH", CONTACT, {"fields": {
    "conducteurId": s(CONDUCTEUR), "telephoneConducteur": s(TELEPHONE)}}, "owner")
print("contact seme")
print("")

print("LE CONDUCTEUR")
sans_reservation()
verifier("lit son propre contact", 200, lire(CONDUCTEUR))

print("")
print("SANS RESERVATION  (le numero ne doit pas fuiter)")
verifier("un etudiant connecte quelconque", 403, lire(AUTRE))
verifier("le passager, avant de reserver", 403, lire(PASSAGER))
verifier("personne (non connecte)", 403, lire())

print("")
print("AVEC UNE RESERVATION CONFIRMEE")
semer_resa(CONFIRMEE)
verifier("le passager lit le numero", 200, lire(PASSAGER))
verifier("un tiers, lui, toujours pas", 403, lire(AUTRE))

print("")
print("APRES ANNULATION  (la raison de D21)")
semer_resa(ANNULEE)
verifier("le passager a annule : refuse", 403, lire(PASSAGER))
print("        avant D21 cette ligne renvoyait 200 : exists() ignorait le statut.")

print("")
print(f"{total['ok']} ok, {total['ko']} echec(s)")
sys.exit(1 if total["ko"] else 0)
