package com.hbm.port.machine.bedrock;

import java.util.Locale;

/**
 * The {@code NTMMaterial} outputs of {@code ItemBedrockOreNew.BedrockOreType}, ported with the
 * original material ids, solid/molten colours and smelting behaviour from
 * {@code com.hbm.inventory.material.Mats}.
 *
 * <p>{@link #name} is the original {@code NTMMaterial.names[0]} (the value the 1.7.10 recipe
 * serialisers wrote and the {@code hbmmat.<name>} lang key derives from); {@link #tag} is the
 * port fragment item suffix, following the port's flattened material spellings
 * ({@code tantalium}, {@code lanthanium}).</p>
 */
public enum BedrockMaterial {
    IRON(2600, "Iron", "iron", 0xFFFFFF, 0x353535, 0xFFA259, true),
    COPPER(2900, "Copper", "copper", 0xFDCA88, 0x601E0D, 0xC18336, true),
    ILMENITE(2201, "Ilmenite", "ilmenite", 0x868686, 0x1F1F1F, 0x666666, false),
    BAUXITE(2902, "Bauxite", "bauxite", 0xF4BA30, 0xAA320A, 0xE2560F, false),
    CRYOLITE(2903, "Cryolite", "cryolite", 0xCBC2A4, 0x8B711F, 0x8B701A, false),
    CHLOROCALCITE(1701, "Chlorocalcite", "chlorocalcite", 0xF7E761, 0x475B46, 0xB8B963, false),
    LITHIUM(300, "Lithium", "lithium", 0xFFFFFF, 0x818181, 0xD6D6D6, true),
    SODIUM(1100, "Sodium", "sodium", 0xD3BF9E, 0x3A5A6B, 0x7E9493, true),
    TUNGSTEN(7400, "Tungsten", "tungsten", 0x868686, 0x000000, 0x977474, true),
    LEAD(8200, "Lead", "lead", 0xA6A6B2, 0x03030F, 0x646470, true),
    GOLD(7900, "Gold", "gold", 0xFFFF8B, 0xC26E00, 0xE8D754, true),
    BERYLLIUM(400, "Beryllium", "beryllium", 0xB2B2A6, 0x0F0F03, 0xAE9572, true),
    BISMUTH(8300, "Bismuth", "bismuth", 0xB200FF, 0xB200FF, 0xB200FF, true),
    TANTALIUM(7300, "Tantalum", "tantalium", 0xFFFFFF, 0x1D1D36, 0xA89B74, true),
    COBALT(2700, "Cobalt", "cobalt", 0xC2D1EE, 0x353554, 0x8F72AE, true),
    RAREEARTH(20000, "RareEarth", "rareeearth", 0xC1BDBD, 0x384646, 0x7B7F7F, false),
    BORON(500, "Boron", "boron", 0xBDC8D2, 0x29343E, 0xAD72AE, true),
    LANTHANIUM(5700, "Lanthanum", "lanthanium", 0xC8E0E0, 0x3B5353, 0xA1B9B9, true),
    NIOBIUM(4100, "Niobium", "niobium", 0xB76EC9, 0x2F2D42, 0xD576B1, true),
    NEODYMIUM(6000, "Neodymium", "neodymium", 0xE6E6B6, 0x1C1C00, 0x8F8F5F, true),
    STRONTIUM(3800, "Strontium", "strontium", 0xF1E8BA, 0x271E00, 0xCAC193, true),
    ZIRCONIUM(4000, "Zirconium", "zirconium", 0xE3DCBE, 0x3E3719, 0xADA688, true),
    URANIUM(9200, "Uranium", "uranium", 0xC1C7BD, 0x2B3227, 0x9AA196, true),
    THORIUM(9032, "Thorium232", "thorium", 0xBF825F, 0x1C0000, 0xBF825F, true),
    RADIUM(8826, "Radium226", "radium", 0xFCFCFC, 0xADBFBA, 0xE9FAF6, true),
    POLONIUM(8410, "Polonium210", "polonium", 0x968779, 0x3D1509, 0x715E4A, true),
    TECHNETIUM(4399, "Technetium99", "technetium", 0xFAFFFF, 0x576C6C, 0xCADFDF, true),
    U238(9238, "Uranium238", "u238", 0xC1C7BD, 0x2B3227, 0x9AA196, true),
    COAL(600, "Coal", "coal", 0x363636, 0x030303, 0x404040, false),
    SULFUR(1600, "Sulfur", "sulfur", 0xFCEE80, 0xBDA022, 0xF1DF68, false),
    LIGNITE(601, "Lignite", "lignite", 0x542D0F, 0x261508, 0x472913, false),
    KNO(700, "Saltpeter", "kno", 0xD4D4D4, 0x969696, 0xC9C9C9, false),
    FLUORITE(900, "Fluorite", "fluorite", 0xFFFFFF, 0xB0A192, 0xE1DBD4, false),
    PHOSPHORUS(1500, "RedPhosphorus", "phosphorus", 0xCB0213, 0x600006, 0xBA0615, false),
    SILICON(1400, "Silicon", "silicon", 0xD1D7DF, 0x1A1A3D, 0x878B9E, true),
    REDSTONE(1, "Redstone", "redstone", 0xE3260C, 0x700E06, 0xFF1000, true),
    CINNABAR(8001, "Cinnabar", "cinnabar", 0xD87070, 0x993030, 0xBF4E4E, false),
    SODALITE(1101, "Sodalite", "sodalite", 0xDCE5F6, 0x4927B4, 0x96A7E6, false),
    ASBESTOS(1401, "Asbestos", "asbestos", 0xD8D9CF, 0x616258, 0xB0B3A8, true),
    DIAMOND(1430, "Diamond", "diamond", 0xFFFFFF, 0x1B7B6B, 0x8CF4E2, false),
    EMERALD(401, "Emerald", "emerald", 0xBAFFD4, 0x003900, 0x17DD62, false),
    BORAX(501, "Borax", "borax", 0xFFFFFF, 0x946E23, 0xFFECC6, true),
    MOLYSITE(1702, "Molysite", "molysite", 0xF9E97B, 0x216E00, 0xD0D264, false);

    public final int id;
    public final String name;
    public final String tag;
    public final int light;
    public final int dark;
    public final int molten;
    public final boolean smeltable;

    BedrockMaterial(int id, String name, String tag, int light, int dark, int molten, boolean smeltable) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.light = light;
        this.dark = dark;
        this.molten = molten;
        this.smeltable = smeltable;
    }

    /** {@code NTMMaterial.getUnlocalizedName()}. */
    public String translationKey() {
        return "hbmmat." + this.name.toLowerCase(Locale.US);
    }

    /** Port fragment item id, following the flattened {@code bedrock_ore_fragment_<tag>} naming. */
    public String fragmentId() {
        return "bedrock_ore_fragment_" + this.tag;
    }
}
