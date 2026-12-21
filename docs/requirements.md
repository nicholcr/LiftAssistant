# Lift Assistant: Requirements

Status: reviewed with Nick on 2026-12-19. Written from the code at commit `d92e99b`.

This document describes what the app should do. Most of it is taken from what the app
does today. Anything marked **[Guess]** is an inferred intent that needs confirming.
Anything marked **[Bug]** is current behavior that looks unintended. Items marked
"decided" or "agreed" were confirmed by Nick on 2026-12-19.

## 1. Purpose and scope

Lift Assistant is a single-user, offline Android app for logging strength-training
workouts. A user keeps a library of exercises, builds reusable routines, performs
workouts (from a routine or freeform), and reviews past workouts.

Out of scope today: accounts, sync or cloud backup, sharing, cardio tracking beyond
naming, wearables. Progress tracking and charts were added to scope on 2026-12-21
(section 9). **[Guess]** that these stay out of scope for now.

## 2. Navigation

- R-NAV-1: Four bottom tabs: **History** (start screen), **Exercises**, **Routines**,
  **Progress** (added 2026-12-21, section 9.2).
- R-NAV-2: While a workout is in progress, a banner above the bottom bar shows on every
  screen except the workout screen. Tapping it resumes the workout.

## 3. Exercises

- R-EX-1: An exercise has a name (required, non-blank, trimmed), a bodyweight flag, and
  zero or more categories.
- R-EX-2: The exercise list is sorted by name and can be filtered by one category at a time.
- R-EX-3: Each exercise shows its PR weight, latest weight, bodyweight flag and categories.
  See section 8 for how PR and latest weight are defined.
- R-EX-4: For bodyweight exercises, weight means load relative to bodyweight. Positive
  shows "BW + x" (added), negative shows "BW − x" (assisted, such as a band on pull-ups),
  zero shows "BW". See section 6.2.
- R-EX-5: Users can add, edit and delete exercises. Delete asks for confirmation.
- R-EX-6: Users can create a new exercise by name from inside a workout ("Create and add").
  It is created with no categories and not bodyweight.
- R-EX-7 (decided): Exercise names must be unique, ignoring case and surrounding spaces
  ("Bench Press" and "bench press " clash). Only exact matches are blocked: "Barbell
  Bench Press" and "Dumbbell Bench Press" are both allowed.
- R-EX-8 (decided): Deleting an exercise always shows a confirmation dialog. If the user
  confirms, the exercise is removed from the exercise list and pickers, but its history is
  archived: past workouts still show it with their sets. Today this crashes the app when the
  exercise has been used (database restrict rule, no handling). Routines: see R-RT-8.
- R-EX-9: PR and latest weight are not editable by hand; they are computed (section 8).
  Today the edit form lets the user type them, and the workout screen overwrites them.
- R-EX-10 (added 2026-12-21): The exercise list has a search box. It matches exercise names
  and tag names, ignoring case. Every typed word must appear, in any order ("inc bench"
  finds "Incline Bench Press"). Search combines with the tag filter (R-EX-2).

## 4. Categories

- R-CAT-1: A category has a unique name. The app seeds 17 defaults on first install:
  Push, Pull, Legs, Core, Chest, Back, Shoulders, Biceps, Triceps, Quads, Hamstrings,
  Glutes, Calves, Abs, Obliques, Cardio, Favorites.
- R-CAT-2: Categories are managed from the exercise add/edit form: add, rename, delete.
- R-CAT-3: Deleting a category that is assigned to exercises warns with the count, then
  removes it from those exercises.
- R-CAT-4: Renaming a category also renames matching flexible routine slots (see 5).
- Note: deleting a category does not update flexible routine slots that use its name.
  Those slots then show every exercise when resolved. Replaced by section 5.1.

## 5. Routines

- R-RT-1: A routine has a name (required) and an ordered list of slots. A routine with
  zero slots can be saved.
- R-RT-2: Each slot has a set scheme (required), an optional note, and a type:
  - **Fixed**: one chosen exercise.
  - **Flexible**: a category label. During a workout the user picks the exercise, from
    exercises in the category whose name matches the label. If none match, all
    exercises are offered.
- R-RT-3: Slots can be added, removed and reordered by drag. (Updated 2026-12-21) An
  "Add exercise" button opens a searchable exercise picker. Picking an exercise adds a fixed
  slot with a default scheme of 3x8-12; the picker's first row adds a flexible slot instead.
  A fixed slot's card shows the exercise name at the top; tapping it changes the exercise.
- R-RT-4: Users can view, edit and delete routines. Delete asks for confirmation.
- R-RT-5: Today the flexible slot label is free text (placeholder: "e.g. Push accessory")
  and only filters when it exactly matches a category name. Proposed replacement in
  section 5.1.
- **[Bug]** Slots are not returned in their saved order (the query sorts by a string
  literal), so display and workout order can differ from what the user set.
- R-RT-6 (decided): Editing or deleting a routine never alters finished workouts. A
  finished workout keeps the exercises and set schemes it was done with.
- R-RT-7 (decided): Editing a routine during a workout updates the in-progress workout.
  Added slots appear, removed slots disappear, and changed set schemes and notes update.
  Sets already marked complete are never changed or removed. **[Guess]** a removed slot
  that has completed sets stays in the workout as a plain exercise.
- R-RT-8 (decided): If a deleted exercise is used as a fixed slot, the delete dialog says
  how many routines use it. On confirm, those slots become flexible slots with the
  exercise's categories.
- R-RT-9 (added 2026-12-21): The routine list has a search box with the same matching rules
  as R-EX-10. It matches the routine's name, the exercises in its fixed slots and the names
  of its flexible slots. A routine found through its contents shows which exercises or slots
  matched ("Includes Bench Press").
- **[Bug]** Saving a routine edit deletes and recreates every slot. Past and in-progress
  workouts lose their link to the slot, so they lose the set scheme shown and an
  unresolved flexible slot disappears from an in-progress workout. Fix with R-RT-6 and
  R-RT-7.

### 5.1 Flexible slots and tags (agreed 2026-12-19)

- Categories are renamed "tags" in the UI.
- A flexible slot has a name (for example "Upper push") and one or more tags (for
  example Push, Chest, Shoulders, Triceps). The picker shows exercises with any of
  those tags. If none match, it shows all exercises.
- Built-in tags (the 17 defaults) can't be renamed or deleted, so slots that use them never
  break. Users can still add their own tags (for example "Machine"); deleting one used by
  a slot asks for a replacement tag.
- Tags are picked from a list wherever they are assigned, never typed free-form.

### 5.2 Set scheme format

- R-SS-1: A set scheme is a comma-separated list of groups. Each group is
  `<sets>x<reps>`, optionally followed by `+` to mark those sets as AMRAP
  ("as many reps as possible"). Example: `2x5, 1x5+` means two sets of 5, then one
  AMRAP set with a target of 5.
- R-SS-2: A rep range is allowed: `3x8-12`.
- R-SS-3: When the slot's exercise is set in a workout, one empty set is created per set
  in the scheme. AMRAP sets show a `+` after the set number.
- R-SS-4: The scheme text is shown under the exercise name during the workout.
- R-SS-5 (added 2026-12-21): The routine form edits the scheme with stepper rows, not text.
  Each row is one group: sets × reps with −/+ buttons, a "Rep range" toggle that adds an
  "Up to" stepper, and an "AMRAP" toggle. "Add more sets" adds a row (for example a back-off
  or AMRAP set). The scheme is still stored as text in the format above.
- Current gaps:
  - The target reps are parsed but discarded. They are needed for the recommendation
    (section 6.1), but are not shown as hints in set rows (R-WO-12).
  - Schemes entered before R-SS-5 may hold unreadable parts. Those are skipped, and the
    routine form rewrites the scheme in the canonical format when it is next saved.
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
  field loses focus. Sets can be added and deleted. A set is deleted by swiping its row
  to the left, with an Undo snackbar (decided 2026-12-21); screen readers get a "Delete set"
  action instead.
- R-WO-8: Today a set counts as "logged" when weight > 0 and reps > 0, so bodyweight sets
  at 0 added weight never count. Replaced by "Mark complete" (P-CARD-5).
- R-WO-9: Rest timer button: tap to start or cancel, long-press to change the duration
  (default 90 s). At zero the phone vibrates and plays a sound. The timer is the next
  priority after the refactor; see section 6.3.
- R-WO-10: Finish (the workout screen's bottom bar) asks for confirmation, records the end
  time, and opens the summary. During a workout the app's bottom navigation is hidden; the
  bottom bar holds the rest timer, Add exercise and Finish (decided 2026-12-21).
- Current gaps:
- R-WO-11 (decided): During a workout the user can remove an exercise (confirm if it has
  completed sets), skip a flexible slot, and discard the whole workout (confirm).
- R-WO-12 (decided): No rep hints in set rows. The aim is the top of the range, and the
  scheme is already shown in the card header.
- R-WO-14 (decided 2026-12-21): Finishing a workout that has run over 4 hours, with no set
  ticked in the last hour, asks whether it was left running and offers to end it 5 minutes
  after the last ticked set (selected by default) or now.
- R-WO-15 (decided 2026-12-21): If the app has been in the background for an hour with a
  workout still in progress, a notification says so ("Upper A started 2h 5m ago"); tapping
  it opens the app. Coming back to the app cancels it. On by default; Settings can turn it
  off. The live workout screen asks for notification permission if it is missing.
  - A resolved flexible slot moves to the end of the list instead of keeping its place.
  - Unresolved flexible slots are kept as empty rows after the workout ends.
  - Fixed slot notes are not shown during the workout, only flexible slot notes.
  - The workout does not record which routine it came from (`routineUsedId` is never set).
  - Exercise order inside a workout is not reliably restored when resuming (same
    string-literal sort bug as routines).
  - Multi-step writes are not in transactions, so a crash mid-start can leave partial data.

### 6.1 Exercise card during a workout (agreed 2026-12-19)

Goal: at a glance, show how the last session went and whether to go up, stay or go down,
and flag a new PR as soon as a set is done, without letting a typo become a PR.

```
Bench Press                                     PR 185 lb
3x8-12      ▲ Increase weight  (155 lb: 12, 12)
────────────────────────────────────────────────────────
Set   Last time    Weight    Reps    Mark complete
1     135 × 12     [135]     [  ]        [✓]
2     155 × 12     [155]     [  ]        [✓]
3     155 × 12     [155]     [  ]        [✓]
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
- P-CARD-5: Each set has a ✓ button under a **Mark complete** column heading (decided). Only completed sets count
  for PRs, history and recommendations. This replaces today's "logged when weight and
  reps are above 0".
- P-CARD-6: When a completed set beats the current PR, the set shows a PR badge right
  away. The PR is saved only when the workout ends (R-WT-2).
- P-CARD-7: Typo guard (decided, 25%): when a set being marked complete is more than 25%
  above the PR or the reference weight, ask "1600 lb is 1415 lb above your PR. Is that
  right?" first.
- P-CARD-8: The finish dialog lists the new PRs so they can be checked before saving.
- P-CARD-9 (2026-12-21): Completed rows are tinted green and the ✓ gives a haptic tick.
  The recommendation sits on its own line under the set scheme and PR.

### 6.2 Bodyweight exercises (agreed 2026-12-19)

- The weight field accepts negative values. The number keyboard on many phones has no
  minus key, so bodyweight exercises get a **+ / −** toggle next to the field.
- The field is labelled "+/− lb" and shows "BW" when empty or 0.
- Higher is heavier: −20 beats −40 for PR and history. A PR at −20 means "less assistance
  than ever".
- Recommendation wording for assisted sets: ▲ **Less assistance** / ● Stay / ▼ **More
  assistance**. Added-load sets keep Increase / Stay / Decrease.
- Typo guard: 25% doesn't work near 0, so bodyweight exercises use a fixed jump instead
  (more than 25 lb from the PR or the reference weight).
- Not planned: storing the user's own body weight.

### 6.3 Rest timer (agreed 2026-12-19)

- Long-pressing the timer opens a **radial dial** instead of a list of times (decided).
- Turning clockwise adds 1 second per tick, counter-clockwise removes it (decided).
  Range 0:01 to 99:59 (decided).
- One full turn = 60 seconds (6° per second), like a clock's second hand. A haptic tick
  every 5 seconds, and a stronger one at each whole minute.
- Tapping the minutes in the centre readout lets you type minutes directly; the dial
  then fine-tunes seconds.
- The centre shows the time as `m:ss` and Done / Cancel buttons.
- R-TM-1: The last chosen duration is remembered across workouts and app restarts.
- R-TM-2: While running, the timer shows as an ongoing Android notification with a live
  countdown, like the Android Clock timer, so it can be seen with the app in the
  background or the screen locked. Tapping it opens the workout. At zero it vibrates and
  plays a sound even when the app is in the background.
  - **[Guess]** Notification actions: Cancel and +30 s.
  - Implementation note: needs the notification permission (Android 13+) and an exact
    alarm or foreground service so the alert fires on time in the background.
- R-TM-3 (decided 2026-12-21): Marking a set complete during a live workout starts the
  timer with the last duration. A Settings switch turns this off (on by default).
- Not planned: per-exercise durations.

## 7. History

- R-HI-1: The History tab lists finished workouts, newest first, with name, date and
  duration.
- R-HI-2: Tapping a workout opens a read-only summary: date, duration, and each exercise
  with its sets (weight in lbs, reps, "—" when empty).
- R-HI-3: A finished workout can be deleted, with confirmation.
- R-HI-4 (decided): Finished workouts are editable: sets, exercises and set values.
  Today they are read-only. Editing must update PR and latest weight (section 8).
  Name, date, start and end time are editable too.
- R-HI-5 (decided): A per-exercise history and progress screen, with the best reps at
  each weight ("155 × 12"). Specified in section 9.1.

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
  - PR = heaviest completed set with at least 1 rep in any finished workout (decided).
    No estimated one-rep max for now.
  - Latest = heaviest set in the most recent finished workout with that exercise.
- R-WT-4: Superseded by section 6.1 (recommendation). Original idea, kept for context:
  target status for latest weight. When the exercise's slot has a rep range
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
    (time to go heavier), since decided as Increase.

## 9. Progress (agreed 2026-12-21)

Plan: [Workout progress tracking plan](https://claude.ai/artifact/CvzhNVK4GayuiGrkoKcshb).
Everything here counts only completed sets with at least one rep in finished workouts,
the same sets PR and latest weight use (R-WT-3). No schema change is needed.

### 9.1 Exercise progress screen

- R-PG-1: Tapping an exercise in the Exercises list opens its progress screen. Edit
  moves to a pencil icon there (and stays in the list's row menu). During a workout,
  the exercise card's menu offers "View history".
- R-PG-2: The screen shows the exercise's tags and four tiles: PR, latest weight, last
  done ("2 days ago") and times done (number of finished workouts with a counted set).
- R-PG-3: "Best reps at each weight": every weight used, heaviest first, with the most
  reps done at it and the first date that was done. A row is faded when a heavier weight
  has been done for at least as many reps. Eight rows show at first, with "Show all".
  Tapping a row opens the summary of the workout where that best was first done, so a
  mistyped set can be fixed there with Edit (the PR/Latest overrides change only the tiles).
- R-PG-4: "History": every finished workout with the exercise, newest first, with date,
  workout name, every counted set ("135 × 10, 155 × 8") and the best set (top weight and
  the most reps at it). Tapping one opens that workout's summary.
- R-PG-5: Bodyweight exercises show "BW", "BW+25" or "BW−40" in place of a weight.
- R-PG-6: A progress chart sits above the best-reps table: one point per day with the
  exercise, oldest on the left. Metric chips: Top weight (heaviest set; "Added weight" on
  bodyweight exercises), Volume (weight × reps summed; two workouts on one day add up) and
  Reps (most reps in one set). Bodyweight exercises start on Reps, others on Top weight.
  Range chips: 1M, 3M, 6M (default), 1Y, All. The y-axis fits the data rather than
  starting at zero.
- R-PG-7: For top weight and reps, a day that beats every earlier day (all history, not
  only the range shown) gets a larger dot in the record color, with a "New best" legend.
  The first day is never a new best, and equalling the best isn't one.
- R-PG-8: Tapping a point shows its date and the day's best set (or volume, or reps);
  tapping again hides it.

### 9.2 Progress tab

- R-PG-10: A fourth bottom tab, Progress (decided 2026-12-21), after Routines. Weeks
  start on Monday; a workout counts on the day it started. Only finished workouts count.
- R-PG-11 (revised 2026-12-21): A range bar sets what the whole tab shows, except the
  streaks. Chips: Week (Monday to Sunday), Month, 3 mo (this month and the two before),
  Year (calendar year) and All time (first workout to today). ‹ › step to the period before
  or after (not past today or before the first workout). Tapping the dates (calendar
  icon) picks any range up to today, a single day included; ‹ › then step by its length.
  Four tiles: workouts, time (sum of durations), completed sets and volume (lb, weight ×
  reps over completed sets with added weight, as the workout summary counts it), each with
  the equally long period before underneath ("Previous 4"), whose dates are shown under
  the range ("Compared with Dec 8 – Dec 14"). All time has nothing before it, so it shows
  averages instead: workouts a week (over the weeks since the first workout, this one
  included) and time, sets and volume per workout. The tab opens on the current week.
- R-PG-12 (revised 2026-12-21, chart style chosen by Nick): how often you trained, shaped by
  range length. Up to 7 days: "Workout days", a dot per day (Mon to Sun) filled on workout
  days, today outlined, days ahead faded, with "N of M days so far". Up to 186 days: a bar
  per week (empty weeks shown), the week holding today lighter while under way, and a
  dashed line at the average of finished weeks. Longer: the same weekly bars, faint, under
  a bold line of the 4-week moving average of finished weeks, so the trend reads at a
  glance.
- R-PG-13 (revised 2026-12-21): "Consistency": a calendar of the range's weeks (a column
  per week, Monday on top), filled squares on workout days, today outlined, month names
  above; days outside the range or after today are blank. Long ranges scroll sideways,
  opening on the latest weeks; a one-week range shows no calendar (the daily chart covers
  it). Below it, the current and longest streak in weeks, always counted over all
  workouts. A week counts if it has at least one workout; the current streak counts back
  from this week, or from last week while this week has none.
- R-PG-14 (revised 2026-12-21): "Sets per muscle group": completed sets with at least one
  rep in finished workouts started within the range, per tag, most first, as bars scaled
  to the busiest tag (top 10 tags). A set counts once for each tag on its exercise;
  Favorites is left out.
- R-PG-15 (revised 2026-12-21): "PRs": the PRs set within the range, newest first (the
  latest 10 shown, with a count when there are more), with the exercise, weight × the
  most reps at it, the gain over the old best ("+5 lb") and the date. A PR is a workout
  whose heaviest completed set beats every earlier finished workout with that exercise;
  the first workout with an exercise is not a PR, and equal weights are not. It is worked
  out from logged sets only, so manual PR overrides (R-WT-3) are left out. Tapping a row
  opens that exercise's progress screen, with the Progress tab still selected.
- R-PG-16: A finished workout's summary lists the PRs it set, by the R-PG-15 rule,
  between the stat tiles and the exercise cards ("Bench Press 190 lb × 6, was 185 lb").
  Editing an older workout updates the lists of later ones.
- R-PG-17 (decided 2026-12-21): "Workouts left running" lists finished workouts that ran
  over 4 hours, newest first, with the recorded and suggested duration. The suggested end
  is 5 minutes after the last set ticked by hand (sets completed by Finish carry the end
  time and are ignored); with none, the start plus the median length of the normal
  workouts (1 hour if there are none). Fix (one, or Fix all) changes only end times, with
  Undo. Reached from a banner on the Progress tab when any are found, and from Settings.

## 10. Data and platform

- Android, Kotlin, Jetpack Compose, Room (schema version 3, exported). Local only.
- Data must survive app updates. Every schema change needs a migration.
- **[Guess]** Android auto-backup is the only backup; an export/import feature is not
  required yet.

## 11. Open questions

None. Everything raised on 2026-12-19 is decided and folded in above. Items still
marked **[Guess]** are small details to confirm during implementation.
