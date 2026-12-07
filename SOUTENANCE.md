# Defense day — the logistics

Keep this open on a second screen or a phone. No explanations here: those are in
`COMPRENDRE.md`, and the story is in the slides. This is only **what to click,
in what order, and what not to touch**.

In English, because it is for you. The lines in « quotes » are what you **say
out loud**, in French.

---

## 0. Before you walk into the room

| | To do | Why |
|---|---|---|
| ✅ | ~~Deploy the rules~~ — **done 2026-12-07**, D22 verified `403 -> 403` | kept below in case the rules ever need redeploying |
| ☐ | Emulator started, app installed, **network on** | a transaction fails offline |
| ☐ | **Publish trip B** from the app (see §1) | you need a trip to find in the search |
| ☐ | `tests/comptes.local.md` open | the two accounts' passwords |
| ☐ | A terminal open in `C:\Projects\CovoitFSM` | for the second client, in §3 |
| ☐ | **The backup video reachable** (`demo-secours\`) | §9 of the spec calls for it |
| ☐ | The whole flow **played once** | that is what stops you finding an empty screen in front of the teacher |

### Deploying the rules — already done, kept for reference

**Done on 2026-12-07 and verified**: the attack returns `403 -> 403` and the
real driver still writes (`200 -> 200`). Nothing to do before the room. The
commands below are kept in case the rules are changed again.

One self-contained line: it sets the JDK, moves into the project folder, and
deploys. It works in whichever terminal tab you run it in.

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot"; cd C:\Projects\CovoitFSM; firebase deploy --only firestore:rules
```

Then the **proof**, because the CLI's message is not one:

```powershell
python tests\production\scenario_contact.py attaque
```

Expected: **`403 -> 403`**. If it says `200`, the rules are not deployed and
D22's hole is still open in production.

### The "amine" account — settle this before, not during

The session currently signed in on the emulator is the account whose profile is
named **"amine"**, and **its password is not written down anywhere**. But the
demo needs you to sign out, both to show F1 and to switch user.

**Before the defense**: reset its password from the Firebase console
(Authentication → the user → Reset password), or accept losing access to that
account. Its trips stay in the database and stay visible in search either way —
only the sign-in would be lost.

The whole demo runs on **`m10.conducteur@fsm.tn`** and
**`m10.passager@fsm.tn`**, whose passwords *are* written down.

---

## 1. The two demo trips

| | Meeting point | Role |
|---|---|---|
| **A** | `Portail FSM A` | published **live** in §2; used for real time (§3) and the cancellation cascade (§6) |
| **B** | `Portail FSM B` | published **before** the defense; used for the booking you do by hand (§4) |

Both: **Monastir → Sousse**, a date in **2027** (never a near date — the search
filters `dateHeure > now`, so a trip dated today can vanish between your
rehearsal and the defense), **3 seats**, any price.

> **The trips are consumable.** A cancelled booking never becomes confirmed
> again (D8), and the rules forbid deletion. After a full rehearsal,
> **republish A and B** with different meeting points (`Portail FSM A2`, `B2`)
> before the real thing.

---

## 2. Driver — F1, F2, F3, F8

Signed in as **`m10.conducteur@fsm.tn`**.

1. **The sign-in screen** — « F1 : inscription et connexion par email et mot de
   passe, avec Firebase Authentication. » Sign in.
2. **Profile** (F2) — name, city, phone. Say: « le téléphone est ici pour son
   propriétaire seul ; il ne vit pas dans le profil public. »
3. **Publish a trip** (F3) — Monastir → Sousse, a 2027 date, 3 seats, a price,
   meeting point **`Portail FSM A`**.
   - The cities are **dropdowns**, not free text: Firestore filters on exact
     equality, so "sousse" and "Sousse" would return nothing. Worth saying — it
     is a design decision, not laziness.
4. **Mes trajets** (F8) — the trip appears. Open it.
5. **Stay on the trip detail screen for A.** Do not leave it: this is the screen
   that is about to move on its own.

---

## 3. The real-time moment — do not miss this

The driver's screen **stays open** while the second user books from elsewhere.
In the terminal:

```powershell
python tests\production\scenario_cascade.py reserver "Portail FSM A"
```

What the room sees, **without anyone touching the phone**:

- **3 seats → 2**;
- **the passenger appears** in the passenger list (F9).

What to say: « c'est un **second client authentifié** — authentification REST et
Firestore REST, sans aucun privilège particulier. Les règles de sécurité le
traitent exactement comme l'application. C'est aussi la seule façon de montrer
le temps réel avec un seul appareil. »

Then, still on the driver's side: **tap the passenger's line** → the dialer opens
with their number (F10, driver half). Say: « F10 demande d'appeler le conducteur
**ou** le passager — les deux sens fonctionnent, et le numéro du passager vient
de sa propre réservation, que je suis l'un des deux seuls à pouvoir lire. »

---

## 4. Passenger — F4, F5, F6, F10, F7

Sign out, sign in as **`m10.passager@fsm.tn`**.

6. **Search** (F4) — Monastir → Sousse, the 2027 date. Both trips appear. Say:
   « les trajets passés et annulés n'apparaissent pas — le statut `terminé`
   n'est pas stocké, il est calculé. »
7. **Open trip B** (F5) — driver, seats left, price, meeting point. **The
   driver's number is not there.** Point at it: this is the most important
   moment of the demo.
8. **Book** (F6) — **count the taps out loud**: the spec allows three at most
   from the search screen.
9. **The driver's number appears** (F10). Tap it → **the dialer opens** with the
   number prefilled. Come back with the back gesture.
10. **Cancel the booking** (F7) — the seat is returned, and **the number
    disappears**. Say: « annuler ne supprime pas la réservation, elle passe au
    statut `annulée` — et la règle exige une réservation **confirmée**, pas une
    réservation. C'est le défaut D21, que j'ai trouvé en relisant les règles. »

> **A `PERMISSION_DENIED` appears in logcat right after the cancellation, and
> that is normal**: the rule withdraws access to the contact the instant the
> status changes, while the Firestore listener is still attached. If anyone is
> watching logcat, that is the answer.

---

## 5. If they ask for proof of the security

Two commands, both quick, in the terminal you already have open:

```powershell
python tests\production\scenario_contact.py attaque
```

→ `403 -> 403`: a signed-in student cannot overwrite the phone of a trip that is
not theirs (D22), and the real driver can still write their own.

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

→ 32 tests. Only run this if you have time: the first run is slow.

The 41 rule cases need the Firestore emulator and a JDK 21: **do not run them
live**, show them in `tests/regles/`.

---

## 6. The ending — F9, the cancellation cascade

Sign back in as **`m10.conducteur@fsm.tn`**, open trip **A** (the one with a
confirmed passenger), and **cancel the trip**.

```powershell
python tests\production\scenario_cascade.py verifier "Portail FSM A"
```

→ the trip is `annulé` **and** so is the passenger's booking. Say: « c'est le
client qui garantit la cascade dans un seul lot d'écritures, pas les règles —
une règle ne sait pas énumérer une collection. C'est une limite assumée et
documentée, pas un oubli. »

---

## 7. What not to do

| ⛔ | Why |
|---|---|
| **Do not cancel the confirmed booking on `test-resa-1`** | the rules refuse going from `annulée` back to `confirmée` and the id is deterministic: that account could never book that trip again |
| **Do not sign out of "amine" without resetting its password first** | it is not written down; see §0 |
| **Do not replay a booking that was already cancelled** | same reason (D8): republish a fresh trip instead |
| **Do not cut the network to "show offline mode"** | the cache serves reads, but a **transaction fails**: booking would show an error |
| **Do not run `firebase deploy` during the demo** | it needs `JAVA_HOME` forced and it takes time |
| **Do not improvise a deletion** | the rules forbid every deletion; the refusal would be visible |

---

## 8. Plan B

| Failure | Response |
|---|---|
| **No network** | the **backup video** in `demo-secours\` — exactly the measure §9 of the spec calls for |
| **The emulator will not start** | the video, then the technical slides (7, 8, 9), which do not depend on the demo |
| **An empty screen or an error** | say it out loud, move to the next step, come back to it after. Never tap three times in silence |
| **Trip A or B has vanished from the search** | its date has passed: republish with a 2027 date |
| **A question you cannot answer** | « je ne l'ai pas vérifié » is an answer. `COMPRENDRE.md` §10 and §11 already say what is not proven |

### What is in the backup video

| File | What it shows |
|---|---|
| `demo1.mp4` | the trip list, the detail with the number hidden, the booking (3 seats → 2), the number appearing, and the dialer opening |
| `demo2.mp4` | "Mes trajets", the driver's view, "1 passager" and their line, then the dialer from that line |
| `demo3.mp4` | two passengers listed, then **real time**: a second client cancels from outside and the screen drops to "1 passager" / "2 places restantes sur 3" on its own |

---

## 9. Questions — where the answer is

Everything is in **`COMPRENDRE.md`**, in this order:

| Question | Section |
|---|---|
| "show me what happens when you book" | §3 |
| "why two result classes?" | §2 |
| "why is the phone not in the profile?" | §5 |
| "how do you prove you cannot overbook?" | §6a |
| "what is a transaction?" | §12 |
| "why Java? why no server?" | §12 |
| "what did you not do?" | §10 |
| "a bug you found yourself?" | §12 |
