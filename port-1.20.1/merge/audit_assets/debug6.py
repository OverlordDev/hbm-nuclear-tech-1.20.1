import importlib.util
spec = importlib.util.spec_from_file_location("audit", r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1\merge\audit_assets\audit.py")
A = importlib.util.module_from_spec(spec); spec.loader.exec_module(A)
A.build_ctxs(); A.parse_enums_records(); A.resolve_resource_constants(); A.build_helpers()
c = [x for x in A.CTXS if x.rel == "machine/reactorlegacy/ReactorLegacyRegistration.java"][0]
print("enums named Type:", [(e.ctx.rel, len(e.constants)) for e in A.enums_by_name.get('Type', [])])
print("enums named Size:", [(e.ctx.rel, len(e.constants)) for e in A.enums_by_name.get('Size', [])])
print("get_enum Type from ReactorLegacy ctx:", A.get_enum('Type', c))
print("get_enum Size:", A.get_enum('Size', c))
pos = c.masked.find("registerRod(type, BreedingRodItem.Size.SINGLE)")
print("pos", pos)
lp = A.find_loop(c, pos, 'type')
print("loop found:", lp.var if lp else None, lp.iterable if lp else None, (lp.start, lp.end) if lp else None)
if lp:
    els = A.loop_elements(lp, c)
    print("loop els:", None if not els else len(els), None if not els else els[:2])
print("elements_of_base (type):", A.elements_of_base('(type)', c, pos))
print("direct eval:", sorted(A.eval_expr("((BreedingRodItem.Size.SINGLE).id((type)))", c, pos) or []))
print("direct eval depth1:", sorted(A.eval_expr("((BreedingRodItem.Size.SINGLE).id((type)))", c, pos, depth=1) or []))
# guns
for rel in ["weapon/Guns2Registration.java", "weapon/Guns3Registration.java"]:
    cc = [x for x in A.CTXS if x.rel == rel][0]
    guns = [m for m in cc.methods if m.name == 'gun']
    print(rel, "gun methods:", [(len(m.params), [p[1] for p in m.params]) for m in guns])
    print(rel, "helpers:", [(h.name, len(h.params)) for h in cc.helpers if h.name == 'gun'])
