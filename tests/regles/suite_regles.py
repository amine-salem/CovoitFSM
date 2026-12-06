"""Full reservation-rules suite against the local Firestore emulator."""
import json
import sys

import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from essai_regles import (ANNULEE, CONDUCTEUR, CONFIRMEE, DOCS, PASSAGER, PID,
                          RESA, TRAJET, appel, ecriture_places, ecriture_resa,
                          jeton, places, semer, s)

AUTRE = "autre-uid"
total = {"ok": 0, "ko": 0}


def verifier(libelle, attendu, code):
    bon = code == attendu
    total["ok" if bon else "ko"] += 1
    print(f"  [{'OK ' if bon else 'ECHEC'}] {libelle:<46} {attendu} -> {code}")


def commit(writes, uid):
    code, body = appel("POST", f"{DOCS}:commit", {"writes": writes}, jeton(uid))
    return code


def annul_write(statut=ANNULEE):
    return {"update": {
        "name": f"projects/{PID}/databases/(default)/documents/reservations/{RESA}",
        "fields": {"statut": s(statut)}},
        "updateMask": {"fieldPaths": ["statut"]}}


semer()
print(f"trajet seme : {places()} places\n")

print("LECTURE D'UNE RESERVATION ABSENTE  (le cas qui cassait tout)")
verifier("mon propre identifiant -> 404 autorise", 404,
         appel("GET", f"{DOCS}/reservations/{RESA}", None, jeton(PASSAGER))[0])
verifier("identifiant d'autrui   -> 403 refuse", 403,
         appel("GET", f"{DOCS}/reservations/{TRAJET}_{AUTRE}", None, jeton(PASSAGER))[0])

print("\nRESERVATION")
verifier("creation + decrement ensemble", 200,
         commit([ecriture_resa(), ecriture_places(1)], PASSAGER))
print(f"        places restantes : {places()}")

print("\nABUS (doivent etre refuses)")
verifier("decrementer encore avec reservation deja la", 403,
         commit([ecriture_places(0)], PASSAGER))
verifier("reserver deux fois le meme trajet", 403,
         commit([ecriture_resa(), ecriture_places(0)], PASSAGER))
verifier("reserver au nom d'un autre", 403,
         commit([ecriture_resa(pid=AUTRE), ecriture_places(0)], PASSAGER))
verifier("rendre une place sans annuler", 403,
         commit([ecriture_places(2)], PASSAGER))

print("\nANNULATION")
verifier("statut annulee + place rendue", 200,
         commit([annul_write(), ecriture_places(2)], PASSAGER))
print(f"        places restantes : {places()}")
verifier("annuler une seconde fois", 403,
         commit([annul_write(), ecriture_places(3)], PASSAGER))
print(f"        places restantes : {places()}")

print(f"\n==> {total['ok']} reussis, {total['ko']} echecs")
sys.exit(1 if total["ko"] else 0)
