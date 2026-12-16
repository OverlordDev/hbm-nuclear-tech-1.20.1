package com.hbm.port.machine.assembly;

import com.hbm.port.api.upgrade.UpgradeTooltipClient;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Port of {@code com.hbm.items.machine.ItemMachineUpgrade}. The original subtypes (speed, effect,
 * power, overdrive, ...) used one item with a Java field; this port uses one item instance per
 * original id so the ids, textures and tiers stay exactly the same.
 */
public class MachineUpgradeItem extends Item {
    /**
     * Original {@code ItemMachineUpgrade.UpgradeType}, in the original declaration order
     * (the order matters: the GUI info list iterates it, and the upgrade manager's mutex
     * rule compares ordinals). Only the first seven types have registered items in the
     * port so far; the LM/GS types exist for manager fidelity, no original machine lists
     * them in {@code getValidUpgrades()} and the original LM items use the plain
     * {@code SPECIAL} constructor, so the mutex branch is unreachable in game.
     */
    public enum UpgradeType {
        SPEED,
        EFFECT,
        POWER,
        /** {@code ItemMachineUpgrade.UpgradeType.FORTUNE}, the mining laser fortune tier (exp1). */
        FORTUNE,
        /** {@code ItemMachineUpgrade.UpgradeType.AFTERBURN}, the turbofan's afterburner tier. */
        AFTERBURN,
        OVERDRIVE,
        /**
         * {@code ItemMachineUpgrade.UpgradeType.SPECIAL}, the default type of the plain
         * constructor: the forcefield radius/health upgrades (recipes2b).
         */
        SPECIAL,
        LM_DESROYER,
        LM_SCREM,
        LM_SMELTER(true),
        LM_SHREDDER(true),
        LM_CENTRIFUGE(true),
        LM_CRYSTALLIZER(true),
        GS_SPEED;

        public final boolean mutex;

        UpgradeType() { this(false); }

        UpgradeType(boolean mutex) { this.mutex = mutex; }

        public boolean mutex() { return mutex; }
    }

    private final UpgradeType type;
    private final int tier;

    public MachineUpgradeItem(Properties properties, UpgradeType type, int tier) {
        super(properties);
        this.type = type;
        this.tier = tier;
    }

    public UpgradeType type() { return type; }
    public int tier() { return tier; }

    /**
     * Original {@code ItemMachineUpgrade.addInformation}: inside a container whose first
     * slot's inventory is an upgrade info provider, the provider's lines for this type/tier
     * replace the tooltip; otherwise the hardcoded special-item lines apply (matched by
     * registry id, the port equivalent of the original {@code this == ModItems...} checks;
     * only radius/health/gc-speed exist in the port, the LM lines are kept for fidelity).
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            List<String> lines = UpgradeTooltipClient.providerLines(type, tier, flag.isAdvanced());
            if (lines != null) {
                lines.forEach(line -> tooltip.add(Component.literal(line)));
                return;
            }
        }
        addSpecialLines(tooltip);
    }

    private void addSpecialLines(List<Component> tooltip) {
        var key = BuiltInRegistries.ITEM.getKey(this);
        String id = key == null ? "" : key.getPath();
        switch (id) {
            case "upgrade_radius" -> {
                tooltip.add(Component.literal("Forcefield Range Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("Radius +16 / Consumption +500"));
                tooltip.add(Component.literal("Stacks to 16"));
            }
            case "upgrade_health" -> {
                tooltip.add(Component.literal("Forcefield Health Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("Max. Health +50 / Consumption +250"));
                tooltip.add(Component.literal("Stacks to 16"));
            }
            case "upgrade_smelter" -> {
                tooltip.add(Component.literal("Mining Laser Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("Smelts blocks. Easy enough."));
            }
            case "upgrade_shredder" -> {
                tooltip.add(Component.literal("Mining Laser Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("Crunches ores"));
            }
            case "upgrade_centrifuge" -> {
                tooltip.add(Component.literal("Mining Laser Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("Hopefully self-explanatory"));
            }
            case "upgrade_crystallizer" -> {
                tooltip.add(Component.literal("Mining Laser Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("Your new best friend"));
            }
            case "upgrade_screm" -> {
                tooltip.add(Component.literal("Mining Laser Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("It's like in Super Mario where all blocks are"));
                tooltip.add(Component.literal("actually Toads, but here it's Half-Life scientists"));
                tooltip.add(Component.literal("and they scream. A lot."));
            }
            case "upgrade_nullifier" -> {
                tooltip.add(Component.literal("Mining Laser Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("50% chance to override worthless items with /dev/zero"));
                tooltip.add(Component.literal("50% chance to move worthless items to /dev/null"));
            }
            case "upgrade_gc_speed" -> {
                tooltip.add(Component.literal("Gas Centrifuge Upgrade").withStyle(ChatFormatting.RED));
                tooltip.add(Component.literal("Allows for total isotopic separation of HEUF6"));
                tooltip.add(Component.literal("also your centrifuge goes sicko mode").withStyle(ChatFormatting.YELLOW));
            }
            default -> { }
        }
    }
}
