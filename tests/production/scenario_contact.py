"""Milestone 10, scenario B: the driver's phone, in PRODUCTION.

Milestone 9 proved D21 on the emulator and deliberately left it unproven in
production, because the only confirmed reservation in the database could not be
cancelled without destroying it. With a disposable trip and a second account,
it becomes provable -- and that is the point of this script.

Phases:
  publier  -- m10.conducteur publishes a throwaway trip and its private
              contact document, both in one batch, as the app does
  prouver   -- m10.passager reserves, reads the phone (must be 200), cancels,
              reads it again (must be 403). D7 then D21, against the real
              rules.
  attaque   -- play D22's attack for real: m10.passager tries to overwrite
               another driver's phone. Must be 403. If it is not, the fixed
               rule is not deployed, and the script puts the number back.

Usage:
  python tests\\production\\scenario_contact.py publier
  python tests\\production\\scenario_contact.py prouver
  python tests\\production\\scenario_contact.py attaque

The in-app half -- the passenger SEEING the number and then the masked
sentence -- is driven separately on the emulator; no script can check what a
screen displays.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import client_production as prod

CONDUCTEUR = "m10.conducteur@fsm.tn"
PASSAGER = "m10.passager@fsm.tn"
TELEPHONE_CONDUCTEUR = "21000001"
TELEPHONE_PASSAGER = "22000002"
POINT = "Portail M10 B"

total = {"ok": 0, "ko": 0}


def verifier(libelle, attendu, obtenu):
    bon = attendu == obtenu
    total["ok" if bon else "ko"] += 1
    marque = "OK " if bon else "ECHEC"
    print(f"  [{marque}] {libelle:<44} {attendu} -> {obtenu}")


def trouver(token):
    requete = {"structuredQuery": {
        "from": [{"collectionId": "trajets"}],
        "where": {"fieldFilter": {"field": {"fieldPath": "pointRencontre"},
                                  "op": "EQUAL", "value": prod.s(POINT)}},
        "limit": 5}}
    code, corps = prod.appel("POST", f"{prod.DOCS}:runQuery", requete, token)
    if code != 200:
        raise RuntimeError(f"requete refusee : {code} {corps[:200]}")
    for ligne in json.loads(corps):
        if "document" in ligne:
            d = ligne["document"]
            return d["name"].split("/")[-1], d["fields"]
    raise RuntimeError(f"aucun trajet avec pointRencontre == {POINT!r}")


def publier():
    uid, token = prod.session(CONDUCTEUR)
    trajet_id = f"m10-trajet-b-{uid[:6]}"

    # Le trajet ET son contact prive dans un seul lot, exactement comme
    # TrajetRepository.publier : un trajet sans contact serait injoignable, un
    # contact sans trajet serait orphelin.
    code, corps = prod.commit([
        prod.ecriture(f"trajets/{trajet_id}",
                      prod.trajet(uid, "Monastir", "Sousse",
                                  "2027-03-15T09:00:00Z", 3, 9.0, POINT)),
        prod.ecriture(f"trajets/{trajet_id}/prive/contact",
                      {"conducteurId": prod.s(uid),
                       "telephoneConducteur": prod.s(TELEPHONE_CONDUCTEUR)}),
    ], token)
    print(f"publication de {trajet_id} : {code}"
          + ("" if code == 200 else f" {corps[:240]}"))
    if code == 200:
        print(f"  3 places, point de rencontre {POINT!r},"
              f" telephone {TELEPHONE_CONDUCTEUR}")
    return 0 if code == 200 else 1


def prouver():
    uid, token = prod.session(PASSAGER)
    trajet_id, champs = trouver(token)
    places = int(prod.valeur(champs, "placesRestantes"))
    conducteur = prod.valeur(champs, "conducteurId")
    contact = f"trajets/{trajet_id}/prive/contact"
    print(f"trajet {trajet_id} : {places} place(s)")
    print("")

    print("AVANT DE RESERVER")
    verifier("lire le telephone du conducteur", 403, prod.lire(contact, token)[0])

    print("")
    print("RESERVATION")
    verifier("reserver une place", 200, prod.commit([
        prod.ecriture(f"reservations/{trajet_id}_{uid}",
                      prod.reservation(trajet_id, uid, conducteur,
                                       TELEPHONE_PASSAGER), creer=True),
        prod.ecriture_champ(f"trajets/{trajet_id}", "placesRestantes",
                            prod.i(places - 1)),
    ], token)[0])

    code, corps = prod.lire(contact, token)
    verifier("lire le telephone : autorise (D7)", 200, code)
    if code == 200:
        lu = prod.valeur(json.loads(corps).get("fields", {}),
                         "telephoneConducteur")
        verifier("et c'est bien le bon numero", TELEPHONE_CONDUCTEUR, lu)

    print("")
    print("ANNULATION DE LA RESERVATION")
    verifier("annuler et rendre la place", 200, prod.commit([
        prod.ecriture_champ(f"reservations/{trajet_id}_{uid}", "statut",
                            prod.s("annulée")),
        prod.ecriture_champ(f"trajets/{trajet_id}", "placesRestantes",
                            prod.i(places)),
    ], token)[0])

    print("")
    print("APRES ANNULATION  (D21, en production cette fois)")
    verifier("lire le telephone : refuse", 403, prod.lire(contact, token)[0])
    print("        la reservation existe toujours, avec le statut annulee :")
    print("        c'est exactement ce qu'un exists() seul laissait passer.")

    print("")
    print(f"{total['ok']} ok, {total['ko']} echec(s)")
    return 1 if total["ko"] else 0


def attaque():
    """D22, en production : ecraser le telephone du trajet d'un autre.

    C'est l'attaque elle-meme, jouee contre la vraie base, sur un trajet
    jetable. Sur l'emulateur elle rendait 200 avant la correction ; ici elle
    doit rendre 403. Si elle passe quand meme, c'est que la regle corrigee
    n'est pas deployee -- et on remet le bon numero derriere, en tant que
    conducteur legitime.
    """
    uid, token = prod.session(PASSAGER)
    trajet_id, _ = trouver(token)
    contact = f"trajets/{trajet_id}/prive/contact"
    print(f"cible     : {contact}")
    print(f"attaquant : {PASSAGER} (ni conducteur, ni passager confirme)")
    print("")

    code = prod.commit([
        prod.ecriture(contact, {"conducteurId": prod.s(uid),
                                "telephoneConducteur": prod.s("00000000")}),
    ], token)[0]
    verifier("ecraser le telephone d'un trajet d'autrui", 403, code)

    uid_c, token_c = prod.session(CONDUCTEUR)
    legitime = prod.commit([
        prod.ecriture(contact, {"conducteurId": prod.s(uid_c),
                                "telephoneConducteur": prod.s(TELEPHONE_CONDUCTEUR)}),
    ], token_c)[0]

    if code == 200:
        print("")
        print("  LE TROU EST OUVERT EN PRODUCTION : la regle corrigee (D22)")
        print("  n'est pas deployee. Le numero legitime vient d'etre remis")
        print(f"  en place ({legitime}). A faire : firebase deploy --only firestore:rules")
    else:
        # Une regle qui refuse tout le monde serait aussi sure qu'inutilisable.
        verifier("le vrai conducteur ecrit toujours", 200, legitime)

    print("")
    print(f"{total['ok']} ok, {total['ko']} echec(s)")
    return 1 if total["ko"] else 0


def main():
    phases = {"publier": publier, "prouver": prouver, "attaque": attaque}
    if len(sys.argv) < 2 or sys.argv[1] not in phases:
        print(__doc__)
        return 2
    return phases[sys.argv[1]]()


if __name__ == "__main__":
    sys.exit(main())
