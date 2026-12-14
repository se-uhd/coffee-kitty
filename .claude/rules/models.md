---
description: "the TLA+ and Alloy models, with `models/README.md` and `.claude/skills/write-statecharts/SKILL.md`."
paths:
  - "models/**"
  - "doc/statecharts/**"
  - "doc/class-diagrams/**"
---

# Models

`models/README.md` lists the TLA+ and Alloy models with their tests and diagrams.
`.claude/skills/write-statecharts/SKILL.md` describes how to write a TLA+ model, its statechart, and its replay test.
ADR-012 records why the build checks the models against the code.

- The subproject `models` is not a module of the app. Its tests depend on `domain`, and no module depends on it.
- The library `model-diagram-review` of se-uhd/model-diagram-review-skill runs TLC and the Alloy Analyzer and draws the
  diagrams (ADR 031). Change that code in model-diagram-review-skill, and update the version in
  `gradle/libs.versions.toml` and the checksum in `gradle/verification-metadata.xml` together. To test a build of the
  library before its release, run `gradle copyReleaseJars` in model-diagram-review-skill and pass
  `-PmodelDiagramReviewReleases=file:///path/to/model-diagram-review-skill/build/release` to `gradle -Pmodels`.
- The skills `write-statecharts` and `write-domain-model` and the rules in `.model-diagram-review/` are copies of the
  same release. After a change of the version, install them again with `scripts/install-skills.sh` of
  model-diagram-review-skill.
- The models are optional. Gradle includes the subproject only with `-Pmodels`, such as `gradle -Pmodels check`, and CI
  includes it only in se-uhd/coffee-kitty, so that students need no TLA+ or Alloy for an assignment.
- Commit each diagram together with its model. `gradle -Pmodels :models:check` fails when a diagram differs from its
  model.
- The model tests may check an implementation detail that a model assumes, such as an annotation or the function of the
  data port that a service calls, because the verdict of the model depends on it. Other tests never check such details.
- `.claude/rules/domain.md` lists the changes to `DomainModel.als` and `DomainModelConformanceTest` that a new or
  changed property of a domain model needs.
- A rule of a model, that is, an invariant of a TLA+ model or an assertion of an Alloy model, must break for a
  plausible mistake in the model or the code. Do not add a rule that follows from the conditions of the steps or from
  the facts, such as a count that never becomes negative when each step that lowers the count requires a positive count.

## Facts of the statechart

- The model `Consumption` covers the coffee count of a user (FR-3, FR-8, FR-9, FR-13). It has two charts:
  `ConsumptionView` draws the transitions of a user, and `CorrectionView` those of an admin. Both are in
  `src/main/kotlin/de/seuhd/campuscoffee/models/statechart/views/`, and `VIEWS` in `Statechart.kt` lists the view of
  each chart. Neither draws the undo status (FR-9) or a refused request, because UML discards an event without an
  enabled transition. The guard of `applyDelta(1)` therefore names the count at which the service refuses a coffee.
- Each check of the code is a named operator with the function in a comment, such as `CanUndo` for
  `CoffeeConsumptionServiceImpl.undo`. `Consumption` stores each coffee time as "recent" or "old" and ends the grace
  periods in the order of the coffees.
- `ConsumptionConformanceTest` in `models/src/test/kotlin/` runs TLC with `ConsumptionReplay.cfg`. This file and
  `Consumption.cfg`, the configuration of the charts, have the same bounds, `MaxCount = 5` and `MaxCorrected = 4`. The
  bound 5 also matches the scope `for 5` in `DomainModel.als`. This is an exception to the `write-statecharts` skill,
  which asks for a larger bound in the test. When you change a bound, change both files. For each step, it builds the
  state before the step in the service with several sets of coffee times, including the last instant of a grace period,
  and calls the function of the action. It expects the exception of a refusing action and compares the stored count and
  coffee times with the state after the step. Random walks start at the initial state, let the service build its own
  state, and move the clock between the steps.
- `ConsumptionMapping` contains the function of the port for each action and the functions that change nothing. Two
  tests fail when an action of the model or a function of the port is missing from it. For the actions `ReportUndoable`
  and `ReportNotUndoable` (FR-9), which change nothing, the test calls `undoableUntil` and expects the end of the grace
  period of the newest coffee time or null.
- The test reads the classes of notes (`ValidNotes`, `InvalidNotes`) and the refused deltas (`RefusedDeltas`) from the
  model. `NOTES` in the test holds a concrete note for each class, such as a note of `MAX_NOTE_LENGTH` characters for
  the class "longest" and one of `MAX_NOTE_LENGTH + 1` characters for "too long", and a test fails when a class of the
  model has no concrete note. `MaxCount` stands for `Int.MAX_VALUE`, the count at which the service refuses a
  coffee. The test therefore builds each state a second time with each count raised by `Int.MAX_VALUE - MaxCount`.
- `ConsumptionConcurrency.tla` has no chart. It extends `Consumption.tla` and computes the result of each request with
  its operators, which the replay test of `Consumption.tla` checks against the service. Its rule `Serializable`
  requires that the requests end in a state that some order of the same requests reaches one after another.
  `ConsumptionConcurrencyTest` checks the model with and without the row lock and checks that each function that changes
  a consumption runs in a transaction. `ConsumptionConformanceTest` checks the other assumption of the model, that each
  such function reads the consumption with `getByUserIdForUpdate`.
- The models cover at most `MaxCount` stored coffee times, and time does not pass while concurrent requests run.
