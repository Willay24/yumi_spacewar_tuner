#!/usr/bin/env bash
# Upload the zip to a GitHub Release, then point update.json at it.
set -euo pipefail

BRANCH="spacewar" # must match updateJson in mainfiles/module.prop

[ "$GITHUB_REF_NAME" = "$BRANCH" ] || { echo "Publish only from $BRANCH" >&2; exit 1; }
[ -f "$ZIP_NAME" ] || { echo "Zip not found: $ZIP_NAME" >&2; exit 1; }

version=$(tr -d '\n\r ' <version)
version_type=$(tr -d '\n\r ' <version_type)
[ "$version_type" != "experimental" ] || { echo "Refusing to publish a debug build" >&2; exit 1; }

version_code=$(git rev-list HEAD --count)
release_code="$version_code-$(git rev-parse --short HEAD)-$version_type"
tag="v$version-$version_code"
repo_url="$GITHUB_SERVER_URL/$GITHUB_REPOSITORY"

if gh release view "$tag" >/dev/null 2>&1; then
	gh release upload "$tag" "$ZIP_NAME" --clobber
else
	gh release create "$tag" "$ZIP_NAME" --target "$GITHUB_SHA" \
		--title "Spacewar Tuner $version ($version_code)" --notes-file changelog.md
fi

# Commit from a clean worktree, since the build modified files in this one
git fetch origin "$BRANCH"
git worktree add --detach "$RUNNER_TEMP/publish" "origin/$BRANCH"
cd "$RUNNER_TEMP/publish"

jq -n \
	--arg version "$version ($release_code)" \
	--argjson versionCode "$version_code" \
	--arg zipUrl "$repo_url/releases/download/$tag/$ZIP_NAME" \
	--arg changelog "https://raw.githubusercontent.com/$GITHUB_REPOSITORY/$BRANCH/changelog.md" \
	'{version: $version, versionCode: $versionCode, zipUrl: $zipUrl, changelog: $changelog}' >update.json

git add update.json
if git diff --cached --quiet; then
	echo "update.json already current"
	exit 0
fi
git -c user.name="github-actions[bot]" \
	-c user.email="41898282+github-actions[bot]@users.noreply.github.com" \
	commit -m "chore: update.json for $version ($version_code) [skip ci]"
git push origin "HEAD:$BRANCH"
