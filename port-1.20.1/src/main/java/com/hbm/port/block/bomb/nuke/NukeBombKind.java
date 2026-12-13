package com.hbm.port.block.bomb.nuke;

import com.hbm.port.nuke.NukeConfig;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The four first-generation fission bombs of {@code com.hbm.blocks.bomb} together with the data
 * their block, block entity, menu and screen need.
 *
 * <p>Radii are the original {@code BombConfig} defaults, carried over by
 * {@link NukeConfig}: gadget 150, boy 120, man 175, mike 250. Slot counts are the original
 * {@code TileEntityNuke*} arrays (6 / 5 / 6 / 8); the stack limits are the original
 * {@code getInventoryStackLimit()} values (1, except Little Boy which returns 64). GUI sizes are
 * the original {@code xSize = 176} / {@code ySize} pairs and the component ghost overlays are
 * drawn from the original 256 x 256 schematic textures.</p>
 */
public enum NukeBombKind {
    /** {@code nuke_gadget}, {@code TileEntityNukeGadget}, {@code GUINukeGadget}. */
    GADGET("nuke_gadget", 6, 1, NukeConfig.GADGET_RADIUS, 166, 6, "gadget_schematic", false),
    /** {@code nuke_boy}, {@code TileEntityNukeBoy}, {@code GUINukeBoy}. */
    BOY("nuke_boy", 5, 64, NukeConfig.BOY_RADIUS, 222, 6, "lil_boy_schematic", true),
    /** {@code nuke_man}, {@code TileEntityNukeMan}, {@code GUINukeMan}. */
    MAN("nuke_man", 6, 1, NukeConfig.MAN_RADIUS, 166, 6, "fat_man_schematic", false),
    /** {@code nuke_mike}, {@code TileEntityNukeMike}, {@code GUINukeMike}. */
    MIKE("nuke_mike", 8, 1, NukeConfig.MIKE_RADIUS, 217, 4, "ivy_mike_schematic", false);

    private final String id;
    private final int slots;
    private final int stackLimit;
    private final int radius;
    private final int guiHeight;
    private final int titleY;
    private final String guiTexture;
    private final boolean boyCloud;

    NukeBombKind(String id, int slots, int stackLimit, int radius, int guiHeight, int titleY,
            String guiTexture, boolean boyCloud) {
        this.id = id;
        this.slots = slots;
        this.stackLimit = stackLimit;
        this.radius = radius;
        this.guiHeight = guiHeight;
        this.titleY = titleY;
        this.guiTexture = guiTexture;
        this.boyCloud = boyCloud;
    }

    /** Original block / item registry path. */
    public String id() { return this.id; }
    /** Original {@code slots.length}. */
    public int slots() { return this.slots; }
    /** Original {@code getInventoryStackLimit()}. */
    public int stackLimit() { return this.stackLimit; }
    /** Original {@code BombConfig.*Radius} default. */
    public int radius() { return this.radius; }
    /** Original {@code ySize}. */
    public int guiHeight() { return this.guiHeight; }
    /** Original title y (6 for three of them, 4 for Ivy Mike). */
    public int titleY() { return this.titleY; }
    /** Original 1.7.10 {@code getInventoryName()} translation key, ported to the {@code hbm.} form. */
    public String titleKey() { return "container.hbm." + this.id; }
    /** Original {@code desc.gui.nuke*.desc} key, ported to the {@code hbm.} form. */
    public String descKey() { return "gui.hbm." + this.id + ".desc"; }

    /** The original GUI PNG, lowercased because 1.20.1 resource paths are case sensitive. */
    public ResourceLocation guiTexture() {
        return new ResourceLocation("hbm", "textures/gui/weapon/" + this.guiTexture + ".png");
    }

    /**
     * The original Little Boy spawned the cloud as a bare {@code EntityNukeTorex} with data watcher
     * 10 set to 1.5 and y + 1; the other three used {@code statFacStandard}.
     */
    public boolean boyCloud() { return this.boyCloud; }

    /** Horizontal placement facing, reproducing the original {@code onBlockPlacedBy} meta table. */
    public static Direction facingForYaw(float yaw) {
        int i = Mth.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
        return switch (i) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }
}
