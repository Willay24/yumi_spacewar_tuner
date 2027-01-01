#!/usr/bin/env bash
# Apply Spacewar naming to an upstream checkout. Run at the root of that checkout.
# Add any new naming rules here. Links to Liliya2727's repositories are kept.
set -euo pipefail
{ git grep -IlziE 'azenith' || true; } | xargs -0 -r perl -pi -e \
  's{(Liliya2727/\w*AZenith)|AZenith|Azenith|azenith|AZENITH}{ $1 // {AZenith=>"Spacewar",Azenith=>"Spacewar",azenith=>"spacewar",AZENITH=>"SPACEWAR"}->{$&} }ge'
git ls-files | { grep -iE 'azenith' || true; } | while IFS= read -r f; do
  n=$(printf '%s' "$f" | sed 's/AZenith/Spacewar/g;s/Azenith/Spacewar/g;s/azenith/spacewar/g;s/AZENITH/SPACEWAR/g')
  mkdir -p "$(dirname "$n")"; mv "$f" "$n"
done
