# Decision log — CovoitFSM

Every significant decision, with the options considered and the reasoning.
A decision recorded here is not re-debated; it is amended explicitly.

Format: **Decision / Options / Choice / Reasoning / Trade-offs / Status**

Firestore field names stay in French (`villeDepart`, `placesRestantes`,
`conducteurId`…): they are a module constraint and must not be translated.

---

## D1 — Architecture: plain layers or MVVM?

- **Options**: (a) Activities call the repositories directly with callbacks;
  (b) light MVVM: `ViewModel` + `LiveData`, with no injection framework and no
  "use case" classes; (c) full Clean Architecture with Hilt and use cases.
- **Choice**: **(b) light MVVM.**
- **Reasoning**: the two problems that genuinely hurt in a Firestore app are
  **rotation** (query restarted, state lost) and **listener leaks**.
  `ViewModel` plus lifecycle-aware `LiveData` fix both structurally, rather
  than by remembering to be careful. (c) would be over-engineering for a
  student project.
- **Trade-offs**: one more concept to learn before the first screen, plus the
  `androidx.lifecycle` dependency. Option (a) starts faster but makes you write
  the same cleanup code eight times.
- **Status**: approved 2026-11-30.

## D2 — compileSdk / targetSdk / minSdk

- **Options**: (a) use `android-37.0`, already installed; (b) download API 36
  and match the spec exactly.
- **Choice**: **compileSdk 37, targetSdk 36, minSdk 26.**
- **Reasoning**: only `android-37.0` is installed, and the SDK has no
  `cmdline-tools`, so no platform can be installed from the terminal.
  `targetSdk` is only a manifest declaration and needs no download: the spec's
  "API 36" promise is therefore honoured with no manual step. API 37 is exactly
  the documented maximum for AGP 9.5.
- **Trade-offs**: `compileSdk` is 37 rather than 36. To align, install API 36
  through the SDK Manager and change one line of `app/build.gradle.kts`.
- **Status**: approved 2026-11-30, amended the same day (option (b) had been
  approved, then dropped for want of `cmdline-tools`).

## D3 — Repository return types

- **Options**: (a) expose the Firebase types (`Task<T>`, `Query`) all the way to
  the Activity; (b) `LiveData<Resource<T>>` for reads and `Task<Void>` for
  writes; (c) one callback interface per repository.
- **Choice**: **(b)**, with a small `Resource<T>` class carrying
  `{ LOADING | SUCCESS | ERROR }` + data + message.
- **Reasoning**: the loading / empty / success / error states are required.
  Without `Resource`, that becomes three booleans scattered per screen plus a
  nullable error string, and the states drift out of sync.
- **Trade-offs**: one more class. In exchange, every screen handles state
  identically.
- **Status**: approved 2026-11-30.

## D4 — Git branching strategy

- **Choice**: `main` always compiles; one `feature/*` branch per milestone,
  created **at the start** of that milestone, merged with `git merge --no-ff`
  and then kept.
- **Reasoning**: `--no-ff` keeps one visible merge commit per feature, so
  `git log --graph` tells the project's story — useful at the defense. Creating
  branches on demand means `git branch` always reflects reality.
- **Trade-offs**: a slightly busier history than fast-forward merges.
- **Status**: approved 2026-11-30. Details in `GIT_WORKFLOW.md`.

## D5 — Remote repository

- **Choice**: GitHub, **private** repository, created with `gh` **after** the
  first local commit.
- **Reasoning**: it lets you see `git remote add` and `push -u` with real
  content rather than an empty repository; a private repository avoids any
  question about publishing graded work. It can be made public at the defense.
- **Status**: approved 2026-11-30.

## D6 — `google-services.json`: committed or ignored?

- **Options**: (a) commit it; (b) ignore it and document how to regenerate it.
- **Choice**: **(b) ignored.**
- **Reasoning**: it is not a secret in the sense a password is — it ships inside
  the APK, and the real protection remains the security rules. But it does
  identify **your** Firebase project, and committing it to a repository that may
  become public invites strangers to burn your free quota. Ignoring it also
  forces the Firebase configuration to be documented properly.
- **Trade-offs**: a fresh `git clone` will not build until the file is
  re-downloaded from the Firebase console. To be documented in
  `ARCHITECTURE.md`.
- **Status**: approved 2026-11-30.

## D7 — Where to store phone numbers

- **Problem**: Firestore security rules authorise reads **per document, not per
  field**. The requirement "the phone number is only visible after booking" is
  therefore **impossible to enforce** if `telephone` sits in `users/{uid}` next
  to `nom` and `ville`, as the spec proposes.
- **Options**: (a) keep the spec's structure and hide the field in the UI;
  (b) copy the phone number into the booking at booking time; (c) a public
  document plus a private sub-document.
- **Choice**: **each side copies its own number into a document whose readers
  are already the right people.**
  - `users/{uid}/prive/contact.telephone` — the master copy, owner only.
  - `trajets/{id}/prive/contact.telephoneConducteur` — written by the
    **driver** at publication; readable by whoever holds a booking.
  - `reservations/{...}.telephonePassager` — written by the **passenger** at
    booking time; readable by that passenger and by the trip's driver.
- **Reasoning**: option (a) is not security — any student reads the whole
  document with the SDK. Option (b) as stated is **impossible**: the passenger
  is the one creating the booking, so they would have to **write** the driver's
  number while having no right to **read** it — and to copy a value you must
  first be able to read it. Having each side copy its own number removes the
  loop, and covers F10 in **both** directions (the driver must be able to call
  their passengers too).
- **Trade-offs**: the number is stored in several places. Changing it in
  `ProfilActivity` leaves the copies in already-published trips stale. The
  master copy stays `users/{uid}/prive/contact`, and a driver may legitimately
  refresh their own active trips — work to plan, not free.
- **Status**: approved 2026-11-30. A documented deviation from the spec's data
  model; the field names are unchanged.

## D8 — Deterministic booking id

- **Choice**: `reservations/{trajetId}_{passagerId}` instead of an
  auto-generated id.
- **Reasoning**: security rules **cannot run a query**; they can only check an
  exact path with `exists()` / `get()`. Without a deterministic id, the rule
  protecting the driver's phone number is inexpressible. Free side effect: a
  double booking by the same passenger becomes structurally impossible (id
  collision).
- **Trade-offs**: a passenger can only book one seat per trip — which matches
  F6 ("book **one** seat").
- **Status**: approved 2026-11-30.

## D9 — Cancelling a trip that has confirmed bookings (F9)

- **Options**: (a) trip `annulé`, bookings untouched; (b) an atomic cascade;
  (c) forbid cancellation when bookings exist.
- **Choice**: **(b)** — the trip goes to `annulé` and all its `confirmée`
  bookings go to `annulée`, in a single `WriteBatch`.
- **Reasoning**: one source of truth, passengers see the real state in "My
  bookings", and the batch is atomic so it is never half-applied.
- **Trade-offs**: `annulée` then means both "the passenger cancelled" and "the
  driver cancelled the trip". If the UI must tell them apart, an extra value
  will be needed.
- **Status**: approved 2026-11-30.

## D10 — Editing a trip

- **Choice**: **no editing in the MVP.** The driver cancels and republishes.
- **Reasoning**: the spec's actor table mentions "edit", but editing is **not
  one of the ten MVP features** (F3 publishes, F9 cancels). A very useful
  consequence: the only update a driver can make to a trip is setting `statut`
  to `annulé`, which makes the security rules markedly stricter.
- **Trade-offs**: a typo in the meeting point forces you to cancel the existing
  bookings.
- **Status**: approved 2026-11-30.

## D11 — Who finishes a trip?

- **Problem**: with no server and no scheduled task, nothing can move a trip to
  `terminé` once its departure time has passed.
- **Options**: (a) derive it from the date; (b) the driver marks the trip
  finished; (c) a lazy write by the first client that reads the trip.
- **Choice**: **(a) derived from `dateHeure`, never stored.** Searches filter
  `statut == "actif"` **and** `dateHeure > now`; the UI shows "finished" as a
  computed label.
- **Reasoning**: (c) would force the rules to let anyone write into someone
  else's trip — exactly the hole we want to close. (b) depends on the driver
  remembering, so the date filter would still be needed anyway: you would end up
  with both mechanisms.
- **Trade-offs**: the stored field therefore only ever holds `actif` or
  `annulé` — a documented deviation from the spec's three values, the third
  being computed. Requires a Firestore composite index.
- **Status**: approved 2026-11-30.

## D12 — Firebase project configuration

- **Project**: `covoitfsm` (permanent id).
- **Google Analytics**: **disabled**. It adds SDKs and consent obligations an
  MVP has no need of, and enabling it would also have required accepting the
  Google Analytics terms.
- **Cloud Firestore, Standard edition**: the Enterprise edition is paid and
  brings nothing here.
- **Location: `europe-west8` (Milan)** — **permanent, not changeable**. It is
  the Firestore region closest to Tunisia (Tunis–Milan about 600 km, against
  about 1600 km for Belgium). The real difference is tens of milliseconds: the
  choice is defensible, not decisive.
- **Starting rules: production mode** (`allow read, write: if false`). Test mode
  would open the database to everyone for 30 days. The real rules arrive at
  Milestone 10; until then everything is refused, which is the right default.
- **Scheduled backups**: not enabled, they require the paid Blaze plan. The
  project stays on the free Spark plan.
- **Authentication**: the `Email/Password` provider is enabled. Passwordless
  email links stay disabled: F1 asks for an email **and** a password.

**A useful consequence for testing**: with rules in production mode, a read from
the app must return `PERMISSION_DENIED`. That is the **expected** result and it
proves three things at once — the request left, it found the right project, and
the rules are being applied. An `UNAVAILABLE` error would instead mean a network
or configuration problem.

**Status**: applied 2026-11-30.

## D13 — Two result types: `Reponse` and `Resource`

- **Problem**: `Resource<T>` lives in `ui.common` and carries an `R.string` id,
  which is a display decision. If `DocumentLiveData` used it, the **data** layer
  would depend on the **UI** layer — the exact reverse of the dependency
  direction in `ARCHITECTURE.md`.
- **Options**: (a) move `Resource` into a neutral package; (b) let the data
  layer return a type of its own, translated by the ViewModel.
- **Choice**: **(b)**. `data.firestore.Reponse<T>` is neutral — data, absence,
  or a raw exception. The ViewModel translates it into `Resource<T>`.
- **Reasoning**: a repository has no business deciding which French text the
  user will see. Option (a) would have put a class carrying `R.string` ids into
  a neutral package, which moves the problem without solving it.
- **Trade-offs**: two types instead of one, and a conversion to write in every
  ViewModel. In exchange, the dependency rule actually holds.
- **Status**: applied 2026-12-05.

## D14 — `TraducteurErreur`, one single place that knows Firebase exceptions

- **Choice**: extract the Firebase-exception-to-French-message translation into
  `ui.common.TraducteurErreur`, used by every ViewModel.
- **Reasoning**: `ProfilViewModel` needed the same translations as
  `AuthViewModel`. Duplicating them guaranteed that one day the two screens
  would say different things about the same failure.
- **Accepted trade-off**: this class imports Firebase types even though it lives
  in `ui`. The rule "the UI knows nothing of Firebase" targets the
  **Activities**; choosing a message is a UI decision, and concentrating that
  knowledge in one file beats scattering it.
- **Status**: applied 2026-12-05.

## D15 — Validation bounds duplicated between client and rules

- **Observation**: `Validation.NOM_MIN/NOM_MAX` (3 and 60) repeat the bounds
  written in `firestore.rules`. That is real duplication, and nothing stops them
  drifting apart.
- **Choice**: accept it and document it on both sides rather than remove either.
- **Reasoning**: the two checks have different jobs (D7, "validation vs rules").
  Removing the client check would give an incomprehensible server refusal;
  removing the rule would make the limit bypassable. Keeping them aligned is a
  chore, not a design flaw.
- **Status**: applied 2026-12-05.

## D16 — Rules are tested on the local emulator, not in production

- **Problem**: in production a refusal boils down to "Missing or insufficient
  permissions". No line, no cause. Isolating the offending condition would have
  meant deploying weakened rules to the real database.
- **Choice**: **Firebase Local Emulator Suite** (`firebase emulators:start
  --only firestore`), with a Python test suite in `tests/regles/`.
- **Reasoning**: the emulator runs the real rules engine and gives the line AND
  the cause. The defect that blocked every booking was found in a single run:
  `evaluation error at L240:22 for 'get', Null value error`. Weakening
  production rules to debug faster is exactly the shortcut not to take.
- **Trade-offs**: the Firebase CLI requires JDK **21 or later**, while
  `JAVA_HOME` here points at JDK 17. It has to be forced for that command (see
  `tests/regles/README.md`).
- **Status**: applied 2026-12-06.

## D17 — Two rule defects found thanks to the emulator

**a) Reading a missing document makes the rule FAIL, it does not return false.**
The read rule did `resource.data.passagerId`. On a non-existent document
`resource` is null and the expression raises an error: the read is refused. But
the booking transaction READS the booking before creating it — so every first
booking was refused. The "absent" case is now handled separately, and is only
allowed on an id ending with the caller's uid, so nobody can probe other
people's bookings.

**b) A seat could be decremented several times.**
The trip rule required "a confirmed booking exists after the commit" — also true
for someone who already had one. A passenger who had booked once could therefore
decrement the seats as often as they liked. The rule now requires a
**transition**: no booking before and confirmed after in order to decrement,
confirmed before and cancelled after in order to give a seat back. `exists()` is
mandatory before `get()`, for the same reason as in (a).

- **Status**: fixed and verified 2026-12-06, 9 cases out of 9.

## D18 — What the cancellation cascade cannot guarantee (D9 under test)

- **Problem**: D9 settled on an atomic cascade. Implementing it revealed two
  limits, and neither can be worked around without a server.
- **Limit 1 — the rules cannot REQUIRE the cascade.** A security rule cannot
  enumerate a collection. It can forbid the driver from cancelling a booking in
  isolation (done: the rule requires, via `getAfter()`, that the trip become
  `annulé` in the same commit), but nothing stops the trip being cancelled while
  bookings stay `confirmée`. The cascade is a **client** guarantee, not a rules
  one.
- **Limit 2 — the query is not in the batch.** A `WriteBatch` is atomic for its
  writes, but the list of bookings to cancel comes from a query executed
  **before** the commit. A passenger who books in between keeps a confirmed
  booking on a cancelled trip.
- **Why not a transaction**: a Firestore transaction only reads documents
  **named by reference**, never a query. It therefore cannot express this
  operation at all. This is not a comfort trade-off, it is an impossibility.
- **Accepted consequences**: cancellation is **idempotent**, so re-running it
  catches a booking that arrived late. And the UI does not trust the two
  statuses separately: in "My bookings", a trip that is `annulé` overrides a
  booking still marked `confirmée`, otherwise the passenger would go and wait
  for a trip that will not happen.
- **Status**: applied and tested 2026-12-06. The test
  `tests/regles/annulation_conducteur.py` **asserts the limit** instead of
  passing over it in silence.

## D19 — "Rules are not filters": a query must filter on the field that authorises it

- **Problem**: the passenger list of a trip was refused even though reading the
  same documents one by one worked. The emulator named the cause:
  `Property passagerId is undefined on object. for 'list'`.
- **Cause**: on a **single** document read, `resource.data` is the real
  document. On a **query**, Firestore does not read the documents in order to
  decide: it evaluates the rule against the **query's constraints**. So
  `resource.data` contains only the filtered fields, and reading any other field
  does not return `false` — it raises an evaluation error, which refuses the
  **entire** query.
- **Choice**: two inseparable measures.
  1. In the rules, `resource.data.get(field, '')` and never `.field`, so that an
     unconstrained field evaluates to `''` instead of blowing the rule up.
  2. On the client, **every query filters on the field that authorises it**:
     `passagerId` for "My bookings", `conducteurId` for the passenger list. That
     filter is not a convenience, it is a validity condition.
- **Trade-offs**: the passenger query carries three equalities (`conducteurId`,
  `trajetId`, `statut`) where two would have been functionally enough, and
  therefore needs its composite index. The code says so explicitly; without
  that, someone would one day remove the "useless" filter and break the screen.
- **Worth noting**: this filter weakens nothing. A student querying with
  `conducteurId == their own uid` gets an **authorised but empty** answer.
  Authorised does not mean they can see anything.
- **Status**: applied 2026-12-06, and verified both ways (query without the
  filter → refused; query from a stranger declaring themselves the driver →
  refused).

## D20 — A booking's trip: listened to, not copied

- **Problem**: a booking only carries `trajetId`. "My bookings" needs the cities
  and the departure time, which live in the trip.
- **Options**: (a) copy a summary of the trip into the booking, as was done for
  `conducteurId`; (b) listen to each trip and recombine in the ViewModel with a
  `MediatorLiveData`.
- **Choice**: **(b)**.
- **Reasoning**: the two similar-looking cases are in fact opposites.
  `conducteurId` **never changes**, so copying it is risk-free — and necessary,
  since the rules cannot query (see D19). A trip's state, on the other hand,
  **does** change: and the one state this screen absolutely must show correctly
  is "this trip has been cancelled". A frozen copy would display precisely the
  stale information the user needs to see change.
- **Trade-offs**: one Firestore listener per distinct trip. Acceptable for one
  student's bookings, to be revisited for a large list. The sources are
  **removed** when they are no longer needed, and the `MediatorLiveData` only
  listens while it is itself observed: the listeners therefore stop when the
  screen goes to the background.
- **Status**: applied 2026-12-06. The same pattern is reused for passenger
  names, which live in `users/{uid}` rather than in the booking.

---

## D21 — The driver's number: a **confirmed** booking, not "a booking"

- **Problem**: the read rule for `trajets/{id}/prive/contact` only asked for
  `exists(reservations/{trajetId}_{uid})`. But cancelling **does not delete**
  the booking: deletion is forbidden and the id is deterministic (D8), so the
  document stays, with `statut = annulée`. A passenger who had cancelled
  therefore kept the right to read the driver's number. The screen, for its
  part, was already hiding it.
- **Options**: (a) keep `exists()` and document the limit, with the UI alone
  filtering on `confirmée`; (b) require the status in the rule, which means a
  `get()` in addition to the `exists()`.
- **Choice**: **(b)**, reusing `jeReservaisDeja()` — already written and proven
  for the seat decrement.
- **Reasoning**: "the number is only visible after booking" is one of the
  module's two non-negotiable technical points. A UI filter is not a protection:
  the Firebase SDK is a public library, and twenty lines are enough to read the
  document without going through the app. If the rule allows it, the number is
  reachable — whether or not the screen displays it. Same logic as for
  `Validation`: the screen is a convenience, the rule is the security.
- **Trade-offs**: one more document access in the rule (`get` after `exists`).
  The cap is 10 accesses for a document read: we use 2. And the order matters —
  `exists()` first, because a `get()` on a missing document **raises an error**
  instead of returning `false`.
- **Status**: applied 2026-12-06, verified on the emulator by
  `tests/regles/contact_telephone.py` (7 cases out of 7). The "passenger after
  cancelling" case returned 200 before this change and 403 after: that is the
  one proving the deployed rule really is the new one.

---

## D22 — A trip's contact must belong to that trip

- **Problem**: found while re-reading at Milestone 10. The `create, update` rule
  for `trajets/{id}/prive/contact` only asked that the author declare
  **themselves** as `conducteurId`. It never asked that they be the driver of
  **THAT** trip. Any signed-in student could therefore overwrite any trip's
  phone number with their own — and a passenger would have called it. The screen
  saw nothing wrong: it displays that document.
- **Options**: (a) a `get()` on the parent trip; (b) a `getAfter()` on the
  parent trip; (c) do nothing, relying on trip ids being hard to guess.
- **Choice**: **(b)**.
- **Reasoning**: (a) is **impossible**, and that is the whole interest of the
  case. At publication the trip and its contact are written in the **same
  batch**, and every write in a batch is evaluated against the state
  **before** it: a `get()` would not see the trip yet and would refuse every
  publication. `getAfter()` reads the post-commit state, so the two writes
  validate together — the same tool as for tying a booking to the seat decrement
  (D9). (c) is not a protection: the search returns trips, ids included, to
  every signed-in student.
- **Trade-offs**: one more document access (cap of 10 for a document write: we
  use 1). An **intended** side effect: you can no longer plant an orphan contact
  in ambush on a non-existent trip id, since `getAfter()` returns nothing and
  the rule fails.
- **Status**: applied 2026-12-06, proven by `tests/regles/contact_ecriture.py` —
  5 cases, including the hole itself, which returned **200** before and **403**
  after, and the single-batch publication, which had to keep working.
  **Deployed 2026-12-07**: see `PROGRESS.md`.

---

## Defaults adopted without a formal decision

Minor points, settled by a reasonable default and documented here.

| Point | Default chosen | Basis |
|---|---|---|
| Booking your own trip | Forbidden (rules + hidden button) | assumption |
| Several seats for one passenger | No, one only | F6 "book one seat" |
| Email address verification | Out of MVP scope | O6 is an option in the spec |
| Booking statuses | `confirmée` / `annulée` only | data model |
| City list | A `Spinner` fed by a `string-array`, no free text | Firestore filters on exact equality: "sousse" and "Sousse" would return nothing |
| Offline | The Firestore cache serves **reads**; a **transaction fails** without network, so booking shows an explicit French error | Firestore transaction semantics |
| Launcher icon | The default system icon for now, to be polished at Milestone 11 | scope choice |
