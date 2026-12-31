#!/usr/bin/env python3
"""Report what an upstream sync may have left behind.
usage: audit.py OLD NEW FORK   (OLD/NEW = renamed upstream commits, FORK = your branch before sync;
the result is read from the working tree)"""
import collections, pathlib, re, subprocess, sys

def git(*a):
    return subprocess.run(['git', *a], capture_output=True, text=True, errors='ignore').stdout

old, new, fork = sys.argv[1:4]

def names(*a):
    return set(git('diff', '--name-only', '--no-renames', *a).splitlines())

def lines(text):
    return collections.Counter(l.strip() for l in text.splitlines())

def read(path):
    p = pathlib.Path(path)
    return p.read_text(errors='ignore') if p.is_file() else ''

def section(title, items):
    print(f'\n### {title} ({len(items)})')
    print('\n'.join(f'- {i}' for i in items[:60]) or '- none')
    if len(items) > 60:
        print(f'- ...and {len(items) - 60} more')

upstream = names(old, new)
mine = names(old, fork)
fork_only = {f for f in git('diff', '--name-only', '--diff-filter=A', '--no-renames', new, fork).splitlines()
             if not git('ls-tree', old, '--', f)}

lost = []
for f in sorted(upstream & mine):
    if '/values-' in f or f == 'changelog.md':
        continue
    added = lines(git('show', f'{fork}:{f}')) - lines(git('show', f'{old}:{f}'))
    now = lines(read(f))
    gone = [l for l in added if l not in now and len(l) > 12 and not l.startswith(('import ', '//', '*'))]
    if gone:
        lost.append(f'`{f}`: {len(gone)} of your lines are gone, e.g. `{gone[0][:90]}`')
section('Your lines that no longer exist', lost)

# Declarations that upstream removed or whose signature changed
DECL = re.compile(r'\b(?:fun|class|object|interface|const val|fn|struct|enum|trait|const|static)\s+(?:<[^>]*>\s*)?(?:\w+\.)?([A-Za-z_]\w{5,})'
                  r'|<string name="(\w+)"')
removed, added = collections.defaultdict(set), collections.defaultdict(set)
for l in git('diff', '-U0', old, new, '--', '*.kt', '*.java', '*.rs', '*.aidl', '*/values/*.xml').splitlines():
    if l[:1] in '+-' and not l.startswith(('+++', '---')):
        for m in DECL.finditer(l):
            (removed if l[0] == '-' else added)[m.group(1) or m.group(2)].add(l[1:].strip())
suspects = {n for n, sigs in removed.items() if sigs - added.get(n, set()) and not re.match(r"on[A-Z]", n)}
hits = []
for n in sorted(suspects):
    found = [f for f in git('grep', '-lwF', n, '--', 'manager', 'archdaemon', 'sysdaemon', 'mainfiles').splitlines()
             if f in fork_only or f in mine]
    if found:
        kind = 'signature changed' if n in added else 'removed or moved'
        hits.append(f'`{n}` ({kind}) is used in ' + ', '.join(f'`{f}`' for f in found[:4]))
section('Upstream API changes that touch your code', hits)

deps = []
for l in git('diff', '-U0', old, new, '--', '*.toml', '*.gradle.kts').splitlines():
    if l[:1] in '+-' and not l.startswith(('+++', '---')) and l[1:].strip():
        deps.append(f'`{l[0]} {l[1:].strip()[:110]}`')
section('Dependency and build config changes', deps)
section('Files changed by both you and upstream (test these features)',
        [f'`{f}`' for f in sorted(upstream & mine) if '/values-' not in f])
section('Upstream workflow changes NOT applied (copy by hand if wanted)',
        [f'`{f}`' for f in sorted(upstream) if f.startswith('.github/workflows/')])
