---
description: "the TLA+ and Alloy models, with `models/README.md` and `.claude/skills/statechart/SKILL.md`."
paths:
  - "models/**"
  - "doc/statecharts/**"
  - "doc/class-diagrams/**"
---

# Models

`models/README.md` lists the TLA+ and Alloy models with their tests and diagrams. `.claude/skills/statechart/SKILL.md`
describes how to write a TLA+ model, its statechart, and its replay test. ADR-012 records why the build checks the
models against the code.

- The subproject `models` is not a module of the app. Its tests depend on `domain`, and no module depends on it.
- The library `code-slop-models` of se-uhd/code-slop-skill runs TLC and the Alloy Analyzer and draws the diagrams.
  Change that code in code-slop-skill, and update the version and the checksum of `http:code-slop-cli` in `mise.toml`
  and the checksum in `gradle/verification-metadata.xml` together. Gradle reads the version from `mise.toml`. To test
  a build of the library before its release, run `gradle :models:localRelease` in code-slop-skill and pass
  `-PcodeSlopReleases=file:///path/to/code-slop-skill/models/build/release` to `gradle -Pmodels`.
- The models are optional. Gradle includes the subproject only with `-Pmodels`, such as `gradle -Pmodels check`, and CI
  includes it only in se-uhd/coffee-kitty, so that students need no TLA+ or Alloy for an assignment.
- Commit each diagram together with its model. `gradle -Pmodels :models:check` fails when a diagram differs from its
  model.
- The model tests may check an implementation detail that a model assumes, such as an annotation or the function of the
  data port that a service calls, because the verdict of the model depends on it. Other tests never check such details.
- `.claude/rules/domain.md` lists the changes to `DomainModel.als` and `DomainModelConformanceTest` that a new or
  changed property of a domain model needs.
- Until 2026-12-08, `Consumption.tla` leaves out the undo status (FR-9). `CLAUDE.md` states what changes on that date.

## Facts of the statechart

- The model `Consumption` covers the coffee count of a user (FR-3, FR-8, FR-13). Its view is `ConsumptionView` in
  `src/main/kotlin/de/seuhd/campuscoffee/models/statechart/views/`, and `VIEWS` in `Statechart.kt` lists the view of
  each model that has a chart.
- Each check of the code is a named operator with the function in a comment, such as `CanUndo` for
  `CoffeeConsumptionServiceImpl.undo`. `Consumption` stores each coffee time as "recent" or "old" and ends the grace
  periods in the order of the coffees.
- `ConsumptionConformanceTest` in `models/src/test/kotlin/` runs TLC with a larger bound than the chart
  (`ConsumptionReplay.cfg`). For each step, it builds the state before the step in the service with several sets of
  coffee times, including the last instant of a grace period, calls the function of the action, and compares the result
  with the state after the step. Random walks start at the initial state, let the service build its own state, and move
  the clock between the steps.
- `ConsumptionMapping` names the function of each action and the functions that change nothing. Two tests fail when an
  action of the model or a function of the port has no counterpart.
- A note of `MAX_NOTE_LENGTH` characters stands for the input class "longest" and one of `MAX_NOTE_LENGTH + 1`
  characters for the class "too long". `MaxCount` stands for the largest count that the service stores, so the test
  builds each state a second time with each count raised by `Int.MAX_VALUE - MaxCount`.
- `ConsumptionConcurrency.tla` has no chart. It extends `Consumption.tla` and computes the result of each request with
  its operators, which the replay test of `Consumption.tla` checks against the service. Its rule `Serializable`
  requires that the requests end in a state that some order of the same requests reaches one after another.
  `ConsumptionConcurrencyTest` checks the model with and without the row lock and checks that each function that changes
  a consumption runs in a transaction. `ConsumptionConformanceTest` checks the other assumption of the model, that each
  such function reads the consumption with `getByUserIdForUpdate`.
- The models leave out more stored coffee times than the bound allows and time that passes while concurrent requests
  run.
