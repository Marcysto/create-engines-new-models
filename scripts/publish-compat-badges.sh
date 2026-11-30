#!/usr/bin/env bash
# Put the badges of one CI run on the "badges" branch, which holds nothing else, so no run ever commits to a source
# branch. Argument: the folder with the rows' <id>.json badges and <id>.md pages. A row of src/smoke/compat-rows.json with
# no badge there is published as "did not run", with a page saying so, and a badge whose row is gone is removed.
set -euo pipefail

from="$(cd "${1:?usage: publish-compat-badges.sh DIR}" && pwd)"
rows="$(pwd)/src/smoke/compat-rows.json"
branch=badges
work="$(mktemp -d)"
tree="$work/tree"
trap 'git worktree remove --force "$tree" >/dev/null 2>&1 || true; rm -rf "$work"' EXIT

if git ls-remote --exit-code --heads origin "$branch" >/dev/null; then
  git fetch --quiet origin "$branch"
  git worktree add --quiet --detach "$tree" FETCH_HEAD
else
  git worktree add --quiet --detach "$tree"
  git -C "$tree" checkout --quiet --orphan "$branch"
  git -C "$tree" rm -rfq .
fi

rm -rf "$tree/compat"
mkdir -p "$tree/compat"
while IFS=$'\t' read -r id label; do
  if [ -f "$from/$id.json" ]; then
    cp "$from/$id.json" "$tree/compat/$id.json"
  else
    jq -n --arg label "$label" '{schemaVersion: 1, label: $label, message: "did not run", color: "red"}' \
      >"$tree/compat/$id.json"
  fi
  if [ -f "$from/$id.md" ]; then
    cp "$from/$id.md" "$tree/compat/$id.md"
  else
    printf '# %s: did not run\n\nThe row gave no result. See the logs of the Compatibility run.\n' "$label" >"$tree/compat/$id.md"
  fi
done < <(jq -r '.rows[] | [.id, .label] | @tsv' "$rows" | tr -d '\r')

git -C "$tree" add --all compat
if git -C "$tree" diff --cached --quiet; then
  echo "badges unchanged"
  exit 0
fi
git -C "$tree" -c user.name="github-actions[bot]" \
  -c user.email="41898282+github-actions[bot]@users.noreply.github.com" \
  commit --quiet -m "Compatibility scores from ${GITHUB_SHA:-a local run}"
git -C "$tree" push --quiet origin "HEAD:refs/heads/$branch"
echo "badges published"
