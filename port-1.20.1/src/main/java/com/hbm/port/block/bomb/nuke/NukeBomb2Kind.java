package com.hbm.port.block.bomb.nuke;

import com.hbm.port.config.HbmConfig;
import com.hbm.port.nuke.NukeConfig;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The second generation of {@code com.hbm.blocks.bomb} warheads: {@code nuke_custom},
 * {@code nuke_fleija}, {@code nuke_tsar}, {@code nuke_prototype}, {@code nuke_solinium},
 * {@code nuke_n2} and {@code nuke_fstbmb}, with the data their block, block entity, menu and screen
 * need.
 *
 * <p>Radii are the original {@code BombConfig} defaults carried over by {@link NukeConfig}: fleija
 * 50, solinium 150, n2 200, prototype 150, tsar 500 (or 175 when only the first stage is armed,
 * exactly like the original) and balefire 250. The custom nuke has no fixed radius; its levels and
 * caps live in {@link NukeCustomNuke}. Slot counts and stack limits are the original
 * {@code TileEntityNuke*} values. GUI sizes and slot coordinates are the original
 * {@code xSize}/{@code ySize} pairs and {@code ContainerNuke*} coordinates.</p>
 */
public enum NukeBomb2Kind {
    /** {@code nuke_custom}, {@code TileEntityNukeCustom}, {@code GUINukeCustom}: 27 slots, 176 x 222. */
    CUSTOM("nuke_custom", 27, 64, 176, 222, 6, 8, "gun_bomb_schematic", Detonation.CUSTOM),
    /** {@code nuke_fleija}, {@code TileEntityNukeFleija}, {@code GUINukeFleija}: 11 slots, 176 x 222. */
    FLEIJA("nuke_fleija", 11, 64, 176, 222, 6, 8, "fleija_schematic", Detonation.MK3_FLEIJA),
    /** {@code nuke_tsar}, {@code TileEntityNukeTsar}, {@code GUINukeTsar}: 6 slots, 256 x 233. */
    TSAR("nuke_tsar", 6, 1, 256, 233, 6, 48, "tsar_bomba_schematic", Detonation.TSAR),
    /** {@code nuke_prototype}, {@code TileEntityNukePrototype}, {@code GUINukePrototype}: 14 slots, 176 x 166. */
    PROTOTYPE("nuke_prototype", 14, 64, 176, 166, 6, 8, "gui_prototype", Detonation.MK3_FLEIJA),
    /** {@code nuke_solinium}, {@code TileEntityNukeSolinium}, {@code GUINukeSolinium}: 9 slots, 176 x 222. */
    SOLINIUM("nuke_solinium", 9, 64, 176, 222, 6, 8, "solinium_schematic", Detonation.MK3_SOLINIUM),
    /** {@code nuke_n2}, {@code TileEntityNukeN2}, {@code GUINukeN2}: 12 slots, 176 x 222. */
    N2("nuke_n2", 12, 64, 176, 222, 6, 8, "n2_schematic", Detonation.MK5_NO_RAD),
    /** {@code nuke_fstbmb}, {@code TileEntityNukeBalefire}, {@code GUINukeFstbmb}: 2 slots, 176 x 222. */
    BALEFIRE("nuke_fstbmb", 2, 64, 176, 222, 6, 8, "fstbmb_schematic", Detonation.BALEFIRE);

    /** The detonation path each block's original {@code explode()} used. */
    public enum Detonation { CUSTOM, MK3_FLEIJA, MK3_SOLINIUM, MK5, MK5_NO_RAD, TSAR, BALEFIRE }

    private static final int[][] CUSTOM_SLOTS = customSlots();
    private static final int[][] FLEIJA_SLOTS = {{8, 36}, {152, 36}, {44, 18}, {44, 36}, {44, 54},
            {80, 18}, {98, 18}, {80, 36}, {98, 36}, {80, 54}, {98, 54}};
    private static final int[][] TSAR_SLOTS = {{48, 101}, {66, 101}, {84, 101}, {102, 101},
            {55, 51}, {138, 101}};
    private static final int[][] PROTOTYPE_SLOTS = {{8, 35}, {26, 35}, {44, 26}, {44, 44},
            {62, 26}, {62, 44}, {80, 26}, {80, 44}, {98, 26}, {98, 44}, {116, 26}, {116, 44},
            {134, 35}, {152, 35}};
    private static final int[][] SOLINIUM_SLOTS = {{26, 18}, {53, 18}, {107, 18}, {134, 18},
            {80, 36}, {26, 54}, {53, 54}, {107, 54}, {134, 54}};
    private static final int[][] N2_SLOTS = {{98, 36}, {116, 36}, {134, 36}, {98, 54}, {116, 54},
            {134, 54}, {98, 72}, {116, 72}, {134, 72}, {98, 90}, {116, 90}, {134, 90}};
    private static final int[][] BALEFIRE_SLOTS = {{17, 36}, {53, 36}};

    private final String id;
    private final int slots;
    private final int stackLimit;
    private final int guiWidth;
    private final int guiHeight;
    private final int titleY;
    private final int inventoryX;
    private final String guiTexture;
    private final Detonation detonation;

    NukeBomb2Kind(String id, int slots, int stackLimit, int guiWidth, int guiHeight, int titleY,
            int inventoryX, String guiTexture, Detonation detonation) {
        this.id = id;
        this.slots = slots;
        this.stackLimit = stackLimit;
        this.guiWidth = guiWidth;
        this.guiHeight = guiHeight;
        this.titleY = titleY;
        this.inventoryX = inventoryX;
        this.guiTexture = guiTexture;
        this.detonation = detonation;
    }

    /** Original block / item registry path. */
    public String id() { return this.id; }
    /** Original {@code slots.length}. */
    public int slots() { return this.slots; }
    /** Original {@code getInventoryStackLimit()}: 1 only for the Tsar Bomba. */
    public int stackLimit() { return this.stackLimit; }
    /** Original {@code xSize}. */
    public int guiWidth() { return this.guiWidth; }
    /** Original {@code ySize}. */
    public int guiHeight() { return this.guiHeight; }
    /** Original title y coordinate. */
    public int titleY() { return this.titleY; }
    /** Left edge of the original player inventory block (48 for the Tsar Bomba, else 8). */
    public int inventoryX() { return this.inventoryX; }
    /** First player inventory row: {@code ySize - 82} for the 222 px GUIs. */
    public int inventoryY() { return this.guiHeight - 82; }
    /** Hotbar row, four pixels below the third inventory row. */
    public int hotbarY() { return this.inventoryY() + 58; }
    /** The original {@code I18n.format("container.inventory")} y coordinate. */
    public int inventoryTitleY() { return this.guiHeight - 94; }
    /** Original {@code getInventoryName()} translation key in the port's {@code container.hbm.*} form. */
    public String titleKey() { return "container.hbm." + this.id; }
    /** Original {@code desc.gui.nukeTsar.desc}; only the Tsar Bomba has a description panel. */
    public String descKey() { return "gui.hbm." + this.id + ".desc"; }
    public boolean hasDesc() { return this == TSAR; }

    /** The original GUI PNG, lowercased because 1.20.1 resource paths are case sensitive. */
    public ResourceLocation guiTexture() {
        return new ResourceLocation("hbm", "textures/gui/weapon/" + this.guiTexture + ".png");
    }

    /** Original slot table, {@code ContainerNuke*} order. */
    public int[][] slotTable() {
        return switch (this) {
            case CUSTOM -> CUSTOM_SLOTS;
            case FLEIJA -> FLEIJA_SLOTS;
            case TSAR -> TSAR_SLOTS;
            case PROTOTYPE -> PROTOTYPE_SLOTS;
            case SOLINIUM -> SOLINIUM_SLOTS;
            case N2 -> N2_SLOTS;
            case BALEFIRE -> BALEFIRE_SLOTS;
        };
    }

    /** The original {@code BombConfig} radius of the first-stage explosion, 0 for the custom bomb. */
    public int radius() {
        return switch (this) {
            case FLEIJA -> HbmConfig.fleijaRadius();
            case TSAR -> HbmConfig.manRadius();
            case PROTOTYPE -> HbmConfig.prototypeRadius();
            case SOLINIUM -> HbmConfig.soliniumRadius();
            case N2 -> HbmConfig.n2Radius();
            case BALEFIRE -> NukeCustomNuke.BALEFIRE_RADIUS;
            case CUSTOM -> 0;
        };
    }

    /**
     * Original placement metadata. The six {@code BlockContainer} bombs inherit the 1.7.10
     * {@code NukeGadget} table (0..3 -> metadata 5/3/4/2, one quarter turn away from vanilla);
     * {@code NukeBalefire} is a {@code BlockMachineBase} and uses the vanilla table (2/5/3/4).
     */
    public Direction facingForYaw(float yaw) {
        int i = Mth.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
        if (this == BALEFIRE) {
            return switch (i) {
                case 0 -> Direction.NORTH;
                case 1 -> Direction.EAST;
                case 2 -> Direction.SOUTH;
                default -> Direction.WEST;
            };
        }
        return switch (i) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    private static int[][] customSlots() {
        int[][] slots = new int[27][2];
        for (int i = 0; i < 27; i++) {
            slots[i][0] = 8 + (i % 9) * 18;
            slots[i][1] = 18 + (i / 9) * 18;
        }
        return slots;
    }
}
