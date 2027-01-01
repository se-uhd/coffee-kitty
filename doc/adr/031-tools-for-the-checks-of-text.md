# Which tools run the checks that code-slop no longer has?

## Decision Metadata

### Status

Accepted

### Date

2026-12-31

### Involved

* Sebastian Baltes (decision on the upgrade)
* Claude Code (analysis and implementation)

## Context

ADR 013 takes the checks of the commit messages, the Markdown files, the comments, and the tests from code-slop, and
ADR 012 takes the library of the models from it. Until 2026-12-31, the build used the release 2026-12_rev5. The release
2026-12_rev9 has fewer checks and other names:

* It checks no commit message, no length of a line, no size of a file, no list of the rule files, and no text of an
  OpenAPI annotation. In Markdown files, it checks only the structure of the changelog and of the ADRs.
* Its scanner no longer reports a test that searches the console text, a test that JUnit does not run, or a retried
  test, because other linters can report them.
* The library of the models and the skills for the models moved to se-uhd/model-diagram-review-skill, which has its own
  releases.
* The commands, the keys of the configuration, and the rule IDs have new names, and the configuration file has a new
  place. The launcher of the hooks and the extension for pi do not exist any more.

## Considered Options

* Stay on 2026-12_rev5.
* Use 2026-12_rev9, and drop the checks that it does not have.
* Use 2026-12_rev9, and run these checks with linters, the scripts of ai-slop, or own code.

## Decision(s)

The third option, because it keeps each check for which another tool or a small class exists:

* Commit messages: `scripts/check-commit-message.sh` keeps its usage and runs copies of the scripts of
  se-uhd/ai-slop-skill in `.ai-slop/`. `.ai-slop/commit-format.json` holds the format of ADRs 013 and 026. A bullet has
  at most 25 words, the limit of the summary sentence, and each word of a code span counts.
* Length of a line: The rule MD013 of markdownlint limits a line outside tables and code blocks to 120 characters
  (`.markdownlint-cli2.yaml`, task `markdownLineLength`).
* Size of a file: Vale counts words instead of lines (`config/markdown/word-limits.ini`, task `markdownWordLimits`). Its
  rules are copies of code-slop, and each names the source of its limit.
* `CLAUDE.md`, `AGENTS.md`, `README.md`, `GLOSSARY.md`, `models/README.md`, a rule file, and a requirement have at most
  1,666 words, an ADR has 1,190, and a changelog bullet after 0.4.2 has 35. ADR 010 has no limit, as in ADR 013.
* Lists of the rule files: `ruleIndex` and `ruleIndexCheck` run the class `RuleIndex` of `build-logic`.
* Structure of the changelog and the ADRs: The task `markdownStructure` runs `check-markdown` of code-slop in place of
  `markdownLimits`.
* Texts of the OpenAPI definition: `OpenApiDefinitionSystemTests` checks the limits of ADR 018 in the definition that
  the app serves, in place of the detekt rule `OpenApiTextLength`.
* Console text in tests: The detekt rules `ForbiddenImport` and `ForbiddenMethodCall` report a test that captures or
  redirects the console, and `ForbiddenImport` a retried test. A test of the log reads the log events with a
  `ListAppender` of Logback.
* Tests that JUnit does not run: The parameter `junit.platform.discovery.issue.severity.critical` has the value `INFO`,
  so a test function that JUnit skips, such as a private one, fails the run.
* Models: Gradle takes the library `model-diagram-review` from the releases of model-diagram-review-skill with a version
  of its own in `gradle/libs.versions.toml`. The skills `write-statecharts` and `write-domain-model` are copies of the
  same release. The library draws the diagrams in the notation of UML and lays out a statechart with ELK. ADR 012
  names Smetana, which now lays out only the class diagram.
* TLC is a copy of 1.8.0 in a release of code-slop-skill, because TLC 1.7.4 opens a port on all network addresses during
  a model check.
* code-slop: `code-slop.toml` is in the root. `install-vendored-copy` writes the copies to `.claude/code-slop/` and to
  the skills, and CI of se-uhd/coffee-kitty compares them with the release.
* Hooks: The hooks of Claude Code and Codex check an edited file and the changed files at the end of a turn with
  code-slop. The Git hook `post-commit` checks the tests of a commit and reports a finding without undoing the commit.

ADR 010 records the measurements of the word limits.

## Consequences

* This decision amends ADRs 010, 012, 013, 016, 017, 018, 023, and 026.
* `gradle build` needs mise on the `PATH` for the two linters of the Markdown files, also when IntelliJ IDEA starts it.
  mise installs Node.js, markdownlint-cli2, and Vale. The Git hook `commit-msg` needs Python 3, and the hooks of the
  agents need `jq`.
* No check limits the lines of a file or of a section any more. The limits of 200 lines for `CLAUDE.md` and `README.md`,
  of 100 for an ADR and a rule file, of 110 for a requirement, and of 12, 30, and 15 for the sections of an ADR are
  gone.
* A new Markdown file needs no entry with its limits. Vale checks a new rule file, requirement, or ADR, and any other
  new file needs its path in the task `markdownWordLimits` and in `config/markdown/word-limits.ini`.
* No check reports a unit test that starts infrastructure any more, and pi runs no hook of code-slop.
* No check compares the copies of model-diagram-review and ai-slop with their releases.
* Two tests that searched the console text now read the log events, so the baseline of the scanner is gone.
