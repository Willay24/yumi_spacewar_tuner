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
python3 - <<'EOF' || bad=1
import re, sys
a = open('manager/app/src/main/aidl/zx/spacewar/ipc/ISpacewarDaemon.aidl').read()
names = re.findall(r'(\w+)\s*\([^)]*\)\s*;', re.sub(r'/\*.*?\*/|//[^\n]*', '', a, flags=re.S))
tx = re.search(r'TX_SPACEWAR_EXEC: .*\+ (\d+);', open('archdaemon/src/binder_ipc.rs').read())
if not tx or names.index('spacewarExec') != int(tx[1]) or names[-1] != 'spacewarExec':
    sys.exit('spacewarExec must be the last AIDL method and TX_SPACEWAR_EXEC must match its position')
EOF
[ "$bad" = 0 ] && echo "Spacewar checks passed"
exit "$bad"
