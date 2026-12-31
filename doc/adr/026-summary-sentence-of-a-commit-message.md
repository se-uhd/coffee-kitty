# May the body of a commit message open with a sentence that summarizes the change?

## Decision Metadata

### Status

Accepted, amended by [ADR-031](031-tools-for-the-checks-of-text.md)

### Date

2026-11-28

### Involved

* Sebastian Baltes (decision)
* Claude Code (implementation)

## Context

ADR 013 allows only bullets and the trailers in the body of a commit message, and `scripts/check-commit-message.sh`
checks the format with `code-slop check-commit`. On 2026-11-29, 50 of the 115 commits of `main` without those of
Dependabot had 4 or 5 bullets. A change of several parts can need one sentence on its purpose that no single bullet
states. On 2026-11-28, the maintainer decided for every repository that checks its commit messages with code-slop to
allow such a sentence before the bullets, with a limit of its length.

## Considered Options

* Keep a body of bullets only.
* Allow one sentence that summarizes the change before the bullets, with a limit of its words and lines.

## Decision(s)

The second option:

* The body may open with one sentence that summarizes the change. It ends with a period and has at most 25 words on
  at most 2 lines of 72 characters, and a blank line separates it from the bullets. The 1 to 5 bullets of ADR 013 stay
  required.
* 25 words is the limit of a sentence of descriptive writing in ASD-STE100 (rule 6.1), and 2 lines of 72 characters
  are the limit of a bullet in ADR 013.
* The first paragraph of the body is the summary when its first line starts with no space, `-`, `*`, or `+`. An
  abbreviation such as `e.g.` and a version such as 1.6.0 do not end the sentence, and a code span counts as one word.
* code-slop checks the summary as its rule `short-summary-sentence`, with the defaults of `max-summary-words` and
  `max-summary-lines`, so `.claude/code-slop/code-slop.toml` sets neither key. `scripts/test-check-commit-message.sh`
  tests each limit.

## Consequences

* A body of bullets only still follows the format, so the history of `main` needs no rewrite.
* A paragraph before the bullets that breaks a limit fails the check with the limit in the message.
* This ADR amends ADR 013.
