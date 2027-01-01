#!/usr/bin/env bash
# Merge new upstream (AZenith) changes into your fork using Spacewar naming.
# Run on a clean branch. Exit codes: 0 = done or nothing to do, 2 = conflicts to resolve.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
URL=${UPSTREAM_URL:-https://github.com/Liliya2727/AZenith.git}
REF=${UPSTREAM_REF:-main}
REPORT=${REPORT:-$(git rev-parse --absolute-git-dir)/upstream-report.md}
STATE=.github/upstream/last-synced

[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "Working tree not clean" >&2; exit 1; }

last=$(tr -d '[:space:]' < "$STATE")
git fetch -q --no-tags "$URL" "$REF"
next=$(git rev-parse FETCH_HEAD)
git cat-file -e "$last^{commit}" 2>/dev/null || git fetch -q --no-tags "$URL" "$last"
if [ "$last" = "$next" ]; then echo "Already up to date"; exit 0; fi
git merge-base --is-ancestor "$last" "$next" ||
  { echo "Upstream history was rewritten; set $STATE by hand" >&2; exit 1; }

fork=$(git rev-parse HEAD)
tmp=$(mktemp -d)
cp -R .github/upstream "$tmp/tools"
trap 'git worktree remove --force "$tmp/wt" 2>/dev/null || true; rm -rf "$tmp"' EXIT

renamed_tree() { # commit -> tree id with Spacewar naming
  git worktree add -q --detach "$tmp/wt" "$1" >&2
  (cd "$tmp/wt" && bash "$tmp/tools/rename.sh" && git add -A -f && git write-tree)
  git worktree remove --force "$tmp/wt"
}
export GIT_AUTHOR_NAME=${GIT_AUTHOR_NAME:-upstream-sync} GIT_AUTHOR_EMAIL=${GIT_AUTHOR_EMAIL:-sync@localhost}
export GIT_COMMITTER_NAME=${GIT_COMMITTER_NAME:-upstream-sync} GIT_COMMITTER_EMAIL=${GIT_COMMITTER_EMAIL:-sync@localhost}

old=$(git commit-tree "$(renamed_tree "$last")" -m "upstream $last (renamed)")
new=$(git commit-tree "$(renamed_tree "$next")" -p "$old" -m "upstream $next (renamed)")

# One three-way merge: base = old upstream, theirs = new upstream, ours = your fork
rc=0
git -c merge.renameLimit=20000 -c merge.conflictStyle=diff3 cherry-pick --no-commit "$new" || rc=$?
[ "$rc" -le 1 ] || { echo "Merge failed" >&2; exit 1; }

# Keep your own workflows and update feed
git reset -q "$fork" -- .github/workflows update.json
git checkout -q "$fork" -- .github/workflows update.json
git clean -qfd -- .github/workflows

conflicts=$(git diff --name-only --diff-filter=U)
clean=1
[ -z "$conflicts" ] || clean=0
echo "$next" > "$STATE"
git add "$STATE"

{
  echo "## Upstream sync ${last:0:8} → ${next:0:8}"
  echo; git log --no-merges --format='- %h %s' "$last..$next" | head -80
  echo; echo "### Conflicts"
  if [ -n "$conflicts" ]; then printf '%s\n' "$conflicts" | sed 's/.*/- `&`/'; else echo "- none"; fi
  python3 "$tmp/tools/audit.py" "$old" "$new" "$fork"
  echo; echo "### Spacewar checks"; echo '```'; bash "$tmp/tools/check.sh" 2>&1 | tail -40 || true; echo '```'
} > "$REPORT"
echo "Report: $REPORT"

if [ "$clean" = 1 ]; then echo "Merged without conflicts. Review, then commit."; exit 0; fi
echo "Conflicts need resolving:"; echo "$conflicts"; exit 2
