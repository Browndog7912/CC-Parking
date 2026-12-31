"""Offline checks for the multiloader project (no Minecraft jars are available here).

For every loader target it assembles the same source folders Gradle will, then checks:
duplicate classes, missing imports, own classes/packages javac cannot find, and syntax errors.
It also checks the JSON assets, asset references and language keys once.
"""
import json
import re
import shutil
import subprocess
from pathlib import Path

ROOT = Path('/home/claude/ccparking')
TARGETS = {
    'fabric-1.20.1': ['shared', 'shared-fabric', 'mc1.20.1/common', 'mc1.20.1/fabric'],
    'fabric-1.20.4': ['shared', 'shared-fabric', 'mc1.20.4/common', 'mc1.20.4/fabric'],
    'fabric-1.21.1': ['shared', 'shared-fabric', 'mc1.21.1/common', 'mc1.21.1/fabric'],
    'neoforge-1.21.1': ['shared', 'mc1.21.1/common', 'mc1.21.1/neoforge'],
}
problems = []

# ---- resources
A = ROOT / 'shared/src/main/resources/assets/ccparking'
for f in ROOT.rglob('*.json'):
    if '.gradle' in f.parts or 'build' in f.parts:
        continue
    try:
        json.loads(f.read_text())
    except ValueError as e:
        problems.append(f'bad json {f}: {e}')


def ref(kind, value, ext):
    ns, path = value.split(':')
    if ns == 'ccparking' and not (A / kind / (path + ext)).exists():
        problems.append(f'missing {kind}/{path}')


for f in (A / 'blockstates').glob('*.json'):
    for v in json.loads(f.read_text())['variants'].values():
        ref('models', v['model'], '.json')
for f in (A / 'models').rglob('*.json'):
    m = json.loads(f.read_text())
    if m.get('parent', '').startswith('ccparking:'):
        ref('models', m['parent'], '.json')
    for t in m.get('textures', {}).values():
        ref('textures', t, '.png')

for v, modern in (('1.20.1', False), ('1.20.4', False), ('1.21.1', True)):
    d = ROOT / f'mc{v}/common/src/main/resources/data'
    names = ['loot_table', 'recipe', 'tags/block'] if modern else ['loot_tables', 'recipes', 'tags/blocks']
    wrong = ['loot_tables', 'recipes', 'tags/blocks'] if modern else ['loot_table', 'recipe', 'tags/block']
    for n in names:
        if not list(d.glob(f'*/{n}')):
            problems.append(f'{v}: missing data folder {n}')
    for n in wrong:
        if list(d.glob(f'*/{n}')):
            problems.append(f'{v}: wrong data folder {n}')

lang = json.loads((A / 'lang/en_us.json').read_text())
all_java = [f for f in ROOT.rglob('*.java') if 'build' not in f.parts]
text = '\n'.join(f.read_text() for f in all_java)
for key in set(re.findall(r'"((?:tooltip|message|gui|block|itemGroup)\.ccparking[\w.]*)"', text)):
    if key not in lang:
        problems.append(f'missing lang key {key}')

# ---- per target
for name, dirs in TARGETS.items():
    files = []
    for d in dirs:
        files += list((ROOT / d / 'src/main/java').rglob('*.java'))
    print(f'== {name}: {len(files)} files')
    fq_seen = {}
    texts = {}
    for f in files:
        s = f.read_text()
        texts[f] = s
        pkg = re.search(r'^package ([\w.]+);', s, re.M).group(1)
        fq = f'{pkg}.{f.stem}'
        if fq in fq_seen:
            problems.append(f'{name}: {fq} defined twice ({fq_seen[fq]} and {f})')
        fq_seen[fq] = f
        expected_dir = pkg.replace('.', '/')
        if expected_dir not in str(f.parent):
            problems.append(f'{name}: {f} is in the wrong folder for package {pkg}')

    known = {}
    for f, s in texts.items():
        for fq in re.findall(r'^import ([\w.]+);', s, re.M):
            known[fq.split('.')[-1]] = fq
    for fq in fq_seen:
        known[fq.split('.')[-1]] = fq
    for f, s in texts.items():
        pkg = re.search(r'^package ([\w.]+);', s, re.M).group(1)
        imported = {x.split('.')[-1] for x in re.findall(r'^import ([\w.]+);', s, re.M)}
        body = re.sub(r'/\*.*?\*/|//[^\n]*|"(?:\\.|[^"\\])*"|^import [^\n]*|^package [^\n]*', '', s,
                      flags=re.S | re.M)
        nested = set(re.findall(r'(?:class|record|enum|interface) (\w+)', body))
        for n in set(re.findall(r'(?<![\w.])([A-Z]\w*[a-z]\w*)', body)):
            fq = known.get(n)
            if fq and n not in imported and n not in nested and fq != f'{pkg}.{n}' and not fq.startswith('java.lang.'):
                # same package needs no import
                if fq.rsplit('.', 1)[0] != pkg:
                    problems.append(f'{name}: {f.name} uses {n} without importing {fq}')
        for n in imported:
            if not re.search(rf'\b{n}\b', body):
                print('  unused import', f.name, n)
        for fqi in re.findall(r'^import (com\.ccparking[\w.]*);', s, re.M):
            if fqi not in fq_seen and not fqi.split('.')[-1][0].isupper():
                continue
            if fqi.startswith('com.ccparking') and fqi not in fq_seen:
                # allow nested types, e.g. com.ccparking.item.Tickets.Quote
                outer = fqi.rsplit('.', 1)[0]
                if outer not in fq_seen:
                    problems.append(f'{name}: {f.name} imports missing {fqi}')

    out_dir = Path('/tmp/ccp-classes')
    shutil.rmtree(out_dir, ignore_errors=True)
    out = subprocess.run(['javac', '-proc:none', '-Xmaxerrs', '10000', '-d', str(out_dir), *map(str, files)],
                         capture_output=True, text=True).stderr
    expected = ('cannot find symbol', 'does not exist', 'does not override or implement', 'static import',
                'cannot be applied', 'incompatible types', 'cannot infer', 'is not abstract and does not override',
                'no suitable', 'cannot be dereferenced', 'method does not override', 'bad operand',
                'unreported exception', 'not a functional interface', 'cannot access', 'invalid method reference',
                'is not public', 'has private access', 'cannot be referenced', 'incomparable', 'inconvertible',
                'has protected access', 'is already defined', 'might not have been', 'unexpected type',
                'array required', 'not a statement', 'cannot return a value', 'no enclosing instance')
    other = [l for l in out.splitlines() if ': error:' in l and not any(x in l for x in expected)]
    own = {f.stem for f in files}
    syntax = [l for l in out.splitlines() if ': error:' in l and ('expected' in l or 'illegal start' in l
                                                                  or 'reached end of file' in l
                                                                  or 'class, interface' in l)]
    missing_pkgs = {m for m in re.findall(r'error: package (com\.ccparking[\w.]*) does not exist', out)}
    own_missing = sorted({m for m in re.findall(r'symbol:\s+(?:class|variable) (\w+)', out) if m in own})
    print('  syntax errors:', syntax or 'none')
    print('  other javac errors:', other or 'none')
    print('  own packages reported missing:', missing_pkgs or 'none')
    print('  own classes reported missing:', own_missing or 'none')
    # Errors about our own methods (wrong name or arity) show up as "cannot find symbol ... location: class X"
    own_loc = sorted({m for m in re.findall(r'location: (?:class|interface|variable \w+ of type) (\w+)', out)
                      if m in own})
    print('  symbols not found inside our own classes:', own_loc or 'none')

print('problems:', problems or 'none')
