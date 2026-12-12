package com.hbm.port.missile;

import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.weapon.ItemMissile}: one item per missile, stack size 1, no
 * metadata. The form factor, tier and fuel enums keep the original names and values; the fuel
 * capacity is the fuel's original default (0 for solid, 4,000 / 8,000 / 12,000 / 16,000 mB).
 *
 * <p>The tooltip copies the original lines: the tier (italic), the fuel with its colour and the
 * fuel capacity. 1.7.10 took the tier from a hardcoded {@code "Tier 0"} field; the port uses the
 * already-existing translation key {@code item.missile.tier.tierN}.</p>
 */
public class MissileItem extends Item {
    public final MissileType missileType;

    public MissileItem(MissileType type) {
        super(new Item.Properties().stacksTo(1));
        this.missileType = type;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.missile.tier." + this.missileType.tier().name().toLowerCase(Locale.ROOT))
                .withStyle(ChatFormatting.ITALIC));
        if (!this.missileType.launchable()) {
            tooltip.add(Component.translatable("item.missile.desc.notLaunchable").withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(Component.translatable("item.missile.desc.fuel").append(": ")
                .append(this.missileType.fuel().getDisplay()));
        if (this.missileType.fuelCap() > 0) {
            tooltip.add(Component.translatable("item.missile.desc.fuelCapacity")
                    .append(": " + this.missileType.fuelCap() + "mB"));
        }
    }

    /** Original {@code ItemMissile.MissileFormFactor}; the constructor argument is the default fuel. */
    public enum MissileFormFactor {
        ABM(MissileFuel.SOLID),
        MICRO(MissileFuel.SOLID),
        V2(MissileFuel.ETHANOL_PEROXIDE),
        STRONG(MissileFuel.KEROSENE_PEROXIDE),
        HUGE(MissileFuel.KEROSENE_LOXY),
        ATLAS(MissileFuel.JETFUEL_LOXY),
        OTHER(MissileFuel.KEROSENE_PEROXIDE);

        public final MissileFuel defaultFuel;

        MissileFormFactor(MissileFuel defaultFuel) {
            this.defaultFuel = defaultFuel;
        }
    }

    /** Original {@code ItemMissile.MissileTier}; display strings were replaced by lang keys. */
    public enum MissileTier {
        TIER0,
        TIER1,
        TIER2,
        TIER3,
        TIER4
    }

    /** Original {@code ItemMissile.MissileFuel}, including the original colours and capacities. */
    public enum MissileFuel {
        SOLID("item.missile.fuel.solid.prefueled", ChatFormatting.GOLD, 0),
        ETHANOL_PEROXIDE("item.missile.fuel.ethanol_peroxide", ChatFormatting.AQUA, 4_000),
        KEROSENE_PEROXIDE("item.missile.fuel.kerosene_peroxide", ChatFormatting.BLUE, 8_000),
        KEROSENE_LOXY("item.missile.fuel.kerosene_loxy", ChatFormatting.LIGHT_PURPLE, 12_000),
        JETFUEL_LOXY("item.missile.fuel.jetfuel_loxy", ChatFormatting.RED, 16_000);

        private final String key;
        public final ChatFormatting color;
        public final int defaultCap;

        MissileFuel(String key, ChatFormatting color, int defaultCap) {
            this.key = key;
            this.color = color;
            this.defaultCap = defaultCap;
        }

        /** Original {@code getDisplay()}: colour plus the localized fuel name. */
        public Component getDisplay() {
            return Component.translatable(this.key).withStyle(this.color);
        }
    }
}
