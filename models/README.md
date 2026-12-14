# models

This subproject holds formal models of Coffee Kitty, checks them against the code, and draws them as diagrams. The
library `model-diagram-review` of
[se-uhd/model-diagram-review-skill](https://github.com/se-uhd/model-diagram-review-skill) runs TLC and the Alloy
Analyzer and draws the diagrams in the notation of UML. This subproject holds the models, the view of each statechart in
`src/main/kotlin/`, and the tests that check the models against the code.

| Model | Tool and tests | Diagram |
|---|---|---|
| `src/main/tla/Consumption.tla` | TLC, `ConsumptionConformanceTest` | [`doc/statecharts/Consumption.svg`](../doc/statecharts/Consumption.svg) and [`Correction.svg`](../doc/statecharts/Correction.svg) |
| `src/main/tla/ConsumptionConcurrency.tla` | TLC, `ConsumptionConcurrencyTest` | none |
| `src/main/alloy/DomainModel.als` | Alloy Analyzer, `DomainModelConformanceTest` | [`doc/class-diagrams/DomainModel.svg`](../doc/class-diagrams/DomainModel.svg) |

```shell
mise install                             # once: installs tla2tools.jar, which mise.toml pins with its checksum
gradle -Pmodels :models:statecharts      # checks the TLA+ models with TLC and writes the statecharts
gradle -Pmodels :models:checkStatecharts # fails when a rule breaks or a chart differs from its model
gradle -Pmodels :models:classDiagrams    # writes the class diagram of each Alloy model
gradle -Pmodels :models:check            # runs the tests and fails when a rule breaks or a diagram differs from its model
```

Gradle includes this subproject only with `-Pmodels`, or with `models=true` in `~/.gradle/gradle.properties`, which also
shows it in IntelliJ IDEA. Without it, `gradle build` leaves out the models, so that a student needs no TLA+ or Alloy.

Commit each diagram together with its model. `.claude/skills/write-statecharts/SKILL.md` describes how to write a TLA+
model, its view, and its replay test, and `.claude/skills/write-domain-model/SKILL.md` the Alloy model and its class
diagram. Both skills read this file first. `.claude/rules/models.md` adds the facts of each model that the skills need
and how to update the library.

## Class diagram

The library draws each class sig of an Alloy model as a class and each enum sig as an enumeration. A field of a value
sig, such as `Text`, or of an enum is an attribute, and a field of a class sig is an association with the name of the
field at its target end. The multiplicity at the target end follows the field declaration: `one` becomes 1, `lone` 0..1,
`some` 1..*, and `set` *. An Alloy field does not declare a multiplicity for the source end. Two runs of the Alloy
Analyzer with its default scope derive it. One run checks whether a target object can exist without a source object, and
the other whether two source objects can refer to the same target object. For the association from `CoffeeConsumption`
to `User`, the fact `OneConsumptionPerUser` excludes both cases, and the diagram shows 1 at the `CoffeeConsumption` end.
The legend lists the facts and whether each assertion holds. The title is the start of the header comment of the model,
such as "Domain model of Coffee Kitty". PlantUML puts the label of an association end on the arrowhead and has no
setting for its distance, so the library moves each such label that overlaps an edge, an arrowhead, a class, or another
label to the nearest free place. `EndLabelPlacementTest` checks that no such label of the diagram overlaps one of them.

The diagram leaves out the value rules, that is, the predicates `valid<Sig><Field>`. The model states these rules with
value classes such as `TextWithNul`, and the requirements state them in words.

## Possible extension: object diagrams

The class diagram shows that an assertion breaks, but not the objects that break it. An object diagram of the
counterexample could show them, in the same way as the report of a statechart shows the shortest path to a broken rule.
Such a diagram would belong in the build directory next to the report, not in `doc/`. An object diagram of an instance
of each run command could also show an example of valid objects.

Because `NoTextPropertyAcceptsNUL` concerns values, its counterexample would not contain objects worth drawing.
`NoMergeCycle` concerns the relations between beans. If `canMerge` allowed a merge into a merged bean, the
counterexample of `NoMergeCycle` would show two beans that are merged into each other, which an object diagram shows
better than a list of relations. Until then, the Alloy Analyzer in the Alloy jar of the build shows the instances of a
model in its visualizer.
