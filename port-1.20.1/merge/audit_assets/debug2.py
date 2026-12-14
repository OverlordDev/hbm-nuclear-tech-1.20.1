import importlib.util
spec = importlib.util.spec_from_file_location("audit", r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1\merge\audit_assets\audit.py")
A = importlib.util.module_from_spec(spec); spec.loader.exec_module(A)
A.build_ctxs(); A.parse_enums_records(); A.resolve_resource_constants(); A.build_helpers()
def ctxof(rel): return [c for c in A.CTXS if c.rel == rel][0]
# Size.id(type)
c = ctxof("machine/reactorlegacy/ReactorLegacyRegistration.java")
p = c.masked.find("BreedingRodItem.Type.values()")
print("size.id(type) loop eval:", sorted(A.eval_expr("(BreedingRodItem.Size.SINGLE).id((type))", c, c.masked.find("registerRod(type")) or [])[:5], "...")
# find loop containing registerRod call
for lp in c.loops:
    if lp.var == 'type' and 'BreedingRodItem' in lp.iterable:
        v = A.eval_expr("(BreedingRodItem.Size.QUAD).id((type))", c, lp.start + 10)
        print("QUAD ids n=", len(v or []), sorted(v or [])[:4])
# MissingItems2 DEFS.values()
c2 = ctxof("material/missing2/MissingItems2Registration.java")
for lp in c2.loops:
    if lp.var == 'def':
        els = A.loop_elements(lp, c2)
        print("DEFS.values els n=", 0 if not els else len(els), None if not els else [(e.get('kind'), (e.get('args') or [])[:1]) for e in els[:3]])
        p2 = c2.masked.find("def.id", lp.start)
        print(" def.id eval n=", len(A.eval_expr("def.id", c2, p2) or []))
# ArmorSet registerPieces helper?
c3 = ctxof("material/armor/ArmorSetRegistration.java")
print("armor helpers:", [h.name for h in c3.helpers])
