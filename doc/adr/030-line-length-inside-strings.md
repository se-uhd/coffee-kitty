# Does the line length of 120 characters hold inside strings?

## Decision Metadata

### Status

Accepted

### Date

2026-12-01

### Involved

* Sebastian Baltes (decision)
* Claude Code (analysis and implementation)

## Context

`.editorconfig` limits a line of Kotlin to 120 characters (ADR-010), and ktlint and detekt check the limit. Both tools
leave out the lines inside a string by default, so a long JSON body in the raw string of a test passes the build. The
rule `max-line-length` of ktlint 1.8.0 has no setting for strings. The rule `MaxLineLength` of detekt has the setting
`excludeRawStrings`. code-slop and the coffee app of SE@UHD set it to false on 2026-11-28 and wrapped the long lines in
their strings. Coffee Kitty kept the default until the deadline of assignment 8 on 2026-12-18, because a test of a
student with a long JSON body would otherwise have failed a check that the sheets of assignments 7 and 8 do not name.

## Considered Options

* Keep the defaults, so that the limit does not apply to the lines inside a string.
* Set `excludeRawStrings: false` for `MaxLineLength` of detekt, so that the limit applies to every line.

## Decision(s)

The second option, because a long line is as hard to read inside a string as outside of it:

* `config/detekt/detekt.yml` sets `excludeRawStrings: false` for `MaxLineLength`. The task `detekt` of each module and
  `detektBuildLogic` then check every line of a Kotlin file and of a Gradle script against the limit.
* ktlint keeps its default, because it has no setting for strings.
* A line that is too long is wrapped. A string is split into two strings joined with `+`, and a raw string gets a line
  break where its content allows one, such as between two fields of a JSON object.

## Consequences

* On 2026-12-01, no line of the 207 Kotlin files and Gradle scripts had more than 120 characters, also inside strings,
  so no line had to be wrapped. ADR-010 records the measurement.
* A test with a long line in a JSON body fails `gradle build` with the finding `MaxLineLength` of detekt.
