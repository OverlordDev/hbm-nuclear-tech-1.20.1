import pathlib, re
BASE = pathlib.Path(r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1")
root = BASE / r"src\main\java\com\hbm\port"
files = list(root.rglob("*.java"))

def show(pat, label, maxn=120):
    print(f"\n=== {label} ===")
    n=0
    for p in files:
        t=p.read_text(encoding="utf-8",errors="ignore")
        for m in re.finditer(pat,t):
            line=t.count("\n",0,m.start())+1
            ln=t.splitlines()[line-1].strip()[:220]
            print(p.relative_to(root), line, ln)
            n+=1
            if n>maxn: return

show(r'\.registerBlock\s*\(', "registerBlock")
show(r'\bRegistry\.register\s*\(', "Registry.register")
show(r'ForgeRegistries\.(BLOCKS|ITEMS)[^\n]{0,80}\n?\s*,?\s*"', "ForgeRegistries literal (multiline unlikely)")
# helper defs: methods containing BLOCKS.register(param)
print("\n=== helper candidates: register(name/id...) defs ===")
for p in files:
    t=p.read_text(encoding="utf-8",errors="ignore")
    # find method signatures with String param followed within 600 chars by BLOCKS/ITEMS.register(param
    for m in re.finditer(r'(?:static|private|public|protected)[^\n;=]{0,120}?\(\s*(?:final\s+)?String\s+(\w+)', t):
        param=m.group(1)
        window=t[m.start():m.start()+900]
        if re.search(r'\b(?:BLOCKS|ITEMS|BLOCKS_REG|items)\.register\(\s*'+re.escape(param)+r'\b', window):
            line=t.count("\n",0,m.start())+1
            print(p.relative_to(root), line, t.splitlines()[line-1].strip()[:220], "| param=",param)

print("\n=== files with nonliteral BLOCKS/ITEMS register (context) ===")
pat=re.compile(r'\b(BLOCKS|ITEMS|BLOCKS_REG|items)\.register\(\s*([^,"\)][^,\)]*)')
seen=set()
for p in files:
    t=p.read_text(encoding="utf-8",errors="ignore")
    for m in pat.finditer(t):
        arg=m.group(2).strip()
        if arg=="modBus": continue
        key=(str(p),m.group(1),arg)
        if key in seen: continue
        seen.add(key)
        line=t.count("\n",0,m.start())+1
        print(f"\n{p.relative_to(root)}:{line} {m.group(1)}.register({arg}...)")
        lines=t.splitlines()
        for i in range(max(0,line-12), min(len(lines), line+3)):
            print(f"  {i+1}: {lines[i].strip()[:220]}")
