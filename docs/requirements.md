# Lift Assistant: Requirements (draft)

Status: draft for review, written 2026-12-19 from the code at commit `d92e99b`.

This document describes what the app should do. Most of it is taken from what the app
does today. Anything marked **[Guess]** is an inferred intent that needs confirming.
Anything marked **[Bug]** is current behavior that looks unintended. Open questions are
collected at the end and referenced inline as **(Q1)**, **(Q2)**, etc.

## 1. Purpose and scope

Lift Assistant is a single-user, offline Android app for logging strength-training
workouts. A user keeps a library of exercises, builds reusable routines, performs
workouts (from a routine or freeform), and reviews past workouts.

Out of scope today: accounts, sync or cloud backup, sharing, cardio tracking beyond
naming, charts and analytics, wearables. **[Guess]** that these stay out of scope for now.

## 2. Navigation

- R-NAV-1: Three bottom tabs: **History** (start screen), **Exercises**, **Routines**.
- R-NAV-2: While a workout is in progress, a banner above the bottom bar shows on every
  screen except the workout screen. Tapping it resumes the workout.

## 3. Exercises

- R-EX-1: An exercise has a name (required, non-blank, trimmed), a bodyweight flag, and
  zero or more categories.
- R-EX-2: The exercise list is sorted by name and can be filtered by one category at a time.
- R-EX-3: Each exercise shows its PR weight, latest weight, bodyweight flag and categories.
  See section 8 for how PR and latest weight are defined **(Q3)**.
- R-EX-4: For bodyweight exercises, weight means added load. Positive shows "BW + x",
  negative shows "BW − x" (assisted), zero shows "Bodyweight".
- R-EX-5: Users can add, edit and delete exercises. Delete asks for confirmation.
- R-EX-6: Users can create a new exercise by name from inside a workout ("Create and add").
  It is created with no categories and not bodyweight.
- R-EX-7: Exercise names are not required to be unique today. **[Guess]** they should be
  unique, case-insensitive **(Q8)**.
- R-EX-8 (decided): Deleting an exercise always shows a confirmation dialog. If the user
  confirms, the exercise is removed from the exercise list and pickers, but its history is
  archived: past workouts still show it with their sets. Today this crashes the app when the
  exercise has been used (database restrict rule, no handling). Still open: what happens to
  routines that use it as a fixed slot **(Q1)**.
- **[Bug]** The edit form lets the user type PR and latest weight by hand, and the workout
  screen overwrites them. Whether these should be editable at all depends on **(Q3)**.

## 4. Categories

- R-CAT-1: A category has a unique name. The app seeds 17 defaults on first install:
  Push, Pull, Legs, Core, Chest, Back, Shoulders, Biceps, Triceps, Quads, Hamstrings,
  Glutes, Calves, Abs, Obliques, Cardio, Favorites.
- R-CAT-2: Categories are managed from the exercise add/edit form: add, rename, delete.
- R-CAT-3: Deleting a category that is assigned to exercises warns with the count, then
  removes it from those exercises.
- R-CAT-4: Renaming a category also renames matching flexible routine slots (see 5).
- Note: deleting a category does not update flexible routine slots that use its name.
  Those slots then show every exercise when resolved **(Q9)**.

## 5. Routines

- R-RT-1: A routine has a name (required) and an ordered list of slots. A routine with
  zero slots can be saved.
- R-RT-2: Each slot has a set scheme (required), an optional note, and a type:
  - **Fixed**: one chosen exercise.
  - **Flexible**: a category label. During a workout the user picks the exercise, from
    exercises in the category whose name matches the label. If none match, all
    exercises are offered.
- R-RT-3: Slots can be added, removed and reordered by drag.
- R-RT-4: Users can view, edit and delete routines. Delete asks for confirmation.
- R-RT-5: The flexible slot label is free text (placeholder: "e.g. Push accessory"), but it
  only filters when it exactly matches a category name. **[Guess]** it should be a
  category picker, not free text **(Q9)**.
- **[Bug]** Slots are not returned in their saved order (the query sorts by a string
  literal), so display and workout order can differ from what the user set.
- R-RT-6 (decided): Editing or deleting a routine never alters past workouts. A workout
  keeps the exercises and set schemes it was done with.
- **[Bug]** Saving a routine edit deletes and recreates every slot. Past and in-progress
  workouts lose their link to the slot, so they lose the set scheme shown and an
  unresolved flexible slot disappears from an in-progress workout. Fix with R-RT-6.
  Still open: whether an in-progress workout picks up the edit **(Q2)**.

### 5.1 Set scheme format

- R-SS-1: A set scheme is a comma-separated list of groups. Each group is
  `<sets>x<reps>`, optionally followed by `+` to mark those sets as AMRAP
  ("as many reps as possible"). Example: `2x5, 1x5+` means two sets of 5, then one
  AMRAP set with a target of 5.
- R-SS-2: A rep range is allowed: `3x8-12`.
- R-SS-3: When the slot's exercise is set in a workout, one empty set is created per set
  in the scheme. AMRAP sets show a `+` after the set number.
- R-SS-4: The scheme text is shown under the exercise name during the workout.
- Current gaps:
  - The target reps are parsed but discarded. Sets start with 0 reps and no target is
    shown per set **(Q5)**.
  - Invalid text is accepted. A group with no `x` is silently ignored, and a bad set
    count becomes 1. **[Guess]** the form should validate the scheme and show an error.
  - No target weight, percentage, RPE or rest per slot. **[Guess]** not needed yet.

## 6. Workouts

- R-WO-1: Start a workout from the History tab, either from a routine or freeform.
- R-WO-2: Only one workout can be in progress. Starting another resumes the current one.
- R-WO-3: Workout name is the routine name, or a time-of-day name for freeform
  ("Morning/Afternoon/Evening/Night Workout"). The name can't be edited.
- R-WO-4: The workout screen shows elapsed time since start.
- R-WO-5: Starting from a routine creates the fixed slots with pre-filled empty sets, and
  shows a card for each flexible slot so the user can pick an exercise (with search).
- R-WO-6: The user can add any exercise (with search) or create a new one, and reorder
  exercises by drag.
- R-WO-7: Each set has weight (decimal) and reps (whole number). Values save when the
  field loses focus. Sets can be added and deleted.
- R-WO-8: A set counts as "logged" (check mark) when weight > 0 and reps > 0.
  **[Bug]** Bodyweight sets at 0 added weight can never show as logged.
- R-WO-9: Rest timer button: tap to start or cancel, long-press to change the duration
  (default 90 s). At zero the phone vibrates and plays a sound. The duration is not
  saved between workouts **[Guess]** it should be.
- R-WO-10: End workout asks for confirmation, records the end time, and opens the
  summary.
- Current gaps:
  - No way to remove an exercise from a workout, skip a flexible slot, or discard a
    whole in-progress workout (a "Discard workout" string exists but is unused) **(Q6)**.
  - A resolved flexible slot moves to the end of the list instead of keeping its place.
  - Unresolved flexible slots are kept as empty rows after the workout ends.
  - Fixed slot notes are not shown during the workout, only flexible slot notes.
  - The workout does not record which routine it came from (`routineUsedId` is never set).
  - Exercise order inside a workout is not reliably restored when resuming (same
    string-literal sort bug as routines).
  - Multi-step writes are not in transactions, so a crash mid-start can leave partial data.

### 6.1 Exercise card during a workout (proposed, under review)

Goal: at a glance, show how the last session went and whether to go up, stay or go down,
and flag a new PR as soon as a set is done, without letting a typo become a PR.

```
Bench Press                                     PR 185 lb
3x8-12      ▲ Increase weight  (155 lb: 12, 12)
────────────────────────────────────────────────────────
Set   Last time    Weight    Reps
1     135 × 12     [135]     [  ]    [ Mark complete ]
2     155 × 12     [155]     [  ]    [ Mark complete ]
3     155 × 12     [155]     [  ]    [ Mark complete ]
```

- P-CARD-1: Each set row shows "Last time": the weight and reps of the same set number
  in the last finished workout with this exercise. This works when the weight changed
  between sets. Extra rows beyond last time's count show nothing there.
- P-CARD-2: Reference weight = the heaviest weight among last time's completed sets.
  The recommendation only looks at sets done at that weight, so warm-ups, ramp-up sets
  and back-off sets don't count.
- P-CARD-3: Recommendation, shown as an icon, a word and a color (not color alone), with
  the sets it is based on. It names a direction only, never a weight (decided):
  - ▲ **Increase weight**: every set at the reference weight hit the top of the range.
  - ● **Stay at this weight**: every set at the reference weight hit at least the bottom.
  - ▼ **Decrease weight**: a set at the reference weight fell below the bottom.
  - No recommendation when there is no rep target or no history.
  - Example, mixed weights: 135×12, 145×12, 155×12 → reference 155, one set, 12 reps → Increase.
  - Example: 155×12, 155×10, 155×7 → reference 155, a set below 8 → Decrease.
- P-CARD-4: Each row's weight is pre-filled with that row's "Last time" weight (or the
  previous row's weight for extra rows), so the weight is usually not typed.
- P-CARD-5: Each set has a **Mark complete** button (decided). Only completed sets count
  for PRs, history and recommendations. This replaces today's "logged when weight and
  reps are above 0".
- P-CARD-6: When a completed set beats the current PR, the set shows a PR badge right
  away. The PR is saved only when the workout ends (R-WT-2).
- P-CARD-7: Typo guard (decided, 25%): when a set being marked complete is more than 25%
  above the PR or the reference weight, ask "1600 lb is 1415 lb above your PR. Is that
  right?" first.
- P-CARD-8: The end-workout dialog lists the new PRs so they can be checked before saving.

## 7. History

- R-HI-1: The History tab lists finished workouts, newest first, with name, date and
  duration.
- R-HI-2: Tapping a workout opens a read-only summary: date, duration, and each exercise
  with its sets (weight in lbs, reps, "—" when empty).
- R-HI-3: A finished workout can be deleted, with confirmation.
- R-HI-4 (decided): Finished workouts are editable: sets, exercises and set values.
  Today they are read-only. Editing must update PR and latest weight (section 8).
  Still open: whether name, date and time are editable too **(Q7)**.
- No per-exercise history view exists. The data and queries partly exist.
  **[Guess]** a per-exercise history screen is wanted next **(Q10)**.

## 8. Weights, PR and latest weight

Current behavior:
- R-WT-1 (decided): All weights are in **lbs**. A kg setting may come later, so unit
  handling should be kept in one place to make that easy.
- PR and latest weight are stored on the exercise and updated while editing a set during
  a workout:
  - PR = highest weight in this workout's sets for that exercise, if higher than the
    stored PR. It only goes up. Deleting a set or workout never lowers it.
  - Latest = the weight of the set most recently edited, from any workout, even if it is a
    warm-up or a typo.
- Reps are ignored, so 1x100 and 10x100 count the same.

Decided (2026-12-19):
- R-WT-2: PR and latest weight only change when a workout is ended, never while typing
  during a workout. This stops a typo from becoming a PR.
- R-WT-3: Both are worked out from finished workouts, so editing or deleting a finished
  workout corrects them.
  - PR = heaviest set with at least 1 rep in any finished workout. **[Guess]** pending
    confirmation; whether PR should consider reps is still open **(Q3)**.
  - Latest = heaviest set in the most recent finished workout with that exercise.
- R-WT-4: Target status for latest weight. When the exercise's slot has a rep range
  (for example `3x8-12`), the latest weight is colored by how the last workout went:
  - **Green**: every set at that weight reached at least the bottom of the range (8).
  - **Red**: at least one set at that weight fell short of the bottom of the range.
  - **No color**: no rep target is known (freeform workout, or a scheme with no reps).
  - A single rep count (`3x5`) is treated as a range of 5 to 5.
  - The target comes from the set scheme the workout was done with (snapshot, per
    R-RT-6), not the routine's current scheme.
  - Shown in the workout screen header and the exercise list.
  - **[Guess]** "every set at that weight" rather than "any set". AMRAP sets count with
    their target as the minimum. Open: a third state for hitting the top of the range
    (time to go heavier) **(Q11)**.

## 9. Data and platform

- Android, Kotlin, Jetpack Compose, Room (schema version 3, exported). Local only.
- Data must survive app updates. Every schema change needs a migration.
- **[Guess]** Android auto-backup is the only backup; an export/import feature is not
  required yet.

## 10. Open questions

1. ~~Deleting an exercise with history~~ Decided: confirm, then archive (R-EX-8).
   Remaining: what happens to a routine that uses it as a fixed slot?
2. ~~Routine edits vs past workouts~~ Decided: past workouts are never altered (R-RT-6).
   Remaining: does an in-progress workout pick up a routine edit?
3. **PR and latest weight.** Partly decided: only updated when a workout ends (R-WT-2).
   Remaining: confirm the PR/latest definitions in R-WT-3; should PR consider reps (best
   per rep count, or estimated 1RM)? Should they be hand-editable at all?
4. ~~Units~~ Decided: lbs only for now, kg maybe later (R-WT-1).
5. **Target reps.** Should sets be pre-filled with the scheme's target reps (or shown as a
   hint), and should the last weight used be pre-filled?
6. **Removing things mid-workout.** Should users be able to remove an exercise, skip a
   flexible slot, and discard an entire workout?
7. ~~Editing finished workouts~~ Decided: editable (R-HI-4). Remaining: name, date
   and time too?
8. **Exercise name uniqueness.** Should duplicate names be blocked?
9. **Flexible slot label.** Make it a category picker (link to the category), or keep free
   text? What should happen to slots when their category is deleted?
10. **Next features.** Which matter most: per-exercise history/progress, export/backup,
    plate calculator, saved rest timer, workout notes?
11. **Target status details.** Should every set at the latest weight need to hit the
    bottom of the range for green, or just one? Should hitting the top of the range on
    every set show a distinct "go heavier" state?
