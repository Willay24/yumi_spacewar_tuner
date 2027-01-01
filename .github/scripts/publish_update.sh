#!/usr/bin/env bash
# Offer the zip as a KernelSU module update without a GitHub Release.
# The zip goes to the "ota" branch (rewritten each time, so history does not grow),
# then update.json on the main branch points at it.
set -euo pipefail

BRANCH="spacewar" # must match updateJson in mainfiles/module.prop
OTA="ota"
KEEP=2 # zips kept, so a cached update.json still downloads

[ "$GITHUB_REF_NAME" = "$BRANCH" ] || { echo "Publish only from $BRANCH" >&2; exit 1; }
[ -f "$ZIP_NAME" ] || { echo "Zip not found: $ZIP_NAME" >&2; exit 1; }
[ "$(stat -c %s "$ZIP_NAME")" -lt 100000000 ] || { echo "Zip exceeds GitHub's file limit" >&2; exit 1; }

version=$(tr -d '\n\r ' <version)
version_type=$(tr -d '\n\r ' <version_type)
[ "$version_type" != "experimental" ] || { echo "Refusing to publish a debug build" >&2; exit 1; }

version_code=$(git rev-list HEAD --count)
release_code="$version_code-$(git rev-parse --short HEAD)-$version_type"

git fetch -q origin "$BRANCH"
current=$(git show "origin/$BRANCH:update.json" | jq -r .versionCode)
[ "$version_code" -ge "$current" ] || { echo "versionCode $version_code is below published $current" >&2; exit 1; }

export GIT_AUTHOR_NAME="github-actions[bot]" GIT_COMMITTER_NAME="github-actions[bot]"
export GIT_AUTHOR_EMAIL="41898282+github-actions[bot]@users.noreply.github.com"
export GIT_COMMITTER_EMAIL="$GIT_AUTHOR_EMAIL"

# Build a parentless commit holding the new zip and the previous one(s)
index="$RUNNER_TEMP/ota.index"
rm -f "$index"
if git fetch -q origin "$OTA" 2>/dev/null; then
	git ls-tree FETCH_HEAD | awk -F'\t' -v new="$ZIP_NAME" '$2 ~ /\.zip$/ && $2 != new' |
		sort -t- -k4,4nr | head -n $((KEEP - 1)) |
		GIT_INDEX_FILE="$index" git update-index --index-info
fi
blob=$(git hash-object -w "$ZIP_NAME")
GIT_INDEX_FILE="$index" git update-index --add --cacheinfo "100644,$blob,$ZIP_NAME"
tree=$(GIT_INDEX_FILE="$index" git write-tree)
commit=$(git commit-tree "$tree" -m "ota: $version ($version_code)")
git push -q -f origin "$commit:refs/heads/$OTA"

# Commit from a clean worktree, since the build modified files in this one
git worktree add -q --detach "$RUNNER_TEMP/publish" "origin/$BRANCH"
cd "$RUNNER_TEMP/publish"

jq -n \
	--arg version "$version ($release_code)" \
	--argjson versionCode "$version_code" \
	--arg zipUrl "https://raw.githubusercontent.com/$GITHUB_REPOSITORY/$OTA/$ZIP_NAME" \
	--arg changelog "https://raw.githubusercontent.com/$GITHUB_REPOSITORY/$BRANCH/changelog.md" \
	'{version: $version, versionCode: $versionCode, zipUrl: $zipUrl, changelog: $changelog}' >update.json

git add update.json
if git diff --cached --quiet; then
	echo "update.json already current"
	exit 0
fi
git commit -q -m "chore: update.json for $version ($version_code) [skip ci]"
git push -q origin "HEAD:$BRANCH"
echo "Published $version ($version_code)"
