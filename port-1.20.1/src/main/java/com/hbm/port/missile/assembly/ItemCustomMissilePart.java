package com.hbm.port.missile.assembly;

import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Port of {@code com.hbm.items.weapon.ItemCustomMissilePart}. The part type, size, rarity and the
 * untyped attribute array keep the original layout and values:
 *
 * <p>Chips {@code [0] = inaccuracy}; warheads {@code [0] = type, [1] = strength, [2] = weight};
 * fuselages {@code [0] = fuel type, [1] = tank size}; fins {@code [0] = inaccuracy mod};
 * thrusters {@code [0] = fuel type, [1] = consumption, [2] = lift}.</p>
 *
 * <p>The original loot-crate registration and the custom-warhead impact/update consumers are not
 * ported; {@link WarheadType#labelCustom} is kept so a custom label can still be supplied.</p>
 */
public class ItemCustomMissilePart extends Item {
    public PartType type;
    public PartSize top;
    public PartSize bottom;
    public Rarity rarity;
    public float health;
    public Object[] attributes;
    public String title;
    public String author;
    public String witty;

    public ItemCustomMissilePart() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    /** Original {@code makeChip}. */
    public ItemCustomMissilePart makeChip(float inaccuracy) {
        this.type = PartType.CHIP;
        this.top = PartSize.ANY;
        this.bottom = PartSize.ANY;
        this.attributes = new Object[] {inaccuracy};
        return this;
    }

    /** Original {@code makeWarhead}. */
    public ItemCustomMissilePart makeWarhead(WarheadType type, float punch, float weight, PartSize size) {
        this.type = PartType.WARHEAD;
        this.top = PartSize.NONE;
        this.bottom = size;
        this.attributes = new Object[] {type, punch, weight};
        return this;
    }

    /** Original {@code makeFuselage}. */
    public ItemCustomMissilePart makeFuselage(FuelType type, float fuel, PartSize top, PartSize bottom) {
        this.type = PartType.FUSELAGE;
        this.top = top;
        this.bottom = bottom;
        this.attributes = new Object[] {type, fuel};
        return this;
    }

    /** Original {@code makeStability}. */
    public ItemCustomMissilePart makeStability(float inaccuracy, PartSize size) {
        this.type = PartType.FINS;
        this.top = size;
        this.bottom = size;
        this.attributes = new Object[] {inaccuracy};
        return this;
    }

    /** Original {@code makeThruster}. */
    public ItemCustomMissilePart makeThruster(FuelType type, float consumption, float lift, PartSize size) {
        this.type = PartType.THRUSTER;
        this.top = size;
        this.bottom = PartSize.NONE;
        this.attributes = new Object[] {type, consumption, lift};
        return this;
    }

    public ItemCustomMissilePart setAuthor(String author) {
        this.author = author;
        return this;
    }

    public ItemCustomMissilePart setTitle(String title) {
        this.title = title;
        return this;
    }

    public ItemCustomMissilePart setWittyText(String witty) {
        this.witty = witty;
        return this;
    }

    public ItemCustomMissilePart setHealth(float health) {
        this.health = health;
        return this;
    }

    public ItemCustomMissilePart setRarity(Rarity rarity) {
        this.rarity = rarity;
        return this;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.title != null) {
            tooltip.add(Component.literal("\"" + this.title + "\"").withStyle(ChatFormatting.DARK_PURPLE));
        }
        try {
            switch (this.type) {
                case CHIP -> tooltip.add(line("item.missile.part.inaccuracy", (Float) this.attributes[0] * 100 + "%"));
                case WARHEAD -> {
                    tooltip.add(line("item.missile.part.size", getSize(this.bottom)));
                    tooltip.add(line("item.missile.part.type", getWarhead((WarheadType) this.attributes[0])));
                    tooltip.add(line("item.missile.part.strength", String.valueOf((Float) this.attributes[1])));
                    tooltip.add(line("item.missile.part.weight", (Float) this.attributes[2] + "t"));
                }
                case FUSELAGE -> {
                    tooltip.add(line("item.missile.part.topSize", getSize(this.top)));
                    tooltip.add(line("item.missile.part.bottomSize", getSize(this.bottom)));
                    tooltip.add(line("item.missile.part.fuelType", getFuel((FuelType) this.attributes[0])));
                    tooltip.add(line("item.missile.part.fuelAmount", (Float) this.attributes[1] + "l"));
                }
                case FINS -> {
                    tooltip.add(line("item.missile.part.size", getSize(this.top)));
                    tooltip.add(line("item.missile.part.inaccuracy", (Float) this.attributes[0] * 100 + "%"));
                }
                case THRUSTER -> {
                    tooltip.add(line("item.missile.part.size", getSize(this.top)));
                    tooltip.add(line("item.missile.part.fuelType", getFuel((FuelType) this.attributes[0])));
                    tooltip.add(line("item.missile.part.fuelConsumption", (Float) this.attributes[1] + "l/tick"));
                    tooltip.add(line("item.missile.part.maxPayload", (Float) this.attributes[2] + "t"));
                }
            }
        } catch (Exception exception) {
            tooltip.add(Component.translatable("error.generic"));
        }

        if (this.type != PartType.CHIP) {
            tooltip.add(line("item.missile.part.health", this.health + "HP"));
        }
        if (this.rarity != null) {
            tooltip.add(line("item.missile.part.rarity", this.rarity.getDisplay()));
        }
        if (this.author != null) {
            tooltip.add(Component.literal("   " + Component.translatable("item.missile.part.by").getString() + " " + this.author)
                    .withStyle(ChatFormatting.WHITE));
        }
        if (this.witty != null) {
            tooltip.add(Component.literal("   \"" + this.witty + "\"")
                    .withStyle(ChatFormatting.GOLD).withStyle(ChatFormatting.ITALIC));
        }
    }

    /** Original {@code BOLD + label + ": " + GRAY + value} line. */
    private static Component line(String key, Object value) {
        MutableComponent result = Component.empty()
                .append(Component.translatable(key).withStyle(ChatFormatting.BOLD))
                .append(Component.literal(": ").withStyle(ChatFormatting.BOLD));
        result.append(value instanceof Component component
                ? component : Component.literal(String.valueOf(value)).withStyle(ChatFormatting.GRAY));
        return result;
    }

    public Component getSize(PartSize size) {
        return switch (size) {
            case ANY -> Component.translatable("item.missile.part.size.any");
            case SIZE_10 -> Component.literal("1.0m");
            case SIZE_15 -> Component.literal("1.5m");
            case SIZE_20 -> Component.literal("2.0m");
            default -> Component.translatable("item.missile.part.size.none");
        };
    }

    public Component getWarhead(WarheadType type) {
        if (type.labelCustom != null) return Component.literal(type.labelCustom);
        return switch (type) {
            case HE -> Component.translatable("item.warhead.desc.he").withStyle(ChatFormatting.YELLOW);
            case INC -> Component.translatable("item.warhead.desc.incendiary").withStyle(ChatFormatting.GOLD);
            case CLUSTER -> Component.translatable("item.warhead.desc.cluster").withStyle(ChatFormatting.GRAY);
            case BUSTER -> Component.translatable("item.warhead.desc.bunker_buster").withStyle(ChatFormatting.WHITE);
            case NUCLEAR -> Component.translatable("item.warhead.desc.nuclear").withStyle(ChatFormatting.DARK_GREEN);
            case TX -> Component.translatable("item.warhead.desc.thermonuclear").withStyle(ChatFormatting.DARK_PURPLE);
            case N2 -> Component.translatable("item.warhead.desc.n2").withStyle(ChatFormatting.RED);
            case BALEFIRE -> Component.translatable("item.warhead.desc.balefire").withStyle(ChatFormatting.GREEN);
            case SCHRAB -> Component.translatable("item.warhead.desc.schrabidium").withStyle(ChatFormatting.AQUA);
            case TAINT -> Component.translatable("item.warhead.desc.taint").withStyle(ChatFormatting.DARK_PURPLE);
            case CLOUD -> Component.translatable("item.warhead.desc.cloud").withStyle(ChatFormatting.LIGHT_PURPLE);
            case TURBINE -> Component.translatable("item.warhead.desc.turbine")
                    .withStyle(System.currentTimeMillis() % 1000 < 500 ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE);
            default -> Component.translatable("general.na").withStyle(ChatFormatting.BOLD);
        };
    }

    public Component getFuel(FuelType type) {
        return switch (type) {
            case KEROSENE -> Component.translatable("item.missile.fuel.kerosene_peroxide").withStyle(ChatFormatting.LIGHT_PURPLE);
            case SOLID -> Component.translatable("item.missile.fuel.solid").withStyle(ChatFormatting.GOLD);
            case HYDROGEN -> Component.translatable("item.missile.fuel.hydrogen").withStyle(ChatFormatting.DARK_AQUA);
            case XENON -> Component.translatable("item.missile.fuel.xenon").withStyle(ChatFormatting.DARK_PURPLE);
            case BALEFIRE -> Component.translatable("item.missile.fuel.balefire").withStyle(ChatFormatting.GREEN);
        };
    }

    public enum PartType {
        CHIP,
        WARHEAD,
        FUSELAGE,
        FINS,
        THRUSTER
    }

    public enum PartSize {
        ANY,
        NONE,
        SIZE_10,
        SIZE_15,
        SIZE_20
    }

    public enum WarheadType {
        HE,
        INC,
        BUSTER,
        CLUSTER,
        NUCLEAR,
        TX,
        N2,
        BALEFIRE,
        SCHRAB,
        TAINT,
        CLOUD,
        TURBINE,
        CUSTOM0, CUSTOM1, CUSTOM2, CUSTOM3, CUSTOM4, CUSTOM5, CUSTOM6, CUSTOM7, CUSTOM8, CUSTOM9;

        /** Original override for the warhead name; the impact/update consumers need the unported custom missile entity. */
        public String labelCustom = null;
    }

    public enum FuelType {
        KEROSENE,
        SOLID,
        HYDROGEN,
        XENON,
        BALEFIRE
    }

    public enum Rarity {
        COMMON("item.missile.part.rarity.common", ChatFormatting.GRAY),
        UNCOMMON("item.missile.part.rarity.uncommon", ChatFormatting.YELLOW),
        RARE("item.missile.part.rarity.rare", ChatFormatting.AQUA),
        EPIC("item.missile.part.rarity.epic", ChatFormatting.LIGHT_PURPLE),
        LEGENDARY("item.missile.part.rarity.legendary", ChatFormatting.DARK_GREEN),
        SEWS_CLOTHES_AND_SUCKS_HORSE_COCK("item.missile.part.rarity.strange", ChatFormatting.DARK_AQUA);

        private final String key;
        private final ChatFormatting color;

        Rarity(String key, ChatFormatting color) {
            this.key = key;
            this.color = color;
        }

        public Component getDisplay() {
            return Component.translatable(this.key).withStyle(this.color);
        }
    }
}
