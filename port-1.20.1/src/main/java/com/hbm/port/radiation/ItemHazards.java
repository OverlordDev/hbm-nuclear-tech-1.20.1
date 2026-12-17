package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.item.leftovers.LeftoversRegistration;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The part of {@code HazardSystem} that touches the holder: {@code updatePlayerInventory} ran every player tick and
 * {@code HazardTypeRadiation} / {@code HazardTypeHot} acted on every stack in the main inventory and the armor slots.
 *
 * <p>Radiation is {@code level * count / 20} per tick through the normal contamination path (armor still applies). The
 * reacher cuts it to {@code squirt(x)} ({@code x / 49} in 528 mode) and, outside 528, also stops hot items from
 * setting the holder on fire. Hot items ignite a dry holder for {@code ceil(level)} seconds.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ItemHazards {
    private ItemHazards() { }

    /** {@code HazardRegistry} HOT entries that map onto port ids. */
    public static float hot(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return 0F;
        String path = key.getPath();
        if (path.startsWith("pwr_fuel_hot_")) return 5F;
        return switch (path) {
            case "debris_graphite", "debris_fuel" -> 5F;
            case "billet_flashlead" -> 7F;
            case "powder_caesium" -> 3F;
            case "crystal_phosphorus" -> 2F;
            default -> 0F;
        };
    }

    /** {@code BobMathUtil.squirt}. */
    public static double squirt(double x) {
        return Math.sqrt(x + 1D / ((x + 2D) * (x + 2D))) - 1D / (x + 2D);
    }

    public static boolean hasReacher(Player player) {
        return player.getInventory().contains(new ItemStack(LeftoversRegistration.REACHER.get()));
    }

    /** Radiation a stack deals to a holder this tick. */
    public static float radiationPerTick(ItemStack stack, boolean reacher) {
        float level = HazardRegistry.getRadiation(stack) * stack.getCount();
        if (level <= 0F) return 0F;
        float rad = level / 20F;
        if (reacher) rad = HbmConfig.enable528() ? rad / 49F : (float) squirt(rad);
        return rad;
    }

    /** {@code HazardSystem.updatePlayerInventory} for one player. */
    public static void applyInventory(Player player) {
        boolean reacher = hasReacher(player);
        float rad = 0F;
        int fire = 0;
        for (List<ItemStack> list : List.of(player.getInventory().items, player.getInventory().armor)) {
            for (ItemStack stack : list) {
                if (stack.isEmpty()) continue;
                rad += radiationPerTick(stack, reacher);
                fire = Math.max(fire, (int) Math.ceil(hot(stack)));
            }
        }
        if (rad > 0F) RadiationContamination.contaminate(player, RadiationContamination.ContaminationType.CREATIVE, rad);
        boolean fireproofed = reacher && !HbmConfig.enable528();
        if (fire > 0 && !fireproofed && !player.isInWaterRainOrBubble()) player.setSecondsOnFire(fire);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        applyInventory(player);
    }

    /** {@code addHazardInformation}: the green [Radioactive] header with the RAD/s of the stack and its whole stack. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        float rad = HazardRegistry.getRadiation(stack);
        if (rad >= 1e-5F) {
            lines.add(Component.literal("[").append(Component.translatable("trait.radioactive")).append("]").withStyle(ChatFormatting.GREEN));
            lines.add(Component.literal((Math.floor(rad * 1000) / 1000) + "RAD/s").withStyle(ChatFormatting.YELLOW));
            if (stack.getCount() > 1) {
                lines.add(Component.literal("Stack: " + (Math.floor(rad * 1000 * stack.getCount()) / 1000) + "RAD/s").withStyle(ChatFormatting.YELLOW));
            }
        }
        if (hot(stack) > 0F) {
            lines.add(Component.literal("[").append(Component.translatable("trait.hot")).append("]").withStyle(ChatFormatting.GOLD));
        }
    }
}
