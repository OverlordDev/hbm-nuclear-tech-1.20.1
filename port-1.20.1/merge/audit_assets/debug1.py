import importlib.util, pathlib
spec = importlib.util.spec_from_file_location("audit", r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1\merge\audit_assets\audit.py")
A = importlib.util.module_from_spec(spec); spec.loader.exec_module(A)
A.build_ctxs(); A.parse_enums_records(); A.resolve_resource_constants()
for name in ["MissileType", "NukeBombKind", "CircuitType", "RbmkPanelKind", "OreDefinition"]:
    eds = A.enums_by_name.get(name, [])
    print(name, "enums", len(eds))
    for ed in eds:
        print("  consts", [(c['name'], c['args'][:2]) for c in ed.constants[:3]], "... total", len(ed.constants))
        print("  ctor", ed.ctor_params, "fieldmap", ed.field_to_param)
        print("  accessors", ed.accessors)
    recs = A.records_by_name.get(name, [])
    print("  records", recs)
# test eval for MissileRegistration loop
ctx = [c for c in A.CTXS if c.rel == "missile/MissileRegistration.java"][0]
print("loops in MissileRegistration:")
for lp in ctx.loops:
    print(" ", lp.var, lp.type_raw, lp.iterable, "span", lp.start, lp.end)
    els = A.loop_elements(lp, ctx)
    print("   elems", None if els is None else [(e.get('kind'), e.get('const'), (e.get('args') or [])[:1]) for e in els[:3]])
    if els:
        print("   accessor id first:", A.accessor_values(els[0], 'id', ctx))
# direct eval at register site (find pos of type.id())
pos = ctx.masked.find("type.id()")
print("eval type.id() at", pos, A.eval_expr("type.id()", ctx, pos))
# Circuit
ctx2 = [c for c in A.CTXS if c.rel == "material/circuit/CircuitRegistration.java"][0]
pos2 = ctx2.masked.find("type.itemName()")
print("circuit eval", A.eval_expr("type.itemName()", ctx2, pos2))
for lp in ctx2.loops:
    print(" circuit loop", lp.var, A.loop_elements(lp, ctx2)[:2] if A.loop_elements(lp, ctx2) else None)
# OreDefinition record?
print("OreDefinition records:", A.records_by_name.get("OreDefinition"))
ctx3 = [c for c in A.CTXS if c.rel == "material/ore/OreRegistration.java"][0]
for lp in ctx3.loops:
    els = A.loop_elements(lp, ctx3)
    print(" ore loop", lp.var, lp.type_raw, lp.iterable, None if not els else [(e.get('kind'), (e.get('args') or [])[:1]) for e in els[:2]])
    if els: print("  accessor id:", A.accessor_values(els[0], 'id', ctx3))
pos3 = ctx3.masked.find("ore.id()")
print("ore eval", A.eval_expr("ore.id()", ctx3, pos3))
