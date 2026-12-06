"""Exercise the reservation rules against the LOCAL Firestore emulator.

Python rather than curl: it encodes UTF-8 correctly, so the accented status
values ("confirmee" with an acute e) reach the rules intact. Three separate
test harnesses have already deformed input in this project; this one does not.
"""
import base64
import json
import sys
import time
import urllib.error
import urllib.request

HOST = "http://127.0.0.1:8099"
PID = "covoitfsm"
DOCS = f"{HOST}/v1/projects/{PID}/databases/(default)/documents"

CONDUCTEUR = "conducteur-uid"
PASSAGER = "passager-uid"
TRAJET = "trajet-essai"
RESA = f"{TRAJET}_{PASSAGER}"

CONFIRMEE = "confirmée"
ANNULEE = "annulée"


def jeton(uid):
    """Unsigned JWT: the emulator accepts these in place of a real token."""
    head = base64.urlsafe_b64encode(
        json.dumps({"alg": "none", "typ": "JWT"}).encode()).decode().rstrip("=")
    now = int(time.time())
    corps = {
        "iss": f"https://securetoken.google.com/{PID}", "aud": PID,
        "sub": uid, "user_id": uid, "auth_time": now, "iat": now, "exp": now + 3600,
        "email": f"{uid}@fsm.tn", "email_verified": True,
        "firebase": {"identities": {}, "sign_in_provider": "password"},
    }
    body = base64.urlsafe_b64encode(
        json.dumps(corps).encode()).decode().rstrip("=")
    return f"{head}.{body}."


def appel(method, url, body=None, token=None):
    data = json.dumps(body).encode("utf-8") if body is not None else None
    r = urllib.request.Request(url, data=data, method=method)
    r.add_header("Content-Type", "application/json")
    if token:
        r.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(r, timeout=20) as resp:
            return resp.status, resp.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8")
    except Exception as e:                                  # noqa: BLE001
        return 0, str(e)


def s(v):
    return {"stringValue": v}


def i(v):
    return {"integerValue": str(v)}


def semer():
    """Seed as 'owner', which bypasses rules entirely in the emulator."""
    appel("PATCH", f"{DOCS}/users/{PASSAGER}/prive/contact",
          {"fields": {"telephone": s("55443322")}}, "owner")
    appel("PATCH", f"{DOCS}/trajets/{TRAJET}", {"fields": {
        "conducteurId": s(CONDUCTEUR), "villeDepart": s("Monastir"),
        "villeArrivee": s("Tunis"),
        "dateHeure": {"timestampValue": "2027-06-01T08:00:00Z"},
        "placesTotal": i(2), "placesRestantes": i(2),
        "prixParPlace": {"doubleValue": 18}, "pointRencontre": s("FSM"),
        "statut": s("actif")}}, "owner")
    # remove any reservation left by a previous run
    appel("DELETE", f"{DOCS}/reservations/{RESA}", None, "owner")


def places():
    code, body = appel("GET", f"{DOCS}/trajets/{TRAJET}", None, "owner")
    return json.loads(body)["fields"]["placesRestantes"]["integerValue"]


def commit(writes, uid):
    return appel("POST", f"{DOCS}:commit", {"writes": writes}, jeton(uid))


def champs_resa(statut=CONFIRMEE, pid=None, cid=None):
    """Field map of a reservation document.

    conducteurId was added at Milestone 8: the driver's passenger list is a
    QUERY, and resolving the driver with a get() per returned document would
    hit the rules' 20-document access cap and fail the query outright.
    """
    return {"trajetId": s(TRAJET), "passagerId": s(pid or PASSAGER),
            "conducteurId": s(cid or CONDUCTEUR), "statut": s(statut),
            "dateReservation": {"timestampValue": "2026-12-06T12:00:00Z"},
            "telephonePassager": s("55443322")}


def ecriture_resa(statut=CONFIRMEE, creer=True, pid=None, cid=None):
    w = {"update": {
        "name": f"projects/{PID}/databases/(default)/documents/reservations/{RESA}",
        "fields": champs_resa(statut, pid, cid)}}
    if creer:
        w["currentDocument"] = {"exists": False}
    return w


def ecriture_statut_resa(statut=ANNULEE, resa=None):
    """Status-only update, the shape both cancellations use."""
    cible = resa or RESA
    return {"update": {
        "name": f"projects/{PID}/databases/(default)/documents/reservations/{cible}",
        "fields": {"statut": s(statut)}},
        "updateMask": {"fieldPaths": ["statut"]}}


def ecriture_statut_trajet(statut):
    return {"update": {
        "name": f"projects/{PID}/databases/(default)/documents/trajets/{TRAJET}",
        "fields": {"statut": s(statut)}},
        "updateMask": {"fieldPaths": ["statut"]}}


def semer_resa(statut=CONFIRMEE, pid=None, cid=None, resa=None):
    """Seed a reservation as 'owner', which bypasses the rules entirely."""
    cible = resa or RESA
    appel("PATCH", f"{DOCS}/reservations/{cible}",
          {"fields": champs_resa(statut, pid, cid)}, "owner")


def statut_trajet():
    code, body = appel("GET", f"{DOCS}/trajets/{TRAJET}", None, "owner")
    return json.loads(body)["fields"]["statut"]["stringValue"]


def statut_resa(resa=None):
    code, body = appel("GET", f"{DOCS}/reservations/{resa or RESA}", None, "owner")
    if code != 200:
        return f"absente ({code})"
    return json.loads(body)["fields"]["statut"]["stringValue"]


def ecriture_places(n):
    return {"update": {
        "name": f"projects/{PID}/databases/(default)/documents/trajets/{TRAJET}",
        "fields": {"placesRestantes": i(n)}},
        "updateMask": {"fieldPaths": ["placesRestantes"]}}


def essai(libelle, attendu, writes, uid=PASSAGER):
    code, body = commit(writes, uid)
    ok = "OK " if code == attendu else "NON"
    print(f"  [{ok}] {libelle:<44} attendu {attendu}, obtenu {code}")
    if code != attendu and code not in (200, 403):
        print("        ", body[:200])
    return code


if __name__ == "__main__":
    semer()
    print(f"trajet seme : {places()} places restantes\n")
    print("DOIT REUSSIR")
    essai("reserver (creation + decrement)", 200,
          [ecriture_resa(), ecriture_places(1)])
    print(f"  -> places restantes : {places()}\n")
    print("DOIT ECHOUER")
    essai("decrementer sans reservation", 403, [ecriture_places(0)])
    essai("reserver au nom d'un autre", 403,
          [ecriture_resa(pid=CONDUCTEUR), ecriture_places(0)])
    print("\nANNULATION")
    annul = {"update": {
        "name": f"projects/{PID}/databases/(default)/documents/reservations/{RESA}",
        "fields": {"statut": s(ANNULEE)}}, "updateMask": {"fieldPaths": ["statut"]}}
    essai("annuler (statut + place rendue)", 200, [annul, ecriture_places(2)])
    print(f"  -> places restantes : {places()}")
