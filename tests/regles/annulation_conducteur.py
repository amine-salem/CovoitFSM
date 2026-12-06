"""Driver-side cancellation rules (F9), against the LOCAL Firestore emulator.

Milestone 8. Two things are proved here, and they are not the same thing:

  * what the rules FORBID -- cancelling one passenger out of a trip that stays
    active, touching someone else's trip, un-cancelling anything;
  * what the rules CANNOT forbid -- the full cascade. A rule cannot enumerate a
    collection, so nothing stops a driver from cancelling the trip and leaving
    reservations "confirmee". That is decision D18, and the last section of
    this file asserts the limit instead of pretending it away.

Labels are ASCII on purpose: the Windows console mangles accents, and a test
harness that deforms its own output has already cost this project time.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from essai_regles import (ANNULEE, CONDUCTEUR, CONFIRMEE, DOCS, PASSAGER, PID,
                          RESA, TRAJET, appel, commit, ecriture_places,
                          ecriture_resa, ecriture_statut_resa,
                          ecriture_statut_trajet, jeton, places, s, semer,
                          semer_resa, statut_resa, statut_trajet)

AUTRE = "autre-uid"
total = {"ok": 0, "ko": 0}


def verifier(libelle, attendu, code):
    bon = code == attendu
    total["ok" if bon else "ko"] += 1
    print(f"  [{'OK ' if bon else 'ECHEC'}] {libelle:<52} {attendu} -> {code}")


def ecrire(libelle, attendu, writes, uid):
    verifier(libelle, attendu, commit(writes, uid)[0])


def requete_passagers(uid, cid=None, avec_cid=True):
    """The driver's passenger list.

    The conducteurId filter is NOT decorative. Rules are not filters: on a
    query, Firestore evaluates the rule against the query's CONSTRAINTS, so
    resource.data only holds the fields being filtered on. Without
    conducteurId in the query, the rule has no way to recognise the driver and
    the whole query is refused -- which is what avec_cid=False proves below.
    """
    filtres = [
        {"fieldFilter": {"field": {"fieldPath": "trajetId"},
                         "op": "EQUAL", "value": s(TRAJET)}},
        {"fieldFilter": {"field": {"fieldPath": "statut"},
                         "op": "EQUAL", "value": s(CONFIRMEE)}},
    ]
    if avec_cid:
        filtres.insert(0, {"fieldFilter": {"field": {"fieldPath": "conducteurId"},
                                           "op": "EQUAL", "value": s(cid or uid)}})
    corps = {"structuredQuery": {
        "from": [{"collectionId": "reservations"}],
        "where": {"compositeFilter": {"op": "AND", "filters": filtres}}}}
    code, body = appel("POST", f"{DOCS}:runQuery", corps, jeton(uid))
    return code, body


def modif_ville():
    return {"update": {
        "name": f"projects/{PID}/databases/(default)/documents/trajets/{TRAJET}",
        "fields": {"villeDepart": s("Sousse")}},
        "updateMask": {"fieldPaths": ["villeDepart"]}}


# =====================================================================
semer()
semer_resa(CONFIRMEE)
print(f"seme : trajet {statut_trajet()}, {places()} places, "
      f"reservation {statut_resa()}\n")

print("LECTURE -- le conducteur se reconnait sans get() sur le trajet")
code, body = requete_passagers(CONDUCTEUR)
verifier("conducteur : requete sur ses passagers", 200, code)
print(f"        passagers renvoyes : {body.count(chr(34) + 'document' + chr(34))}")
verifier("conducteur : lit la reservation de son passager", 200,
         appel("GET", f"{DOCS}/reservations/{RESA}", None, jeton(CONDUCTEUR))[0])
verifier("inconnu    : lit cette reservation", 403,
         appel("GET", f"{DOCS}/reservations/{RESA}", None, jeton(AUTRE))[0])

print()
print("LES REGLES NE SONT PAS DES FILTRES")
verifier("conducteur SANS filtre conducteurId -> refuse", 403,
         requete_passagers(CONDUCTEUR, avec_cid=False)[0])
verifier("inconnu se declarant conducteur     -> refuse", 403,
         requete_passagers(AUTRE, cid=CONDUCTEUR)[0])
code, body = requete_passagers(AUTRE)
verifier("inconnu sur SON propre conducteurId -> permis", 200, code)
print(f"        et renvoie {body.count(chr(34) + 'document' + chr(34))} document(s) : "
      "permis ne veut pas dire qu'il voit quelque chose")

print("\nREFUS -- ce que le conducteur ne peut pas faire")
ecrire("ejecter un passager, trajet toujours actif", 403,
       [ecriture_statut_resa(ANNULEE)], CONDUCTEUR)
ecrire("changer la ville de depart de son trajet", 403,
       [modif_ville()], CONDUCTEUR)
ecrire("annuler + modifier la ville dans le meme commit", 403,
       [ecriture_statut_trajet("annulé"), modif_ville()], CONDUCTEUR)

print("\nREFUS -- ce que les autres ne peuvent pas faire")
ecrire("un passager annule le trajet", 403,
       [ecriture_statut_trajet("annulé")], PASSAGER)
ecrire("un inconnu annule le trajet", 403,
       [ecriture_statut_trajet("annulé")], AUTRE)
ecrire("un inconnu annule la reservation", 403,
       [ecriture_statut_resa(ANNULEE)], AUTRE)

print("\nCASCADE -- trajet annule ET reservation annulee, un seul commit")
ecrire("conducteur : annulation en cascade", 200,
       [ecriture_statut_trajet("annulé"), ecriture_statut_resa(ANNULEE)], CONDUCTEUR)
print(f"        trajet : {statut_trajet()} / reservation : {statut_resa()}")

print("\nIRREVERSIBILITE")
ecrire("conducteur : trajet annule -> actif", 403,
       [ecriture_statut_trajet("actif")], CONDUCTEUR)
ecrire("conducteur : reservation annulee -> confirmee", 403,
       [ecriture_statut_resa(CONFIRMEE)], CONDUCTEUR)
ecrire("passager   : reservation annulee -> confirmee", 403,
       [ecriture_statut_resa(CONFIRMEE)], PASSAGER)

print("\nCREATION -- conducteurId recopie, donc non falsifiable")
semer()
ecrire("passager : conducteurId falsifie", 403,
       [ecriture_resa(cid=PASSAGER), ecriture_places(1)], PASSAGER)
ecrire("passager : conducteurId correct + decrement", 200,
       [ecriture_resa(), ecriture_places(1)], PASSAGER)
print(f"        places restantes : {places()}")

print("\nNON-REGRESSION -- l'annulation par le passager marche encore")
ecrire("passager : statut annulee + place rendue", 200,
       [ecriture_statut_resa(ANNULEE), ecriture_places(2)], PASSAGER)
print(f"        places restantes : {places()}")

print("\nLIMITE ASSUMEE (D18) -- la regle ne peut pas exiger la cascade")
semer()
semer_resa(CONFIRMEE)
ecrire("conducteur : annuler le trajet SEUL -> autorise", 200,
       [ecriture_statut_trajet("annulé")], CONDUCTEUR)
print(f"        reservation restee : {statut_resa()}")
print("        -> une regle ne sait pas enumerer une collection. La cascade")
print("           est garantie par le WriteBatch du client, pas par la regle.")

print(f"\n{total['ok']} succes, {total['ko']} echec(s)")
sys.exit(1 if total["ko"] else 0)
