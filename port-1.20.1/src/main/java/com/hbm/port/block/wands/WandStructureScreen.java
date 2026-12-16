package com.hbm.port.block.wands;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Port of {@code BlockWandStructure.GuiStructureSave} and {@code GuiStructureLoad}: name field
 * 300 x 20 at y 50, size fields 50 x 20 at y 100 (save mode only), and the SAVE button at y 150
 * / LOAD button at {@code height - 70}, both 300 x 20. Pressing the button sets the original
 * {@code save}/{@code load} flag and closes; closing without it sends name/sizes only.
 *
 * <p>Unportable part: the original load screen browsed the client {@code structures} directory
 * with a {@code GuiFileList} and saved/loaded 1.7.10 {@code NBTStructure} files there. The port
 * has no structure-file system (neither client-side picking nor server-side files), so the load
 * screen is the name field plus the LOAD button, and the server answers a save/load request with
 * {@code gui.hbm.clientgui1.wand_structure.unsupported} after the original name/dimension/volume
 * validation.</p>
 */
public final class WandStructureScreen extends Screen {
    private final BlockPos pos;
    private final boolean load;
    private final String initialName;
    private final int initialX;
    private final int initialY;
    private final int initialZ;
    private EditBox textName;
    private EditBox textSizeX;
    private EditBox textSizeY;
    private EditBox textSizeZ;
    private boolean perform;
    private boolean sent;

    private WandStructureScreen(BlockPos pos, boolean load, String name, int x, int y, int z) {
        super(Component.empty());
        this.pos = pos;
        this.load = load;
        this.initialName = name;
        this.initialX = x;
        this.initialY = y;
        this.initialZ = z;
    }

    /** Client entry point, called through {@code DistExecutor} from {@link WandStructureBlock}. */
    public static void open(Level level, BlockPos pos) {
        boolean load = level.getBlockState(pos).hasProperty(WandStructureBlock.LOAD)
                && level.getBlockState(pos).getValue(WandStructureBlock.LOAD);
        String name = "";
        int x = 1;
        int y = 1;
        int z = 1;
        if (level.getBlockEntity(pos) instanceof WandStructureEntity entity) {
            name = entity.name;
            x = entity.sizeX;
            y = entity.sizeY;
            z = entity.sizeZ;
        }
        Minecraft.getInstance().setScreen(new WandStructureScreen(pos, load, name, x, y, z));
    }

    @Override protected void init() {
        super.init();
        this.textName = this.field(this.width / 2 - 150, 50, 300, this.initialName);
        if (!this.load) {
            this.textSizeX = this.field(this.width / 2 - 150, 100, 50, "" + this.initialX);
            this.textSizeY = this.field(this.width / 2 - 100, 100, 50, "" + this.initialY);
            this.textSizeZ = this.field(this.width / 2 - 50, 100, 50, "" + this.initialZ);
        }
        int buttonY = this.load ? this.height - 70 : 150;
        Button action = Button.builder(Component.literal(this.load ? "LOAD" : "SAVE"), button -> {
            this.perform = true;
            this.minecraft.setScreen(null);
        }).bounds(this.width / 2 - 150, buttonY, 300, 20).build();
        this.addRenderableWidget(action);
    }

    private EditBox field(int x, int y, int width, String value) {
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.empty());
        box.setValue(value);
        return this.addRenderableWidget(box);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public void removed() {
        super.removed();
        if (this.sent) return;
        this.sent = true;
        CompoundTag data = new CompoundTag();
        data.putString("name", this.textName.getValue());
        if (!this.load) {
            putParsed(data, "sizeX", this.textSizeX.getValue(), this.initialX);
            putParsed(data, "sizeY", this.textSizeY.getValue(), this.initialY);
            putParsed(data, "sizeZ", this.textSizeZ.getValue(), this.initialZ);
        }
        if (this.perform) data.putBoolean(this.load ? "load" : "save", true);
        WandControlNetwork.sendToServer(this.pos, data);
    }

    private static void putParsed(CompoundTag tag, String key, String value, int fallback) {
        try {
            tag.putInt(key, Integer.parseInt(value));
        } catch (NumberFormatException ex) {
            tag.putInt(key, fallback);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
}
