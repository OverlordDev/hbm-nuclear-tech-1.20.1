package com.hbm.port.compat.jei.plugin;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.client.gui.FluidAtlas;
import com.hbm.port.compat.jei.RecipeViews.FluidAmount;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;

/** HBM fluids are not Forge fluids, so they get their own JEI ingredient type. */
final class HbmFluidIngredient {
    static final IIngredientType<FluidAmount> TYPE = () -> FluidAmount.class;

    private HbmFluidIngredient() { }

    private static Component name(HbmFluid fluid) {
        return Component.translatable(fluid.getUnlocalizedName());
    }

    static final class Helper implements IIngredientHelper<FluidAmount> {
        @Override public IIngredientType<FluidAmount> getIngredientType() { return TYPE; }
        @Override public String getDisplayName(FluidAmount value) { return name(value.fluid()).getString(); }
        // amount and pressure are left out on purpose: looking up a fluid must find every recipe with it
        @Override public String getUniqueId(FluidAmount value, UidContext context) {
            return "hbm_fluid:" + value.fluid().getName();
        }
        @Override public ResourceLocation getResourceLocation(FluidAmount value) {
            return new ResourceLocation(HbmPort.MOD_ID, value.fluid().getName().toLowerCase(Locale.ROOT));
        }
        @Override public FluidAmount copyIngredient(FluidAmount value) { return value; }
        @Override public FluidAmount normalizeIngredient(FluidAmount value) {
            return new FluidAmount(value.fluid(), 0, 0);
        }
        @Override public Iterable<Integer> getColors(FluidAmount value) { return List.of(value.fluid().getColor()); }
        @Override public String getErrorInfo(FluidAmount value) { return String.valueOf(value); }
    }

    static final class Renderer implements IIngredientRenderer<FluidAmount> {
        private final Map<ResourceLocation, Boolean> textures = new ConcurrentHashMap<>();

        @Override
        public void render(GuiGraphics graphics, FluidAmount value) {
            ResourceLocation texture = FluidAtlas.texture(value.fluid());
            if (textures.computeIfAbsent(texture,
                    t -> Minecraft.getInstance().getResourceManager().getResource(t).isPresent())) {
                graphics.blit(texture, 0, 0, 0, 0, 16, 16, 16, 16);
            } else {
                graphics.fill(0, 0, 16, 16, 0xFF000000 | value.fluid().getColor());
            }
            if (value.amount() <= 0) return;
            Font font = Minecraft.getInstance().font;
            String label = shortAmount(value.amount());
            graphics.pose().pushPose();
            graphics.pose().translate(16F - font.width(label) * 0.5F, 12F, 200F);
            graphics.pose().scale(0.5F, 0.5F, 1F);
            graphics.drawString(font, label, 0, 0, 0xFFFFFFFF, true);
            graphics.pose().popPose();
        }

        @Override
        @SuppressWarnings("removal")
        public List<Component> getTooltip(FluidAmount value, TooltipFlag flag) {
            List<Component> lines = new ArrayList<>();
            lines.add(name(value.fluid()));
            if (value.amount() > 0) {
                lines.add(Component.translatable("hbm_jei.fluid.amount", String.format(Locale.ROOT, "%,d", value.amount())));
            }
            if (value.pressure() > 0) lines.add(Component.translatable("hbm_jei.fluid.pressure", value.pressure()));
            return lines;
        }

        private static String shortAmount(int amount) {
            if (amount < 1_000) return Integer.toString(amount);
            if (amount < 1_000_000) return trim(amount / 1_000D) + "k";
            return trim(amount / 1_000_000D) + "M";
        }

        private static String trim(double value) {
            return value >= 10 || value == Math.rint(value) ? Integer.toString((int) value)
                    : String.format(Locale.ROOT, "%.1f", value);
        }
    }
}
