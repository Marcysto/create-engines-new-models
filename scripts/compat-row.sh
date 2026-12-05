#!/usr/bin/env bash
# Run one row of src/smoke/compat-rows.json and write its badge to build/compat-badges/<id>.json, with <id>.md beside it saying what failed (docs/COMPAT.md,
# "Compatibility scores"). Meant for a fresh Linux checkout, as CI's is: it needs jq, and xvfb-run for the client audits,
# and a row with "dropSlim" edits build.gradle. Exits non-zero only when the row gave no score.
set -uo pipefail

rows=src/smoke/compat-rows.json
id="${1:?usage: compat-row.sh ROW_ID}"
row=$(jq -c --arg id "$id" '.rows[] | select(.id == $id)' "$rows")
[ -n "$row" ] || { echo "no row $id in $rows" >&2; exit 1; }

field() { jq -r "$1" <<<"$row" | tr -d '\r'; }

label=$(field .label)
out="build/compat-badges/$id.json"
mapfile -t gradle_args < <(field '.gradle // [] | .[]')

# Create 6.0.11 publishes no slim jar
if [ "$(field '.dropSlim // false')" = true ]; then
  sed -i 's/:slim")/")/' build.gradle
fi

# Download what the row needs and compile, before any run. A maven that fails a download for a moment (BlameJared once
# answered 404 for the JEI jars, 2026-12-03, and seven rows "did not run") is tried again after a wait; only download
# errors are retried, and a compile that still fails is left for the runs below to report.
fetch_errors='Could not (find|GET|HEAD|resolve) |Read timed out|Connect(ion)? timed out|status code 5[0-9][0-9]'
for wait in 30 90 0; do
  log=$(mktemp)
  ./gradlew compileJava "${gradle_args[@]}" --no-daemon </dev/null 2>&1 | tee "$log"
  ok=${PIPESTATUS[0]}
  if [ "$ok" -eq 0 ] || ! grep -qE "$fetch_errors" "$log" || [ "$wait" -eq 0 ]; then
    rm -f "$log"
    break
  fi
  rm -f "$log"
  echo "::warning::a download failed while compiling the row: trying again in ${wait}s"
  sleep "$wait"
done

# Registrate checks, in a development environment only, that no register callback is left over once the mods have
# registered, and throws if one is. A mod that adds a callback while Create registers (Power Grid does, now and then, as
# the game loads on parallel threads) makes the launch crash before a single test runs. A player's game is a production one
# and never does the check, so this is the harness's problem and not the mod's: a launch that died of that alone is
# launched once more, and the log says so. Any other failure, and a second crash, are scored as they are.
unused='Found unused register callbacks'
launch() {
  xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew "$1" "${gradle_args[@]}" --no-daemon </dev/null 2>&1 | tee "$2"
  return "${PIPESTATUS[0]}"
}

# Each run on its own, so one that crashes does not stop the next. A failed check fails Gradle too: the score says how many
while read -r task; do
  log=$(mktemp)
  if ! launch "$task" "$log"; then
    if grep -q "$unused" "$log"; then
      echo "::warning::$task crashed while loading ('$unused', a check Registrate makes only in a development environment): launching it once more"
      launch "$task" "$log" || echo "::warning::$task did not pass"
    else
      echo "::warning::$task did not pass"
    fi
  fi
  rm -f "$log"
done < <(field '.runs[].task')

args=(--label "$label" --out "$out" --allow src/smoke/log-allowlist.txt --catalog src/smoke/compat-checks.txt)
mapfile -t more < <(field '
  (.runs[] | (if (.task | startswith("runSmokeAudit")) then "--audit" else "--gametest" end), .dir),
  (.allow // [] | .[] | "--allow", .),
  (.loads // {} | to_entries[] | "--load", "\(.key)=\(.value)"),
  (if .jar then "--jar", .jar else empty end),
  (if .forbid then "--forbid", .forbid else empty end),
  (.checks // [] | .[] | "--checks", .)')

page="${out%.json}.md"
if [ -n "${GITHUB_RUN_ID:-}" ]; then
  args+=(--run "$GITHUB_SERVER_URL/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID")
fi

rm -f "$out" "$page"
java -cp build/classes/java/main com.createengines.smoke.CompatScore "${args[@]}" "${more[@]}"
status=$?
# The scorer itself could not run (the mod did not compile, say): say so rather than leave the last run's number up
if [ ! -f "$out" ]; then
  mkdir -p "$(dirname "$out")"
  jq -n --arg label "$label" '{schemaVersion: 1, label: $label, message: "did not run", color: "red"}' >"$out"
  printf '# %s: did not run\n\nThe row gave no result. See the logs of the Compatibility run.\n' "$label" >"$page"
  status=1
fi
exit "$status"
