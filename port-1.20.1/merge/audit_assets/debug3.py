import importlib.util, re
spec = importlib.util.spec_from_file_location("audit", r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1\merge\audit_assets\audit.py")
A = importlib.util.module_from_spec(spec); spec.loader.exec_module(A)
A.build_ctxs(); A.parse_enums_records(); A.resolve_resource_constants(); A.build_helpers()
c2 = [c for c in A.CTXS if c.rel == "material/missing2/MissingItems2Registration.java"][0]
print("map_puts keys:", list(c2.map_puts.keys()))
print("DEFS puts:", c2.map_puts.get('DEFS'))
print("methods named def:", [(m.name, m.params) for m in c2.methods if m.name == 'def'])
meth = [m for m in c2.methods if m.name == 'def'][0]
body_m = c2.masked[meth.body_start:meth.body_end]
print("def body masked:", body_m[:300])
pm = re.search(r'\bDEFS\.put\s*\(\s*(\w+)\s*,', body_m)
print("pm:", pm.group(0) if pm else None, pm.group(1) if pm else None)
calls = A.find_call_sites(c2, meth, include_inside_others=True)
print("def call sites n=", len(calls), calls[:3])
els = A.map_elements('DEFS', c2, 'values')
print("map_elements values n=", 0 if not els else len(els), None if not els else els[:3])
els2 = A.parse_iterable("DEFS.values()", c2, 0, "Def")
print("parse_iterable n=", 0 if not els2 else len(els2))
