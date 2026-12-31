#!/usr/bin/env bash
# Fails if a Spacewar feature got unwired, or unrenamed or unresolved code slipped in.
set -uo pipefail
cd "$(git rev-parse --show-toplevel)" || exit 1
bad=0
while IFS= read -r line; do
  [[ -z "$line" || "$line" == \#* ]] && continue
  file=${line%% | *}; text=${line#* | }
  grep -qF -- "$text" "$file" 2>/dev/null || { echo "MISSING: '$text' in $file"; bad=1; }
done < .github/upstream/required.txt
if git grep -nE 'zx[./]azenith' -- manager archdaemon sysdaemon archconfig mainfiles; then
  echo "Upstream package name found (see above)"; bad=1
fi
if git grep -nE '^(<{7}|>{7}) ' -- . ':!.github/upstream'; then
  echo "Unresolved conflict markers (see above)"; bad=1
fi
[ "$bad" = 0 ] && echo "Spacewar checks passed"
exit "$bad"
