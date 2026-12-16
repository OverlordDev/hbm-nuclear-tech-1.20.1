package com.hbm.port.missile.assembly;

import com.hbm.port.missile.assembly.ItemCustomMissilePart.FuelType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.WarheadType;
import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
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
 * Port of {@code com.hbm.items.weapon.ItemCustomMissile}. The NBT schema is unchanged: the part
 * item registry ids are stored as integers under the keys {@code chip}, {@code warhead},
 * {@code fuselage}, {@code thruster} and, only when fins were fitted, {@code stability}.
 *
 * <p>1.7.10 wrote {@code Item.getIdFromItem}; 1.20 has no fixed numeric item ids, so the port
 * writes {@link BuiltInRegistries#ITEM}'s registry id and resolves it with {@code byId}. The keys,
 * their integer type and the optional {@code stability} key are the original ones. The assembled
 * values (warhead type/strength/weight, fuel type/amount, chip/fin inaccuracy, sizes, health) are
 * derived from the part table; no other launch data is stored here.</p>
 */
public class ItemCustomMissile extends Item {
    public static final String CHIP = "chip";
    public static final String WARHEAD = "warhead";
    public static final String FUSELAGE = "fuselage";
    public static final String STABILITY = "stability";
    public static final String THRUSTER = "thruster";

    public ItemCustomMissile(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    /** Original {@code buildMissile(Item, Item, Item, Item, Item)}; a null fin item writes no key. */
    public static ItemStack buildMissile(Item chip, Item warhead, Item fuselage, Item stability, Item thruster) {
        ItemStack fins = stability == null ? ItemStack.EMPTY : new ItemStack(stability);
        return buildMissile(new ItemStack(chip), new ItemStack(warhead), new ItemStack(fuselage), fins, new ItemStack(thruster));
    }

    /** Original {@code buildMissile(ItemStack, ItemStack, ItemStack, ItemStack, ItemStack)}. */
    public static ItemStack buildMissile(ItemStack chip, ItemStack warhead, ItemStack fuselage, ItemStack stability, ItemStack thruster) {
        ItemStack missile = new ItemStack(MissileAssemblyRegistration.MISSILE_CUSTOM.get());
        writeToNBT(missile, CHIP, BuiltInRegistries.ITEM.getId(chip.getItem()));
        writeToNBT(missile, WARHEAD, BuiltInRegistries.ITEM.getId(warhead.getItem()));
        writeToNBT(missile, FUSELAGE, BuiltInRegistries.ITEM.getId(fuselage.getItem()));
        writeToNBT(missile, THRUSTER, BuiltInRegistries.ITEM.getId(thruster.getItem()));
        if (stability != null && !stability.isEmpty()) {
            writeToNBT(missile, STABILITY, BuiltInRegistries.ITEM.getId(stability.getItem()));
        }
        return missile;
    }

    private static void writeToNBT(ItemStack stack, String key, int value) {
        stack.getOrCreateTag().putInt(key, value);
    }

    /** Original {@code readFromNBT}, including creating an empty tag when the stack has none. */
    public static int readFromNBT(ItemStack stack, String key) {
        if (stack.isEmpty()) return 0;
        return stack.getOrCreateTag().getInt(key);
    }

    @Nullable
    public static ItemCustomMissilePart getPart(ItemStack stack, String key) {
        int id = readFromNBT(stack, key);
        if (id <= 0) return null;
        Item item = BuiltInRegistries.ITEM.byId(id);
        return item instanceof ItemCustomMissilePart part ? part : null;
    }

    /** Original {@code getStruct}; missing parts stay null. */
    public static MissileStruct getStruct(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemCustomMissile)) return null;
        return new MissileStruct(getPart(stack, WARHEAD), getPart(stack, FUSELAGE),
                getPart(stack, STABILITY), getPart(stack, THRUSTER));
    }

    /**
     * Original description values. The warhead name, strength, fuel, inaccuracies, size and health
     * are exactly what {@code ItemCustomMissile.addInformation} printed. A missing fin set reports
     * the original 100% instead of the fin's inaccuracy mod.
     */
    @Nullable
    public static Stats stats(ItemStack stack) {
        ItemCustomMissilePart chip = getPart(stack, CHIP);
        ItemCustomMissilePart warhead = getPart(stack, WARHEAD);
        ItemCustomMissilePart fuselage = getPart(stack, FUSELAGE);
        ItemCustomMissilePart stability = getPart(stack, STABILITY);
        ItemCustomMissilePart thruster = getPart(stack, THRUSTER);
        if (chip == null || warhead == null || fuselage == null || thruster == null) return null;

        try {
            WarheadType warheadType = (WarheadType) warhead.attributes[0];
            float strength = (Float) warhead.attributes[1];
            FuelType fuelType = (FuelType) fuselage.attributes[0];
            float fuelAmount = (Float) fuselage.attributes[1];
            float chipInaccuracy = (Float) chip.attributes[0];
            float finInaccuracy = stability == null ? 1F : (Float) stability.attributes[0];
            float health = warhead.health + fuselage.health + thruster.health;
            if (stability != null) health += stability.health;
            return new Stats(warheadType, strength, fuelType, fuelAmount, chipInaccuracy, finInaccuracy,
                    fuselage.top, fuselage.bottom, health);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!stack.hasTag()) return;
        Stats stats = stats(stack);
        ItemCustomMissilePart warhead = getPart(stack, WARHEAD);
        ItemCustomMissilePart fuselage = getPart(stack, FUSELAGE);
        if (stats == null || warhead == null || fuselage == null) {
            tooltip.add(Component.translatable("error.generic").withStyle(ChatFormatting.RED));
            return;
        }

        tooltip.add(line("item.missile.desc.warhead", warhead.getWarhead(stats.warheadType())));
        tooltip.add(line("item.missile.desc.strength", stats.strength()));
        tooltip.add(line("item.missile.desc.fuelType", fuselage.getFuel(stats.fuelType())));
        tooltip.add(line("item.missile.desc.fuelAmount", stats.fuelAmount() + "l"));
        tooltip.add(line("item.missile.desc.chipInaccuracy", stats.chipInaccuracy() * 100 + "%"));
        tooltip.add(line("item.missile.desc.finInaccuracy",
                getPart(stack, STABILITY) == null ? "100%" : stats.finInaccuracy() * 100 + "%"));
        tooltip.add(line("item.missile.desc.size", fuselage.getSize(stats.topSize())
                .copy().append("/").append(fuselage.getSize(stats.bottomSize()))));
        tooltip.add(line("item.missile.desc.health", stats.health() + "HP"));
    }

    /** Original bold label, bold colon and gray value, with the value's own colour kept. */
    private static Component line(String key, Object value) {
        MutableComponent result = Component.empty()
                .append(Component.translatable(key).withStyle(ChatFormatting.BOLD))
                .append(Component.literal(": ").withStyle(ChatFormatting.BOLD));
        result.append(value instanceof Component component
                ? component : Component.literal(String.valueOf(value)).withStyle(ChatFormatting.GRAY));
        return result;
    }

    /** Assembled description values; no launcher-specific data is invented. */
    public record Stats(WarheadType warheadType, float strength, FuelType fuelType, float fuelAmount,
            float chipInaccuracy, float finInaccuracy, PartSize topSize, PartSize bottomSize, float health) { }
}
