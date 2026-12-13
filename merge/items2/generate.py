import json, os, shutil, re
from collections import Counter

WT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-items2"
PORT = os.path.join(WT, "port-1.20.1")
RES = os.path.join(PORT, "src", "main", "resources")
JAVA = os.path.join(PORT, "src", "main", "java", "com", "hbm", "port", "material", "missing2")
MERGE = os.path.join(WT, "merge", "items2")
ORIG_TEX = os.path.join(WT, "src", "main", "resources", "assets", "hbm", "textures", "items")
ORIG_LANG = os.path.join(WT, "src", "main", "resources", "assets", "hbm", "lang")

items = json.load(open(os.path.join(MERGE, "final_items.json"), encoding="utf-8"))
items.sort(key=lambda r: r["unloc"])  # deterministic; containers must come first though

# Put container providers first, preserve remaining original order
order = [r for r in items if r["unloc"] in ("cell_empty", "particle_empty")]
order += [r for r in items if r["unloc"] not in ("cell_empty", "particle_empty")]
items = order

os.makedirs(JAVA, exist_ok=True)
os.makedirs(os.path.join(RES, "assets", "hbm", "models", "item"), exist_ok=True)
os.makedirs(os.path.join(RES, "assets", "hbm", "textures", "item"), exist_ok=True)
os.makedirs(os.path.join(RES, "data", "hbm", "recipes"), exist_ok=True)

# ---- textures ----
copied = set()
for r in items:
    tex = r["tex"]
    if tex in copied: continue
    src = os.path.join(ORIG_TEX, tex + ".png")
    dst = os.path.join(RES, "assets", "hbm", "textures", "item", tex + ".png")
    if not os.path.exists(src):
        raise SystemExit("missing texture " + src)
    shutil.copyfile(src, dst)
    copied.add(tex)

# ---- models ----
for r in items:
    path = os.path.join(RES, "assets", "hbm", "models", "item", r["unloc"] + ".json")
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write('{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "hbm:item/'
                + r["tex"] + '"\n  }\n}\n')

# ---- lang ----
locales = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
out_codes = {"en_US": "en_us", "de_DE": "de_de", "fr_FR": "fr_fr", "it_IT": "it_it", "ja_JP": "ja_jp",
             "pl_PL": "pl_pl", "pt_BR": "pt_br", "ru_RU": "ru_ru", "uk_UA": "uk_ua", "zh_CN": "zh_cn"}

def read_lang(code):
    d = {}
    with open(os.path.join(ORIG_LANG, code + ".lang"), encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\r\n")
            if not line or line.lstrip().startswith("#") or "=" not in line: continue
            k, v = line.split("=", 1)
            d[k.strip()] = v
    return d

langs = {code: read_lang(code) for code in locales}
fallback = 0
for code in locales:
    frag = {}
    for r in items:
        key = "item." + r["unloc"] + ".name"
        value = langs[code].get(key)
        if value is None:
            value = langs["en_US"].get(key)
            if value is None:
                raise SystemExit("no en_US name for " + key)
            fallback += 1
        frag["item.hbm." + r["unloc"]] = value
    with open(os.path.join(MERGE, "lang_" + out_codes[code] + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(frag, f, ensure_ascii=False, indent=2)
        f.write("\n")
print("lang fallbacks:", fallback)

# ---- smelting recipes ----
smelt = [
    ("powder_australium", "ingot_australium", 1, 5.0),
    ("powder_schrabidium", "ingot_schrabidium", 1, 5.0),
    ("powder_schrabidate", "ingot_schrabidate", 1, 5.0),
    ("powder_combine_steel", "ingot_combine_steel", 1, 1.0),
    ("powder_lithium", "lithium", 1, 1.0),
    ("powder_dura_steel", "ingot_dura_steel", 1, 1.0),
    ("powder_polymer", "ingot_polymer", 1, 1.0),
    ("powder_bakelite", "ingot_bakelite", 1, 1.0),
    ("powder_lanthanium", "ingot_lanthanium", 1, 1.0),
    ("powder_actinium", "ingot_actinium", 1, 1.0),
    ("powder_boron", "ingot_boron", 1, 1.0),
    ("powder_desh", "ingot_desh", 1, 1.0),
    ("powder_dineutronium", "ingot_dineutronium", 1, 5.0),
    ("ball_resin", "ingot_biorubber", 1, 0.1),
    ("combine_scrap", "ingot_combine_steel", 1, 1.0),
    ("crystal_schraranium", "nugget_schrabidium", 2, 2.0),
    ("crystal_schrabidium", "ingot_schrabidium", 2, 2.0),
    ("crystal_osmiridium", "ingot_osmiridium", 1, 2.0),
    ("crystal_lithium", "lithium", 2, 2.0),
    ("crystal_phosphorus", "powder_fire", 6, 2.0),
]
for ing, res, count, xp in smelt:
    name = res + "_from_" + ing
    body = {
        "type": "minecraft:smelting",
        "ingredient": {"item": "hbm:" + ing},
        "result": "hbm:" + res if count == 1 else {"item": "hbm:" + res, "count": count},
        "experience": xp,
        "cookingtime": 200
    }
    with open(os.path.join(RES, "data", "hbm", "recipes", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(body, f, indent=2)
        f.write("\n")

# ---- Java ----
def family(n):
    if n.startswith("rod_zirnox_"): return "rod_zirnox"
    if n.startswith("icf_pellet_"): return "icf_pellet"
    if n.startswith("solid_fuel"): return "solid_fuel"
    return n.split("_")[0]

fams = Counter(family(r["unloc"]) for r in items)
rarity_java = {None: None, "uncommon": "Rarity.UNCOMMON", "rare": "Rarity.RARE", "epic": "Rarity.EPIC"}

lines = []
lines.append("package com.hbm.port.material.missing2;")
lines.append("")
lines.append("import com.hbm.port.HbmPort;")
lines.append("import java.util.ArrayList;")
lines.append("import java.util.LinkedHashMap;")
lines.append("import java.util.List;")
lines.append("import java.util.Map;")
lines.append("import net.minecraft.resources.ResourceLocation;")
lines.append("import net.minecraft.world.item.CreativeModeTabs;")
lines.append("import net.minecraft.world.item.Item;")
lines.append("import net.minecraft.world.item.Rarity;")
lines.append("import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;")
lines.append("import net.minecraftforge.eventbus.api.IEventBus;")
lines.append("import net.minecraftforge.registries.DeferredRegister;")
lines.append("import net.minecraftforge.registries.ForgeRegistries;")
lines.append("import net.minecraftforge.registries.RegistryObject;")
lines.append("")
lines.append("/**")
lines.append(" * Remaining plain items from the 1.7.10 {@code ModItems} registry: materials, machine components,")
lines.append(" * warhead/rocket parts and the plain container items. Every entry is a {@code new Item()} or")
lines.append(" * {@code new ItemCustomLore()} in the original with only name, texture, creative tab, stack size,")
lines.append(" * rarity and (for the container family) {@code setContainerItem}; no right-click, fuel, fluid or")
lines.append(" * update behaviour. {@code ItemCustomLore} only stores tooltip text, so the port uses a plain")
lines.append(" * {@link Item} for it; see NOTES.md for the tooltip deviation.")
lines.append(" *")
lines.append(" * <p>Ids follow the original unlocalised names; each model points at the original texture, which")
lines.append(" * differs from the id for the few items the 1.7.10 source remapped ({@code ingot_weaponsteel} ->")
lines.append(" * {@code ingot_gunsteel}, etc.). Stack size, rarity and the vanilla {@code craftRemainder} keep the")
lines.append(" * original values.</p>")
lines.append(" *")
lines.append(" * <p>HbmPort does not call this class directly. {@code MissingItemsRegistration.register} chains")
lines.append(" * {@code MissingItems2Registration.register(modBus)} immediately after its own setup; when the")
lines.append(" * slices are merged, that call can move next to the other {@code register(modBus)} calls in HbmPort")
lines.append(" * and the {@code registered} guard keeps a double call harmless.</p>")
lines.append(" */")
lines.append("public final class MissingItems2Registration {")
lines.append("    /** Every added id, in registration order (container providers first). */")
lines.append("    public static final String[] ITEM_NAMES = {")
ids = [r["unloc"] for r in items]
for i in range(0, len(ids), 4):
    chunk = ids[i:i+4]
    lines.append("            " + ", ".join('"' + x + '"' for x in chunk) + ("," if i + 4 < len(ids) else ","))
lines.append("    };")
lines.append("    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);")
lines.append("    private static final Map<String, Def> DEFS = new LinkedHashMap<>();")
lines.append("    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();")
lines.append("    private static boolean registered;")
lines.append("")
lines.append("    static {")
lines.append("        define();")
lines.append("        for (Def def : DEFS.values()) ITEM_MAP.put(def.id, ITEMS.register(def.id, () -> create(def)));")
lines.append("    }")
lines.append("")
lines.append("    private MissingItems2Registration() { }")
lines.append("")
lines.append("    private static void define() {")
for r in items:
    call = 'def("' + r["unloc"] + '")'
    if r["tex"] != r["unloc"]:
        call += '.tex("' + r["tex"] + '")'
    if r["stack"] != 64:
        call += ".stack(" + str(r["stack"]) + ")"
    if r["rarity"]:
        call += ".rarity(" + rarity_java[r["rarity"]] + ")"
    if r.get("containerId"):
        call += '.craft("' + r["containerId"] + '")'
    lines.append("        " + call + ";")
lines.append("    }")
lines.append("")
lines.append("    private static Item create(Def def) {")
lines.append("        Item.Properties properties = new Item.Properties().stacksTo(def.stack);")
lines.append("        if (def.rarity != null) properties.rarity(def.rarity);")
lines.append("        if (def.container != null) properties.craftRemainder(resolveContainer(def.container));")
lines.append("        return new Item(properties);")
lines.append("    }")
lines.append("")
lines.append("    private static Item resolveContainer(String id) {")
lines.append("        if (id.indexOf(':') >= 0) return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));")
lines.append("        Item own = item(id);")
lines.append("        return own != null ? own : ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));")
lines.append("    }")
lines.append("")
lines.append("    private static Def def(String id) {")
lines.append("        Def def = new Def(id);")
lines.append("        DEFS.put(id, def);")
lines.append("        return def;")
lines.append("    }")
lines.append("")
lines.append("    /** Registers the slice on the mod bus. Safe to call more than once. */")
lines.append("    public static void register(IEventBus modBus) {")
lines.append("        if (registered) return;")
lines.append("        registered = true;")
lines.append("        ITEMS.register(modBus);")
lines.append("        modBus.addListener(MissingItems2Registration::addCreativeItems);")
lines.append("    }")
lines.append("")
lines.append("    public static Item item(String name) {")
lines.append("        RegistryObject<Item> item = ITEM_MAP.get(name);")
lines.append("        return item == null ? null : item.get();")
lines.append("    }")
lines.append("")
lines.append("    public static String texture(String name) {")
lines.append("        Def def = DEFS.get(name);")
lines.append("        return def == null ? null : def.texture;")
lines.append("    }")
lines.append("")
lines.append("    public static String container(String name) {")
lines.append("        Def def = DEFS.get(name);")
lines.append("        return def == null ? null : def.container;")
lines.append("    }")
lines.append("")
lines.append("    /** Everything this slice contributes to the creative screen. */")
lines.append("    public static List<Item> creativeItems() {")
lines.append("        List<Item> items = new ArrayList<>();")
lines.append("        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());")
lines.append("        return items;")
lines.append("    }")
lines.append("")
lines.append("    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {")
lines.append("        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);")
lines.append("    }")
lines.append("")
lines.append("    private static final class Def {")
lines.append("        private final String id;")
lines.append("        private String texture;")
lines.append("        private int stack = 64;")
lines.append("        private Rarity rarity;")
lines.append("        private String container;")
lines.append("")
lines.append("        private Def(String id) {")
lines.append("            this.id = id;")
lines.append("            this.texture = id;")
lines.append("        }")
lines.append("")
lines.append("        private Def tex(String value) {")
lines.append("            texture = value;")
lines.append("            return this;")
lines.append("        }")
lines.append("")
lines.append("        private Def stack(int value) {")
lines.append("            stack = value;")
lines.append("            return this;")
lines.append("        }")
lines.append("")
lines.append("        private Def rarity(Rarity value) {")
lines.append("            rarity = value;")
lines.append("            return this;")
lines.append("        }")
lines.append("")
lines.append("        private Def craft(String value) {")
lines.append("            container = value;")
lines.append("            return this;")
lines.append("        }")
lines.append("    }")
lines.append("}")
with open(os.path.join(JAVA, "MissingItems2Registration.java"), "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(lines) + "\n")

# family table dump for tests
with open(os.path.join(MERGE, "families.json"), "w", encoding="utf-8") as f:
    json.dump(sorted(fams.items()), f, indent=1)
print("items", len(items), "textures", len(copied), "families", len(fams))
print("total family count", sum(fams.values()))
