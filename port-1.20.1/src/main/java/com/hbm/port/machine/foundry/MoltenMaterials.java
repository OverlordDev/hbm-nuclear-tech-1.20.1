package com.hbm.port.machine.foundry;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Registry of the original {@code Mats} materials used by the crucible recipes, with the original
 * ids and colours. Item inputs are resolved through the same information the 1.7.10 ore dictionary
 * provided: the {@code forge:<shape>/<material>} item tags, plus the few fixed {@code MatDistribution}
 * entries whose tags do not exist (coal, charcoal, flux powder, slag ingot).
 *
 * <p>Only the materials referenced by {@code CrucibleRecipes} are defined, plus the smeltable
 * bedrock-ore outputs {@code ItemBedrockOreNew.toFluid} produces (bedrock1 slice). No metal is
 * invented.</p>
 */
public final class MoltenMaterials {
    private static final Map<Integer, MoltenMaterial> BY_ID = new LinkedHashMap<>();
    private static final Map<String, MoltenMaterial> BY_NAME = new LinkedHashMap<>();
    private static final Map<String, MoltenMaterial> BY_TAG_NAME = new LinkedHashMap<>();
    private static final List<MoltenMaterial> ORDERED = new ArrayList<>();

    public static final MoltenMaterial STONE = smeltable(0, "Stone", "stone", 0x7F7F7F, 0x353535, 0x4D2F23);
    public static final MoltenMaterial REDSTONE = smeltable(1, "Redstone", "redstone", 0xE3260C, 0x700E06, 0xFF1000);
    public static final MoltenMaterial OBSIDIAN = smeltable(2, "Obsidian", "obsidian", 0x3D234D, 0x3D234D, 0x3D234D);
    public static final MoltenMaterial CARBON = additive(699, "Carbon", "carbon", 0x363636, 0x030303, 0x404040);
    public static final MoltenMaterial COAL = nonSmeltable(600, "Coal", "coal", 0x363636, 0x030303, 0x404040)
            .conversion(CARBON, 2, 1);
    public static final MoltenMaterial IRON = smeltable(2600, "Iron", "iron", 0xFFFFFF, 0x353535, 0xFFA259);
    public static final MoltenMaterial HEMATITE = additive(2601, "Hematite", "hematite", 0xDFB7AE, 0x5F372E, 0x6E463D);
    public static final MoltenMaterial MALACHITE = additive(2901, "Malachite", "malachite", 0xA2F0C8, 0x227048, 0x61AF87);
    public static final MoltenMaterial COPPER = smeltable(2900, "Copper", "copper", 0xFDCA88, 0x601E0D, 0xC18336);
    public static final MoltenMaterial TUNGSTEN = smeltable(7400, "Tungsten", "tungsten", 0x868686, 0x000000, 0x977474);
    public static final MoltenMaterial COBALT = smeltable(2700, "Cobalt", "cobalt", 0xC2D1EE, 0x353554, 0x8F72AE);
    public static final MoltenMaterial BISMUTH = smeltable(8300, "Bismuth", "bismuth", 0xB200FF, 0xB200FF, 0xB200FF);
    public static final MoltenMaterial ARSENIC = smeltable(3300, "Arsenic", "arsenic", 0x6CBABA, 0x242525, 0x558080);
    public static final MoltenMaterial CADMIUM = smeltable(4800, "Cadmium", "cadmium", 0xFFFADE, 0x350000, 0xA85600);
    public static final MoltenMaterial TECHNETIUM = smeltable(4399, "Technetium99", "technetium", 0xFAFFFF, 0x576C6C, 0xCADFDF);
    public static final MoltenMaterial U238 = smeltable(9238, "Uranium238", "u238", 0xC1C7BD, 0x2B3227, 0x9AA196);
    public static final MoltenMaterial STEEL = smeltable(30, "Steel", "steel", 0xAFAFAF, 0x0F0F0F, 0x4A4A4A);
    public static final MoltenMaterial MINGRADE = smeltable(31, "Mingrade", "mingrade", 0xFFBA7D, 0xAF1700, 0xE44C0F);
    public static final MoltenMaterial DURA = smeltable(33, "DuraSteel", "durasteel", 0x82A59C, 0x06281E, 0x42665C);
    public static final MoltenMaterial FERRO = smeltable(37, "Ferrouranium", "ferrouranium", 0xB7B7C9, 0x101022, 0x6B6B8B);
    public static final MoltenMaterial TCALLOY = smeltable(36, "TcAlloy", "tcalloy", 0xD4D6D6, 0x323D3D, 0x9CA6A6);
    public static final MoltenMaterial CDALLOY = smeltable(43, "CdAlloy", "cdalloy", 0xF7DF8F, 0x604308, 0xFBD368);
    public static final MoltenMaterial BBRONZE = smeltable(46, "BismuthBronze", "bismuthbronze", 0xE19A69, 0x485353, 0x987D65);
    public static final MoltenMaterial ABRONZE = smeltable(47, "ArsenicBronze", "arsenicbronze", 0xDB9462, 0x203331, 0x77644D);
    public static final MoltenMaterial BSCCO = smeltable(48, "BSCCO", "bscco", 0x767BF1, 0x000000, 0x5E62C0);
    public static final MoltenMaterial MAGTUNG = smeltable(38, "MagnetizedTungsten", "magnetizedtungsten", 0x22A2A2, 0x0F0F0F, 0x22A2A2);
    public static final MoltenMaterial CMB = smeltable(39, "CMBSteel", "cmbsteel", 0x6F6FB4, 0x000011, 0x6F6FB4);
    public static final MoltenMaterial FLUX = additive(40, "Flux", "flux", 0xF1E0BB, 0x6F6256, 0xDECCAD);
    public static final MoltenMaterial SLAG = smeltable(41, "Slag", "slag", 0x554940, 0x34281F, 0x6C6562);
    public static final MoltenMaterial MUD = smeltable(44, "WatzMud", "watzmud", 0xBCB5A9, 0x481213, 0x96783B);
    public static final MoltenMaterial SCHRABIDIUM = smeltable(12626, "Schrabidium", "schrabidium", 0x32FFFF, 0x005C5C, 0x32FFFF);
    public static final MoltenMaterial STRONTIUM = smeltable(3800, "Strontium", "strontium", 0xF1E8BA, 0x271E00, 0xCAC193);
    public static final MoltenMaterial CALCIUM = smeltable(2000, "Calcium", "calcium", 0xCFCFA6, 0x747F6E, 0xB7B784);
    // Bedrock-ore outputs (ItemBedrockOreNew.toFluid), original Mats ids/colours/behaviour.
    public static final MoltenMaterial GOLD = smeltable(7900, "Gold", "gold", 0xFFFF8B, 0xC26E00, 0xE8D754);
    public static final MoltenMaterial LEAD = smeltable(8200, "Lead", "lead", 0xA6A6B2, 0x03030F, 0x646470);
    public static final MoltenMaterial BERYLLIUM = smeltable(400, "Beryllium", "beryllium", 0xB2B2A6, 0x0F0F03, 0xAE9572);
    public static final MoltenMaterial TANTALUM = smeltable(7300, "Tantalum", "tantalum", 0xFFFFFF, 0x1D1D36, 0xA89B74);
    public static final MoltenMaterial BORON = smeltable(500, "Boron", "boron", 0xBDC8D2, 0x29343E, 0xAD72AE);
    public static final MoltenMaterial BORAX = smeltable(501, "Borax", "borax", 0xFFFFFF, 0x946E23, 0xFFECC6);
    public static final MoltenMaterial LANTHANUM = smeltable(5700, "Lanthanum", "lanthanium", 0xC8E0E0, 0x3B5353, 0xA1B9B9);
    public static final MoltenMaterial NIOBIUM = smeltable(4100, "Niobium", "niobium", 0xB76EC9, 0x2F2D42, 0xD576B1);
    public static final MoltenMaterial NEODYMIUM = smeltable(6000, "Neodymium", "neodymium", 0xE6E6B6, 0x1C1C00, 0x8F8F5F);
    public static final MoltenMaterial ZIRCONIUM = smeltable(4000, "Zirconium", "zirconium", 0xE3DCBE, 0x3E3719, 0xADA688);
    public static final MoltenMaterial URANIUM = smeltable(9200, "Uranium", "uranium", 0xC1C7BD, 0x2B3227, 0x9AA196);
    public static final MoltenMaterial THORIUM232 = smeltable(9032, "Thorium232", "thorium", 0xBF825F, 0x1C0000, 0xBF825F);
    public static final MoltenMaterial RADIUM226 = smeltable(8826, "Radium226", "radium", 0xFCFCFC, 0xADBFBA, 0xE9FAF6);
    public static final MoltenMaterial POLONIUM210 = smeltable(8410, "Polonium210", "polonium", 0x968779, 0x3D1509, 0x715E4A);
    public static final MoltenMaterial LITHIUM = smeltable(300, "Lithium", "lithium", 0xFFFFFF, 0x818181, 0xD6D6D6);
    public static final MoltenMaterial SODIUM = smeltable(1100, "Sodium", "sodium", 0xD3BF9E, 0x3A5A6B, 0x7E9493);
    public static final MoltenMaterial SILICON = smeltable(1400, "Silicon", "silicon", 0xD1D7DF, 0x1A1A3D, 0x878B9E);
    public static final MoltenMaterial ASBESTOS = smeltable(1401, "Asbestos", "asbestos", 0xD8D9CF, 0x616258, 0xB0B3A8);
    // Electrolyser crystal outputs (ElectrolyserMetalRecipes crystal entries, bedrock2 slice):
    // original Mats ids/colours; "Aluminum" is the original names[0] spelling (DictFrame AL).
    public static final MoltenMaterial TITANIUM = smeltable(2200, "Titanium", "titanium", 0xF7F3F2, 0x4F4C4B, 0xA99E79);
    public static final MoltenMaterial PLUTONIUM = smeltable(9400, "Plutonium", "plutonium", 0x9AA3A0, 0x111A17, 0x78817E);
    public static final MoltenMaterial ALUMINIUM = smeltable(1300, "Aluminum", "aluminum", 0xFFFFFF, 0x344550, 0xD0B8EB);

    private MoltenMaterials() { }

    public static List<MoltenMaterial> ordered() { return List.copyOf(ORDERED); }
    public static MoltenMaterial byId(int id) { return BY_ID.get(id); }
    public static MoltenMaterial byName(String name) { return BY_NAME.get(name); }

    private static MoltenMaterial smeltable(int id, String name, String tag, int light, int dark, int molten) {
        return material(id, name, tag, light, dark, molten).behavior(MoltenMaterial.SmeltingBehavior.SMELTABLE);
    }

    private static MoltenMaterial additive(int id, String name, String tag, int light, int dark, int molten) {
        return material(id, name, tag, light, dark, molten).behavior(MoltenMaterial.SmeltingBehavior.ADDITIVE);
    }

    private static MoltenMaterial nonSmeltable(int id, String name, String tag, int light, int dark, int molten) {
        return material(id, name, tag, light, dark, molten);
    }

    private static MoltenMaterial material(int id, String name, String tag, int light, int dark, int molten) {
        MoltenMaterial material = new MoltenMaterial(id, name, tag.toLowerCase(Locale.US), light, dark, molten);
        BY_ID.put(id, material);
        BY_NAME.put(name, material);
        BY_TAG_NAME.put(material.tagName(), material);
        ORDERED.add(material);
        return material;
    }

    /**
     * {@code Mats.getMaterialsFromItem}: the fixed distribution entries first, then the shape tags.
     * The amounts are in quanta, exactly as the original ore-dictionary conversion produced them.
     */
    public static List<MoltenStack> getMaterials(ItemStack stack) {
        List<MoltenStack> list = new ArrayList<>();
        if (stack.isEmpty()) return list;

        if (stack.is(FoundryRegistration.SCRAPS)) {
            MoltenStack scrap = ItemScraps.getMats(stack);
            if (scrap != null) list.add(scrap);
            return list;
        }
        if (stack.is(Items.COAL)) { list.add(new MoltenStack(COAL, MoltenShapes.INGOT.q(1))); return list; }
        if (stack.is(Items.CHARCOAL)) { list.add(new MoltenStack(CARBON, MoltenShapes.NUGGET.q(3))); return list; }
        if (stack.is(HbmPort.POWDER_FLUX.get())) { list.add(new MoltenStack(FLUX, MoltenShapes.INGOT.q(1))); return list; }
        if (stack.is(HbmPort.INGOT_SLAG.get())) { list.add(new MoltenStack(SLAG, MoltenShapes.INGOT.q(1))); return list; }

        stack.getTags().forEach(tag -> {
            MoltenStack entry = fromTag(tag);
            if (entry != null) list.add(entry);
        });
        return list;
    }

    private static MoltenStack fromTag(TagKey<Item> tag) {
        ResourceLocation location = tag.location();
        if (!location.getNamespace().equals("forge")) return null;
        String path = location.getPath();

        if (path.startsWith("plates/cast_")) return fromTag(path.substring("plates/cast_".length()), MoltenShapes.CASTPLATE);
        if (path.startsWith("wires/fine/")) return fromTag(path.substring("wires/fine/".length()), MoltenShapes.WIRE);
        if (path.startsWith("wires/dense/")) return fromTag(path.substring("wires/dense/".length()), MoltenShapes.DENSEWIRE);
        if (path.startsWith("storage_blocks/")) return fromTag(path.substring("storage_blocks/".length()), MoltenShapes.BLOCK);
        if (path.startsWith("ingots/")) return fromTag(path.substring("ingots/".length()), MoltenShapes.INGOT);
        if (path.startsWith("nuggets/")) return fromTag(path.substring("nuggets/".length()), MoltenShapes.NUGGET);
        if (path.startsWith("billets/")) return fromTag(path.substring("billets/".length()), MoltenShapes.BILLET);
        if (path.startsWith("dusts/")) return fromTag(path.substring("dusts/".length()), MoltenShapes.DUST);
        if (path.startsWith("plates/")) return fromTag(path.substring("plates/".length()), MoltenShapes.PLATE);
        if (path.startsWith("gems/")) return fromTag(path.substring("gems/".length()), MoltenShapes.GEM);
        if (path.startsWith("shells/")) return fromTag(path.substring("shells/".length()), MoltenShapes.SHELL);
        return null;
    }

    private static MoltenStack fromTag(String name, MoltenShapes shape) {
        MoltenMaterial material = BY_TAG_NAME.get(name);
        return material == null ? null : new MoltenStack(material, shape.q(1));
    }

    /** {@code Mats.getSmeltingMaterialsFromItem}: apply the material's conversion into its molten form. */
    public static List<MoltenStack> getSmeltingMaterials(ItemStack stack) {
        List<MoltenStack> smelting = new ArrayList<>();
        for (MoltenStack entry : getMaterials(stack)) {
            MoltenMaterial target = entry.material.smeltsInto();
            int amount = entry.amount * entry.material.convOut() / entry.material.convIn();
            smelting.add(new MoltenStack(target, amount));
        }
        return smelting;
    }

    /** Item produced by a casting mold, resolved through the same shape tag the original ore dict used. */
    public static ItemStack castOutput(MoltenShapes shape, MoltenMaterial material, int count) {
        String path = shape.tagPath(material);
        if (path == null) return ItemStack.EMPTY;
        var tags = ForgeRegistries.ITEMS.tags();
        if (tags == null) return ItemStack.EMPTY;
        Iterable<Item> values = tags.getTag(ItemTags.create(new ResourceLocation("forge", path)));
        Item fallback = null;
        for (Item item : values) {
            if (fallback == null) fallback = item;
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (key.getNamespace().equals(HbmPort.MOD_ID) && !key.getPath().contains("fragment")) {
                ItemStack stack = new ItemStack(item, count);
                return stack;
            }
        }
        return fallback == null ? ItemStack.EMPTY : new ItemStack(fallback, count);
    }
}
