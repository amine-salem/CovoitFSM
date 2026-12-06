"""Milestone 10, scenario A: the cancellation cascade WITH a passenger.

The WriteBatch of D9 has only ever run with zero reservations to cancel. This
script plays the passenger so the driver's screen on the emulator can play the
driver, which also makes the real-time update of F6 observable on a single
device: the screen stays open while the write arrives from here.

Phases, run in this order:
  reserver  -- find the trip and book a seat as m10.passager
  verifier  -- after the driver has cancelled the trip in the app, check what
               actually happened to BOTH documents

Usage:
  python tests\\production\\scenario_cascade.py reserver <point-de-rencontre>
  python tests\\production\\scenario_cascade.py verifier <point-de-rencontre>

The trip is identified by its meeting point, which is unique enough for a
throwaway trip and avoids pasting an id around.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import client_production as prod

PASSAGER = "m10.passager@fsm.tn"
TELEPHONE_PASSAGER = "22000002"


def trouver_trajet(point, token):
    """The trip whose pointRencontre matches, via a one-field query.

    One field only, so no composite index is needed. The rules read nothing on
    trajets, so no D19 constraint applies here either.
    """
    requete = {"structuredQuery": {
        "from": [{"collectionId": "trajets"}],
        "where": {"fieldFilter": {
            "field": {"fieldPath": "pointRencontre"},
            "op": "EQUAL",
            "value": prod.s(point)}},
        "limit": 5}}
    code, corps = prod.appel("POST", f"{prod.DOCS}:runQuery", requete, token)
    if code != 200:
        raise RuntimeError(f"requete refusee : {code} {corps[:200]}")
    trouves = []
    for ligne in json.loads(corps):
        if "document" not in ligne:
            continue
        d = ligne["document"]
        trouves.append((d["name"].split("/")[-1], d["fields"]))
    if not trouves:
        raise RuntimeError(f"aucun trajet avec pointRencontre == {point!r}")
    return trouves[0]


def reserver(point):
    uid, token = prod.session(PASSAGER)
    trajet_id, champs = trouver_trajet(point, token)
    places = int(prod.valeur(champs, "placesRestantes"))
    conducteur = prod.valeur(champs, "conducteurId")
    print(f"trajet {trajet_id} : {places} place(s), conducteur {conducteur}")

    # Les deux ecritures dans UN SEUL commit : c'est la transaction de F6 vue
    # du cote reseau. La regle du trajet exige getAfter(reservation).statut ==
    # 'confirmee', et la regle de la reservation exige que les places aient
    # baisse de un. Separees, les deux seraient refusees.
    code, corps = prod.commit([
        prod.ecriture(f"reservations/{trajet_id}_{uid}",
                      prod.reservation(trajet_id, uid, conducteur,
                                       TELEPHONE_PASSAGER),
                      creer=True),
        prod.ecriture_champ(f"trajets/{trajet_id}", "placesRestantes",
                            prod.i(places - 1)),
    ], token)
    print(f"reservation : {code}" + ("" if code == 200 else f" {corps[:200]}"))
    if code == 200:
        print(f"places restantes attendues a l'ecran : {places - 1}")
    return 0 if code == 200 else 1


def verifier(point):
    uid, token = prod.session(PASSAGER)
    trajet_id, champs = trouver_trajet(point, token)
    resa = prod.champs(f"reservations/{trajet_id}_{uid}", token)

    statut_trajet = prod.valeur(champs, "statut")
    statut_resa = prod.valeur(resa, "statut")
    print(f"trajet      {trajet_id} : statut {statut_trajet!r}")
    print(f"reservation {trajet_id}_{uid[:6]}... : statut {statut_resa!r}")

    attendu = statut_trajet == "annulé" and statut_resa == "annulée"
    print("")
    if attendu:
        print("CASCADE VERIFIEE : le trajet est annule ET la reservation avec.")
        print("Le WriteBatch du client a bien emporte la reservation du")
        print("passager -- ce que les regles ne peuvent PAS exiger (D18).")
    else:
        print("CASCADE INCOMPLETE : voir les deux statuts ci-dessus.")
    return 0 if attendu else 1


def main():
    if len(sys.argv) < 3 or sys.argv[1] not in ("reserver", "verifier"):
        print(__doc__)
        return 2
    return {"reserver": reserver, "verifier": verifier}[sys.argv[1]](sys.argv[2])


if __name__ == "__main__":
    sys.exit(main())
