#!/usr/bin/env python3
"""Read-only asset audit for port-1.20.1. Writes REPORT.md + debug files in this directory only."""
import pathlib, re, json, collections, itertools, sys

BASE = pathlib.Path(r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1")
JAVA_ROOT = BASE / r"src\main\java\com\hbm\port"
RES = BASE / r"src\main\resources"
OUT_DIR = BASE / r"merge\audit_assets"
OUT_DIR.mkdir(parents=True, exist_ok=True)

# ---------------- text utilities ----------------

def mask_text(t):
    """Replace string/char/comment contents with spaces, preserving length & newlines."""
    out = list(t)
    i, n = 0, len(t)
    while i < n:
        c = t[i]
        if c == '/' and i + 1 < n and t[i+1] == '/':
            while i < n and t[i] != '\n':
                out[i] = ' '; i += 1
        elif c == '/' and i + 1 < n and t[i+1] == '*':
            out[i] = out[i+1] = ' '; i += 2
            while i + 1 < n and not (t[i] == '*' and t[i+1] == '/'):
                if t[i] != '\n': out[i] = ' '
                i += 1
            if i + 1 < n:
                out[i] = out[i+1] = ' '; i += 2
        elif c == '"' and t[i:i+3] == '"""':
            out[i] = out[i+1] = out[i+2] = '"'; i += 3
            while i < n and t[i:i+3] != '"""':
                if t[i] not in '"\n': out[i] = ' '
                i += 1
            i = min(n, i + 3)
        elif c == '"':
            i += 1
            while i < n and t[i] != '"':
                if t[i] == '\\' and i + 1 < n:
                    out[i] = ' '
                    if t[i+1] != '\n': out[i+1] = ' '
                    i += 2; continue
                if t[i] != '\n': out[i] = ' '
                i += 1
            i += 1
        elif c == "'":
            i += 1
            while i < n and t[i] != "'":
                if t[i] == '\\' and i + 1 < n:
                    out[i] = ' '; out[i+1] = ' '; i += 2; continue
                if t[i] != '\n': out[i] = ' '
                i += 1
            i += 1
        else:
            i += 1
    return ''.join(out)

def strip_comments(s):
    if '/*' not in s and '//' not in s: return s
    out, i, n = [], 0, len(s)
    while i < n:
        c = s[i]
        if c == '/' and i + 1 < n and s[i+1] == '/':
            while i < n and s[i] != '\n': i += 1
            out.append(' ')
        elif c == '/' and i + 1 < n and s[i+1] == '*':
            i += 2
            while i + 1 < n and not (s[i] == '*' and s[i+1] == '/'): i += 1
            i = min(n, i + 2); out.append(' ')
        elif c == '"':
            j = i + 1
            while j < n and s[j] != '"':
                if s[j] == '\\': j += 1
                j += 1
            out.append(s[i:j+1]); i = j + 1
        elif c == "'":
            j = i + 1
            while j < n and s[j] != "'":
                if s[j] == '\\': j += 1
                j += 1
            out.append(s[i:j+1]); i = j + 1
        else:
            out.append(c); i += 1
    return ''.join(out)

def find_matching(masked, open_pos, oc, cc):
    depth = 0
    for i in range(open_pos, len(masked)):
        ch = masked[i]
        if ch == oc: depth += 1
        elif ch == cc:
            depth -= 1
            if depth == 0: return i
    return -1

def split_top(orig, masked, sep=',', track_angle=False):
    parts, depth, adepth, start = [], 0, 0, 0
    for i, ch in enumerate(masked):
        if ch in '([{': depth += 1
        elif ch in ')]}': depth -= 1
        elif track_angle and ch == '<': adepth += 1
        elif track_angle and ch == '>': adepth = max(0, adepth - 1)
        elif ch == sep and depth == 0 and adepth == 0:
            parts.append(orig[start:i]); start = i + 1
    parts.append(orig[start:])
    return parts

def extract_args(orig, masked, open_pos):
    """open_pos at '('. Return (args_raw_list, end_pos_of_close)."""
    close = find_matching(masked, open_pos, '(', ')')
    if close == -1: return [], -1
    inner_o, inner_m = orig[open_pos+1:close], masked[open_pos+1:close]
    if inner_m.strip() == '': return [], close
    return [a.strip() for a in split_top(inner_o, inner_m, ',')], close

def strip_outer_parens(s, masked_s=None):
    s = s.strip()
    while s.startswith('(') and s.endswith(')'):
        m = mask_text(s)
        if find_matching(m, 0, '(', ')') == len(s) - 1:
            s = s[1:-1].strip()
        else:
            break
    return s

def unquote(lit):
    lit = lit.strip()
    if len(lit) >= 2 and lit[0] == '"' and lit[-1] == '"':
        body = lit[1:-1]
        return body.replace('\\"', '"').replace('\\\\', '\\').replace('\\n', '\n').replace('\\t', '\t')
    return None

def norm_number(x):
    x = x.strip().replace('_', '')
    if re.fullmatch(r'-?\d+[lL]?', x): return str(int(x.rstrip('lL')))
    if re.fullmatch(r'-?[\d.]+[fFdD]?', x):
        try:
            v = float(x.rstrip('fFdD'))
            return str(int(v)) if v == int(v) else str(v)
        except Exception: return x
    return x

def identifiers_in(s):
    m = mask_text(s)
    return set(re.findall(r'\b[A-Za-z_]\w*\b', m))

def substitute_params(expr, bindings):
    """bindings: paramName -> raw arg text. Replace identifier tokens outside strings."""
    if not bindings: return expr
    out, i, n = [], 0, len(expr)
    while i < n:
        c = expr[i]
        if c == '"':
            j = i + 1
            while j < n and expr[j] != '"':
                if expr[j] == '\\': j += 1
                j += 1
            out.append(expr[i:j+1]); i = j + 1; continue
        if c.isalpha() or c == '_':
            j = i
            while j < n and (expr[j].isalnum() or expr[j] == '_'): j += 1
            word = expr[i:j]
            # an identifier right after '.' is a member name, not a variable: never substitute
            k = i - 1
            while k >= 0 and expr[k].isspace(): k -= 1
            if k >= 0 and expr[k] == '.':
                out.append(word)
            else:
                out.append('(' + bindings[word] + ')' if word in bindings else word)
            i = j; continue
        out.append(c); i += 1
    return ''.join(out)

def split_concat(expr):
    m = mask_text(expr)
    parts, depth, start = [], 0, 0
    for i, ch in enumerate(m):
        if ch in '([{<': depth += 1
        elif ch in ')]}>': depth -= 1
        elif ch == '+' and depth == 0:
            if i + 1 < len(m) and m[i+1] == '+': continue
            if i > 0 and m[i-1] == '+': continue
            parts.append(expr[start:i]); start = i + 1
    parts.append(expr[start:])
    return [p.strip() for p in parts if p.strip() != '']

def last_top_dot(expr):
    m = mask_text(expr)
    depth, last = 0, -1
    for i, ch in enumerate(m):
        if ch in '([{': depth += 1
        elif ch in ')]}': depth -= 1
        elif ch == '.' and depth == 0:
            last = i
    return last

# ---------------- file context ----------------

class Loop:
    __slots__ = ('var','type_raw','iterable','start','end','header_start')
    def __init__(self, var, type_raw, iterable, start, end, header_start):
        self.var, self.type_raw, self.iterable = var, type_raw, iterable
        self.start, self.end, self.header_start = start, end, header_start

class Method:
    __slots__ = ('name','params','start','end','body_start','body_end','name_pos','is_private','ctx','templates','delegations')
    def __init__(self, name, params, start, end, bs, be, name_pos, is_private, ctx):
        self.name, self.params, self.start, self.end = name, params, start, end
        self.body_start, self.body_end, self.name_pos = bs, be, name_pos
        self.is_private, self.ctx = is_private, ctx
        self.templates, self.delegations = [], []

class Ctx:
    def __init__(self, path):
        self.path = path
        self.rel = str(path.relative_to(JAVA_ROOT)).replace('\\', '/')
        self.text = path.read_text(encoding='utf-8', errors='ignore')
        self.masked = mask_text(self.text)
        self.stem = path.stem
        self.classes = re.findall(r'\b(?:class|enum|interface|record)\s+(\w+)', self.masked)
        self.class_names = set(self.classes) | {self.stem}
        self.imports = {}
        for mm in re.finditer(r'import\s+(?:static\s+)?([\w.]+)\.(\w+)\s*;', self.masked):
            self.imports[mm.group(2)] = mm.group(1) + '.' + mm.group(2)
        self.deferred_vars = {}
        for mm in re.finditer(r'DeferredRegister\s*<\s*(Block|Item)\s*>\s+(\w+)', self.masked):
            self.deferred_vars[mm.group(2)] = mm.group(1).lower()
        self.all_deferred_vars = set(self.deferred_vars.keys())
        for mm in re.finditer(r'DeferredRegister\s*<', self.masked):
            _open = mm.end() - 1
            _close = find_matching(self.masked, _open, '<', '>')
            if _close == -1: continue
            _vm = re.match(r'\s+(\w+)', self.masked[_close+1:_close+40])
            if _vm: self.all_deferred_vars.add(_vm.group(1))
        self.simple_constants = {}
        self.resource_raw = {}
        self.resource_values = {}
        self.string_arrays = {}
        self.list_defs = {}
        self.map_defs = {}
        self.map_puts = collections.defaultdict(list)
        self.assignments = []
        self.methods = []
        self.loops = []
        self.helpers = []
        self._build()

    def _build(self):
        t, m = self.text, self.masked
        for mm in re.finditer(r'\bString\s+(\w+)\s*=\s*("(?:[^"\\]|\\.)*"(?:\s*\+\s*"(?:[^"\\]|\\.)*")*)\s*;', t):
            vals = re.findall(r'"((?:[^"\\]|\\.)*)"', mm.group(2))
            self.simple_constants.setdefault(mm.group(1), set()).add(''.join(vals))
        for mm in re.finditer(r'\b(\w+)\s*=\s*new\s+ResourceLocation\s*\(', m):
            args, _ = extract_args(t, m, mm.end() - 1)
            if len(args) >= 2:
                self.resource_raw[mm.group(1)] = (args[1], mm.start())
        for mm in re.finditer(r'\bString\s*(?:\[\]\s+(\w+)|(\w+)\s*\[\])\s*=\s*(?:new\s+String\s*\[\]\s*)?\{', m):
            name = mm.group(1) or mm.group(2)
            bopen = mm.end() - 1
            bclose = find_matching(m, bopen, '{', '}')
            if bclose == -1: continue
            inner_o, inner_m = t[bopen+1:bclose], m[bopen+1:bclose]
            vals = []
            for el in split_top(inner_o, inner_m, ','):
                el = strip_comments(el).strip()
                if not el: continue
                v = unquote(el)
                if v is not None: vals.append(v)
                elif re.fullmatch(r'\w+', el) and el in self.simple_constants:
                    vals.extend(self.simple_constants[el])
                elif re.fullmatch(r'[\w.]+', el):
                    vals.append('\x00const:' + el)
                else:
                    vals.append('\x00raw:' + el)
            self.string_arrays[name] = vals
        for mm in re.finditer(r'\bList\s*<\s*String\s*>\s+(\w+)\s*=\s*([^;]+);', m, re.S):
            init = t[mm.start(2):mm.end(2)]
            self.list_defs[mm.group(1)] = (init.strip(), mm.start())
            lm = re.search(r'(?:List\.of|Arrays\.asList)\s*\(', mask_text(init))
            if lm:
                args, _ = extract_args(init, mask_text(init), lm.end() - 1)
                vals = []
                ok = True
                for a in args:
                    v = unquote(a)
                    if v is not None: vals.append(v)
                    else: ok = False; break
                if ok: self.string_arrays[mm.group(1)] = vals
        for mm in re.finditer(r'\b(?:List|Map|Collection)\s*<', m):
            seg = m[mm.start():mm.start() + 400]
            vm = re.search(r'>\s*(\w+)\s*=\s*', seg)
            if vm:
                pos = mm.start() + vm.end()
                semi = m.find(';', pos)
                if semi != -1:
                    init = t[pos:semi].strip()
                    if 'Map' in m[mm.start():mm.start()+8]:
                        self.map_defs[vm.group(1)] = (init, mm.start())
                    else:
                        self.list_defs.setdefault(vm.group(1), (init, mm.start()))
        for mm in re.finditer(r'\b(\w+)\s*=\s*(?:List\.of|Arrays\.asList|List\.copyOf)\s*\(', m):
            semi = m.find(';', mm.start())
            if semi != -1:
                self.list_defs.setdefault(mm.group(1), (t[mm.start():semi].split('=', 1)[1].strip(), mm.start()))
        for mm in re.finditer(r'\b(\w+)\.put\s*\(', m):
            args, _ = extract_args(t, m, mm.end() - 1)
            if len(args) >= 2:
                self.map_puts[mm.group(1)].append((args[0], args[1], mm.start()))
        seen = set()
        for mm in re.finditer(r'\bString\s+(\w+)\s*=(?!=)', m):
            semi = m.find(';', mm.end())
            if semi == -1: continue
            expr = t[mm.end():semi].strip()
            key = (mm.group(1), mm.start())
            if key not in seen:
                seen.add(key); self.assignments.append((mm.group(1), expr, mm.start()))
        for mm in re.finditer(r'(?<![\w.])(\w+)\s*=(?![=>])', m):
            semi = m.find(';', mm.end())
            if semi == -1 or semi - mm.end() > 600: continue
            expr = t[mm.end():semi].strip()
            if not expr or expr.startswith('{'): continue
            key = (mm.group(1), mm.start())
            if key in seen: continue
            if ('"' in mask_text(expr) or '+' in expr or re.fullmatch(r'[\w.]+(\([^)]*\))?', expr)):
                seen.add(key); self.assignments.append((mm.group(1), expr, mm.start()))
        self._build_methods()
        self._build_loops()

    def _build_methods(self):
        m, t = self.masked, self.text
        keywords = {'if','for','while','switch','catch','synchronized','return','new','super','this','assert','throw'}
        for mm in re.finditer(r'(\w+)\s*\(', m):
            name = mm.group(1)
            if name in keywords: continue
            pre = m[:mm.start(1)].rstrip()
            if pre.endswith('.'):
                continue
            if re.search(r'\bnew\s*$', pre): continue
            if pre.endswith('::'): continue
            open_pos = mm.end() - 1
            close_pos = find_matching(m, open_pos, '(', ')')
            if close_pos == -1: continue
            j = close_pos + 1
            seg = m[j:j+200]
            tm = re.match(r'\s*(?:throws[\w\s,.]+)?\s*\{', seg)
            if not tm: continue
            bopen = j + tm.end() - 1
            bclose = find_matching(m, bopen, '{', '}')
            if bclose == -1: continue
            stmt_start = max(m.rfind(';', 0, mm.start(1)), m.rfind('{', 0, mm.start(1)), m.rfind('}', 0, mm.start(1)))
            decl_seg = m[stmt_start+1:mm.start(1)]
            if '=' in decl_seg and '==' not in decl_seg:
                continue
            if re.search(r'\b(return|throw|else|case)\b', decl_seg):
                continue
            params_raw_o = t[open_pos+1:close_pos]
            params_raw_m = m[open_pos+1:close_pos]
            params = []
            if params_raw_m.strip():
                for p in split_top(params_raw_o, params_raw_m, ',', track_angle=True):
                    p = re.sub(r'@\w+(?:\([^)]*\))?\s*', '', p).strip()
                    toks = p.rsplit(None, 1)
                    if len(toks) == 2:
                        typ, pname = toks[0].strip(), toks[1].strip()
                        if '...' in typ:
                            typ = typ.replace('...', '').strip() + '...'
                    elif len(toks) == 1:
                        typ, pname = '', toks[0]
                    else:
                        continue
                    typ = re.sub(r'^final\s+', '', typ)
                    params.append((typ, pname))
            start = stmt_start + 1
            is_private = bool(re.search(r'\bprivate\b', decl_seg))
            self.methods.append(Method(name, params, start, bclose, bopen, bclose, mm.start(1), is_private, self))
        self.methods.sort(key=lambda x: x.start)

    def _build_loops(self):
        m, t = self.masked, self.text
        for mm in re.finditer(r'\bfor\s*\(', m):
            open_pos = mm.end() - 1
            close_pos = find_matching(m, open_pos, '(', ')')
            if close_pos == -1: continue
            header_o = t[open_pos+1:close_pos]
            header_m = m[open_pos+1:close_pos]
            j = close_pos + 1
            while j < len(m) and m[j].isspace(): j += 1
            if j < len(m) and m[j] == '{':
                bend = find_matching(m, j, '{', '}')
                if bend == -1: continue
            else:
                semi = m.find(';', j)
                if semi == -1: continue
                bend = semi
            if ';' in header_m:
                continue
            depth, colon = 0, -1
            for i, ch in enumerate(header_m):
                if ch in '([{<': depth += 1
                elif ch in ')]}>': depth -= 1
                elif ch == ':' and depth == 0: colon = i; break
            if colon == -1: continue
            left = header_o[:colon].strip()
            left = re.sub(r'@\w+(?:\([^)]*\))?\s*', '', left).strip()
            toks = left.rsplit(None, 1)
            if len(toks) != 2: continue
            typ, var = re.sub(r'^final\s+', '', toks[0].strip()), toks[1].strip()
            iterable = header_o[colon+1:].strip()
            self.loops.append(Loop(var, typ, iterable, mm.start(), bend, mm.start()))

    def method_at(self, pos):
        best = None
        for meth in self.methods:
            if meth.start <= pos <= meth.end:
                if best is None or (meth.end - meth.start) < (best.end - best.start):
                    best = meth
        return best

    def line_of(self, pos):
        return self.text.count('\n', 0, pos) + 1

# ---------------- global indexes ----------------

CTXS = []
class_files = collections.defaultdict(list)
simple_string_consts = collections.defaultdict(set)
qualified_string_consts = {}
qualified_resource_consts = {}
simple_arrays = collections.defaultdict(list)
qualified_arrays = {}
qualified_listdefs = {}
qualified_elem_arrays = {}
instance_constants = collections.defaultdict(list)

def build_ctxs():
    for p in sorted(JAVA_ROOT.rglob('*.java')):
        try:
            c = Ctx(p)
        except Exception as e:
            print('CTX FAIL', p, e, file=sys.stderr); continue
        CTXS.append(c)
        class_files[p.stem].append(c)
    for c in CTXS:
        for name, vals in c.simple_constants.items():
            simple_string_consts[name] |= vals
            for cn in c.class_names:
                qualified_string_consts.setdefault((cn, name), set()).update(vals)
        for cn in c.class_names:
            for arr_name, vals in c.string_arrays.items():
                qualified_arrays.setdefault((cn, arr_name), vals)
        for arr_name, vals in c.string_arrays.items():
            if arr_name not in simple_arrays or len(vals) > len(simple_arrays[arr_name]):
                simple_arrays[arr_name] = vals
        for lname, (init, pos) in c.list_defs.items():
            for cn in c.class_names:
                qualified_listdefs.setdefault((cn, lname), (init, c))
        for mm in re.finditer(r'\b\w+(?:\s*<[^;{}]*>)?\s*(?:\[\]\s+(\w+)|(\w+)\s*\[\])\s*=\s*(?:new\s+[\w.]+\s*\[\]\s*)?\{', c.masked):
            arr_name = mm.group(1) or mm.group(2)
            bopen = mm.end() - 1
            bclose = find_matching(c.masked, bopen, '{', '}')
            if bclose == -1: continue
            inner_o, inner_m = c.text[bopen+1:bclose], c.masked[bopen+1:bclose]
            elem_raws = [e.strip() for e in split_top(inner_o, inner_m, ',') if e.strip()]
            if elem_raws:
                for cn in c.class_names:
                    qualified_elem_arrays.setdefault((cn, arr_name), (elem_raws, c))
        for mm in re.finditer(r'\b([A-Z][A-Z0-9_]+)\s*=\s*new\s+(\w+)(?:\s*<[^;()]*>)?\s*\(', c.masked):
            args, _ = extract_args(c.text, c.masked, mm.end() - 1)
            instance_constants[mm.group(1)].append({'kind': 'record', 'type': mm.group(2), 'args': args, 'ctx': c, 'const': mm.group(1)})
        for mm in re.finditer(r'\b([A-Z][A-Z0-9_]+)\s*=\s*(\w+)\s*\(', c.masked):
            if mm.group(2) in ('new',): continue
            args, _ = extract_args(c.text, c.masked, mm.end() - 1)
            if args and unquote(args[0]) is not None:
                instance_constants[mm.group(1)].append({'kind': 'record', 'type': None, 'args': args, 'ctx': c, 'const': mm.group(1)})

# ---------------- enums & records ----------------

class EnumDef:
    def __init__(self, name, ctx, constants, ctor_params, field_to_param, accessors, field_inits=None, accessors_p=None):
        self.name, self.ctx, self.constants = name, ctx, constants
        self.ctor_params, self.field_to_param, self.accessors = ctor_params, field_to_param, accessors
        self.field_inits = field_inits or {}
        self.accessors_p = accessors_p or {}

enums_by_name = collections.defaultdict(list)
records_by_name = collections.defaultdict(list)

def parse_enums_records():
    for c in CTXS:
        m, t = c.masked, c.text
        for mm in re.finditer(r'\benum\s+(\w+)', m):
            name = mm.group(1)
            bopen = m.find('{', mm.end())
            if bopen == -1: continue
            bclose = find_matching(m, bopen, '{', '}')
            if bclose == -1: continue
            body_o, body_m = t[bopen+1:bclose], m[bopen+1:bclose]
            depth, semi = 0, -1
            for i, ch in enumerate(body_m):
                if ch in '([{': depth += 1
                elif ch in ')]}': depth -= 1
                elif ch == ';' and depth == 0: semi = i; break
            const_text = body_o if semi == -1 else body_o[:semi]
            const_mask = body_m if semi == -1 else body_m[:semi]
            constants = []
            for tok in split_top(const_text, const_mask, ','):
                tok = strip_comments(tok).strip()
                if not tok: continue
                cm = re.match(r'(@\w+(?:\([^)]*\))?\s*)*(\w+)\s*(?:\((.*)\))?\s*$', tok, re.S)
                if not cm: continue
                cname = cm.group(2)
                args = []
                if cm.group(3) is not None:
                    am = mask_text(cm.group(3))
                    args = [a.strip() for a in split_top(cm.group(3), am, ',')] if am.strip() else []
                constants.append({'name': cname, 'args': args})
            rest_o = '' if semi == -1 else body_o[semi+1:]
            rest_m = '' if semi == -1 else body_m[semi+1:]
            ctor_params, field_to_param = [], {}
            for cm2 in re.finditer(r'\b' + re.escape(name) + r'\s*\(', rest_m):
                pre = rest_m[max(0, cm2.start()-60):cm2.start()]
                if re.search(r'(\.|new|return|=)\s*$', pre): continue
                args, endp = extract_args(rest_o, rest_m, cm2.end() - 1)
                params = []
                for p in args:
                    pp = re.sub(r'@\w+(?:\([^)]*\))?\s*', '', p).strip()
                    toks = pp.rsplit(None, 1)
                    if toks: params.append(toks[-1])
                if params and len(params) <= 12 and all(re.fullmatch(r'\w+', x) for x in params):
                    ctor_params = params
                    j = endp + 1
                    while j < len(rest_m) and rest_m[j].isspace(): j += 1
                    if j < len(rest_m) and rest_m[j] == '{':
                        bend = find_matching(rest_m, j, '{', '}')
                        bodyseg = rest_o[j:bend] if bend != -1 else ''
                        for am2 in re.finditer(r'this\.(\w+)\s*=\s*(\w+)', bodyseg):
                            if am2.group(2) in params:
                                field_to_param[am2.group(1)] = params.index(am2.group(2))
                    break
            accessors = {}
            for am3 in re.finditer(r'\bString\s+(\w+)\s*\(\s*\)\s*\{', rest_m):
                bo = am3.end() - 1
                bc = find_matching(rest_m, bo, '{', '}')
                if bc == -1: continue
                seg = rest_o[bo+1:bc]
                rm = re.search(r'\breturn\s+([^;]+);', seg, re.S)
                if rm: accessors[am3.group(1)] = rm.group(1).strip()
            accessors_p = {}
            for am4 in re.finditer(r'\bString\s+(\w+)\s*\(([^)]*)\)\s*\{', rest_m):
                if not am4.group(2).strip(): continue
                bo = am4.end() - 1
                bc = find_matching(rest_m, bo, '{', '}')
                if bc == -1: continue
                seg_m = rest_m[bo+1:bc]
                seg_o = rest_o[bo+1:bc]
                rm = re.search(r'\breturn\b', seg_m)
                if not rm: continue
                # capture to top-level ';'
                dcur, endrel = 0, -1
                for ii in range(rm.end(), len(seg_m)):
                    ch = seg_m[ii]
                    if ch in '([{': dcur += 1
                    elif ch in ')]}': dcur -= 1
                    elif ch == ';' and dcur == 0: endrel = ii; break
                if endrel == -1: continue
                pnames = []
                for pp in split_top(am4.group(2), mask_text(am4.group(2)), ',', track_angle=True):
                    pp2 = re.sub(r'@\w+(?:\([^)]*\))?\s*', '', pp).strip()
                    toks = pp2.rsplit(None, 1)
                    if toks: pnames.append(toks[-1])
                if pnames:
                    accessors_p[am4.group(1)] = (pnames, seg_o[rm.end():endrel].strip())
            field_inits = {}
            if rest_m:
                depths = []
                dcur = 0
                for ch in rest_m:
                    depths.append(dcur)
                    if ch == '{': dcur += 1
                    elif ch == '}': dcur -= 1
                for fm in re.finditer(r'\b(?:String|int|long|boolean|double|float|char|byte|short|[\w.]+)\s+(\w+)\s*=\s*', rest_m):
                    if depths[fm.start()] != 0: continue
                    semi2 = rest_m.find(';', fm.end())
                    if semi2 == -1: continue
                    field_inits[fm.group(1)] = rest_o[fm.end():semi2].strip()
            ed = EnumDef(name, c, constants, ctor_params, field_to_param, accessors, field_inits, accessors_p)
            enums_by_name[name].append(ed)
        for mm in re.finditer(r'\brecord\s+(\w+)\s*\(', m):
            args, _ = extract_args(t, m, mm.end() - 1)
            comps = []
            for p in args:
                pp = re.sub(r'@\w+(?:\([^)]*\))?\s*', '', p).strip()
                toks = pp.rsplit(None, 1)
                if toks: comps.append(toks[-1])
            records_by_name[mm.group(1)].append({'name': mm.group(1), 'components': comps, 'ctx': c})

def get_enum(name, ctx):
    cands = enums_by_name.get(name, [])
    if not cands: return None
    if len(cands) == 1: return cands[0]
    for ed in cands:
        if ed.ctx is ctx: return ed
    imp = ctx.imports.get(name) if ctx else None
    if imp:
        for ed in cands:
            if ed.ctx.stem == name: return ed
    for ed in cands:
        if ed.ctx.stem == name: return ed
    return None

def get_record(name, ctx):
    cands = records_by_name.get(name, [])
    if not cands: return None
    if len(cands) == 1: return cands[0]
    for r in cands:
        if r['ctx'] is ctx: return r
    return cands[0]

# ---------------- expression evaluation ----------------

FIELD_MAP = {}
LOOP_ELEM_CACHE = {}
SIMPLE_RES_VALUES = collections.defaultdict(set)

def field_values(field, ctx):
    vals = set()
    if ctx is not None:
        vals |= FIELD_MAP.get((ctx.rel, field), set())
    vals |= FIELD_MAP.get(('', field), set())
    return vals or None

def find_loop(ctx, pos, var):
    best = None
    for lp in ctx.loops:
        if lp.var == var and lp.start <= pos <= lp.end:
            if best is None or (lp.end - lp.start) < (best.end - best.start):
                best = lp
    return best

def scoped_assignment(ctx, pos, var):
    cands = []
    enclosing_loop = None
    for lp in ctx.loops:
        if lp.start <= pos <= lp.end:
            if enclosing_loop is None or (lp.end - lp.start) < (enclosing_loop.end - enclosing_loop.start):
                enclosing_loop = lp
    meth = ctx.method_at(pos)
    for (v, expr, apos) in ctx.assignments:
        if v != var or apos >= pos: continue
        score = None
        if enclosing_loop and enclosing_loop.start <= apos <= enclosing_loop.end:
            score = (3, apos)
        elif meth and meth.start <= apos <= meth.end and apos >= meth.body_start:
            score = (2, apos)
        elif ctx.method_at(apos) is None:
            score = (1, apos)
        if score: cands.append((score, expr, apos))
    if not cands: return None
    cands.sort(key=lambda x: x[0])
    return cands[-1][1], cands[-1][2]

def eval_raw_arg(raw, ctx):
    if raw is None: return None
    raw = strip_comments(raw).strip()
    v = unquote(raw)
    if v is not None: return {v}
    if re.fullmatch(r'-?[\d_]+[lLfFdD]?', raw) or re.fullmatch(r'-?[\d.]+[fFdD]?', raw):
        return {norm_number(raw)}
    if raw in ('null', 'true', 'false'): return {raw}
    vals = eval_expr(raw, ctx, 0, depth=1)
    if vals: return vals
    if re.fullmatch(r'\w+', raw):
        if ctx is not None and raw in ctx.simple_constants: return set(ctx.simple_constants[raw])
        if raw in SIMPLE_RES_VALUES: return set(SIMPLE_RES_VALUES[raw])
    if re.fullmatch(r'[\w.]+', raw):
        parts = raw.split('.')
        q = qualified_string_consts.get((parts[-2], parts[-1])) if len(parts) >= 2 else None
        if q: return set(q)
        q2 = qualified_resource_consts.get((parts[-2], parts[-1])) if len(parts) >= 2 else None
        if q2: return set(q2)
    return None

def resolve_resource_constants():
    for c in CTXS:
        for name, (raw2, pos) in c.resource_raw.items():
            vals = eval_raw_arg(raw2, c)
            if vals:
                c.resource_values[name] = set(vals)
                SIMPLE_RES_VALUES[name] |= vals
                for cn in c.class_names:
                    qualified_resource_consts.setdefault((cn, name), set()).update(vals)
    for c in CTXS:
        for arr_name, vals in list(c.string_arrays.items()):
            new_vals = []
            for v in vals:
                if v.startswith('\x00const:'):
                    got = eval_raw_arg(v.split(':', 1)[1], c)
                    if got: new_vals.extend(got)
                elif v.startswith('\x00raw:'):
                    got = eval_raw_arg(v[len('\x00raw:'):], c)
                    if got: new_vals.extend(got)
                else:
                    new_vals.append(v)
            c.string_arrays[arr_name] = new_vals
            for cn in c.class_names:
                qualified_arrays[(cn, arr_name)] = new_vals
            simple_arrays[arr_name] = new_vals

def first_string_arg(args, ctx):
    for a in args:
        vals = eval_raw_arg(a, ctx)
        if vals:
            good = [v for v in vals if re.fullmatch(r'[a-z0-9_./-]+', v or '')]
            if good: return set(good[:1]) if len(good) == 1 else set(good)
            return vals
    return None

def select_switch_branch(expr, const_name):
    m = mask_text(expr)
    # find switch block braces
    sm = re.search(r'\bswitch\b', m)
    if not sm: return None
    bopen = m.find('{', sm.end())
    if bopen == -1: return None
    bclose = find_matching(m, bopen, '{', '}')
    if bclose == -1: return None
    inner_m, inner_o = m[bopen+1:bclose], expr[bopen+1:bclose]
    # segment starts at each top-level `case X ->` / `default ->`
    segs = []
    for cm in re.finditer(r'\b(case\s+([\w.]+)|default)\s*->', inner_m):
        label = cm.group(2)
        segs.append((cm.start(), cm.end(), label))
    if not segs: return None
    default_seg = None
    for idx, (s0, e0, label) in enumerate(segs):
        send = segs[idx+1][0] if idx + 1 < len(segs) else len(inner_m)
        seg_text = inner_o[e0:send].strip()
        if label is None or label.split('.')[-1] == 'default':
            default_seg = seg_text
        elif const_name and label.split('.')[-1] == const_name:
            seg_text = seg_text.strip()
            if seg_text.startswith('{'):
                mc = find_matching(mask_text(seg_text), 0, '{', '}')
                if mc != -1: seg_text = seg_text[1:mc]
            # take last return/expr statement if block has multiple statements
            rm2 = re.search(r'\breturn\b\s*(.*?)\s*;?\s*$', strip_comments(seg_text), re.S)
            if rm2: seg_text = rm2.group(1)
            return seg_text.rstrip(';').strip()
    return default_seg

def eval_accessor_with_params(ed, elem, method, call_args, call_ctx, call_pos):
    pnames, rexpr = ed.accessors_p[method]
    if len(call_args) != len(pnames): return None
    arg_elems = []
    for a in call_args:
        els = elements_of_base(a, call_ctx, call_pos)
        if not els:
            vals = eval_expr(a, call_ctx, call_pos, depth=1)
            if vals: els = [{'kind': 'string', 'value': v, 'ctx': call_ctx} for v in sorted(vals)]
        if not els: return None
        arg_elems.append(els)
    field_vals = {}
    eargs = elem.get('args') or []
    for field, pidx in ed.field_to_param.items():
        if pidx < len(eargs):
            v = eval_raw_arg(eargs[pidx], ed.ctx)
            if v: field_vals[field] = v
    env0 = {'__enum_name__': {elem.get('const')}} if elem.get('const') else {}
    for fname, finit in ed.field_inits.items():
        if fname not in field_vals:
            v = eval_expr(finit, ed.ctx, 0, depth=2, env={**env0, **field_vals})
            if v: field_vals[fname] = v
    results = set()
    for combo in itertools.product(*arg_elems):
        expr = rexpr
        if 'switch' in mask_text(expr):
            expr = select_switch_branch(expr, elem.get('const'))
            if expr is None: continue
        failed = [False]
        def q1(vals):
            if vals and len(vals) == 1:
                return '"' + next(iter(vals)).replace('\\', '\\\\').replace('"', '\\"') + '"'
            failed[0] = True
            return '"\x00FAIL"'
        for pn, aelem in zip(pnames, combo):
            expr = re.sub(r'\b' + re.escape(pn) + r'\s*\.\s*(\w+)\s*\(\s*\)',
                          lambda mm: q1(accessor_values(aelem, mm.group(1), ed.ctx)), expr)
            expr = re.sub(r'\b' + re.escape(pn) + r'\s*\.\s*(\w+)\b',
                          lambda mm: q1(field_on_element(aelem, mm.group(1), ed.ctx)), expr)
            bare = accessor_values(aelem, 'id', ed.ctx) or first_string_arg(aelem.get('args') or [], aelem.get('ctx') or call_ctx)
            if bare and len(bare) == 1:
                expr = substitute_params(expr, {pn: '"' + next(iter(bare)) + '"'})
        expr = re.sub(r'\bthis\s*\.\s*(\w+)', lambda mm: q1(field_vals.get(mm.group(1))), expr)
        single_fields = {f: '"' + next(iter(v)) + '"' for f, v in field_vals.items() if len(v) == 1}
        if single_fields:
            expr = substitute_params(expr, single_fields)
        if failed[0] or '\x00FAIL' in expr: continue
        vals = eval_expr(expr, ed.ctx, 0, depth=2)
        if vals: results |= vals
    return results or None

def accessor_values(elem, method, usage_ctx, call_args=None, call_ctx=None, call_pos=0):
    kind = elem.get('kind')
    if kind == 'string':
        return {elem['value']} if method in ('getKey', 'toString') else None
    if kind == 'mapentry':
        if method == 'getKey': return {elem['value']} if elem.get('value') else None
        if method == 'getValue':
            a = elem.get('args') or []
            return eval_raw_arg(a[0], elem.get('ctx') or usage_ctx) if a else None
        return None
    if kind == 'enum':
        ed = get_enum(elem.get('type'), usage_ctx) or get_enum(elem.get('type'), elem.get('ctx'))
        const_name = elem.get('const')
        args = elem.get('args') or []
        ectx = elem.get('ctx')
        if ed is not None:
            if call_args and method in ed.accessors_p:
                vals = eval_accessor_with_params(ed, elem, method, call_args, call_ctx or usage_ctx, call_pos)
                if vals: return vals
            if method in ed.accessors:
                env = {}
                for field, pidx in ed.field_to_param.items():
                    if pidx < len(args):
                        v = eval_raw_arg(args[pidx], ed.ctx)
                        if v: env[field] = v
                for i, pn in enumerate(ed.ctor_params):
                    if i < len(args):
                        v = eval_raw_arg(args[i], ed.ctx)
                        if v: env.setdefault(pn, v)
                if const_name:
                    env['__enum_name__'] = {const_name}
                for _pass in range(2):
                    for fname, finit in ed.field_inits.items():
                        if fname in env: continue
                        v = eval_expr(finit, ed.ctx, 0, depth=2, env=env)
                        if v: env[fname] = v
                rexpr = ed.accessors[method]
                rexpr = re.sub(r'^this\.', '', rexpr.strip())
                vals = eval_expr(rexpr, ed.ctx, 0, depth=2, env=env)
                if vals: return vals
            if method in ed.field_to_param:
                pidx = ed.field_to_param[method]
                if pidx < len(args): return eval_raw_arg(args[pidx], ed.ctx)
            if method in ('name', 'toString') and const_name:
                return {const_name}
        if method in ('name', 'toString') and const_name:
            return {const_name}
        return first_string_arg(args, ectx or usage_ctx)
    if kind == 'record':
        args = elem.get('args') or []
        ectx = elem.get('ctx')
        rec = get_record(elem.get('type'), usage_ctx) if elem.get('type') else None
        if rec and method in rec['components']:
            idx = rec['components'].index(method)
            if idx < len(args):
                v = eval_raw_arg(args[idx], ectx or rec['ctx'])
                if v: return v
        return first_string_arg(args, ectx or usage_ctx)
    return None

def field_on_element(elem, field, usage_ctx):
    kind = elem.get('kind')
    if kind == 'enum':
        ed = get_enum(elem.get('type'), usage_ctx) or get_enum(elem.get('type'), elem.get('ctx'))
        args = elem.get('args') or []
        if ed is not None and field in ed.field_to_param:
            pidx = ed.field_to_param[field]
            if pidx < len(args): return eval_raw_arg(args[pidx], ed.ctx)
        if ed is not None and field in ed.field_inits:
            env = {'__enum_name__': {elem.get('const')}} if elem.get('const') else {}
            v = eval_expr(ed.field_inits[field], ed.ctx, 0, depth=2, env=env)
            if v: return v
        return first_string_arg(args, elem.get('ctx') or usage_ctx) if field in ('id','item','itemId','name') else None
    if kind == 'record':
        args = elem.get('args') or []
        rec = get_record(elem.get('type'), usage_ctx) if elem.get('type') else None
        if rec and field in rec['components']:
            idx = rec['components'].index(field)
            if idx < len(args): return eval_raw_arg(args[idx], elem.get('ctx') or rec['ctx'])
        if field in ('id','name','item','itemId','key'):
            return first_string_arg(args, elem.get('ctx') or usage_ctx)
    if kind == 'mapentry':
        if field == 'key': return {elem['value']} if elem.get('value') else None
    return None

def parse_list_elements(arg_strs, loop_type, ctx, pos):
    elems = []
    for a in arg_strs:
        a = strip_outer_parens(strip_comments(a).strip())
        if not a: continue
        if loop_type == 'String' or unquote(a) is not None:
            vals = eval_expr(a, ctx, pos, depth=1)
            if vals:
                for v in vals: elems.append({'kind': 'string', 'value': v, 'ctx': ctx})
                continue
        mm = re.match(r'new\s+(\w+)(?:\s*<[^;()]*>)?\s*\((.*)\)\s*$', a, re.S)
        if mm:
            am = mask_text(mm.group(2))
            args = [x.strip() for x in split_top(mm.group(2), am, ',')] if am.strip() else []
            elems.append({'kind': 'record', 'type': mm.group(1), 'args': args, 'ctx': ctx})
            continue
        mm = re.fullmatch(r'(?:(\w+)\.)?(\w+)\.(\w+)', a)
        if mm and mm.group(2)[:1].isupper():
            etype, const = mm.group(2), mm.group(3)
            ed = get_enum(etype, ctx)
            cargs = []
            if ed:
                for cc in ed.constants:
                    if cc['name'] == const: cargs = cc['args']; break
            elems.append({'kind': 'enum', 'type': etype, 'const': const, 'args': cargs, 'ctx': (ed.ctx if ed else ctx)})
            continue
        mm = re.match(r'(?:[\w.]+\.)?(\w+)\s*\((.*)\)\s*$', a, re.S)
        if mm and mm.group(1) not in ('List', 'Arrays'):
            am = mask_text(mm.group(2))
            args = [x.strip() for x in split_top(mm.group(2), am, ',')] if am.strip() else []
            elems.append({'kind': 'record', 'type': loop_type, 'args': args, 'ctx': ctx})
            continue
        if re.fullmatch(r'\w+', a) and loop_type:
            elems.append({'kind': 'enum', 'type': loop_type, 'const': a, 'args': [], 'ctx': ctx})
            continue
        vals = eval_expr(a, ctx, pos, depth=1)
        if vals:
            for v in vals: elems.append({'kind': 'string', 'value': v, 'ctx': ctx})
    return elems or None

def map_elements(map_var, ctx, kind_wanted):
    elems = []
    for (kraw, vraw, ppos) in ctx.map_puts.get(map_var, []):
        kvals = eval_expr(kraw, ctx, ppos, depth=1)
        if kvals:
            for kv in kvals:
                if kind_wanted == 'values':
                    sub = parse_list_elements([vraw], None, ctx, ppos)
                    if sub: elems.extend(sub)
                else:
                    elems.append({'kind': 'mapentry', 'value': kv, 'args': [vraw], 'ctx': ctx})
    for meth in ctx.methods:
        body_m = ctx.masked[meth.body_start:meth.body_end]
        pm = re.search(r'\b' + re.escape(map_var) + r'\.put\s*\(\s*(\w+)\s*,', body_m)
        if not pm: continue
        pname = pm.group(1)
        pidx = None
        for i, (ptyp, pn) in enumerate(meth.params):
            if pn == pname: pidx = i; break
        if pidx is None: continue
        put_val_raw = None
        _oi = body_m.find('(', pm.start())
        if _oi != -1:
            _pargs, _ = extract_args(ctx.text[meth.body_start:meth.body_end], body_m, _oi)
            if len(_pargs) >= 2: put_val_raw = _pargs[1]
        for (cpos, cargs) in find_call_sites(ctx, meth, include_inside_others=True):
            if pidx < len(cargs):
                if kind_wanted == 'values' and put_val_raw is not None:
                    vraw2 = substitute_params(expand_locals(put_val_raw, meth), {pname: cargs[pidx]})
                    sub = parse_list_elements([vraw2], None, ctx, cpos)
                    if sub: elems.extend(sub)
                    continue
                kvals = eval_expr(cargs[pidx], ctx, cpos, depth=1)
                if kvals:
                    for kv in kvals:
                        if kind_wanted != 'values':
                            elems.append({'kind': 'mapentry', 'value': kv, 'args': [], 'ctx': ctx})
    seen, out = set(), []
    for e in elems:
        key = (e.get('kind'), e.get('value'), e.get('const'))
        if key in seen and e.get('kind') in ('mapentry', 'string'): continue
        seen.add(key); out.append(e)
    return out or None

def parse_iterable(raw, ctx, pos, loop_type, visited=None):
    if visited is None: visited = set()
    raw = strip_outer_parens(strip_comments(raw).strip())
    if not raw: return None
    if raw.endswith('.stream()'):
        raw = raw[:-len('.stream()')]
    mm = re.fullmatch(r'(?:List\.copyOf|Arrays\.stream|Stream\.of)\s*\((.*)\)', raw, re.S)
    if mm:
        return parse_iterable(mm.group(1), ctx, pos, loop_type, visited)
    mm = re.fullmatch(r'(\w+)\.(entrySet|keySet|values)\s*\(\s*\)', raw)
    if mm:
        base, meth = mm.group(1), mm.group(2)
        if meth in ('entrySet', 'keySet'):
            return map_elements(base, ctx, 'entries' if meth == 'entrySet' else 'keys')
        if base[:1].islower() or (ctx is not None and (base in ctx.map_puts or base in ctx.map_defs)):
            return map_elements(base, ctx, 'values')
    mm = re.fullmatch(r'([\w.]+)\.values\s*\(\s*\)', raw)
    if mm:
        ename = mm.group(1).split('.')[-1]
        ed = get_enum(ename, ctx)
        if ed:
            return [{'kind': 'enum', 'type': ename, 'const': cc['name'], 'args': cc['args'], 'ctx': ed.ctx} for cc in ed.constants]
        return None
    mm = re.match(r'(?:new\s+String\s*\[\]\s*)?\{(.*)\}\s*$', raw, re.S)
    if mm and (loop_type == 'String' or raw.startswith('new')):
        am = mask_text(mm.group(1))
        elems = []
        for el in split_top(mm.group(1), am, ','):
            el = el.strip()
            if not el: continue
            vals = eval_expr(el, ctx, pos, depth=1)
            if vals:
                for v in vals: elems.append({'kind': 'string', 'value': v, 'ctx': ctx})
        return elems or None
    mm = re.match(r'(?:List\.of|Arrays\.asList)\s*\((.*)\)\s*$', raw, re.S)
    if mm:
        am = mask_text(mm.group(1))
        args = [x.strip() for x in split_top(mm.group(1), am, ',')] if am.strip() else []
        return parse_list_elements(args, loop_type, ctx, pos)
    mm = re.fullmatch(r'(?:([\w.]+)\.)?(\w+)\s*\((.*)\)', raw, re.S)
    if mm and not re.fullmatch(r'\w+', raw):
        qual, mname, margs = mm.group(1), mm.group(2), mm.group(3)
        targets = []
        if qual:
            cls = qual.split('.')[-1]
            targets = class_files.get(cls, [])
        elif ctx:
            targets = [ctx]
        for tc in targets:
            for meth in tc.methods:
                if meth.name != mname: continue
                body_o = tc.text[meth.body_start:meth.body_end]
                body_m = tc.masked[meth.body_start:meth.body_end]
                rets = []
                for rm in re.finditer(r'\breturn\s+([^;]+);', body_m):
                    rets.append(body_o[rm.start(1):rm.end(1)])
                out = []
                for r in rets:
                    key = (tc.rel, meth.name, r[:60])
                    if key in visited: continue
                    visited.add(key)
                    sub = parse_iterable(r, tc, meth.body_start, loop_type, visited)
                    if sub: out.extend(sub)
                if out: return out
        if not qual:
            return None
    if re.fullmatch(r'[\w.]+', raw):
        parts = raw.split('.')
        name = parts[-1]
        arr = None
        if len(parts) == 1:
            if ctx and name in ctx.string_arrays: arr = ctx.string_arrays[name]
        else:
            arr = qualified_arrays.get((parts[-2], name))
            if arr is None and ctx and name in ctx.string_arrays: arr = ctx.string_arrays[name]
        if arr is not None:
            out = [{'kind': 'string', 'value': v, 'ctx': ctx} for v in arr if not v.startswith('<unresolved')]
            return out or None
        ld = None; ld_ctx = ctx
        if len(parts) == 1:
            if ctx and name in ctx.list_defs: ld, ld_ctx = ctx.list_defs[name][0], ctx
        else:
            got = qualified_listdefs.get((parts[-2], name))
            if got: ld, ld_ctx = got
            elif ctx and name in ctx.list_defs: ld, ld_ctx = ctx.list_defs[name][0], ctx
        if ld is None and len(parts) == 1 and name in simple_arrays and not (ctx and name in ctx.list_defs):
            arr = simple_arrays[name]
            out = [{'kind': 'string', 'value': v, 'ctx': ctx} for v in arr if not v.startswith('<unresolved')]
            if out: return out
        if ld is not None:
            key = (ld_ctx.rel, name) if ld_ctx else ('', name)
            if key in visited: return None
            visited.add(key)
            return parse_iterable(ld, ld_ctx, 0, loop_type, visited)
        _ea = None
        if len(parts) == 2:
            _ea = qualified_elem_arrays.get((parts[-2], name))
        if _ea is None:
            for (cn2, an2), v2 in qualified_elem_arrays.items():
                if an2 == name and ctx is not None and cn2 in ctx.class_names:
                    _ea = v2; break
        if _ea is not None:
            els = parse_list_elements(_ea[0], loop_type, _ea[1], 0)
            if els: return els
        ed = get_enum(name, ctx)
        if ed:
            return [{'kind': 'enum', 'type': name, 'const': cc['name'], 'args': cc['args'], 'ctx': ed.ctx} for cc in ed.constants]
    return None

def loop_elements(lp, ctx):
    key = (ctx.rel, lp.header_start)
    if key in LOOP_ELEM_CACHE: return LOOP_ELEM_CACHE[key]
    res = parse_iterable(lp.iterable, ctx, lp.header_start, lp.type_raw)
    LOOP_ELEM_CACHE[key] = res
    return res

def elements_of_base(base_raw, ctx, pos):
    base_raw = strip_outer_parens(strip_comments(base_raw).strip())
    if re.fullmatch(r'\w+', base_raw):
        lp = find_loop(ctx, pos, base_raw) if ctx else None
        if lp:
            els = loop_elements(lp, ctx)
            if els is not None: return els
        if base_raw in instance_constants and base_raw == base_raw.upper():
            return instance_constants[base_raw]
        if ctx is not None:
            for (cn, an), (elem_raws, ectx) in qualified_elem_arrays.items():
                if an == base_raw and cn in ctx.class_names:
                    els = parse_list_elements(elem_raws, None, ectx, 0)
                    if els: return els
        return None
    _parts = base_raw.split('.')
    if len(_parts) == 2 and (_parts[0], _parts[1]) in qualified_elem_arrays:
        elem_raws, ectx = qualified_elem_arrays[(_parts[0], _parts[1])]
        els = parse_list_elements(elem_raws, None, ectx, 0)
        if els: return els
    mm = re.fullmatch(r'(?:[\w.]+\.)?(\w+)\.(\w+)', base_raw)
    if mm:
        tname, const = mm.group(1), mm.group(2)
        ed = get_enum(tname, ctx)
        if ed:
            for cc in ed.constants:
                if cc['name'] == const:
                    return [{'kind': 'enum', 'type': tname, 'const': const, 'args': cc['args'], 'ctx': ed.ctx}]
        if const in instance_constants:
            return instance_constants[const]
    if base_raw.endswith(']'):
        m2 = mask_text(base_raw)
        depth, oi = 0, -1
        for i in range(len(m2) - 1, -1, -1):
            if m2[i] == ']': depth += 1
            elif m2[i] == '[':
                depth -= 1
                if depth == 0: oi = i; break
        if oi != -1:
            return elements_of_base(base_raw[:oi], ctx, pos) or parse_iterable(base_raw[:oi], ctx, pos, None)
    els = parse_iterable(base_raw, ctx, pos, None)
    if els: return els
    return None

def eval_expr(expr, ctx, pos, depth=0, env=None, _fallback=None):
    if expr is None or depth > 7: return None
    expr = strip_comments(expr).strip()
    if not expr: return None
    mfull = mask_text(expr)
    if depth < 7:
        d, qpos = 0, -1
        for i, ch in enumerate(mfull):
            if ch in '([{': d += 1
            elif ch in ')]}': d -= 1
            elif ch == '?' and d == 0: qpos = i; break
        if qpos != -1:
            d, cpos = 0, -1
            for i in range(qpos + 1, len(mfull)):
                ch = mfull[i]
                if ch in '([{': d += 1
                elif ch in ')]}': d -= 1
                elif ch == ':' and d == 0: cpos = i; break
            if cpos != -1:
                out = set()
                for part in (expr[qpos+1:cpos], expr[cpos+1:]):
                    v = eval_expr(part, ctx, pos, depth+1, env, _fallback)
                    if v: out |= v
                if out: return out
    expr2 = strip_outer_parens(expr)
    if expr2 != expr:
        return eval_expr(expr2, ctx, pos, depth+1, env, _fallback)
    cm = re.match(r'^\(\s*[\w.<>\[\], ?]+\s*\)\s*(.+)$', expr, re.S)
    if cm and not expr.startswith('(('):
        v = eval_expr(cm.group(1), ctx, pos, depth+1, env, _fallback)
        if v: return v
    parts = split_concat(expr)
    if len(parts) > 1:
        vals_list = []
        for p in parts:
            v = eval_expr(p, ctx, pos, depth+1, env, _fallback)
            if v is None and _fallback:
                v = eval_expr(p, _fallback[0], _fallback[1], depth+1, env, None)
            if v is None: return None
            vals_list.append(sorted(v))
        total = 1
        for vl in vals_list: total *= len(vl)
        if total > 20000: return None
        return {''.join(combo) for combo in itertools.product(*vals_list)}
    v = unquote(expr)
    if v is not None: return {v}
    if re.fullmatch(r'-?[\d_]+[lLfFdD]?|-?[\d.]+[fFdD]?', expr):
        return {norm_number(expr)}
    mm = re.match(r'(?:new\s+)?ResourceLocation\s*\(', expr)
    if mm:
        mk = mask_text(expr)
        oi = mk.find('(', mm.start())
        args, _ = extract_args(expr, mk, oi)
        if len(args) >= 2:
            return eval_expr(args[1], ctx, pos, depth+1, env, _fallback)
        if len(args) == 1:
            return eval_expr(args[0], ctx, pos, depth+1, env, _fallback)
        return None
    if expr.endswith(')'):
        mk = mask_text(expr)
        depth2, oi = 0, -1
        for i in range(len(mk) - 1, -1, -1):
            if mk[i] == ')': depth2 += 1
            elif mk[i] == '(':
                depth2 -= 1
                if depth2 == 0: oi = i; break
        if oi != -1:
            head = expr[:oi].strip()
            if head == 'name' and env and '__enum_name__' in env:
                return set(env['__enum_name__'])
            dot = last_top_dot(head)
            if dot != -1:
                base, meth = head[:dot].strip(), head[dot+1:].strip()
                res = eval_method_call(base, meth, expr[oi+1:-1], ctx, pos, depth, env, _fallback)
                if res is not None: return res
                if _fallback:
                    res2 = eval_method_call(base, meth, expr[oi+1:-1], _fallback[0], _fallback[1], depth, env, None)
                    if res2 is not None: return res2
                return None
            else:
                return None
    if expr.endswith(']'):
        mk = mask_text(expr)
        depth2, oi = 0, -1
        for i in range(len(mk) - 1, -1, -1):
            if mk[i] == ']': depth2 += 1
            elif mk[i] == '[':
                depth2 -= 1
                if depth2 == 0: oi = i; break
        if oi != -1:
            base = expr[:oi].strip()
            idx_raw = expr[oi+1:-1].strip()
            arr = None
            parts = base.split('.')
            if len(parts) == 1 and ctx and parts[0] in ctx.string_arrays:
                arr = ctx.string_arrays[parts[0]]
            elif len(parts) == 2:
                arr = qualified_arrays.get((parts[-2], parts[-1]))
            if arr is not None:
                clean = [x for x in arr if not x.startswith('<unresolved')]
                if re.fullmatch(r'\d+', idx_raw) and int(idx_raw) < len(clean):
                    return {clean[int(idx_raw)]}
                return set(clean) or None
            els = elements_of_base(base, ctx, pos)
            if els:
                out = set()
                for e in els:
                    if e.get('kind') == 'string': out.add(e['value'])
                if out: return out
            return None
    _ld = last_top_dot(expr)
    if _ld != -1 and not expr.endswith(')'):
        _field = expr[_ld+1:].strip()
        _base = expr[:_ld].strip()
        if re.fullmatch(r'\w+', _field) and ('(' in _base or '[' in _base or _base.count('.') >= 1):
            els = elements_of_base(_base, ctx, pos)
            if els:
                out = set()
                for e in els:
                    v = field_on_element(e, _field, ctx)
                    if v: out |= v
                if out: return out
    if '.' in expr and re.fullmatch(r'[\w.]+', expr):
        parts = expr.split('.')
        if len(parts) >= 2:
            q = qualified_string_consts.get((parts[-2], parts[-1]))
            if q: return set(q)
            qr = qualified_resource_consts.get((parts[-2], parts[-1]))
            if qr: return set(qr)
        if parts[0] == 'this' and len(parts) == 2 and env and parts[1] in env:
            return set(env[parts[1]])
        if re.fullmatch(r'\w+', parts[0]):
            lp = find_loop(ctx, pos, parts[0]) if ctx else None
            if lp:
                els = loop_elements(lp, ctx)
                if els:
                    field = parts[-1]
                    out = set()
                    for e in els:
                        v = field_on_element(e, field, ctx)
                        if v: out |= v
                    if out: return out
                    return None
        if len(parts) == 3 and parts[1] in instance_constants:
            out = set()
            for e in instance_constants[parts[1]]:
                v = field_on_element(e, parts[2], ctx)
                if v: out |= v
            if out: return out
        if _fallback:
            return eval_expr(expr, _fallback[0], _fallback[1], depth+1, env, None)
        return None
    if re.fullmatch(r'\w+', expr):
        if env and expr in env: return set(env[expr])
        if ctx is None: return None
        lp = find_loop(ctx, pos, expr)
        if lp:
            els = loop_elements(lp, ctx)
            if els is not None:
                if els and all(e.get('kind') == 'string' for e in els):
                    return {e['value'] for e in els}
                if els and all(e.get('kind') == 'mapentry' for e in els):
                    return {e['value'] for e in els if e.get('value')}
                return None
        sa = scoped_assignment(ctx, pos, expr)
        if sa:
            v = eval_expr(sa[0], ctx, sa[1], depth+1, env, _fallback)
            if v is not None: return v
            if _fallback:
                return eval_expr(expr, _fallback[0], _fallback[1], depth+1, env, None)
            return None
        meth = ctx.method_at(pos)
        if meth and any(pn == expr for _, pn in meth.params):
            if _fallback:
                return eval_expr(expr, _fallback[0], _fallback[1], depth+1, env, None)
            return None
        if expr in ctx.simple_constants: return set(ctx.simple_constants[expr])
        if expr in ctx.resource_values: return set(ctx.resource_values[expr])
        if expr in SIMPLE_RES_VALUES and len(SIMPLE_RES_VALUES[expr]) == 1: return set(SIMPLE_RES_VALUES[expr])
        if expr in simple_string_consts and len(simple_string_consts[expr]) == 1:
            return set(simple_string_consts[expr])
        if _fallback:
            return eval_expr(expr, _fallback[0], _fallback[1], depth+1, env, None)
        return None
    if _fallback:
        return eval_expr(expr, _fallback[0], _fallback[1], depth+1, env, None)
    return None

def eval_method_call(base, meth, args_raw, ctx, pos, depth, env, _fallback):
    base_s = strip_outer_parens(base.strip())
    if meth == 'getPath':
        b = base_s
        if b.endswith('.getId()'):
            inner = strip_outer_parens(b[:-len('.getId()')].strip())
            fname = inner.split('.')[-1]
            v = field_values(fname, ctx)
            if v: return v
            if _fallback:
                v2 = field_values(fname, _fallback[0])
                if v2: return v2
            return None
        return eval_expr(base_s, ctx, pos, depth+1, env, _fallback)
    if meth in ('toLowerCase', 'toUpperCase'):
        v = eval_expr(base_s, ctx, pos, depth+1, env, _fallback)
        if v:
            return {(x.lower() if meth == 'toLowerCase' else x.upper()) for x in v}
        return None
    if meth == 'toString':
        v = eval_expr(base_s, ctx, pos, depth+1, env, _fallback)
        if v: return v
        els = elements_of_base(base_s, ctx, pos)
        if els:
            av = accessor_values(els[0], 'name', ctx) if len(els) == 1 else None
            return av
        return None
    els = None
    if re.fullmatch(r'\w+', base_s) and ctx is not None:
        lp = find_loop(ctx, pos, base_s)
        if lp:
            els = loop_elements(lp, ctx)
    if els is None:
        els = elements_of_base(base_s, ctx, pos)
    if els:
        _am = mask_text(args_raw)
        call_args = [a.strip() for a in split_top(args_raw, _am, ',')] if _am.strip() else []
        call_args = [a for a in call_args if a != '']
        out = set()
        for e in els:
            v = accessor_values(e, meth, ctx, call_args=call_args, call_ctx=ctx, call_pos=pos)
            if v: out |= v
        if out: return out
        return None
    return None

# ---------------- helpers (methods that register) ----------------

def receiver_before(masked, pos):
    """Receiver identifier immediately before the '.' at pos-1 (skipping a balanced <...> group), or None if unqualified."""
    i = pos - 1
    while i >= 0 and masked[i].isspace(): i -= 1
    if i < 0 or masked[i] != '.': return None
    i -= 1
    while i >= 0 and masked[i].isspace(): i -= 1
    if i >= 0 and masked[i] == '>':
        depth = 0
        while i >= 0:
            if masked[i] == '>': depth += 1
            elif masked[i] == '<':
                depth -= 1
                if depth == 0: break
            i -= 1
        i -= 1
        while i >= 0 and masked[i].isspace(): i -= 1
    j = i
    while j >= 0 and (masked[j].isalnum() or masked[j] == '_'): j -= 1
    if j == i: return ''
    return masked[j+1:i+1]

def is_deferred_call(ctx, pos):
    recv = receiver_before(ctx.masked, pos)
    if recv is None: return False
    if recv in ctx.deferred_vars or recv in ctx.all_deferred_vars: return True
    if recv not in ('this', 'super') and recv[:1].islower(): return True
    return False

def find_call_sites(ctx, meth, include_inside_others=False):
    out = []
    for mm in re.finditer(r'\b' + re.escape(meth.name) + r'\s*\(', ctx.masked):
        pos = mm.start()
        if pos == meth.name_pos: continue
        is_def = False
        for om in ctx.methods:
            if om.name_pos == pos and om.name == meth.name:
                is_def = True; break
        if is_def: continue
        if is_deferred_call(ctx, pos):
            continue
        args, _ = extract_args(ctx.text, ctx.masked, mm.end() - 1)
        if meth.params:
            _varargs = meth.params[-1][0].endswith('...')
            if _varargs:
                if len(args) < len(meth.params) - 1: continue
            elif len(args) != len(meth.params):
                continue
        out.append((pos, args))
    return out

def method_templates(ctx, meth):
    templates = []
    body_m = ctx.masked[meth.body_start:meth.body_end]
    body_o = ctx.text[meth.body_start:meth.body_end]
    param_types = {pn: pt for pt, pn in meth.params}
    param_deferred = {}
    for pt, pn in meth.params:
        dm = re.search(r'DeferredRegister\s*<\s*(Block|Item)\s*>', pt)
        if dm: param_deferred[pn] = dm.group(1).lower()
    for mm in re.finditer(r'(\w+)\s*\.\s*register\s*\(', body_m):
        recv = mm.group(1)
        args, _ = extract_args(body_o, body_m, mm.end() - 1)
        if not args: continue
        if len(args) == 1 and args[0].strip() in ('modBus', 'bus'):
            continue
        pos = meth.body_start + mm.start()
        if recv in param_deferred:
            templates.append({'regtype': param_deferred[recv], 'id_expr': args[0], 'pos': pos, 'method': meth})
        elif recv in ctx.deferred_vars:
            templates.append({'regtype': ctx.deferred_vars[recv], 'id_expr': args[0], 'pos': pos, 'method': meth})
        elif recv in param_types and 'RegisterHelper' in param_types[recv]:
            hm = re.search(r'RegisterHelper\s*<\s*(\w+)', param_types[recv])
            rt = hm.group(1).lower() if hm else None
            if rt in ('block', 'item'):
                templates.append({'regtype': rt, 'id_expr': args[0], 'pos': pos, 'method': meth})
        elif recv in param_types and 'RegisterEvent' in param_types[recv]:
            if len(args) >= 2 and re.match(r'\s*(?:\([\w\s,]*\)|\w+)\s*->', mask_text(args[1])):
                continue
            if len(args) >= 2:
                a0 = args[0]
                rt = None; dyn = None
                if re.search(r'Registries\.BLOCK\b', a0) or 'Keys.BLOCKS' in a0: rt = 'block'
                elif 'Registries.ITEM' in a0 or 'Keys.ITEMS' in a0: rt = 'item'
                elif re.fullmatch(r'\w+', a0.strip()): dyn = a0.strip()
                else: continue
                if rt in ('block', 'item') or dyn:
                    templates.append({'regtype': rt or 'dynamic', 'id_expr': args[1], 'dynamic_param': dyn, 'pos': pos, 'method': meth})
    return templates

def expand_locals(expr, meth):
    ctx = meth.ctx
    locals_map = {}
    for (v, e, apos) in ctx.assignments:
        if meth.body_start <= apos <= meth.body_end:
            locals_map[v] = e
    _bm = ctx.masked[meth.body_start:meth.body_end]
    _bo = ctx.text[meth.body_start:meth.body_end]
    for _mm in re.finditer(r'\b[\w.]+\s+(\w+)\s*=(?!=)', _bm):
        _semi = _bm.find(';', _mm.end())
        if _semi == -1: continue
        locals_map[_mm.group(1)] = _bo[_mm.end():_semi].strip()
    cur = expr
    for _ in range(4):
        changed = False
        for v, e in locals_map.items():
            if re.search(r'\b' + re.escape(v) + r'\b', mask_text(cur)):
                if any(pn == v for _, pn in meth.params): continue
                cur = substitute_params(cur, {v: e})
                changed = True
        if not changed: break
    return cur

def template_is_parameterized(tpl, meth):
    if tpl.get('regtype') == 'dynamic': return True
    for pt, pn in meth.params:
        if 'DeferredRegister' in pt: return True
    ids = identifiers_in(expand_locals(tpl['id_expr'], meth))
    pnames = {pn for _, pn in meth.params}
    if ids & pnames: return True
    # template inside a loop over a parameter collection (e.g. for (Piece p : pieces))
    for lp in meth.ctx.loops:
        if lp.start <= tpl['pos'] <= lp.end and (identifiers_in(lp.iterable) & pnames):
            return True
    return False

def build_helpers():
    for ctx in CTXS:
        for meth in ctx.methods:
            meth.templates = method_templates(ctx, meth)
        helper_keys = set()
        for meth in ctx.methods:
            for tpl in meth.templates:
                if template_is_parameterized(tpl, meth):
                    helper_keys.add((meth.name, len(meth.params), id(meth)))
                    break
        changed = True
        while changed:
            changed = False
            helper_name_arity = {(mk[0], mk[1]) for mk in helper_keys}
            helper_ids = {mk[2] for mk in helper_keys}
            for meth in ctx.methods:
                if id(meth) in helper_ids: continue
                deleg = []
                body_m = ctx.masked[meth.body_start:meth.body_end]
                for (hname, harity) in helper_name_arity:
                    if hname == meth.name and harity == len(meth.params): continue
                    for mm in re.finditer(r'\b' + re.escape(hname) + r'\s*\(', body_m):
                        if is_deferred_call(ctx, meth.body_start + mm.start()): continue
                        args, _ = extract_args(ctx.text[meth.body_start:meth.body_end], body_m, mm.end() - 1)
                        if len(args) != harity: continue
                        deleg.append({'name': hname, 'arity': harity, 'args': args, 'pos': meth.body_start + mm.start()})
                meth.delegations = deleg
                pnames = {pn for _, pn in meth.params}
                if deleg and any(identifiers_in(a) & pnames for d in deleg for a in d['args']):
                    helper_keys.add((meth.name, len(meth.params), id(meth)))
                    changed = True
        helper_name_arity = {(mk[0], mk[1]) for mk in helper_keys}
        ctx.helpers = []
        for meth in ctx.methods:
            if (meth.name, len(meth.params), id(meth)) in helper_keys:
                ctx.helpers.append(meth)
                deleg = []
                body_m = ctx.masked[meth.body_start:meth.body_end]
                body_o = ctx.text[meth.body_start:meth.body_end]
                for (hname, harity) in helper_name_arity:
                    if hname == meth.name and harity == len(meth.params): continue
                    for mm in re.finditer(r'\b' + re.escape(hname) + r'\s*\(', body_m):
                        if is_deferred_call(ctx, meth.body_start + mm.start()): continue
                        args, _ = extract_args(body_o, body_m, mm.end() - 1)
                        if len(args) != harity: continue
                        deleg.append({'name': hname, 'arity': harity, 'args': args, 'pos': meth.body_start + mm.start()})
                meth.delegations = deleg
            else:
                meth.delegations = []
        ctx.helper_by_key = {}
        for h in ctx.helpers:
            ctx.helper_by_key.setdefault((h.name, len(h.params)), []).append(h)

# ---------------- registration extraction ----------------

RESULTS = {'block': {}, 'item': {}}
UNRESOLVED_DIRECT = []
UNRESOLVED_HELPER = []

def add_reg(regtype, rid, ctx, pos):
    if not rid or rid.startswith('<unresolved'): return False
    RESULTS[regtype].setdefault(rid, set()).add((ctx.rel, ctx.line_of(pos)))
    seg_start = max(0, pos - 500)
    seg = ctx.masked[seg_start:pos]
    fms = list(re.finditer(r'\b([A-Z][A-Z0-9_]{1,})\s*=\s*[^;{}]*$', seg))
    if fms:
        fname = fms[-1].group(1)
        FIELD_MAP.setdefault((ctx.rel, fname), set()).add(rid)
        FIELD_MAP.setdefault(('', fname), set()).add(rid)
    return True

def try_param_loop_template(meth, tpl, id_expr_expanded, bindings, call_ctx, call_pos):
    """Template sits in a loop over a method parameter collection; expand per element."""
    ctx = meth.ctx
    loops = [lp for lp in ctx.loops if lp.start <= tpl['pos'] <= lp.end]
    loops.sort(key=lambda lp: lp.end - lp.start)
    for lp in loops:
        it = strip_outer_parens(lp.iterable.strip())
        if it not in bindings: continue
        els = parse_iterable(bindings[it], call_ctx, call_pos, lp.type_raw)
        if not els: continue
        results = set()
        for elem in els:
            failed = [False]
            def q1(vals):
                if vals and len(vals) == 1:
                    return '"' + next(iter(vals)).replace('\\', '\\\\').replace('"', '\\"') + '"'
                failed[0] = True
                return '"\x00FAIL"'
            expr = id_expr_expanded
            expr = re.sub(r'\b' + re.escape(lp.var) + r'\s*\.\s*(\w+)\s*\(\s*\)',
                          lambda mm: q1(accessor_values(elem, mm.group(1), ctx)), expr)
            expr = re.sub(r'\b' + re.escape(lp.var) + r'\s*\.\s*(\w+)\b',
                          lambda mm: q1(field_on_element(elem, mm.group(1), ctx)), expr)
            bare = accessor_values(elem, 'id', ctx) or first_string_arg(elem.get('args') or [], elem.get('ctx') or call_ctx)
            if bare and len(bare) == 1:
                expr = substitute_params(expr, {lp.var: '"' + next(iter(bare)) + '"'})
            if failed[0] or '\x00FAIL' in expr: continue
            sub = substitute_params(expr, bindings)
            vals = eval_expr(sub, call_ctx, call_pos, depth=1, _fallback=(meth.ctx, tpl['pos']))
            if vals: results |= vals
        if results: return results
    return None

def resolve_helper(meth, arg_raws, call_ctx, call_pos, visited, depth=0):
    if depth > 5: return 0
    key = (meth.ctx.rel, meth.name, tuple(a.strip()[:80] for a in arg_raws))
    if key in visited: return 0
    visited = visited | {key}
    bindings = {}
    for i, (pt, pn) in enumerate(meth.params):
        if i < len(arg_raws): bindings[pn] = arg_raws[i]
    successes = 0
    for tpl in meth.templates:
        id_expr = expand_locals(tpl['id_expr'], meth)
        sub = substitute_params(id_expr, bindings)
        regtype = tpl.get('regtype')
        if regtype == 'dynamic':
            dyn_raw = bindings.get(tpl.get('dynamic_param'), '')
            if re.search(r'Registries\.BLOCK\b', dyn_raw) or 'Keys.BLOCKS' in dyn_raw: regtype = 'block'
            elif 'Registries.ITEM' in dyn_raw or 'Keys.ITEMS' in dyn_raw: regtype = 'item'
            else: continue
        if regtype not in ('block', 'item'): continue
        vals = eval_expr(sub, call_ctx, call_pos, depth=1, _fallback=(meth.ctx, tpl['pos']))
        if not vals:
            vals = try_param_loop_template(meth, tpl, id_expr, bindings, call_ctx, call_pos)
        if vals:
            successes += 1
            for v in vals: add_reg(regtype, v, call_ctx, call_pos)
    for deleg in meth.delegations:
        targets = meth.ctx.helper_by_key.get((deleg['name'], deleg['arity']), [])
        sub_args = [substitute_params(expand_locals(a, meth), bindings) for a in deleg['args']]
        for tgt in targets:
            successes += resolve_helper(tgt, sub_args, call_ctx, call_pos, visited, depth+1)
    return successes

def inside_helper(ctx, pos):
    meth = ctx.method_at(pos)
    if meth is None: return False
    return any(h is meth for h in ctx.helpers)

def find_deferred_sites(ctx):
    sites = []
    for mm in re.finditer(r'(\w+)\s*\.\s*register\s*\(', ctx.masked):
        recv = mm.group(1)
        regtype = ctx.deferred_vars.get(recv)
        if regtype is None:
            if recv in ('BLOCKS', 'BLOCKS_REG'): regtype = 'block'
            elif recv in ('ITEMS', 'items'): regtype = 'item'
            else: continue
        args, _ = extract_args(ctx.text, ctx.masked, mm.end() - 1)
        if not args: continue
        if len(args) == 1: continue
        sites.append({'recv': recv, 'regtype': regtype, 'arg0': args[0], 'pos': mm.start()})
    return sites

def find_register_event_sites(ctx, meth_filter=None):
    sites = []
    for meth in ctx.methods:
        if meth_filter is not None and meth is not meth_filter: continue
        event_vars = {pn for pt, pn in meth.params if 'RegisterEvent' in pt}
        if not event_vars: continue
        body_m = ctx.masked[meth.body_start:meth.body_end]
        body_o = ctx.text[meth.body_start:meth.body_end]
        for mm in re.finditer(r'(\w+)\s*\.\s*register\s*\(', body_m):
            if mm.group(1) not in event_vars: continue
            args, _ = extract_args(body_o, body_m, mm.end() - 1)
            if len(args) < 2: continue
            if re.match(r'\s*(?:\([\w\s,]*\)|\w+)\s*->', mask_text(args[1])): continue
            a0 = args[0]
            rt = None
            if re.search(r'Registries\.BLOCK\b', a0) or 'Keys.BLOCKS' in a0: rt = 'block'
            elif 'Registries.ITEM' in a0 or 'Keys.ITEMS' in a0: rt = 'item'
            else: continue
            sites.append({'regtype': rt, 'id_expr': args[1], 'pos': meth.body_start + mm.start(), 'method': meth})
    return sites

def extraction_pass():
    for ctx in CTXS:
        helper_ids = {id(h) for h in ctx.helpers}
        for site in find_deferred_sites(ctx):
            meth = ctx.method_at(site['pos'])
            if meth is not None and id(meth) in helper_ids:
                continue
            vals = eval_expr(site['arg0'], ctx, site['pos'])
            if vals:
                for v in vals: add_reg(site['regtype'], v, ctx, site['pos'])
            else:
                UNRESOLVED_DIRECT.append((ctx.rel, ctx.line_of(site['pos']), site['regtype'], site['arg0'][:120].replace('\n', ' ')))
        for site in find_register_event_sites(ctx):
            if id(site['method']) in helper_ids: continue
            vals = eval_expr(site['id_expr'], ctx, site['pos'])
            if vals:
                for v in vals: add_reg(site['regtype'], v, ctx, site['pos'])
            else:
                UNRESOLVED_DIRECT.append((ctx.rel, ctx.line_of(site['pos']), site['regtype'], 'event:' + site['id_expr'][:110].replace('\n', ' ')))
        for helper in ctx.helpers:
            for (cpos, cargs) in find_call_sites(ctx, helper):
                succ = resolve_helper(helper, cargs, ctx, cpos, set())
                if succ == 0 and not inside_helper(ctx, cpos):
                    UNRESOLVED_HELPER.append((ctx.rel, ctx.line_of(cpos), helper.name, ' | '.join(a[:60].replace('\n', ' ') for a in cargs)[:160]))
    for ctx in CTXS:
        for helper in ctx.helpers:
            if helper.is_private: continue
            defctx = helper.ctx
            for cn in defctx.class_names:
                pat = re.compile(r'\b' + re.escape(helper.name) + r'\s*\(')
                for other in CTXS:
                    if other is defctx: continue
                    for mm in pat.finditer(other.masked):
                        if receiver_before(other.masked, mm.start()) != cn:
                            continue
                        args, _ = extract_args(other.text, other.masked, mm.end() - 1)
                        if len(args) != len(helper.params): continue
                        succ = resolve_helper(helper, args, other, mm.start(), set())
                        if succ == 0 and not inside_helper(other, mm.start()):
                            UNRESOLVED_HELPER.append((other.rel, other.line_of(mm.start()), cn + '.' + helper.name, ' | '.join(a[:60].replace('\n', ' ') for a in args)[:160]))

# ---------------- assets ----------------

def rel_files(subdir):
    d = RES / subdir
    out = {}
    if d.exists():
        for p in d.rglob('*'):
            if p.is_file():
                rel = p.relative_to(d)
                out[str(rel).replace('\\', '/')] = p
    return out

def load_json(p):
    try:
        return json.loads(p.read_text(encoding='utf-8', errors='ignore'))
    except Exception:
        return None

def model_textures_and_parents(model_rel, all_models, visited=None):
    if visited is None: visited = set()
    if model_rel in visited: return set(), set()
    visited = visited | {model_rel}
    p = all_models.get(model_rel + '.json')
    if p is None:
        return set(), {model_rel}
    data = load_json(p) or {}
    refs = set()
    tex = data.get('textures') or {}
    if isinstance(tex, dict):
        for v in tex.values():
            if isinstance(v, str) and not v.startswith('#'):
                refs.add(v)
    missing = set()
    parent = data.get('parent')
    if isinstance(parent, str) and parent.startswith('hbm:'):
        prel = parent[len('hbm:'):]
        sub_refs, sub_missing = model_textures_and_parents(prel, all_models, visited)
        refs |= sub_refs; missing |= sub_missing
    return refs, missing

def texture_ref_exists(ref):
    if ref.startswith('minecraft:'): return True, None
    path = ref[len('hbm:'):] if ref.startswith('hbm:') else ref
    rel = path + '.png'
    return ((RES / 'assets/hbm/textures' / rel).exists(), rel)

def write_report():
    blocks = set(RESULTS['block'].keys())
    items = set(RESULTS['item'].keys())
    bstates = rel_files('assets/hbm/blockstates')
    bstate_ids = {k[:-5] for k in bstates if k.endswith('.json')}
    imodels = rel_files('assets/hbm/models/item')
    imodel_ids = {k[:-5] for k in imodels if k.endswith('.json')}
    bmodels = rel_files('assets/hbm/models/block')
    all_models = {}
    all_models.update({'item/' + k: v for k, v in imodels.items()})
    all_models.update({'block/' + k: v for k, v in bmodels.items()})
    models_root = RES / 'assets/hbm/models'
    for p in models_root.rglob('*.json'):
        rel = str(p.relative_to(models_root)).replace('\\', '/')
        all_models.setdefault(rel, p)
    tex_block_files = rel_files('assets/hbm/textures/block')
    tex_item_files = rel_files('assets/hbm/textures/item')
    block_pngs = {k[:-4] for k in tex_block_files if k.endswith('.png')}
    item_pngs = {k[:-4] for k in tex_item_files if k.endswith('.png')}
    loot_files = rel_files('data/hbm/loot_tables/blocks')
    loot_ids = {k[:-5] for k in loot_files if k.endswith('.json')}
    lang = load_json(RES / 'assets/hbm/lang/en_us.json') or {}

    block_model_missing = {}
    block_texture_missing = {}
    for bid in sorted(blocks):
        bs = bstates.get(bid + '.json')
        if bs is None: continue
        data = load_json(bs) or {}
        models = set()
        def collect(o):
            if isinstance(o, dict):
                for kk, vv in o.items():
                    if kk == 'model' and isinstance(vv, str): models.add(vv)
                    else: collect(vv)
            elif isinstance(o, list):
                for x in o: collect(x)
        collect(data)
        missing_models, missing_tex, tex_refs_all = set(), set(), set()
        for mod in models:
            if mod.startswith('hbm:'):
                mrel = mod[len('hbm:'):]
                refs, miss_par = model_textures_and_parents(mrel, all_models)
                if (mrel + '.json') not in all_models:
                    missing_models.add(mrel)
                miss_par.discard(mrel)
                for mp in miss_par: missing_models.add(mp)
                tex_refs_all |= refs
            elif ':' not in mod:
                mrel = mod
                refs, miss_par = model_textures_and_parents(mrel, all_models)
                if (mrel + '.json') not in all_models: missing_models.add(mrel)
                tex_refs_all |= refs
        for ref in tex_refs_all:
            ok, rel = texture_ref_exists(ref)
            if not ok and rel: missing_tex.add(rel)
        if missing_models: block_model_missing[bid] = sorted(missing_models)
        if missing_tex: block_texture_missing[bid] = sorted(missing_tex)

    item_parent_missing = {}
    item_texture_missing = {}
    for iid in sorted(items):
        if iid not in imodel_ids: continue
        refs, miss_par = model_textures_and_parents('item/' + iid, all_models)
        miss_par = {mp for mp in miss_par if (mp + '.json') not in all_models}
        if miss_par: item_parent_missing[iid] = sorted(miss_par)
        mt = set()
        for ref in refs:
            ok, rel = texture_ref_exists(ref)
            if not ok and rel: mt.add(rel)
        if mt: item_texture_missing[iid] = sorted(mt)

    bstate_missing = sorted(blocks - bstate_ids)
    imodel_missing = sorted(items - imodel_ids)
    loot_missing_all = sorted(blocks - loot_ids)

    explicit_noloot = set()
    all_java_texts = [(c.rel, c.text, c.masked) for c in CTXS]
    for bid in loot_missing_all:
        lit = '"' + bid + '"'
        found = False
        for (rel, txt, mk) in all_java_texts:
            idx = txt.find(lit)
            while idx != -1:
                win = txt[max(0, idx-200):idx+900]
                if 'noLootTable' in win:
                    found = True; break
                idx = txt.find(lit, idx + 1)
            if found: break
        if found: explicit_noloot.add(bid)
    part_shell = {b for b in loot_missing_all if b.endswith('_part') or '_part_' in b}
    fluid_like = {b for b in loot_missing_all if 'fluid' in b or b.startswith(('still_', 'flowing_')) or b.endswith('_fluid')}
    test_like = {b for b in loot_missing_all if 'test' in b}
    loot_check = (explicit_noloot | part_shell | fluid_like | test_like)
    loot_genuine = [b for b in loot_missing_all if b not in loot_check]

    lang_block_missing = sorted(b for b in blocks if ('block.hbm.' + b) not in lang)
    pure_items = sorted(items - blocks)
    lang_item_missing = sorted(i for i in pure_items if ('item.hbm.' + i) not in lang)
    blockitem_only_itemkey = sorted(b for b in blocks if ('block.hbm.' + b) not in lang and ('item.hbm.' + b) in lang)

    model_tex_refs = set()
    for mp in all_models.values():
        d = load_json(mp) or {}
        tex = d.get('textures') or {}
        if isinstance(tex, dict):
            for v in tex.values():
                if isinstance(v, str) and not v.startswith('#') and not v.startswith('minecraft:'):
                    path = v[len('hbm:'):] if v.startswith('hbm:') else v
                    model_tex_refs.add(path)
    block_tex_orphan_model = sorted(block_pngs - {r[len('block/'):] for r in model_tex_refs if r.startswith('block/')})
    item_tex_orphan_model = sorted(item_pngs - {r[len('item/'):] for r in model_tex_refs if r.startswith('item/')})
    code_refs = set()
    corpus_parts = []
    for c in CTXS: corpus_parts.append(c.text)
    for sub in ['data/hbm', 'assets/hbm/blockstates']:
        d = RES / sub
        if d.exists():
            for p in d.rglob('*.json'):
                try: corpus_parts.append(p.read_text(encoding='utf-8', errors='ignore'))
                except Exception: pass
    corpus = '\n'.join(corpus_parts)
    for mm in re.finditer(r'\b(item|block)/([a-z0-9_./-]+)', corpus):
        code_refs.add(mm.group(1) + '/' + mm.group(2).removesuffix('.png'))
    block_tex_orphan_strict = [x for x in block_tex_orphan_model if ('block/' + x) not in code_refs]
    item_tex_orphan_strict = [x for x in item_tex_orphan_model if ('item/' + x) not in code_refs]

    def src_of(regtype, rid):
        srcs = RESULTS[regtype].get(rid) or set()
        if not srcs: return ''
        rel, line = sorted(srcs)[0]
        return f"{rel}:{line}"

    def grouped_lines(mapping_or_ids, regtype):
        if isinstance(mapping_or_ids, dict):
            ids = list(mapping_or_ids.keys()); notes = mapping_or_ids
        else:
            ids = list(mapping_or_ids); notes = {}
        by_file = collections.defaultdict(list)
        for rid in sorted(ids):
            src = src_of(regtype, rid)
            f = src.rsplit(':', 1)[0] if src else '(unknown)'
            by_file[f].append(rid)
        lines = []
        for f in sorted(by_file):
            parts = []
            for rid in sorted(by_file[f]):
                parts.append(f"`{rid}`" + (f" ({notes[rid]})" if rid in notes and notes[rid] else ""))
            prefix = f"- `{f}`: "
            cur = prefix
            for p in parts:
                if len(cur) + len(p) + 2 > 175 and cur != prefix:
                    lines.append(cur.rstrip())
                    cur = '  ' + p + ', '
                else:
                    cur += p + ', '
            lines.append(cur.rstrip().rstrip(','))
        return lines

    def score_block(b):
        s, reasons = 0, []
        if b in bstate_missing:
            s += 100; reasons.append('no blockstate')
            if b in items: s += 20; reasons.append('has BlockItem')
        if b in block_model_missing: s += 80; reasons.append('block model missing')
        if b in block_texture_missing: s += 50; reasons.append('block texture missing')
        if b in loot_genuine: s += 30; reasons.append('no loot table')
        if b in lang_block_missing: s += 5; reasons.append('no lang')
        if b.endswith('_part') or '_part_' in b: s -= 60; reasons.append('part/shell')
        if 'test' in b: s -= 80; reasons.append('test block')
        return s, reasons
    def score_item(i):
        s, reasons = 0, []
        is_blockitem = i in blocks
        if i in imodel_missing:
            s += 70; reasons.append('no item model')
            if not is_blockitem: s += 10
        if i in item_parent_missing: s += 60; reasons.append('item model parent missing')
        if i in item_texture_missing: s += 50; reasons.append('item texture missing')
        if 'test' in i: s -= 80; reasons.append('test item')
        if is_blockitem and i in lang_block_missing: s += 5; reasons.append('no lang')
        if not is_blockitem and i in lang_item_missing: s += 5; reasons.append('no lang')
        return s, reasons
    candidates = []
    for b in blocks:
        s, r = score_block(b)
        if r: candidates.append((s, 'block', b, r))
    for i in items - blocks:
        s, r = score_item(i)
        if r: candidates.append((s, 'item', i, r))
    for i in items & blocks:
        s, r = score_item(i)
        if any('item model' in x or 'item texture' in x for x in r):
            candidates.append((s, 'blockitem', i, r))
    candidates.sort(key=lambda x: (-x[0], x[2]))
    top40 = candidates[:40]

    L = []
    L.append('# HBM 1.20.1 port — asset gap audit')
    L.append('')
    L.append(f"Scope: `port-1.20.1/src/main/java/com/hbm/port/**` registrations vs `port-1.20.1/src/main/resources/**`. Read-only audit; no source edited, no Gradle run.")
    L.append('')
    L.append('## Summary')
    L.append('')
    L.append('| Category | Count |')
    L.append('|---|---:|')
    L.append(f"| Registered blocks (extracted) | {len(blocks)} |")
    L.append(f"| Registered items (extracted, incl. BlockItems) | {len(items)} |")
    L.append(f"| BlockItems (item id also a block id) | {len(items & blocks)} |")
    L.append(f"| Blockstate files present | {len(bstate_ids)} |")
    L.append(f"| Item model files present | {len(imodel_ids)} |")
    L.append(f"| Block model files present | {len(bmodels)} |")
    L.append(f"| Block PNGs present | {len(block_pngs)} |")
    L.append(f"| Item PNGs present | {len(item_pngs)} |")
    L.append(f"| Block loot tables present | {len(loot_ids)} |")
    L.append(f"| `en_us.json` keys: `block.hbm.*` / `item.hbm.*` | {sum(1 for k in lang if k.startswith('block.hbm.'))} / {sum(1 for k in lang if k.startswith('item.hbm.'))} |")
    L.append(f"| Blocks missing blockstate | {len(bstate_missing)} |")
    L.append(f"| Blocks whose blockstate references a missing block model | {len(block_model_missing)} |")
    L.append(f"| Items missing item model | {len(imodel_missing)} |")
    L.append(f"| Items whose model (chain) references a missing `hbm:` parent model | {len(item_parent_missing)} |")
    L.append(f"| Items referencing a missing texture PNG | {len(item_texture_missing)} |")
    L.append(f"| Blocks referencing a missing texture PNG (via block models) | {len(block_texture_missing)} |")
    L.append(f"| Blocks missing loot table — genuine gap | {len(loot_genuine)} |")
    L.append(f"| Blocks missing loot table — check / likely by design | {len(loot_check)} |")
    L.append(f"| Blocks missing `block.hbm.<id>` lang | {len(lang_block_missing)} |")
    L.append(f"| Pure items missing `item.hbm.<id>` lang | {len(lang_item_missing)} |")
    L.append(f"| Unresolved non-helper register sites (excluded; see Methodology) | {len(UNRESOLVED_DIRECT)} |")
    L.append(f"| Unresolved top-level helper call sites (excluded) | {len(UNRESOLVED_HELPER)} |")
    L.append('')
    L.append('IDs are grouped by registration source file. Line numbers are the first registration site found for that id.')
    L.append('')

    def section(title, count, lines):
        L.append(f"## {title} ({count})")
        L.append('')
        if count == 0:
            L.append('None.')
        else:
            L.extend(lines)
        L.append('')

    section('1a. Blocks missing blockstate `assets/hbm/blockstates/<id>.json`', len(bstate_missing),
            grouped_lines(bstate_missing, 'block'))
    bm_notes = {k: ', '.join(v) for k, v in block_model_missing.items()}
    section('1b. Blocks whose blockstate references a missing block model', len(block_model_missing),
            grouped_lines(bm_notes, 'block'))
    section('1c. Items missing item model `assets/hbm/models/item/<id>.json`', len(imodel_missing),
            grouped_lines(imodel_missing, 'item'))
    ip_notes = {k: ', '.join(v) for k, v in item_parent_missing.items()}
    section('1d. Items whose item-model chain references a missing parent model', len(item_parent_missing),
            grouped_lines(ip_notes, 'item'))
    it_notes = {k: ', '.join(v) for k, v in item_texture_missing.items()}
    section('1e. Items referencing a missing texture PNG (via item model, incl. `layer0`)', len(item_texture_missing),
            grouped_lines(it_notes, 'item'))
    bt_notes = {k: ', '.join(v) for k, v in block_texture_missing.items()}
    section('1f. Blocks referencing a missing texture PNG (via blockstate models)', len(block_texture_missing),
            grouped_lines(bt_notes, 'block'))
    section('2a. Blocks missing loot table — genuine gap', len(loot_genuine),
            grouped_lines(loot_genuine, 'block'))
    L.append(f"## 2b. Blocks missing loot table — check / likely by design ({len(loot_check)})")
    L.append('')
    L.append(f"Breakdown: explicit `.noLootTable()` near the id literal in code: {len(explicit_noloot)}; `_part` shell-like ids: {len(part_shell)}; fluid-like ids: {len(fluid_like)}; test-like ids: {len(test_like)} (categories overlap).")
    L.append('')
    if loot_check:
        check_notes = {}
        for b in sorted(loot_check):
            tags = []
            if b in explicit_noloot: tags.append('noLootTable in code')
            if b in part_shell: tags.append('_part')
            if b in fluid_like: tags.append('fluid-like')
            if b in test_like: tags.append('test')
            check_notes[b] = '; '.join(tags)
        L.extend(grouped_lines(check_notes, 'block'))
    else:
        L.append('None.')
    L.append('')
    _part_lang = sum(1 for b in lang_block_missing if b.endswith('_part') or '_part_' in b)
    _test_lang = sum(1 for b in lang_block_missing if 'test' in b)
    section(f'3a. Blocks missing lang key `block.hbm.<id>` ({_part_lang} of them `_part` shells with no item, {_test_lang} test blocks)', len(lang_block_missing),
            grouped_lines(lang_block_missing, 'block'))
    L.append(f"Of those, {len(blockitem_only_itemkey)} have an `item.hbm.<id>` key instead (BlockItem description id is the `block.*` key, so the visible name is still missing):")
    L.append('')
    if blockitem_only_itemkey:
        L.extend(grouped_lines(blockitem_only_itemkey, 'block'))
        L.append('')
    section('3b. Pure items (not BlockItems) missing lang key `item.hbm.<id>`', len(lang_item_missing),
            grouped_lines(lang_item_missing, 'item'))

    L.append('## Orphan textures (not referenced by any model JSON)')
    L.append('')
    L.append(f"Definition: PNG under `assets/hbm/textures/block|item` whose `block/<name>` / `item/<name>` path never appears as a texture value in any `assets/hbm/models/**/*.json`. Many such files are still used from Java code (BER/GUI/entity rendering), so a second, stricter count excludes paths mentioned anywhere in Java or data/blockstate JSON text.")
    L.append('')
    L.append('| Directory | PNGs | Orphan by model scan | Still orphan after code-text scan |')
    L.append('|---|---:|---:|---:|')
    L.append(f"| `textures/block` | {len(block_pngs)} | {len(block_tex_orphan_model)} | {len(block_tex_orphan_strict)} |")
    L.append(f"| `textures/item` | {len(item_pngs)} | {len(item_tex_orphan_model)} | {len(item_tex_orphan_strict)} |")
    L.append('')
    def ex(lst, n=15):
        return ', '.join(f"`{x}`" for x in lst[:n]) + (f" … (+{len(lst)-n} more)" if len(lst) > n else "")
    L.append(f"Block examples (strict orphans): {ex(block_tex_orphan_strict) if block_tex_orphan_strict else 'none'}")
    L.append('')
    L.append(f"Item examples (strict orphans): {ex(item_tex_orphan_strict) if item_tex_orphan_strict else 'none'}")
    L.append('')
    L.append(f"Block examples (model-scan orphans, may be code-used): {ex(block_tex_orphan_model)}")
    L.append('')
    L.append(f"Item examples (model-scan orphans, may be code-used): {ex(item_tex_orphan_model)}")
    L.append('')

    L.append('## Top 40 highest-impact missing assets')
    L.append('')
    L.append('Ranked by player visibility: missing blockstate/block model > missing item model/parent > missing texture > missing loot > missing lang. `_part` shells and `test` ids are deprioritised.')
    L.append('')
    L.append('| # | Kind | ID | Why | Source |')
    L.append('|---:|---|---|---|---|')
    for n, (score, kind, rid, reasons) in enumerate(top40, 1):
        reg = 'block' if kind == 'block' else 'item'
        src = src_of(reg, rid)
        L.append(f"| {n} | {kind} | `{rid}` | {'; '.join(reasons)} | `{src}` |")
    L.append('')

    L.append('## Methodology and caveats')
    L.append('')
    L.append('- Registration extraction: all `DeferredRegister<Block|Item>` vars (`BLOCKS`, `BLOCKS_REG`, `ITEMS`, `items`) in `com/hbm/port/**`; literal ids, string concatenation, `String[]`/`List` loops, enum/record `id()`/`itemId()`/`item()` accessors (constructor-field mapping per enum), spec-list loops (`List.of(spec("…"))`), map-entry loops, helper methods (parameterised `register(name/id/…)` and delegating helpers, incl. cross-file qualified calls), and `RegisterEvent`/`RegisterHelper` registrations (ChemFactory, Pollution, Foundry/Industrial `reg(Registries.BLOCK|ITEM, …)`, Container `add(helper, …)`, AdvancedTool `FACTORIES.entrySet()`). Two passes so `RegistryObject.getId().getPath()` BlockItem helpers resolve from field registrations.')
    L.append(f'- Unresolved: {len(UNRESOLVED_DIRECT)} direct register sites and {len(UNRESOLVED_HELPER)} top-level helper call sites could not be resolved to ids and are excluded from the counts above (they can only hide further gaps, not create false ones). Files/lines are recorded in the audit working notes (`unresolved.txt` next to this report) if present.')
    L.append('- Block models/textures are only judged "where needed": a block model is required when the blockstate (or an item-model parent chain) references it; textures are those referenced by the resolved model chain (transitive `hbm:` parents). `minecraft:` parents/textures are ignored.')
    L.append('- Lang check: blocks require `block.hbm.<id>`; pure items require `item.hbm.<id>`. BlockItems are covered by the block key (section 3a notes ids that only have an `item.*` key).')
    L.append('- Loot "by design" heuristic (section 2b): `.noLootTable()` within ~900 chars of the block id literal in registration code, `_part` ids, fluid-like ids, or `test` ids. Everything else missing a loot table is listed as a genuine gap (in 1.20.1 such a block drops nothing).')
    L.append('- Orphan textures: see definition above; counts only, with examples.')
    L.append('')
    (OUT_DIR / 'REPORT.md').write_text('\n'.join(L) + '\n', encoding='utf-8')
    unresolved = []
    unresolved.append(f"UNRESOLVED_DIRECT {len(UNRESOLVED_DIRECT)}")
    for u in UNRESOLVED_DIRECT: unresolved.append('DIRECT\t' + '\t'.join(str(x) for x in u))
    unresolved.append(f"UNRESOLVED_HELPER {len(UNRESOLVED_HELPER)}")
    for u in UNRESOLVED_HELPER: unresolved.append('HELPER\t' + '\t'.join(str(x) for x in u))
    (OUT_DIR / 'unresolved.txt').write_text('\n'.join(unresolved), encoding='utf-8')
    data = {
        'blocks': sorted(blocks), 'items': sorted(items),
        'bstate_missing': bstate_missing, 'imodel_missing': imodel_missing,
        'loot_genuine': loot_genuine, 'loot_check': sorted(loot_check),
        'lang_block_missing': lang_block_missing, 'lang_item_missing': lang_item_missing,
    }
    (OUT_DIR / 'audit_data.json').write_text(json.dumps(data, indent=1), encoding='utf-8')
    print(f"blocks={len(blocks)} items={len(items)}")
    print(f"bstate_missing={len(bstate_missing)} block_model_missing={len(block_model_missing)} imodel_missing={len(imodel_missing)}")
    print(f"item_parent_missing={len(item_parent_missing)} item_texture_missing={len(item_texture_missing)} block_texture_missing={len(block_texture_missing)}")
    print(f"loot_genuine={len(loot_genuine)} loot_check={len(loot_check)} lang_block={len(lang_block_missing)} lang_item_pure={len(lang_item_missing)}")
    print(f"orphan_block_model={len(block_tex_orphan_model)} strict={len(block_tex_orphan_strict)} orphan_item_model={len(item_tex_orphan_model)} strict={len(item_tex_orphan_strict)}")
    print(f"unresolved_direct={len(UNRESOLVED_DIRECT)} unresolved_helper={len(UNRESOLVED_HELPER)}")
    print(f"report lines={len(L)}")

def main():
    build_ctxs()
    parse_enums_records()
    resolve_resource_constants()
    build_helpers()
    extraction_pass()
    UNRESOLVED_DIRECT.clear(); UNRESOLVED_HELPER.clear()
    extraction_pass()
    write_report()

if __name__ == '__main__':
    main()
