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
 * Port of {@code BlockWandTandem.GuiWandTandem}: pool field 300 x 20 at y 50, target field
 * 140 x 20 at y 100 and the joint toggle at y 150. Closing sends pool/target/roll (plus the
 * snapshot's replace block, armed flag and structure name, which the original carried through
 * {@code writeToNBT}).
 */
public final class WandTandemScreen extends Screen {
    private final BlockPos pos;
    private final WandTandemEntity snapshot;
    private EditBox textPool;
    private EditBox textTarget;
    private boolean rollable;
    private boolean sent;

    private WandTandemScreen(BlockPos pos, WandTandemEntity snapshot) {
        super(Component.empty());
        this.pos = pos;
        this.snapshot = snapshot;
        this.rollable = snapshot.isRollable;
    }

    /** Client entry point, called through {@code DistExecutor} from {@link WandTandemBlock}. */
    public static void open(Level level, BlockPos pos) {
        WandTandemEntity snapshot = new WandTandemEntity(pos, level.getBlockState(pos));
        if (level.getBlockEntity(pos) instanceof WandTandemEntity entity) copy(entity, snapshot);
        Minecraft.getInstance().setScreen(new WandTandemScreen(pos, snapshot));
    }

    private static void copy(WandTandemEntity from, WandTandemEntity to) {
        to.pool = from.pool;
        to.target = from.target;
        to.replaceBlock = from.replaceBlock;
        to.replaceMeta = from.replaceMeta;
        to.isRollable = from.isRollable;
        to.isArmed = from.isArmed;
        to.structureName = from.structureName;
    }

    @Override protected void init() {
        super.init();
        this.textPool = this.field(this.width / 2 - 150, 50, 300, this.snapshot.pool);
        this.textTarget = this.field(this.width / 2 + 10, 100, 140, this.snapshot.target);
        Button joint = Button.builder(Component.literal(this.rollable ? "Rollable" : "Aligned"), button -> {
            this.rollable = !this.rollable;
            button.setMessage(Component.literal(this.rollable ? "Rollable" : "Aligned"));
        }).bounds(this.width / 2 + 60, 150, 90, 20).build();
        this.addRenderableWidget(joint);
    }

    private EditBox field(int x, int y, int width, String value) {
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.empty());
        box.setValue(value);
        return this.addRenderableWidget(box);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawString(this.font, "Target pool:", this.width / 2 - 150, 37, 0xA0A0A0, false);
        graphics.drawString(this.font, "Target name:", this.width / 2 + 10, 87, 0xA0A0A0, false);
        graphics.drawString(this.font, "Joint type:", this.width / 2 + 60, 137, 0xA0A0A0, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public void removed() {
        super.removed();
        if (this.sent) return;
        this.sent = true;
        CompoundTag data = new CompoundTag();
        if (this.snapshot.isArmed) {
            data.putBoolean("isArmed", true);
            data.putString("structure", this.snapshot.structureName);
        }
        data.putString("pool", this.textPool.getValue());
        data.putString("target", this.textTarget.getValue());
        data.putString("block", WandUtil.blockId(this.snapshot.replaceBlock));
        data.putInt("meta", this.snapshot.replaceMeta);
        data.putBoolean("roll", this.rollable);
        WandControlNetwork.sendToServer(this.pos, data);
    }

    @Override public boolean isPauseScreen() { return false; }
}
