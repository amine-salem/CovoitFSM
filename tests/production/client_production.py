"""A second client for the REAL project -- Firebase Auth + Firestore over REST.

Why this exists. The multi-user checks of Milestone 10 need two users acting
at the same time, and this machine has one emulator and one signed-in account
whose password is not recorded. So the second user is a script: it signs in for
real, gets a real ID token, and is subject to the same security rules as the
app. Nothing here bypasses anything -- there is no service account and no admin
SDK, only a normal user doing what a normal user may do.

Two things it buys that no screen can show:
  - the rules proven in PRODUCTION, not only on the emulator;
  - real-time propagation visible on a single device, because the write comes
    from somewhere else while the screen stays open.

Secrets: the API key is read from app/google-services.json at run time (that
file is already ignored by Git) and the passwords come from
tests/comptes.local.md, which is ignored too. Nothing confidential is written
in this file, so it can be committed -- that is the point.
"""
import io
import json
import os
import re
import urllib.error
import urllib.request

RACINE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CONFIG = os.path.join(RACINE, "app", "google-services.json")
COMPTES = os.path.join(RACINE, "tests", "comptes.local.md")

IDENTITE = "https://identitytoolkit.googleapis.com/v1/accounts"


def _config():
    d = json.load(io.open(CONFIG, encoding="utf-8"))
    return (d["project_info"]["project_id"],
            d["client"][0]["api_key"][0]["current_key"])


PID, CLE = _config()
DOCS = f"https://firestore.googleapis.com/v1/projects/{PID}/databases/(default)/documents"


def appel(method, url, body=None, token=None):
    """One HTTP call, returning (status, text). Never raises on 4xx."""
    data = json.dumps(body).encode("utf-8") if body is not None else None
    r = urllib.request.Request(url, data=data, method=method)
    r.add_header("Content-Type", "application/json")
    if token:
        r.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(r, timeout=30) as resp:
            return resp.status, resp.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8")
    except Exception as e:                                      # noqa: BLE001
        return 0, str(e)


# --------------------------------------------------------------- comptes

def comptes_locaux():
    """Read tests/comptes.local.md -> {email: password}.

    The file is Markdown so a human can read it; the parser only looks for
    lines shaped "- <email> / <password>".
    """
    if not os.path.exists(COMPTES):
        return {}
    texte = io.open(COMPTES, encoding="utf-8").read()
    trouves = re.findall(r"^-\s*(\S+@\S+)\s*/\s*(\S+)\s*$", texte, re.MULTILINE)
    return dict(trouves)


def inscription(email, mot_de_passe):
    """Create an account. Returns (uid, idToken) or raises with the reason."""
    code, corps = appel("POST", f"{IDENTITE}:signUp?key={CLE}",
                        {"email": email, "password": mot_de_passe,
                         "returnSecureToken": True})
    if code != 200:
        raise RuntimeError(f"inscription {email} : {code} {corps[:200]}")
    d = json.loads(corps)
    return d["localId"], d["idToken"]


def connexion(email, mot_de_passe):
    """Sign in. Returns (uid, idToken)."""
    code, corps = appel("POST", f"{IDENTITE}:signInWithPassword?key={CLE}",
                        {"email": email, "password": mot_de_passe,
                         "returnSecureToken": True})
    if code != 200:
        raise RuntimeError(f"connexion {email} : {code} {corps[:200]}")
    d = json.loads(corps)
    return d["localId"], d["idToken"]


def session(email):
    """Sign in with the password from comptes.local.md, creating the account
    the first time. Returns (uid, idToken)."""
    mdp = comptes_locaux().get(email)
    if not mdp:
        raise RuntimeError(f"mot de passe absent de {COMPTES} pour {email}")
    try:
        return connexion(email, mdp)
    except RuntimeError:
        return inscription(email, mdp)


# ------------------------------------------------------- valeurs Firestore

def s(v):
    return {"stringValue": v}


def i(v):
    return {"integerValue": str(v)}


def nb(v):
    return {"doubleValue": v}


def ts(v):
    return {"timestampValue": v}


def doc(chemin):
    return f"projects/{PID}/databases/(default)/documents/{chemin}"


def lire(chemin, token):
    return appel("GET", f"{DOCS}/{chemin}", None, token)


def commit(writes, token):
    return appel("POST", f"{DOCS}:commit", {"writes": writes}, token)


def champs(chemin, token):
    """The document's fields, or None if it is not readable."""
    code, corps = lire(chemin, token)
    if code != 200:
        return None
    return json.loads(corps).get("fields", {})


def valeur(fields, nom):
    """Unwrap one Firestore typed value, whatever its type."""
    if not fields or nom not in fields:
        return None
    return list(fields[nom].values())[0]


# ------------------------------------------------------------- ecritures

def ecriture(chemin, fields, creer=False):
    w = {"update": {"name": doc(chemin), "fields": fields}}
    if creer:
        w["currentDocument"] = {"exists": False}
    return w


def ecriture_champ(chemin, nom, valeur_typee):
    """Single-field update, the shape the app's status changes use."""
    return {"update": {"name": doc(chemin), "fields": {nom: valeur_typee}},
            "updateMask": {"fieldPaths": [nom]}}


def profil(nom, ville, date="2026-12-06T12:00:00Z"):
    return {"nom": s(nom), "ville": s(ville), "dateInscription": ts(date)}


def trajet(conducteur_id, depart, arrivee, date_heure, places, prix,
           point="Faculte des Sciences", statut="actif"):
    return {"conducteurId": s(conducteur_id), "villeDepart": s(depart),
            "villeArrivee": s(arrivee), "dateHeure": ts(date_heure),
            "placesTotal": i(places), "placesRestantes": i(places),
            "prixParPlace": nb(prix), "pointRencontre": s(point),
            "statut": s(statut)}


def reservation(trajet_id, passager_id, conducteur_id, telephone,
                date="2026-12-06T12:00:00Z", statut="confirmée"):
    return {"trajetId": s(trajet_id), "passagerId": s(passager_id),
            "conducteurId": s(conducteur_id), "statut": s(statut),
            "dateReservation": ts(date), "telephonePassager": s(telephone)}
