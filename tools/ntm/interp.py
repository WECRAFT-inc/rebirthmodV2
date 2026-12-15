"""Interprète symbolique d'un initialiseur statique (sortie de javap -c -p) : rejoue les appels de construction."""
import re, json, sys
lines = open(sys.argv[1]).read().split('\n')
HELPERS = tuple(sys.argv[3].split(',')) if len(sys.argv) > 3 and sys.argv[3] else ()

def method_body(name):
    hdr = [i for i, l in enumerate(lines) if l.startswith('  ') and not l.startswith('   ') and (l.strip() == name or (' ' + name + '(') in l)][0]
    body = []
    for l in lines[hdr + 2:]:
        m = re.match(r'\s+(\d+): (\w+)\s*(.*)', l)
        if m: body.append((int(m.group(1)), m.group(2), m.group(3))); continue
        if l.strip() == '' or l.startswith('  ') and not l.startswith('    '): break
    return body

class Obj:
    def __init__(s, cls, args=None): s.cls = cls; s.calls = []; s.args = args or []

def tojson(v):
    if isinstance(v, Obj): return {"cls": v.cls, "args": [tojson(a) for a in v.args], "calls": [[c[0], [tojson(a) for a in c[1]]] for c in v.calls]}
    if isinstance(v, list): return [tojson(a) for a in v]
    if isinstance(v, float) and v in (float('inf'), float('-inf')): return str(v)
    return v

def parse_desc(desc):
    d = desc[desc.index('(') + 1:desc.index(')')]
    types = []; i = 0
    while i < len(d):
        j = i
        while d[j] == '[': j += 1
        if d[j] == 'L': j = d.index(';', j)
        types.append(d[i:j + 1]); i = j + 1
    return types, desc[desc.index(')') + 1:]

statics, out = {}, []

def run(body, loc):
    stack = []
    pcs = {off: k for k, (off, _, _) in enumerate(body)}
    k = 0
    while k < len(body):
        off, op, arg = body[k]; k += 1
        cm = re.search(r'// (\w+) (.*)$', arg)
        if op in ('ldc', 'ldc_w', 'ldc2_w'):
            kind, val = cm.group(1), cm.group(2)
            if kind == 'String': stack.append(val)
            elif kind in ('double', 'float'): stack.append(float(val.rstrip('df')))
            elif kind in ('int', 'long'): stack.append(int(val.rstrip('l')))
            else: stack.append(val)
        elif op.startswith('iconst_'): stack.append(-1 if op.endswith('m1') else int(op[-1]))
        elif op == 'aconst_null': stack.append(None)
        elif op[1:7] == 'const_': stack.append(float(op[-1]) if op[0] in 'df' else int(op[-1]))
        elif op in ('bipush', 'sipush'): stack.append(int(arg.split()[0]))
        elif op == 'aconst_null': stack.append(None)
        elif op == 'new': stack.append(Obj(cm.group(2).split('/')[-1]))
        elif op == 'dup': stack.append(stack[-1])
        elif op == 'dup_x1': v = stack.pop(); w = stack.pop(); stack += [v, w, v]
        elif op in ('anewarray', 'newarray'): n = stack.pop(); stack.append([None] * n)
        elif op[1:] == 'astore' and len(op) == 7:
            v = stack.pop(); i = stack.pop(); a = stack.pop(); a[i] = v
        elif op[1:] == 'aload' and len(op) == 6:
            i = stack.pop(); a = stack.pop(); stack.append(a[i])
        elif op == 'arraylength': stack.append(len(stack.pop()))
        elif op.startswith('invoke'):
            ref = cm.group(2); name = ref.split(':')[0]; desc = ref[len(name) + 1:]
            types, ret = parse_desc(desc)
            args = [stack.pop() for _ in types][::-1]
            meth = name.split('.')[-1]
            if op == 'invokestatic':
                if meth in ('reg', 'regLate'):
                    if args[0] not in out: out.append(args[0])
                    if ret != 'V': stack.append(args[0])
                elif meth in HELPERS:
                    loc2 = {}; slot = 0
                    for t, a in zip(types, args):
                        loc2[slot] = a; slot += 2 if t in ('D', 'J') else 1
                    r = run(method_body(meth), loc2)
                    if ret != 'V': stack.append(r)
                elif meth == 'valueOf': stack.append(args[0])
                elif ret != 'V': stack.append(Obj(meth, args))
            else:
                target = stack.pop()
                if meth == '"<init>"': target.args = args
                elif meth in ('add',) and isinstance(target, list): target.append(args[0]); stack.append(True)
                else:
                    if isinstance(target, Obj): target.calls.append((meth, args))
                    if ret != 'V': stack.append(target if ('DoorDecl' in ret or ret == 'L' + name.split('.')[0] + ';') else Obj(meth, args))
        elif op == 'putstatic': statics[cm.group(2).split(':')[0].split('.')[-1]] = stack.pop()
        elif op == 'getstatic':
            f = cm.group(2).split(':')[0].split('.')[-1]; stack.append(statics.get(f, Obj('field', [f])))
        elif op in ('pop', 'pop2'): stack.pop()
        elif re.match(r'^[adfil]store(_\d)?$', op):
            slot = int(op.split('_')[1]) if '_' in op else int(arg.split()[0]); loc[slot] = stack.pop()
        elif re.match(r'^[adfil]load(_\d)?$', op):
            slot = int(op.split('_')[1]) if '_' in op else int(arg.split()[0]); stack.append(loc.get(slot))
        elif op in ('areturn', 'dreturn', 'ireturn', 'freturn'): return stack.pop()
        elif op == 'return': return None
        elif op in ('checkcast',): pass
        elif op == 'iinc':
            sl, inc = [int(x) for x in arg.replace(',', ' ').split()[:2]]; loc[sl] += inc
        elif op[1:] in ('mul', 'add', 'sub', 'div', 'rem'):
            b2 = stack.pop(); a2 = stack.pop()
            r = {'mul': a2 * b2, 'add': a2 + b2, 'sub': a2 - b2, 'div': (a2 / b2 if op[0] in 'df' else int(a2 / b2)), 'rem': a2 % b2}[op[1:]]
            stack.append(r)
        elif op[1:] == 'neg': stack.append(-stack.pop())
        elif re.match(r'^[dfil]2[dfil]$', op):
            v = stack.pop(); stack.append(int(v) if op[2] in 'il' else float(v))
        elif op in ('dcmpl', 'dcmpg', 'fcmpl', 'fcmpg', 'lcmp'):
            b2 = stack.pop(); a2 = stack.pop(); stack.append((a2 > b2) - (a2 < b2))
        elif op == 'goto': k = pcs[int(arg.split()[0])]
        elif op.startswith('if'):
            tgt = int(arg.split()[0])
            if op.startswith('if_'):
                b2 = stack.pop(); a2 = stack.pop()
                c = {'if_icmplt': lambda: a2 < b2, 'if_icmpge': lambda: a2 >= b2, 'if_icmpgt': lambda: a2 > b2, 'if_icmple': lambda: a2 <= b2,
                     'if_icmpeq': lambda: a2 == b2, 'if_icmpne': lambda: a2 != b2, 'if_acmpeq': lambda: a2 is b2, 'if_acmpne': lambda: a2 is not b2}[op]()
            else:
                v = stack.pop()
                z = v is None or v == 0 or v is False
                c = {'ifeq': z, 'ifne': not z, 'iflt': v is not None and v < 0, 'ifge': v is not None and v >= 0, 'ifgt': v is not None and v > 0,
                     'ifle': v is not None and v <= 0, 'ifnull': v is None, 'ifnonnull': v is not None}[op]
            if c: k = pcs[tgt]
        else: print('?', op, arg, file=sys.stderr)
    return None

run(method_body('static {};'), {})
json.dump({"decls": tojson(out), "statics": {k: tojson(v) for k, v in statics.items()}}, open(sys.argv[2], 'w'), indent=1)
print(len(out), 'declarations')
