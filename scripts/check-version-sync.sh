#!/usr/bin/env bash
# Fail when the latest `## [x.y.z]` header in CHANGELOG.md names a version other than the `version` property in the root
# gradle.properties. Fail also when a tool of mise.toml has a prefix such as '9.9' instead of an exact version, and when
# gradle/wrapper/gradle-wrapper.properties names another Gradle than mise.toml or has no distributionSha256Sum. The
# script runs locally and in CI. Each failure prints its message as a GitHub Actions error annotation.
set -euo pipefail

cd "$(dirname "$0")/.."

fail() {
  echo "::error::$*" >&2
  exit 1
}

# The `version` property of the root gradle.properties, which Gradle sets as project.version.
gradle=$(sed -n 's/^version *= *\([0-9][^[:space:]]*\)/\1/p' gradle.properties)
[ -n "$gradle" ] || fail "could not read the version from gradle.properties"

# The version in the first `## [x.y.z]` header of CHANGELOG.md, including a pre-release or build suffix. The pattern
# requires a digit after `[`, which skips the `## [Unreleased]` header. The first match is the latest release.
changelog=$(sed -n 's/^## \[\([0-9][^]]*\)\].*/\1/p' CHANGELOG.md | head -n1)
[ -n "$changelog" ] || fail "could not read a released version (## [x.y.z]) from CHANGELOG.md"

echo "Project version: gradle=$gradle changelog=$changelog"

[ "$gradle" = "$changelog" ] ||
  fail "latest CHANGELOG.md version ($changelog) differs from the Gradle build version ($gradle)"

echo "Project versions are consistent ($gradle)."

# The tools of the table [tools] of mise.toml, as `name = 'version'` or `name = { version = "version", ... }`, whose
# version is no exact version. With a prefix such as '9.9' or 'temurin-25', mise takes the newest version that matches,
# so a machine with an older patch builds with other tools than CI. A version is exact when it has three numbers after
# an optional prefix of words, such as temurin-25.0.5.1+2.0.LTS, or when it is a CalVer release such as 2026-11. A tool
# whose version the script cannot read counts as loose.
loose=$(awk -v q="'" '
  # The text between the first pair of quotes of text, or an empty text.
  function quoted(text) {
    return match(text, "[\"" q "][^\"" q "]*[\"" q "]") ? substr(text, RSTART + 1, RLENGTH - 2) : ""
  }
  /^[[:space:]]*\[/ { tools = $0 ~ /^[[:space:]]*\[tools\][[:space:]]*(#.*)?$/; next }
  !tools || /^[[:space:]]*(#|$)/ { next }
  {
    name = $0; sub(/[[:space:]]*=.*/, "", name)
    value = substr($0, index($0, "=") + 1)
    if (value ~ /^[[:space:]]*\{/) {
      value = match(value, /version[[:space:]]*=[^,}]*/) ? substr(value, RSTART, RLENGTH) : ""
    }
    version = quoted(value); exact = version; sub(/^([a-z]+-)+/, "", exact)
    calver = version ~ /^[0-9][0-9][0-9][0-9]-[0-9][0-9](_rev[0-9]+)?$/
    if (exact !~ /^[0-9]+[.][0-9]+[.][0-9]+/ && !calver) print name " = " (version == "" ? "(unreadable)" : version)
  }' mise.toml)
[ -z "$loose" ] ||
  fail "mise.toml pins a prefix instead of an exact version: $(printf '%s' "$loose" | paste -s -d ',' -)"

# IntelliJ IDEA and Qodana read the Gradle of the wrapper properties, not mise.toml.
wrapper=gradle/wrapper/gradle-wrapper.properties
[ -f "$wrapper" ] || fail "$wrapper is missing, so IntelliJ IDEA and Qodana do not build with the Gradle of mise.toml"
pinned=$(sed -n "s/^gradle *= *[\"']\([^\"']*\)[\"'].*/\1/p" mise.toml)
named=$(sed -n 's|^distributionUrl=.*/gradle-\([0-9][0-9.]*\)-bin\.zip$|\1|p' "$wrapper")
[ -n "$pinned" ] && [ "$pinned" = "$named" ] ||
  fail "mise.toml pins Gradle ${pinned:-none}, but $wrapper names Gradle ${named:-none}"
grep -Eq '^distributionSha256Sum=[0-9a-f]{64}$' "$wrapper" || fail "$wrapper has no distributionSha256Sum"
