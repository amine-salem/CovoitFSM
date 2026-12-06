"""Create (or sign in) the two Milestone 10 test accounts and their profiles.

Idempotent: run it as often as you like. It signs in when the account already
exists, and rewrites the profile documents, which is what the app's profile
screen does anyway.

What it does NOT do: bypass anything. Each document is written with that
user's own ID token, so the security rules decide -- users/{uid} must pass
champsValides(), and users/{uid}/prive/contact is writable by its owner only.
If a write here is refused, the rules are refusing it, and that is information.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import client_production as prod

COMPTES = [
    ("m10.conducteur@fsm.tn", "Conducteur M10", "Monastir", "21000001"),
    ("m10.passager@fsm.tn", "Passager M10", "Monastir", "22000002"),
]


def main():
    connus = prod.comptes_locaux()
    if not connus:
        print(f"ECHEC : {prod.COMPTES} est absent ou vide.")
        return 1

    for email, nom, ville, telephone in COMPTES:
        uid, token = prod.session(email)
        print(f"{email}")
        print(f"  uid {uid}")

        code, corps = prod.commit([
            prod.ecriture(f"users/{uid}", prod.profil(nom, ville)),
            prod.ecriture(f"users/{uid}/prive/contact",
                          {"telephone": prod.s(telephone)}),
        ], token)
        etat = "ok" if code == 200 else f"REFUSE {code} {corps[:160]}"
        print(f"  profil + contact prive : {etat}")

        relu = prod.champs(f"users/{uid}", token)
        print(f"  relu : nom={prod.valeur(relu, 'nom')!r} "
              f"ville={prod.valeur(relu, 'ville')!r}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
