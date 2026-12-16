package com.hbm.port.item.miscitems;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.machine.bedrock.BedrockOreGeneration;
import com.hbm.port.machine.slopperradiolysis.BedrockOreBaseItem;
import com.hbm.port.machine.slopperradiolysis.BedrockOreType;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemOreDensityScanner}: every 5 game ticks on the server prints the six bedrock
 * ore density lines and the average tier/bore-fluid line. The original PlayerInformPacket is
 * replaced by {@code Player.displayClientMessage(line, false)}; the wording, truncation and
 * colour thresholds are the original ones.
 */
public class OreDensityScannerItem extends Item {
    public OreDensityScannerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static String translateDensity(double density) {
        if (density <= 0.1D) return "item.ore_density_scanner.verypoor";
        if (density <= 0.35D) return "item.ore_density_scanner.poor";
        if (density <= 0.75D) return "item.ore_density_scanner.low";
        if (density >= 1.9D) return "item.ore_density_scanner.excellent";
        if (density >= 1.65D) return "item.ore_density_scanner.veryhigh";
        if (density >= 1.25D) return "item.ore_density_scanner.high";
        return "item.ore_density_scanner.moderate";
    }

    public static ChatFormatting getColor(double density) {
        if (density <= 0.1D) return ChatFormatting.DARK_RED;
        if (density <= 0.35D) return ChatFormatting.RED;
        if (density <= 0.75D) return ChatFormatting.GOLD;
        if (density > 2D) return ChatFormatting.LIGHT_PURPLE;
        if (density >= 1.9D) return ChatFormatting.AQUA;
        if (density >= 1.65D) return ChatFormatting.BLUE;
        if (density >= 1.25D) return ChatFormatting.GREEN;
        return ChatFormatting.YELLOW;
    }

    /** All seven display lines for the player's current position. */
    public static List<Component> scanLines(Player player) {
        List<Component> lines = new ArrayList<>();
        int x = (int) Math.floor(player.getX());
        int z = (int) Math.floor(player.getZ());
        double totalLevel = 0D;
        for (BedrockOreType type : BedrockOreType.values()) {
            double level = BedrockOreBaseItem.getOreLevel(x, z, type);
            Component line = Component.translatable(type.translationKey())
                    .append(Component.literal(": " + ((int) (level * 100) / 100D) + " ("))
                    .append(Component.translatable(translateDensity(level)).withStyle(getColor(level)))
                    .append(Component.literal(")").withStyle(ChatFormatting.RESET));
            lines.add(line);
            totalLevel += level;
        }
        totalLevel /= BedrockOreType.values().length;
        int tier = BedrockOreGeneration.getTier(totalLevel);
        HbmFluid boreFluid = BedrockOreGeneration.getBoreFluid(totalLevel);
        Component total = Component.literal("Tier " + tier).withStyle(ChatFormatting.YELLOW);
        if (boreFluid != null) {
            total = total.copy().append(Component.literal(" - " + BedrockOreGeneration.boreAmount(tier) + "mB "))
                    .append(Component.translatable(boreFluid.getUnlocalizedName()));
        }
        lines.add(total);
        return lines;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (level.getGameTime() % 5L != 0L) return;
        for (Component line : scanLines(player)) player.displayClientMessage(line, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
    }
}
