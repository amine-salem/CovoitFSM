# CovoitFSM — session entry point

This file is read automatically at the start of every Claude Code session.
It is an **index**: the detail lives in the documents it cites, not here.

| Document | Contents |
|---|---|
| `COMPRENDRE.md` | **the project explained for the defense**: layers, a booking end to end, the data model, the two non-negotiable points, accepted limits, likely questions. **In English**, with the sentences to say out loud kept in French |
| `SOUTENANCE.md` | the demo logistics: click-by-click script, accounts, forbidden actions, plan B. **In English**, with the spoken lines kept in French |
| `ARCHITECTURE.md` | layers, data model, booking transaction, real time, security, versions (⚠️ describes the state at M4, and is still in French) |
| `DECISIONS.md` | **D1 to D22**, each with its options, reasoning and trade-offs |
| `PROGRESS.md` | milestone table + dated journal, failures included (still in French) |
| `GIT_WORKFLOW.md` | branches, commit conventions, commands (still in French) |
| `tests/regles/README.md` | running the rule suites on the emulator |
| `tests/production/README.md` | the second authenticated client, for two-user tests |

---

## 1. The project

An Android carpooling application for the students of the **Faculty of Sciences
of Monastir**. An individual project for the *Mobile development* module,
delivered by the end of the semester. The MVP (F1 to F10) comes before any
optional feature; the options only start after 13 December 2026.

The specification is the PDF in `~/Downloads`. Its page header says
"Application Traiteur": a leftover from the document template, unrelated.

**Constraints imposed by the module, not preferences** — they are marked as
such:

- **Java** for behaviour, **XML** for presentation. No Kotlin, no Compose.
- **Firebase Authentication** + **Cloud Firestore**, no server to write.
- The interface **in French**, `minSdk 26`.
- The **Firestore field names are the specification's**
  (`villeDepart`, `placesRestantes`, `conducteurId`…). They are not translated.

Any departure from these points is discussed with the user before being coded.

## 2. Working method

One milestone at a time. For each one: state the goal → explain the design
**before** touching any file → implement → explain the engineering reasoning →
give the exact verification commands → a Git checkpoint.

**Language: the project's documents are in English.** On 2026-12-07 the user
said they do not read French well, and asked for everything to be translated.
Two exceptions, and they are not preferences:

- **The application's interface stays in French** — an explicit specification
  constraint ("Interface **en français**").
- **The Firestore field names stay in French** (see §1).

Commit messages are in French (a grader reads the history) and are summarised in
English in the conversation.

- Small commits, conventional prefixes (`feat`, `fix`, `docs`, `chore`,
  `refactor`, `test`).
- One `feature/*` branch per milestone, merged with `git merge --no-ff`.
- **Never claim something works without having run it.**
- Two clarifying questions at most at a time.
- Decisions are written Decision / Options / Recommendation / Reasoning /
  Trade-offs, and end up in `DECISIONS.md`.

The user is a beginner in Android: explain concepts before using them, and aim
for them to understand, not merely for the code to run.

## 3. Where things stand

- `main` clean and pushed to `github.com/amine-salem/CovoitFSM` (private).
- **Milestones 0 to 10 finished** (M10 except the real-device test), 11 ongoing.
- The **8 Activities** of the specification exist.
- Build and tests: `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`
  → **32 unit tests**.
- Firebase project `covoitfsm`, Firestore in **europe-west8 (Milan)**, rules in
  production mode.
- Rules and indexes are deployed **from the repository**:
  `firebase deploy --only firestore:rules`.

## 4. The architecture, in brief

```
Activities + XML  →  ViewModel  →  Repository  →  Firebase
```

Dependencies only run in that direction. **An Activity imports no Firebase
class.**

- `ui/common/Resource<T>` — screen state (loading / success / error), carries an
  `R.string` id, not a text. The ViewModel chooses the message without ever
  holding a `Context`.
- `data/firestore/Reponse<T>` — the data layer's result (present / absent /
  error), neutral. Two distinct types, deliberately: see **D13**.
- `DocumentLiveData` / `QueryLiveData` — register the listener in `onActive()`,
  remove it in `onInactive()`. A listener leak becomes impossible by
  construction, not by discipline.
- `ui/common/TraducteurErreur` — the only place that knows the Firebase
  exception types.
- Business logic has three homes: `util/Validation` (user convenience), the
  transactions (consistency), and the **security rules** (the only real
  protection).

## 5. The structuring decisions

All in `DECISIONS.md`. The ones that carry the rest:

- **D7 — phone numbers.** Each side copies **its own** number into a private
  sub-document. A passenger cannot write the driver's number, since they have no
  right to read it. The rules authorise reads document by document, never field
  by field.
- **D8 — booking id `{trajetId}_{passagerId}`.** The rules cannot query, only
  `exists()` / `get()` on an exact path. Free side effect: a double booking is
  impossible.
- **D11 — `terminé` is never stored.** With no server, nothing could write it at
  the right moment; searches filter `dateHeure > now`.
- **D10 — no trip editing in the MVP**, which keeps the trip rules very strict.
- **D16 / D17 — the rules are tested on the local emulator**, and the two
  defects it revealed.
- **D19 — rules are not filters.** On a query, Firestore evaluates the rule
  against the **query's constraints**, not against the documents:
  `resource.data` only contains the filtered fields, and reading any other field
  **makes the rule fail**. Hence `get(field, '')` in the rules, and **every
  query filters on the field that authorises it**. Never to be "simplified" by
  removing a filter that looks redundant.
- **D18 — the cancellation cascade has limits, and they are accepted.** The
  rules cannot enumerate a collection, so they cannot require the cascade; and
  the query listing the bookings is outside the `WriteBatch`. A transaction
  would be impossible: it only reads references.
- **D20 — a booking's trip is listened to, not copied**, unlike `conducteurId`:
  what changes is not duplicated.
- **D21 — the driver's number requires a `confirmée` booking**, not a bare
  `exists()`: cancelling does not delete the booking (D8), so the old rule let
  the number be read after a cancellation.
- **D22 — a trip's contact must belong to that trip.** The write rule only asked
  "I declare myself conducteurId": any signed-in student could overwrite any
  trip's phone number. Fixed with a `getAfter()` on the parent trip — a `get()`
  would break publication, which writes both documents in a single batch.

## 6. Environment traps (the ones that cost dearly)

- **The Firebase CLI requires a JDK ≥ 21**, while `JAVA_HOME` points at a JDK
  17. To be forced for those commands:
  `$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot"`
- **Port 8080 is already taken** on this machine: the Firestore emulator runs on
  **8099** (see `firebase.json`).
- Git Bash rewrites `/sdcard/...` paths → `MSYS_NO_PATHCONV=1` for `adb shell`.
- `UID` is a **read-only** variable in bash: assigning to it fails silently and
  leaves the system value in place.
- The shell deforms non-ASCII. Send accents as `\u00e9` in JSON, and prefer
  Python (`PYTHONIOENCODING=utf-8`) over curl as soon as an accent is involved.
- `adb shell input text` **swallows commas**.
- **Android 15 draws edge to edge**: content runs under the system bars. Every
  screen calls `Bords.appliquer(findViewById(R.id.racine))`. Any new screen must
  do the same.

## 7. Testing techniques that work

- **Rules**: `firebase emulators:start --only firestore --project covoitfsm`,
  then `python tests\regles\suite_regles.py` and `course_derniere_place.py`.
  In production a refusal boils down to "Missing or insufficient permissions";
  the emulator gives **the line and the cause**. That is how the D17 defects were
  found, after four plausible hypotheses had been eliminated for nothing.
- **A refused query is not diagnosed like a refused read.** If reading a
  document passes but the query returning it fails, it is D19: look for a field
  read by the rule but not filtered by the query. The emulator names it
  (`Property X is undefined on object. for 'list'`).
- **Two users with a single emulator**: `tests/production/` — the screen plays
  one user, an **authenticated script** plays the other (Auth REST + Firestore
  REST, no special privilege). It is also the only way to **see** F6's real time
  on a single device: the write arrives from elsewhere while the screen stays
  open.
- `uiautomator dump` also gives `clickable`, so a view's non-clickability is
  **verified** instead of assumed.
- **Interface**: `adb shell uiautomator dump /sdcard/ui.xml` to get the exact
  positions. Never guess coordinates from a screenshot.
- `Spinner` drop-downs **ignore scripted taps**. Use the directional pad: tap
  the spinner, then `KEYCODE_DPAD_DOWN` × n, then `KEYCODE_ENTER`. And
  **several `KEYCODE_DPAD_DOWN` in a single `adb` command get lost on the way**
  (eight asked for, six received): check the chosen value instead of relying on
  the number of key presses.
- **Cancelling a booking leaves a `PERMISSION_DENIED` in the logcat**, and that
  is normal: the rule withdraws access to the contact (D21) as soon as the
  status becomes `annulée`, while the Firestore listener is still in place an
  instant later. A **lasting** refusal, on the other hand, would be a real
  disagreement between the rule and the screen.
- `adb shell am force-stop` before relaunching, otherwise `onCreate()` is not
  replayed and you test the old state.
- `addOnFailureListener(this, …)` is tied to the Activity: it delivers nothing
  while the screen is stopped. A sleeping emulator then looks like a callback
  that never fires.
- **Plurals follow the DEVICE's language, not the strings' language.** The
  emulator is in `en-US`, so zero takes the `other` form and a French interface
  shows "0 passagers". Do not conclude there is a resource defect.

**Cross-cutting lesson**: **five** test harnesses silently deformed their own
inputs in this project — the latest announced "overbooking is possible" when its
own first commit had in fact been refused. Check the tool before blaming the
code, and make the harness say *which* of the two things failed.

## 8. Test data in Firebase

- Accounts: `m10.conducteur@fsm.tn` and `m10.passager@fsm.tn`, created at
  Milestone 10, **passwords in `tests/comptes.local.md`** (ignored by Git).
  They are the only ones that can be signed back into at will; their phone
  numbers, `21000001` and `22000002`, are deliberately recognisable.
- The older ones: `etudiant.test@fsm.tn`, `conducteur.test@fsm.tn`, and the
  account whose profile is named "amine" (phone 92336348), which is the session
  signed in on the emulator. **Their passwords are not recorded** — so **do not
  sign out of "amine"** without having reset it from the console first.
- ⚠️ **"amine" and "Mohamed Amine Salem" are TWO distinct accounts** (verified
  at M11). "amine" is the emulator's session and only drives the cancelled Gafsa
  trip and "Portail test F10"; "Mohamed Amine Salem" (uid `wIvTQtrH…`) drives
  `test-ok-1` and the trip to Béja. A trip detail offering "Réserver une place"
  instead of the passenger list is therefore not a defect: it is the other
  account.
- The trip **"Portail test F10"** (Monastir → Siliana, 7 December 2026, driven
  by "amine"), with a **confirmed** booking from `m10.passager`: that is the one
  used to verify the driver half of F10. Throwaway, but its date passes on
  7 December.
- `test-ok-1` now carries a **confirmed** booking from `m10.passager`, hence
  "3 seats left of 4". Harmless, but `m10.passager` can never book that trip
  again (D8).
- Trips: `test-ok-1` (Monastir → Sfax, January 2027, driven by the personal
  account), `test-resa-1` (Monastir → Tunis, February 2027, 2 seats, driven by
  `conducteur.test`), and a **Monastir → Béja of 7 December 2026, already
  `annulé`** — published then cancelled to verify F9. It is invisible in search
  and serves as an example of the "Annulé" state in "Mes trajets". The rules
  forbid deletion, so it stays.
- **A `confirmée` booking exists** on `test-resa-1` (the test student account),
  hence "1 seat left of 2". **Do not cancel it**: the rules refuse a return from
  `annulée` to `confirmée` and the id is deterministic (D8), so that same
  account could never book that trip again. It is what makes F10 demonstrable,
  and it serves M10.
- A **Monastir → Béja trip of 7 December 2026 is active** (driven by the
  "Mohamed Amine Salem" profile, 4 seats): that is the example of a trip with no
  booking. The old cancelled Béja stays in the database, invisible to search.
- The two Milestone 10 trips, recognisable by their meeting point, are
  **throwaway and already consumed**: "Portail M10 A" (Monastir → Gafsa,
  cancelled with its cascade) and "Portail M10 B" (Monastir → Sousse, active,
  with two cancelled bookings). The rules forbid deleting them. For a fresh run,
  republish — a cancelled booking never becomes confirmed again (D8).
- The other booking, the M7 one, is `annulée` and has no `conducteurId` — with
  no consequence: the passenger list filters on `statut == confirmée`.

## 9. Still open

- **The real-device test** — required by the specification, postponed three
  times, and explicitly set aside at Milestone 10. To be done at Milestone 11.
- The cascade has only been verified with **one** passenger (M10). Nothing in
  the code distinguishes one passenger from three, but that is not the same
  sentence as "verified".
- The default launcher icon (Milestone 11).
- The phone number of the "saif" profile was not re-checked after a false
  deletion alarm (nothing had been lost).
- Feature branches are kept, not deleted.

## 10. Next step

**Milestone 11** — the defense, in emergency mode (it takes place on 7 or
8 December 2026):

- ✅ `COMPRENDRE.md` — the project explained, to answer the questions.
- ✅ The defense slides, 12 slides in English (published artifact).
- ✅ `SOUTENANCE.md` — the demo script and the forbidden actions.
- ✅ **The backup demo video** (`adb shell screenrecord`), provided for by §9 of
  the specification against a network failure. Three clips in `demo-secours/`
  (ignored by Git).
- ✅ **The F10 gap is closed**: `lignePassager()` in `TrajetDetailActivity`
  makes a passenger's line clickable and opens the dialer. Verified by
  `uiautomator dump` (`clickable="true"`) and then by the `ACTION_DIAL` intent
  in `adb logcat -s ActivityTaskManager`.
- ✅ **The D22 fix is deployed** (2026-12-07), verified by
  `python tests\production\scenario_contact.py attaque` → `403 -> 403`.
- ☐ **The real-device test**, required by the specification and postponed three
  times.
- ☐ The launcher icon (the default system icon is still in place).
- ☐ `ARCHITECTURE.md` describes the state at M4; `COMPRENDRE.md` replaces it for
  the defense, but it still needs refreshing — and translating.
- ☐ `PROGRESS.md` and the code comments are still in French (translation
  pending).
- ☐ Reset the password of the "amine" account from the Firebase console: it is
  not recorded, and the demo needs to sign out (see `SOUTENANCE.md` §0).

The optional features **O1 to O6** only start after that, and only if the MVP is
delivered.
