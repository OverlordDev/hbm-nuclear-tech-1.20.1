package com.hbm.port.missile;

import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Port of {@code com.hbm.items.weapon.ItemMissile}: one item per missile, stack size 1, no
 * metadata. The form factor, tier and fuel enums keep the original names and values; the fuel
 * capacity is the fuel's original default (0 for solid, 4,000 / 8,000 / 12,000 / 16,000 mB).
 *
 * <p>The tooltip copies the original lines: the tier (italic), the fuel with its colour and the
 * fuel capacity. 1.7.10 took the tier from a hardcoded {@code "Tier 0"} field; the port uses the
 * already-existing translation key {@code item.missile.tier.tierN}.</p>
 *
 * <p>An item carries a {@link MissileProfile}. The tier 0..2 items carry a {@link MissileType}
 * (still exposed through {@link #missileType} for the existing tests) and the tier 3 items carry a
 * {@link Missile3Type}. The third constructor builds an inert documentation item such as the
 * damaged doomsday missile: original tier line, the original red "not launchable" line and no
 * launch profile at all, so no pad will ever accept it.</p>
 */
public class MissileItem extends Item {
    /** Tier 0..2 row, {@code null} for a tier 3 or inert item. */
    @Nullable public final MissileType missileType;
    /** The row this item launches, {@code null} for the inert documentation item. */
    @Nullable public final MissileProfile profile;
    /** Tier of an inert item, {@code null} otherwise; only used for the tooltip. */
    @Nullable private final MissileTier inertTier;

    public MissileItem(MissileType type) {
        this((MissileProfile) type);
    }

    public MissileItem(Missile3Type type) {
        this((MissileProfile) type);
    }

    public MissileItem(Missile4Type type) {
        this((MissileProfile) type);
    }

    public MissileItem(MissileProfile profile) {
        super(new Item.Properties().stacksTo(1));
        this.profile = profile;
        this.missileType = profile instanceof MissileType type ? type : null;
        this.inertTier = null;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    /** Original {@code notLaunchable()} items: a tier line and the red refusal, nothing else. */
    public MissileItem(MissileTier tier) {
        super(new Item.Properties().stacksTo(1));
        this.profile = null;
        this.missileType = null;
        this.inertTier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        MissileTier tier = this.profile != null ? this.profile.tier() : this.inertTier;
        tooltip.add(Component.translatable("item.missile.tier." + tier.name().toLowerCase(Locale.ROOT))
                .withStyle(ChatFormatting.ITALIC));
        if (this.profile == null || !this.profile.launchable()) {
            tooltip.add(Component.translatable("item.missile.desc.notLaunchable").withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(Component.translatable("item.missile.desc.fuel").append(": ")
                .append(this.profile.fuel().getDisplay()));
        if (this.profile.fuelCap() > 0) {
            tooltip.add(Component.translatable("item.missile.desc.fuelCapacity")
                    .append(": " + this.profile.fuelCap() + "mB"));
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
