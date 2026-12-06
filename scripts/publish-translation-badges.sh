#!/usr/bin/env bash
# Put the translation progress badges on the "badges" branch, next to the compatibility ones and touching nothing else there.
# Argument: the folder tools/translate.py --badges wrote (<code>.json and <code>.md for each language). A language no longer in
# the folder is removed. If the compatibility run pushed first, the push is retried on top of it.
set -euo pipefail

from="$(cd "${1:?usage: publish-translation-badges.sh DIR}" && pwd)"
branch=badges
work="$(mktemp -d)"
tree="$work/tree"
trap 'git worktree remove --force "$tree" >/dev/null 2>&1 || true; rm -rf "$work"' EXIT

for attempt in 1 2 3; do
  git worktree remove --force "$tree" >/dev/null 2>&1 || true
  if git ls-remote --exit-code --heads origin "$branch" >/dev/null; then
    git fetch --quiet origin "$branch"
    git worktree add --quiet --detach "$tree" FETCH_HEAD
  else
    git worktree add --quiet --detach "$tree"
    git -C "$tree" checkout --quiet --orphan "$branch"
    git -C "$tree" rm -rfq .
  fi

  rm -rf "$tree/translations"
  mkdir -p "$tree/translations"
  cp "$from"/*.json "$from"/*.md "$tree/translations/"

  git -C "$tree" add --all translations
  if git -C "$tree" diff --cached --quiet; then
    echo "translation badges unchanged"
    exit 0
  fi
  git -C "$tree" -c user.name="github-actions[bot]" \
    -c user.email="41898282+github-actions[bot]@users.noreply.github.com" \
    commit --quiet -m "Translation progress from ${GITHUB_SHA:-a local run}"
  if git -C "$tree" push --quiet origin "HEAD:refs/heads/$branch"; then
    echo "translation badges published"
    exit 0
  fi
  echo "push refused (attempt $attempt), trying again on the newest badges branch"
  sleep 5
done
echo "could not publish the translation badges" >&2
exit 1
