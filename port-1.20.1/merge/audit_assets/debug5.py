import importlib.util
spec = importlib.util.spec_from_file_location("audit", r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1\merge\audit_assets\audit.py")
A = importlib.util.module_from_spec(spec); spec.loader.exec_module(A)
A.build_ctxs(); A.parse_enums_records(); A.resolve_resource_constants(); A.build_helpers()
c = [x for x in A.CTXS if x.rel == "machine/reactorlegacy/ReactorLegacyRegistration.java"][0]
print("helpers:", [(h.name, [p[1] for p in h.params]) for h in c.helpers])
for h in c.helpers:
    if h.name in ('registerRod', 'register'):
        print(h.name, "templates:", [(t['regtype'], t['id_expr'][:80]) for t in h.templates])
        print(h.name, "delegations:", [(d['name'], [a[:60] for a in d['args']]) for d in h.delegations])
# find registerRod call site pos
pos = c.masked.find("registerRod(type, BreedingRodItem.Size.SINGLE)")
print("call pos", pos, "method_at:", c.method_at(pos).name if c.method_at(pos) else None, "inside_helper:", A.inside_helper(c, pos))
rr = [h for h in c.helpers if h.name == 'registerRod'][0]
succ = A.resolve_helper(rr, ['type', 'BreedingRodItem.Size.SINGLE'], c, pos, set())
print("resolve succ=", succ)
print("rod items now:", sorted(k for k in A.RESULTS['item'] if k.startswith('rod_'))[:20], "total rod_*:", sum(1 for k in A.RESULTS['item'] if k.startswith('rod_')))
