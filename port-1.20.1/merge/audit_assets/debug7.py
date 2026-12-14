import importlib.util
spec = importlib.util.spec_from_file_location("audit", r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1\merge\audit_assets\audit.py")
A = importlib.util.module_from_spec(spec); spec.loader.exec_module(A)
A.build_ctxs(); A.parse_enums_records(); A.resolve_resource_constants(); A.build_helpers()
c = [x for x in A.CTXS if x.rel == "machine/reactorlegacy/ReactorLegacyRegistration.java"][0]
rr = [h for h in c.helpers if h.name == 'registerRod'][0]
reg = [h for h in c.helpers if h.name == 'register'][0]
pos = c.masked.find("registerRod(type, BreedingRodItem.Size.SINGLE)")
bindings = {'type': 'type', 'size': 'BreedingRodItem.Size.SINGLE'}
exp = A.expand_locals('id', rr)
print("expand_locals id ->", repr(exp))
sub = A.substitute_params(exp, bindings)
print("after bindings ->", repr(sub))
tpl = reg.templates[0]
print("register tpl id_expr:", repr(tpl['id_expr']), "pos", tpl['pos'])
exp2 = A.expand_locals(tpl['id_expr'], reg)
print("register expand ->", repr(exp2))
sub2 = A.substitute_params(exp2, {'id': sub, 'supplier': '() -> {}'})
print("final sub ->", repr(sub2))
vals = A.eval_expr(sub2, c, pos, depth=1, _fallback=(reg.ctx, tpl['pos']))
print("eval final ->", vals)
vals2 = A.eval_expr(sub2, c, pos, depth=1)
print("eval no fallback ->", vals2)
