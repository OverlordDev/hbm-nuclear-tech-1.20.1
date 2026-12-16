package com.hbm.port.pollution;

import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.overlay.InformHud;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.tool.ItemPollutionDetector}. The original checked the chunk cell
 * of the holder every 10 world ticks and sent three overlay lines (soot, poison, heavy metal,
 * slots 100/101/102, 4000 ms, yellow), each truncated to two decimals. The port sends the same
 * three lines through {@code com.hbm.port.overlay.InformHud}; {@link #readout} keeps the old
 * one-line rendering for tests and other callers.
 *
 * <p>The detector reads the 64 x 64 chunk cell the holder stands in, not a radius; the original
 * called {@code getPollutionData(world, floor(posX), floor(posY), floor(posZ))}, which the
 * pollution grid translates to the same cell.</p>
 */
public class PollutionDetectorItem extends Item {
    public PollutionDetectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        if (level.getGameTime() % 10 != 0) return;
        List<Component> lines = lines(level, player.blockPosition());
        InformHud.send(player, lines.get(0), InformHud.ID_POLLUTION_SOOT, InformHud.POLLUTION_MILLIS);
        InformHud.send(player, lines.get(1), InformHud.ID_POLLUTION_POISON, InformHud.POLLUTION_MILLIS);
        InformHud.send(player, lines.get(2), InformHud.ID_POLLUTION_HEAVYMETAL, InformHud.POLLUTION_MILLIS);
    }

    /** The three original overlay lines: yellow translation key, then yellow {@code ": value"}. */
    public static List<Component> lines(Level level, BlockPos pos) {
        float[] values = read(level, pos);
        return List.of(
                line("pollution.soot", values[0]),
                line("pollution.poison", values[1]),
                line("pollution.heavymetal", values[2]));
    }

    private static Component line(String key, float value) {
        return Component.translatable(key).withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(": " + value).withStyle(ChatFormatting.YELLOW));
    }

    /** The three original values, each cut down to two decimals by the original cast. */
    public static float[] read(Level level, BlockPos pos) {
        PollutionData data = PollutionHandler.getPollutionData(level, pos.getX(), pos.getY(), pos.getZ());
        if (data == null) data = new PollutionData();
        return new float[]{
                truncate(data.pollution[PollutionType.SOOT.ordinal()]),
                truncate(data.pollution[PollutionType.POISON.ordinal()]),
                truncate(data.pollution[PollutionType.HEAVYMETAL.ordinal()])
        };
    }

    public static Component readout(Level level, BlockPos pos) {
        float[] values = read(level, pos);
        return Component.literal("Soot: " + values[0] + "  Poison: " + values[1] + "  Heavy Metal: " + values[2]);
    }

    private static float truncate(float value) {
        return ((int) (value * 100)) / 100F;
    }

    /** The original item name key has no entry in the port's existing language files. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("Pollution Detector");
    }
}
