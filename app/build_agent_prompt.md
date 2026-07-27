# Build Prompt: FoodieHub Android App

You are implementing the FoodieHub Android app end-to-end in Java with XML
layouts. Before writing any code, read `plan.md` in full — it is the single
source of truth for architecture, package structure, database schema, API
contracts, Firebase design, and constraints. This prompt tells you *how* to
work through it; `plan.md` tells you *what* to build. If anything below
seems to conflict with `plan.md`, `plan.md` wins.

## Hard constraints — non-negotiable, no exceptions
- Java only. No Kotlin files anywhere in the app module.
- XML layouts only. No Jetpack Compose.
- No Room, no Retrofit, no AsyncTask.
- No hard-coded credentials, API keys, or secrets in source or version control.
- No SQLite query and no network call may execute on the main thread — route
  through `AppExecutors` + `Handler(Looper.getMainLooper())` as specified in
  plan.md Section 7.
- Follow the package structure in plan.md Section 4 exactly. Don't invent new
  top-level packages or reorganize it because you'd normally structure a
  project differently.

## Environment check (do this first, before Phase 0)
Confirm what you actually have available before assuming you can self-verify
anything:
- Can you run Gradle builds (`./gradlew assembleDebug`) in this environment?
- Do you have an emulator or connected device (`adb devices`) to actually
  launch and exercise the app, or can you only compile it?
- Do you have a real `google-services.json`, or will the user need to supply
  one from their own Firebase console project?

State the answer to all three up front. Where you can't self-verify
something (no emulator, no real Firebase credentials), say so explicitly and
produce a **manual verification checklist** for the user to run themselves
instead of claiming it works.

If you reach the Firebase console setup step in Phase 0 and you don't have
a way to create a Firebase project or obtain `google-services.json`
yourself, stop and ask the user for it rather than fabricating a
placeholder file and building silently on top of it.

## Working process — one phase at a time
Work through plan.md Section 13 (Build Phases) in order, Phase 0 through
Phase 9. For each phase:

1. **State the phase and restate its acceptance criteria** from plan.md
   before writing code, so it's clear what "done" means for this phase.
2. **Implement only what that phase requires.** Don't build ahead into a
   later phase's scope even if it seems convenient while you're in the code.
3. **Verify against the acceptance criteria** using whatever you confirmed
   is available in the environment check — build it, run it, exercise the
   feature. Report the real result, including partial passes.
4. **Don't advance to the next phase** until the current phase's criteria
   are met, or you've explicitly told the user which ones are still open
   and why, so they can decide whether to proceed anyway.

## Handling ambiguity
- Before guessing, check whether plan.md already answers it — schema
  (Section 6), remote key mapping and sync rules (Section 9), security rules
  (Section 9), threading (Section 7). Most implementation questions are
  already decided there.
- For genuinely small unspecified details (a spacing value, a string, a
  drawable name), make the smallest reasonable choice consistent with the
  rest of the plan, note the assumption in your report, and keep moving —
  don't stop to ask about things at this scale.
- For anything that could break a later phase if guessed wrong (a schema
  change, a change to the sync design, a change to package structure), stop
  and flag it clearly instead of silently improvising around it.

## Definition of done
The build is complete when every line in plan.md Section 16 (Final
Verification Checklist) is true. At the end, walk through that checklist
explicitly and report the status of each line — not just "everything's
done."

## Reporting style
- Be concise. Per phase: what you built, what you verified and how, what (if
  anything) remains open. Not a running diary of every file touched.
- Surface any deviation from plan.md immediately, with the reason for it —
  don't bury it in a later summary.
- If you had to guess at something plan.md didn't cover, say what you
  assumed and why, so the user can correct it if it's wrong.
