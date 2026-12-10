#!/usr/bin/env bash
# checks a step PR body (HEAD_REF, BODY env) against docs/RULES.md "Готовность задачи" points 11 and 12
set -uo pipefail

if [[ ! "$HEAD_REF" =~ ^(sync-)?s[0-9]+_ ]]; then
  echo "not a step branch, skipped"
  exit 0
fi

fail=0
for heading in "## Приёмка" "## Спека"; do
  if ! grep -q "^$heading" <<<"$BODY"; then
    echo "missing section '$heading' in the PR description" >&2
    fail=1
  fi
done

brief=$(grep -oE 'docs/v[0-9-]+/steps/[0-9]+-[A-Za-z0-9_-]+\.md' <<<"$BODY" | head -1)
if [[ -z "$brief" ]]; then
  echo "missing line 'Бриф: docs/vN-M/steps/NN-name.md' in the PR description" >&2
  exit 1
fi
if [[ ! -f "$brief" ]]; then
  echo "brief $brief not found in the branch" >&2
  exit 1
fi

# briefs written before acceptance ids have none, then only the sections are checked
for id in $(grep -oE 'S[0-9]+-A[0-9]+' "$brief" | sort -u); do
  if ! grep -qw "$id" <<<"$BODY"; then
    echo "acceptance item $id of $brief is not in the PR description" >&2
    fail=1
  fi
done

exit $fail
