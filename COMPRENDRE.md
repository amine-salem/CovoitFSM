# Understanding CovoitFSM

**Read this once end to end (twenty minutes), then re-read it in five before the
defense.** It is not projected: it is what you use to **answer questions**. The
slides tell the story; this explains it.

Written in English because it is for **you**. The sentences you will actually
**say out loud** are given in French, in quotes, because the jury is French.

It replaces `ARCHITECTURE.md` for this purpose — `ARCHITECTURE.md` describes the
Milestone 4 state and has fallen behind.

---

## 1. What the app does, in one sentence

A student at FSM publishes a car trip they are going to make; other students
search for it, book a seat, and both sides get each other's phone number —
**but only after the booking**.

The whole thing is **three Firestore collections** and **eight screens**. There
is **no server**: the app talks to Firebase directly, and Firebase is what
decides who may do what.

---

## 2. The three layers, and the one rule that holds them

```
Activities + XML   →   ViewModel   →   Repository   →   Firebase
   (what you see)     (what is known)  (what is read)
```

The arrows go **one way only**. The concrete rule, the one a jury can check in
three seconds:

> **No Activity imports a Firebase class.**

What each layer knows, and more importantly what it **does not**:

| Layer | It knows | It does not know |
|---|---|---|
| **Activity** (`ui/...Activity`) | how to show views, react to taps, read a `Resource` | that Firestore exists; how a document is written |
| **ViewModel** | the screen's state, which French message to show | what a view is; it holds **no `Context`** |
| **Repository** (`data/repository`) | collections, transactions, write batches | which text the user will read |
| **Firebase** | storing, and **refusing** | everything else |

### Why this is not decoration

Two problems genuinely hurt in a Firestore app, and these layers fix both **by
construction** (D1):

1. **Screen rotation.** Android destroys and recreates the Activity. Without a
   `ViewModel` the query restarts and the state is lost. The `ViewModel`
   survives rotation; the screen reconnects to state that is already there.
2. **Listener leaks.** A forgotten Firestore listener keeps receiving data for a
   destroyed screen. `DocumentLiveData` and `QueryLiveData` attach the listener
   in `onActive()` and remove it in `onInactive()`: the leak becomes
   **impossible**, not "avoided if you remember".

### The two result types, and why there are two (D13)

This is the likeliest trick question, because it looks like duplication.

- `data/firestore/Reponse<T>` — a **data layer** result: present, absent, or a
  raw exception. **Neutral**, no text.
- `ui/common/Resource<T>` — a **screen** state: loading, success, error, and it
  carries an **`R.string` id**, which is a display decision.

If `DocumentLiveData` returned `Resource`, the **data** layer would depend on
the **UI** layer: exactly the reverse of the arrows. A repository has no
business deciding which French sentence the user reads. The ViewModel converts
one into the other — and `ui/common/TraducteurErreur` is the **only** place in
the project that knows Firebase exception types (D14).

**Say it like this:** « `Resource` porte un identifiant `R.string`, donc un
choix d'affichage. La mettre dans la couche données inverserait le sens des
dépendances. »

---

## 3. A booking, end to end

This is the likeliest question from your teacher: *"show me what happens when
you tap Book"*. The answer, class by class:

1. **`TrajetDetailActivity`** — the user taps "Réserver". The Activity does one
   thing: `viewModel.reserver()`. It does not know what a transaction is.
2. **`TrajetDetailViewModel`** — calls `ReservationRepository.reserver()` and
   publishes `Resource.chargement()`: the button disables, the screen says
   "in progress".
3. **`ReservationRepository.reserver()`** — first reads **the passenger's own
   phone** from `users/{uid}/prive/contact`. Why before, and not inside? Because
   a Firestore transaction requires **all reads before any write**, and that
   document has nothing to do with the seat counter. No phone →
   `TelephoneManquantException`, and we stop there: without a number the driver
   could not reach their passenger, so F10 would be silently broken.
4. **The transaction** (`executerReservation`), in order:
   - **reads**: the trip, then the booking `{trajetId}_{passagerId}`;
   - **checks**: the trip exists, it is `actif` and not in the past, it is not
     my own trip, I do not already hold a confirmed booking, and **at least one
     seat is left**;
   - **writes**: the booking (`statut = confirmée`) **and**
     `placesRestantes - 1`, in the **same** transaction.
5. **The security rules** replay their own version of those checks, on Google's
   side. If they refuse, nothing is written.
6. **The return trip** — the `Task` succeeds or fails; the ViewModel turns the
   exception into `Resource.erreur(R.string.…)`; the Activity shows the
   sentence.
7. **And with nobody reloading anything**: the **driver's** screen, left open
   elsewhere, sees `placesRestantes` go from 2 to 1 and the passenger appear.
   That is the real-time listener, not a refresh.

---

## 4. The three homes of business logic

The same rule is sometimes written **twice** in this project. That is not an
oversight, and being able to say so is the difference between "I copied this"
and "I understand this".

| Where | Its job | What happens if you remove it |
|---|---|---|
| **`util/Validation`** | user comfort | the user gets an incomprehensible server refusal instead of a message under the field |
| **The transactions** (`ReservationRepository`) | consistency | two passengers get the same seat, **with no error at all** |
| **The security rules** (`firestore.rules`) | **the only real protection** | anyone reads or writes anything with twenty lines of SDK |

The sentence to remember, and to say as it stands:

> **L'écran est un confort. La règle est la sécurité.**
> *(The screen is a convenience. The rule is the security.)*

The Firebase SDK is a public library. If the rule allows it, the data is
reachable — whether or not a screen displays it. Hiding a field in the UI is not
security (that is the whole reasoning behind D7 and D21).

`Validation`'s bounds (name between 3 and 60 characters) repeat the rules'.
**That is real duplication**, accepted and documented on both sides (D15):
dropping the client check degrades the messages, dropping the rule makes the
limit bypassable. It is a chore, not a design flaw.

---

## 5. The data model

**Three collections**, plus **two private sub-documents**:

```
users/{uid}                     nom, ville, dateInscription          any signed-in user
  └── prive/contact             telephone                            OWNER only

trajets/{trajetId}              conducteurId, villeDepart,           any signed-in user
                                villeArrivee, dateHeure,
                                placesTotal, placesRestantes,
                                prixParPlace, pointRencontre,
                                statut  ("actif" | "annulé")
  └── prive/contact             conducteurId, telephoneConducteur    driver + CONFIRMED passenger

reservations/{trajetId}_{passagerId}
                                trajetId, passagerId, conducteurId,  that passenger + the
                                statut ("confirmée" | "annulée"),    trip's driver
                                dateReservation, telephonePassager
```

The **field names are the ones from the spec** — we do not translate them, it is
a module constraint. (This is also why the French names stay in the code.)

### Why the phone is not in the profile (D7)

Because **Firestore rules allow reads document by document, never field by
field.** If `telephone` sat in `users/{uid}` next to `nom` and `ville` — as the
spec suggests — then "the phone is only visible after booking" would be
**impossible to enforce**: allowing the profile to be read would allow the
number to be read.

The solution in one sentence: **each side copies its own number into a document
whose readers are already the right people.**

- the driver writes their number into `trajets/{id}/prive/contact` when
  publishing;
- the passenger writes theirs into the booking;
- `users/{uid}/prive/contact` stays the master copy, private.

And why not simply copy the driver's number into the booking? Because the
**passenger** is the one creating the booking: they would have to **write** a
number they are not yet allowed to **read**. To copy a value you must first be
able to read it. Having each side copy its own number removes the loop — and
covers F10 in **both** directions.

**The trade-off, say it before they find it:** the number is stored in several
places. Changing it in your profile leaves the copies in already-published trips
stale. The master copy is the profile; refreshing your active trips is work to
plan, not free.

**Say it like this:** « Les règles autorisent la lecture document par document,
jamais champ par champ. Donc chacun recopie son propre numéro là où les lecteurs
sont déjà les bonnes personnes. »

### Why the booking id is not auto-generated (D8)

`reservations/{trajetId}_{passagerId}` is **deterministic**, and that is what
makes the phone protection **expressible at all**: a security rule **cannot run
a query**. It can only check an **exact path** with `exists()` or `get()`. With a
random id, the rule "has this passenger booked this trip?" could not be written.

Free side effect: two bookings by the same passenger on the same trip would
**collide**, so it is structurally impossible. Which is exactly F6, "book **one**
seat".

---

## 6. The module's two non-negotiable points

The spec names two. Here is how each holds.

### a) You cannot overbook — the transaction

The scenario that breaks any naive code: **one** seat left, two passengers tap
"Réserver" at the same time.

```
        naively (two writes)                    with a transaction
   A reads placesRestantes = 1            A reads (version 7)
   B reads placesRestantes = 1            B reads (version 7)
   A writes 0       ✅                     A commits → version 8        ✅
   B writes 0       ✅  ← same seat!        B: "version 7 is stale"
                                              → Firestore RE-RUNS the block
                                              → re-reads 0 seats
                                              → PlusDePlaceException    ❌ refused
```

Firestore uses **optimistic concurrency control**: the transaction remembers the
version of every document it read and only commits if nothing moved. Otherwise
it **re-runs the whole block** on fresh data — and our `placesRestantes <= 0`
check, which is **inside** the transaction, cleanly refuses the second one.

The rules check it too, on their side, and **more precisely than on the first
attempt**: they require a **transition** (no booking before, `confirmée` after)
rather than the mere existence of a confirmed booking. Otherwise a passenger who
had already booked could decrement the seats as many times as they liked — that
is defect **D17b**, found on the emulator.

It is proven, not assumed: `tests/regles/course_derniere_place.py`.

### b) The phone is only visible after booking

Three locks, weakest to strongest:

1. **The document** (D7) — the number lives in a separate sub-document, because
   a rule cannot filter fields.
2. **The read rule** (D21) — it does not require "a booking exists", it requires
   a **`confirmée`** booking:

   ```
   allow read: if estProprietaire(resource.data.conducteurId)
               || (estConnecte() && jeReservaisDeja());
   ```

   `jeReservaisDeja()` does `exists()` **then**
   `get(...).statut == 'confirmée'`. Why? Because **cancelling does not delete
   the booking**: deletion is forbidden and the id is deterministic, so the
   document stays with `statut = annulée`. An `exists()` alone let a passenger
   who had cancelled **keep reading the driver's number**. The screen was
   already hiding it — which is precisely the difference between a screen and a
   protection.

3. **The write rule** (D22) — it requires the contact to belong **to that trip**:

   ```
   allow create, update: if estProprietaire(request.resource.data.conducteurId)
                         && request.resource.data.keys()
                              .hasOnly(['conducteurId', 'telephoneConducteur'])
                         && getAfter(.../trajets/$(trajetId))
                              .data.conducteurId == request.resource.data.conducteurId;
   ```

   Before this fix the rule only asked that the author declare **themselves** as
   `conducteurId`, never that they be the driver of **that** trip: any signed-in
   student could overwrite any trip's driver phone with their own, and a
   passenger would have called it.

   **Why `getAfter()` and not `get()`** — this is the detail worth the detour: at
   publication the trip and its contact are written in **one batch**, and every
   write in a batch is evaluated against the state **before** it. A `get()` would
   not see the trip yet and would refuse **every publication**. `getAfter()`
   reads the post-commit state, so the two writes validate together.

**Order matters**: `exists()` **before** `get()`. A `get()` on a missing document
**raises an error** instead of returning `false`, and a rule that raises
**refuses**. That is defect **D17a**, which blocked every first booking.

---

## 7. Real time

```java
// DocumentLiveData / QueryLiveData
onActive()    → addSnapshotListener(...)   // somebody is watching
onInactive()  → listener.remove()          // nobody is watching
```

`LiveData` knows when it is **observed** by a live screen. So the Firestore
listener is attached on arrival and removed when the screen goes to the
background — **without a single cleanup line in the Activities**.

Same principle as the layers: we do not ask the developer to be disciplined, we
make the mistake impossible.

Visible consequence in the demo: the driver's screen updates **while** a
passenger books from somewhere else. Nothing to reload, no button.

And a neighbouring case (D20): "Mes réservations" needs the trip's cities, which
are not in the booking. We **listen** to each trip and recombine in a
`MediatorLiveData`, instead of copying a frozen summary. Why the opposite of
`conducteurId`, which we do copy? Because `conducteurId` **never changes**,
whereas a trip's status **does** — and the one state this screen absolutely must
get right is "this trip was cancelled". A frozen copy would display exactly the
stale information the user needs to see change. **What changes is not
duplicated.**

---

## 8. The most transferable lesson: "rules are not filters" (D19)

Symptom: reading the bookings **one by one** worked; the **query** that listed
them was refused. The emulator named the cause:

```
Property passagerId is undefined on object. for 'list'
```

Explanation: on a **single** document read, `resource.data` is the real document.
On a **query**, Firestore **does not read the documents** to decide — it
evaluates the rule against the **query's constraints**. So `resource.data`
contains only the **filtered** fields, and reading any other field does not
return `false`: it **raises an error**, which refuses the **entire** query.

Two consequences, inseparable:

1. In the rules: `resource.data.get('champ', '')`, **never** `.champ`.
2. On the client: **every query filters on the field that authorises it** —
   `passagerId` for "Mes réservations", `conducteurId` for the passenger list.
   **That filter is not a convenience, it is a validity condition.** Never
   "simplify" it away.

And one objection to defuse: that filter weakens **nothing**. A student who
queries with `conducteurId == their own uid` gets an **authorised but empty**
answer. *Authorised does not mean they can see anything.*

**Say it like this:** « Sur une requête, Firestore évalue la règle contre les
contraintes de la requête, pas contre les documents. Donc toute requête doit
filtrer sur le champ qui l'autorise. »

---

## 9. The decisions that carry the rest

One line each. The detail is in `DECISIONS.md` (in French — that one is for the
grader).

| | Decision | Why, in one sentence |
|---|---|---|
| **D1** | light MVVM (`ViewModel` + `LiveData`), no Hilt | fixes rotation and leaks by construction; full Clean Architecture would be over-engineering |
| **D7** | phones in private sub-documents | rules cannot authorise field by field |
| **D8** | booking id `{trajetId}_{passagerId}` | a rule cannot query, only check an exact path |
| **D9** | cancelling a trip cancels its bookings, in one batch | one source of truth, and a batch is never half-applied |
| **D10** | no trip editing in the MVP | the only possible update becomes "switch to cancelled", so the rules stay very strict |
| **D11** | `terminé` is never stored, it is **computed** | with no server, nothing could write it at the right moment |
| **D13** | two types, `Reponse` and `Resource` | otherwise the data layer would depend on the UI |
| **D16** | rules are tested on the **emulator**, not in production | production says "insufficient permissions"; the emulator gives the **line** and the **cause** |
| **D17** | two defects found that way | (a) `get()` on a missing document **fails**; (b) a seat could be decremented several times |
| **D18** | the cascade is a **client** guarantee, not a rules one | a rule cannot enumerate a collection |
| **D19** | a query must filter on the field that authorises it | on a query the rule is evaluated against the constraints, not the documents |
| **D20** | a booking's trip is **listened to**, not copied | what changes is not duplicated |
| **D21** | reading the number requires a **`confirmée`** booking | cancelling does not delete the booking |
| **D22** | a trip's contact must belong **to that trip** | otherwise any signed-in student could overwrite any phone |

---

## 10. What the app does not do — and why that is a choice

Saying these limits **before** they are found completely changes their effect.

- **Trips cannot be edited** (D10). The driver cancels and republishes. It is
  not one of the ten MVP features (F3 publishes, F9 cancels), and going without
  it makes the trip rules far stricter.
- **The `terminé` status does not exist in the database** (D11). It is
  **derived** from `dateHeure`: searches filter `statut == "actif"` **and**
  `dateHeure > now`, and the UI shows "terminé" as a computed label. The
  alternative — letting the first client that reads a trip write its status —
  would force the rules to allow writing into someone else's trip: exactly the
  hole we are closing.
- **The cancellation cascade has two accepted limits** (D18), and neither can be
  worked around without a server:
  1. **the rules cannot REQUIRE the cascade** — they cannot enumerate a
     collection. They do forbid the driver from cancelling a booking **on its
     own** (via `getAfter()`, the trip must become `annulé` in the same commit),
     but nothing stops them cancelling the trip and leaving bookings
     `confirmée`;
  2. **the query is outside the batch** — a `WriteBatch` is atomic for its
     writes, but the list of bookings to cancel comes from a query run
     **before** the commit. A transaction could not do better: it only reads
     documents **named by reference**, never a query. This is not a comfort
     trade-off, it is an impossibility.

  Hence two safeguards: cancellation is **idempotent** (re-running it catches a
  late booking), and "Mes réservations" lets a `annulé` trip override a booking
  still marked `confirmée` — otherwise the passenger would go and wait for a
  trip that will not happen.
- **Offline**: the Firestore cache serves **reads**, but a **transaction fails**
  without network. So booking shows an explicit French error. That is not an
  oversight, it is Firestore transaction semantics.
- **No email verification, no notifications, no messaging, no map**: those are
  options **O1 to O6** in the spec, and they only start after the MVP. MVP first
  **was** the risk management.
- **Launcher icon**: still the default system icon.
- **Real-device test**: required by §4 of the spec, not done yet. Everything was
  verified on the AVD emulator.

---

## 11. How we know it works

Never say "it works": say **what was executed**.

| Evidence | What it covers |
|---|---|
| **32 unit tests** (`.\gradlew.bat :app:testDebugUnitTest`) | `Validation`, `Telephone`, the models — pure logic, no Android |
| **41 rule cases** on the Firestore emulator (`tests/regles/`) | who may read what, who may write what, and the race for the last seat |
| **Two-user scenarios** (`tests/production/`) | the cancellation cascade with a real passenger, and D21 **in production** (403 → 200 → 403) |
| **Manual runs on the AVD** | the eight screens, and real time seen with your own eyes |

**The method that unblocked everything** (D16): rules are tested on the **local
emulator**. In production a refusal is just "Missing or insufficient
permissions" — no line, no cause. The emulator runs the real rules engine and
gives the line **and** the cause. The defect that blocked every booking was
found in one run: `evaluation error at L240:22 for 'get', Null value error`,
after four plausible hypotheses had been eliminated for nothing.

**Two users with a single emulator**: the screen plays one user, and an
**authenticated script** (Auth REST + Firestore REST, with no special privilege)
plays the other. It is also the only way to **see** real time on a single
device: the write arrives from elsewhere while the screen stays open.

**What is not proven**, and should be said as such:

- the cascade has only been verified with **one** passenger; nothing in the code
  distinguishes one passenger from three, but that is not the same sentence as
  "verified";
- no **instrumented** tests (Espresso): the screen flows were run by hand and
  through `adb`, not automated;
- no real-device test.

**And one story worth telling**: **five** test harnesses silently deformed their
own inputs in this project. The last one announced "overbooking is possible"
when its own first commit had in fact been refused. Hence the rule: **check the
tool before blaming the code**, and make the harness say *which* of the two
failed.

---

## 12. Likely questions, and what to answer

**"Why Java and not Kotlin?"**
A module constraint: Java for behaviour, XML for presentation. No Kotlin, no
Compose. It was not a choice.

**"Why no server?"**
Firebase Authentication for identity, Cloud Firestore for data, and the
**security rules** play the role a backend would: they run on Google's side, on
every request, and the app cannot bypass them. The price is that the expressible
logic is limited — no loops, no queries, a cap on document accesses (10 for a
read, 20 per query). Several decisions in this project (D8, D11, D18) exist only
because of those limits.

**"What is a transaction, concretely?"**
A "read, decide, write" block that Firestore **re-runs** if any document it read
has changed meanwhile. Without it, two passengers read "1 seat" and both write
"0" **with no error at all** — a bug that is invisible in single-user testing and
guaranteed on demo day.

**"Why two result classes?"**
See §2: `Resource` carries an `R.string`, so a UI decision. Putting it in the
data layer would invert the dependency direction.

**"How do you prove you cannot overbook?"**
Twice. In the code, the check is **inside** the transaction. In the rules, the
decrement is only allowed when tied to a booking **transition** in the **same**
commit. And it is executed: `tests/regles/course_derniere_place.py`.

**"How do you stop a passenger reading a number without booking?"**
The number is in a **separate document** (rules do not filter fields), and the
rule requires a **`confirmée`** booking, not merely an existing one — because
cancelling does not delete the booking. Verified in production: refused, allowed
after booking, refused again after cancelling.

**"A bug you found yourself?"**
Three, all in the rules, and **none** found by a failing test: by re-reading.
D17 (two defects), D21 (the number still readable after cancelling), D22 (anyone
could overwrite a trip's phone). Each time: a test that **fails first**, then the
fix, then every suite re-run.

**"Does F10 work both ways?"**
Yes. The passenger taps the driver's number, the driver taps a passenger's line,
and both open the dialer — `ACTION_DIAL`, not `ACTION_CALL`: DIAL opens the
dialer and lets the user decide, **with no permission at all**. `ACTION_CALL`
would place the call directly and would require `CALL_PHONE`, which the spec does
not ask for.

**"What did you not do?"**
§10, in order: no trip editing, no options O1–O6, the cascade guaranteed by the
client rather than the rules, the default icon, and no real-device test.

**"What if you started again?"**
Rules first, screens after. The three defects fixed late (D17, D21, D22) all came
down to properties of the rules engine — `get()` failing on a missing document, a
query evaluated against its constraints — that a screen never reveals. And the
emulator **from day one**: four hypotheses eliminated for nothing before
installing it, then the cause named in a single run.
