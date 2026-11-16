#!/usr/bin/env python3
"""Vérifie que chaque méthode d'injection des mixins Rebirth est réellement appelée dans les classes
transformées exportées par Mixin (-Dmixin.debug.export=true → .mixin.out/class).
Usage : check_mixins.py <dossier_sources_mixin> <dossier .mixin.out/class>"""
import os, re, subprocess, sys

src_dir, out_dir = sys.argv[1], sys.argv[2]
ANN = r'@(Inject|Redirect|ModifyArg|ModifyArgs|ModifyVariable|ModifyConstant|WrapOperation|WrapWithCondition|ModifyExpressionValue|ModifyReturnValue|ModifyReceiver)\b'
handlers = []
for root, _, files in os.walk(src_dir):
    for f in files:
        if not f.endswith('.java'): continue
        src = open(os.path.join(root, f)).read()
        for m in re.finditer(ANN + r'.*?\)\s*(?:@\w+(?:\([^)]*\))?\s*)*(?:private|public|protected)?\s*(?:static\s+)?[\w<>\[\],.? ]+?\s+([\w$]+)\s*\(', src, re.S):
            handlers.append((os.path.relpath(os.path.join(root, f), src_dir), m.group(1), m.group(2)))

text = []
for root, _, files in os.walk(out_dir):
    for f in files:
        if f.endswith('.class'):
            r = subprocess.run(['javap', '-c', '-p', os.path.join(root, f)], capture_output=True, text=True)
            text.append(r.stdout)
blob = '\n'.join(text)
calls = set(re.findall(r'invoke\w+\s+#\d+\s+//\s*(?:Interface)?Method\s+[\w/$]+\.([\w$]+):', blob))
calls |= set(re.findall(r'invoke\w+\s+#\d+\s+//\s*(?:Interface)?Method\s+([\w$]+):', blob))
missing = []
for file, kind, name in handlers:
    if not any(c == name or c.endswith('$' + name) for c in calls):
        missing.append((file, kind, name))
print(f"{len(handlers)} injections analysées, {len(missing)} non appliquées")
for file, kind, name in missing:
    print(f"MIXIN_MISSING {file} @{kind} {name}")
