package com.hbm.port.block.signals;

import com.hbm.port.HbmPort;
import com.hbm.port.block.signals.SignalsRegistration.Kind;
import com.hbm.port.machine.rbmk.RbmkTerminalEntity;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RadioScreen extends AbstractContainerScreen<RadioMenu> {
    private final Map<String, EditBox> fields = new LinkedHashMap<>();
    private final ResourceLocation texture;
    private final Kind kind;
    private final CompoundTag draft;
    private final boolean counter, basic;

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(SignalsRegistration.MENU.get(), RadioScreen::new));
    }

    RadioScreen(RadioMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        kind = menu.radio.kind;
        draft = menu.radio.saveWithoutMetadata();
        counter = kind == Kind.COUNTER;
        basic = kind == Kind.SENDER || kind == Kind.RECEIVER;
        String name = kind == Kind.LOGIC ? "logic_receiver" : kind.name().toLowerCase(Locale.ROOT);
        texture = new ResourceLocation(HbmPort.MOD_ID, "textures/gui/machine/gui_rtty_" + name + ".png");
    }

    @Override protected void init() {
        imageWidth = counter ? 218 : 256;
        imageHeight = counter ? 238 : kind == Kind.RELAY ? 78 : kind == Kind.CONTROLLER || basic && !draft.getBoolean("m") ? 42 : 204;
        super.init();
        fields.clear();
        if (counter) {
            for (int i = 0; i < 3; i++) field("c" + i, 29, 21 + 44 * i, 86, 10);
        } else if (kind == Kind.READER) {
            for (int i = 0; i < 8; i++) {
                field("c" + i, 29, 57 + 18 * i, 64, 15);
                field("n" + i, 123, 57 + 18 * i, 118, 25);
            }
        } else {
            field("c", 29, 21, 82, 15);
            if (kind == Kind.RELAY) field("e", 11, 57, 212, 100);
            if (kind == Kind.LOGIC || basic && imageHeight == 204) {
                for (int i = 0; i < 16; i++) field("m" + i, (kind == Kind.RECEIVER ? 11 : 29) + 130 * (i / 8),
                        57 + 18 * (i % 8), basic ? 82 : 46, basic ? 32 : 15);
            }
        }
    }

    private void field(String key, int x, int y, int width, int length) {
        EditBox box = new EditBox(font, leftPos + x, topPos + y, width, 14, Component.literal(key));
        box.setBordered(false);
        box.setTextColor(0x00ff00);
        box.setMaxLength(length);
        box.setValue(draft.getString(key));
        box.setResponder(value -> draft.putString(key, value));
        fields.put(key, addRenderableWidget(box));
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        if (basic && imageHeight == 42) {
            g.blit(texture, leftPos, topPos, 0, 0, 256, 35);
            g.blit(texture, leftPos, topPos + 35, 0, 197, 256, 7);
        } else g.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (draft.getBoolean("p")) {
            if (counter) icon(g, 193, 8, 218, 0);
            else icon(g, 173, 17, 0, basic || kind == Kind.LOGIC ? 222 : imageHeight);
        }
        if (draft.getBoolean(kind == Kind.LOGIC ? "d" : "m")) {
            if (kind == Kind.RELAY) icon(g, 137, 17, 18, 78);
            else icon(g, 137, 17, 0, 204);
        }
        if (kind == Kind.LOGIC) for (int i = 0; i < 16; i++) {
            int op = draft.getInt("c" + i);
            boolean empty = draft.getString("m" + i).isEmpty();
            if (!empty || op != 0) icon(g, 7 + 130 * (i / 8), 53 + 18 * (i % 8), 18 + 18 * op, empty ? 222 : 204);
            if (!empty) g.blit(texture, leftPos + 85 + 130 * (i / 8), topPos + 57 + 18 * (i % 8), 198, 204, 14, 10);
        }
    }

    private void icon(GuiGraphics g, int x, int y, int u, int v) { g.blit(texture, leftPos + x, topPos + y, u, v, 18, 18); }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, title, (counter ? 92 : 128) - font.width(title) / 2, 6, 4210752, false);
        if (counter) g.drawString(font, playerInventoryTitle, 16, 144, 4210752, false);
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g);
        super.render(g, x, y, partial);
        renderTooltip(g, x, y);
        Component hint = null;
        if (pollHit(x, y)) hint = Component.translatable(draft.getBoolean("p")
                ? "gui.hbm.clientgui1.rtty.polling" : "gui.hbm.clientgui1.rtty.state_change");
        if (saveHit(x, y)) hint = Component.translatable("gui.hbm.clientgui1.rtty.apply");
        if (modeHit(x, y)) {
            if (basic) hint = Component.translatable(draft.getBoolean("m")
                    ? "gui.hbm.clientgui1.rtty.custom_mapping" : "gui.hbm.clientgui1.rtty.redstone_passthrough");
            else if (kind == Kind.LOGIC) hint = Component.translatable(draft.getBoolean("d")
                    ? "gui.hbm.clientgui1.rtty.descending_order" : "gui.hbm.clientgui1.rtty.ascending_order");
            else hint = Component.translatable(draft.getBoolean("m")
                    ? "gui.hbm.clientgui1.rtty.concatenate" : "gui.hbm.clientgui1.rtty.calculate");
        }
        if (kind == Kind.READER && isHovering(29, 17, 18, 18, x, y)) hint = Component.translatable("gui.hbm.clientgui1.rtty.readable_values");
        if (kind == Kind.CONTROLLER && isHovering(137, 17, 18, 18, x, y)) {
            var base = menu.radio.getBlockPos().relative(menu.radio.getBlockState().getValue(RadioTorch.FACE).getOpposite());
            hint = Component.translatable(menu.radio.getLevel().getBlockEntity(base) instanceof RbmkTerminalEntity
                    ? "gui.hbm.clientgui1.rtty.controller_terminal" : "gui.hbm.clientgui1.rtty.controller_rods");
        }
        if (kind == Kind.LOGIC) for (int i = 0; i < 16; i++) {
            if (isHovering(7 + 130 * (i / 8), 53 + 18 * (i % 8), 18, 18, x, y)) {
                hint = Component.translatable("desc.gui.rttyLogic.cond" + draft.getInt("c" + i));
            }
        }
        if (counter && hoveredSlot != null && hoveredSlot.index < 3 && hoveredSlot.hasItem()) {
            hint = Component.translatable("gui.hbm.clientgui1.rtty.right_click_change", menu.radio.modes[hoveredSlot.index]);
        }
        if (hint != null) g.renderTooltip(font, hint, x, y - (counter ? 30 : 0));
    }

    private boolean pollHit(double x, double y) { return isHovering(counter ? 193 : 173, counter ? 8 : 17, 18, 18, x, y); }
    private boolean saveHit(double x, double y) { return isHovering(counter ? 193 : 209, counter ? 30 : 17, 18, 18, x, y); }
    private boolean modeHit(double x, double y) {
        return (basic || kind == Kind.LOGIC || kind == Kind.RELAY) && isHovering(137, 17, 18, 18, x, y);
    }

    private boolean cycle(double x, double y, int delta) {
        if (kind != Kind.LOGIC) return false;
        for (int i = 0; i < 16; i++) {
            if (isHovering(7 + 130 * (i / 8), 53 + 18 * (i % 8), 18, 18, x, y)) {
                draft.putInt("c" + i, (draft.getInt("c" + i) + delta) % 10);
                return true;
            }
        }
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double delta) {
        return cycle(x, y, delta > 0 ? 1 : 9) || super.mouseScrolled(x, y, delta);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        CompoundTag edit = new CompoundTag();
        if (pollHit(x, y) || modeHit(x, y)) {
            String key = pollHit(x, y) ? "p" : kind == Kind.LOGIC ? "d" : "m";
            draft.putBoolean(key, !draft.getBoolean(key));
            edit.putBoolean(key, draft.getBoolean(key));
            if (basic && key.equals("m")) rebuildWidgets();
        } else if (saveHit(x, y)) {
            for (String key : fields.keySet()) edit.putString(key, draft.getString(key));
            if (kind == Kind.LOGIC) for (int i = 0; i < 16; i++) edit.putInt("c" + i, draft.getInt("c" + i));
        } else return cycle(x, y, 1) || super.mouseClicked(x, y, button);
        SignalsRegistration.NETWORK.sendToServer(new RadioMenu.Edit(menu.containerId, edit));
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (getFocused() instanceof EditBox box && box.isFocused() && key != 256) {
            return box.keyPressed(key, scan, modifiers) || box.canConsumeInput();
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
