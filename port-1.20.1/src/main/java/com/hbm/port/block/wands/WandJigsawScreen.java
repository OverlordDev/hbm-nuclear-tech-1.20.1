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
 * Port of {@code BlockWandJigsaw.GuiWandJigsaw}: the texture-less editor at the original
 * {@code width / 2} offsets (pool 300 x 20 at y 50, name/target 140 x 20 at y 100, priorities
 * 90 x 20 and the joint toggle at y 150). Closing the screen sends the full config tag, exactly
 * like the original {@code onGuiClosed}; unparsable priorities keep their previous values.
 */
public final class WandJigsawScreen extends Screen {
    private final BlockPos pos;
    private final WandJigsawEntity snapshot;
    private EditBox textPool;
    private EditBox textName;
    private EditBox textTarget;
    private EditBox textSelectionPriority;
    private EditBox textPlacementPriority;
    private Button jointToggle;
    private boolean rollable;
    private boolean sent;

    private WandJigsawScreen(BlockPos pos, WandJigsawEntity snapshot) {
        super(Component.empty());
        this.pos = pos;
        this.snapshot = snapshot;
        this.rollable = snapshot.isRollable;
    }

    /** Client entry point, called through {@code DistExecutor} from {@link WandJigsawBlock}. */
    public static void open(Level level, BlockPos pos) {
        WandJigsawEntity snapshot = new WandJigsawEntity(pos, level.getBlockState(pos));
        if (level.getBlockEntity(pos) instanceof WandJigsawEntity entity) copy(entity, snapshot);
        Minecraft.getInstance().setScreen(new WandJigsawScreen(pos, snapshot));
    }

    private static void copy(WandJigsawEntity from, WandJigsawEntity to) {
        to.selectionPriority = from.selectionPriority;
        to.placementPriority = from.placementPriority;
        to.pool = from.pool;
        to.name = from.name;
        to.target = from.target;
        to.replaceBlock = from.replaceBlock;
        to.replaceMeta = from.replaceMeta;
        to.isRollable = from.isRollable;
    }

    @Override protected void init() {
        super.init();
        this.textPool = this.field(this.width / 2 - 150, 50, 300, this.snapshot.pool);
        this.textName = this.field(this.width / 2 - 150, 100, 140, this.snapshot.name);
        this.textTarget = this.field(this.width / 2 + 10, 100, 140, this.snapshot.target);
        this.textSelectionPriority = this.field(this.width / 2 - 150, 150, 90, "" + this.snapshot.selectionPriority);
        this.textPlacementPriority = this.field(this.width / 2 - 40, 150, 90, "" + this.snapshot.placementPriority);
        this.jointToggle = Button.builder(Component.literal(this.rollable ? "Rollable" : "Aligned"), button -> {
            this.rollable = !this.rollable;
            button.setMessage(Component.literal(this.rollable ? "Rollable" : "Aligned"));
        }).bounds(this.width / 2 + 60, 150, 90, 20).build();
        this.addRenderableWidget(this.jointToggle);
    }

    private EditBox field(int x, int y, int width, String value) {
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.empty());
        box.setValue(value);
        return this.addRenderableWidget(box);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawString(this.font, "Target pool:", this.width / 2 - 150, 37, 0xA0A0A0, false);
        graphics.drawString(this.font, "Name:", this.width / 2 - 150, 87, 0xA0A0A0, false);
        graphics.drawString(this.font, "Target name:", this.width / 2 + 10, 87, 0xA0A0A0, false);
        graphics.drawString(this.font, "Selection priority:", this.width / 2 - 150, 137, 0xA0A0A0, false);
        graphics.drawString(this.font, "Placement priority:", this.width / 2 - 40, 137, 0xA0A0A0, false);
        graphics.drawString(this.font, "Joint type:", this.width / 2 + 60, 137, 0xA0A0A0, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public void removed() {
        super.removed();
        if (this.sent) return;
        this.sent = true;
        CompoundTag data = new CompoundTag();
        data.putString("block", WandUtil.blockId(this.snapshot.replaceBlock));
        data.putInt("meta", this.snapshot.replaceMeta);
        data.putString("pool", this.textPool.getValue());
        data.putString("name", this.textName.getValue());
        data.putString("target", this.textTarget.getValue());
        try {
            data.putInt("selection", Integer.parseInt(this.textSelectionPriority.getValue()));
        } catch (NumberFormatException ex) {
            data.putInt("selection", this.snapshot.selectionPriority);
        }
        try {
            data.putInt("placement", Integer.parseInt(this.textPlacementPriority.getValue()));
        } catch (NumberFormatException ex) {
            data.putInt("placement", this.snapshot.placementPriority);
        }
        data.putBoolean("roll", this.rollable);
        WandControlNetwork.sendToServer(this.pos, data);
    }

    @Override public boolean isPauseScreen() { return false; }
}
