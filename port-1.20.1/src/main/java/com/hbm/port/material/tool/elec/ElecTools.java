package com.hbm.port.material.tool.elec;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.item.melee2.MeleeSpecials;
import com.hbm.port.material.tool.HbmAxeItem;
import com.hbm.port.material.tool.HbmPickaxeItem;
import com.hbm.port.material.tool.HbmShovelItem;
import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import com.hbm.port.material.tool.advanced.AdvancedToolRegistration;
import com.hbm.port.material.tool.special.ChainsawWeaponAbility;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * The four electric tools {@code elec_sword}, {@code elec_pickaxe}, {@code elec_axe} and {@code elec_shovel}
 * ({@code ItemSwordAbilityPower}/{@code ItemToolAbilityPower}): 500,000 HE of charge, 1,000 HE/t charge rate and
 * {@code 100} HE per block broken or enemy hit. Without enough charge the tools mine at the speed of a bare hand and
 * lose their abilities; they never break. Like the {@code ChainsawItem} the stack carries a nominal one point
 * durability and the bar shows the charge.
 *
 * <p>The axe keeps its CHAINSAW and BEHEADER abilities; the original {@code setShears} flag (shearing sheep) is not
 * ported.</p>
 */
public final class ElecTools {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    public static final long MAX_POWER = 500_000L;
    public static final long CHARGE_RATE = 1_000L;
    public static final long CONSUMPTION = 100L;
    public static final String CHARGE_KEY = "charge";

    static {
        add("elec_sword", () -> {
            ElecSword item = new ElecSword();
            item.addAbility(IWeaponAbility.STUN, 2);
            return item;
        });
        add("elec_pickaxe", () -> {
            ElecPickaxe item = new ElecPickaxe();
            item.addAbility(IToolAreaAbility.HAMMER, 0).addAbility(IToolAreaAbility.HAMMER_FLAT, 0)
                    .addAbility(IToolAreaAbility.RECURSION, 2).addAbility(IToolHarvestAbility.SILK, 0)
                    .addAbility(IToolHarvestAbility.LUCK, 1);
            return item;
        });
        add("elec_axe", () -> {
            ElecAxe item = new ElecAxe();
            item.addAbility(IToolAreaAbility.HAMMER, 0).addAbility(IToolAreaAbility.HAMMER_FLAT, 0)
                    .addAbility(IToolAreaAbility.RECURSION, 2).addAbility(IToolHarvestAbility.SILK, 0)
                    .addAbility(IToolHarvestAbility.LUCK, 1).addAbility(ChainsawWeaponAbility.CHAINSAW, 0)
                    .addAbility(IWeaponAbility.BEHEADER, 0);
            return item;
        });
        add("elec_shovel", () -> {
            ElecShovel item = new ElecShovel();
            item.addAbility(IToolAreaAbility.HAMMER, 0).addAbility(IToolAreaAbility.HAMMER_FLAT, 0)
                    .addAbility(IToolAreaAbility.RECURSION, 2).addAbility(IToolHarvestAbility.SILK, 0)
                    .addAbility(IToolHarvestAbility.LUCK, 1);
            return item;
        });
    }

    private ElecTools() { }

    private static void add(String id, Supplier<Item> factory) {
        ITEM_MAP.put(id, ITEMS.register(id, factory));
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ElecTools::addCreativeItems);
    }

    @Nullable
    public static Item item(String id) {
        RegistryObject<Item> object = ITEM_MAP.get(id);
        return object == null ? null : object.get();
    }

    public static List<String> ids() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ITEM_MAP.get("elec_sword"));
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (String id : List.of("elec_pickaxe", "elec_axe", "elec_shovel")) event.accept(ITEM_MAP.get(id));
        }
    }

    /** Shared battery behaviour: the charge lives in the {@code charge} long, a fresh stack starts full. */
    public interface Powered extends IBatteryItem {
        @Override
        default void chargeBattery(ItemStack stack, long amount) {
            setCharge(stack, getCharge(stack) + amount);
        }

        @Override
        default void setCharge(ItemStack stack, long amount) {
            stack.getOrCreateTag().putLong(CHARGE_KEY, amount);
        }

        @Override
        default void dischargeBattery(ItemStack stack, long amount) {
            setCharge(stack, Math.max(0L, getCharge(stack) - amount));
        }

        @Override
        default long getCharge(ItemStack stack) {
            if (!stack.hasTag() || !stack.getTag().contains(CHARGE_KEY)) {
                setCharge(stack, MAX_POWER);
                return MAX_POWER;
            }
            return stack.getTag().getLong(CHARGE_KEY);
        }

        @Override default long getMaxCharge(ItemStack stack) { return MAX_POWER; }
        @Override default long getChargeRate(ItemStack stack) { return CHARGE_RATE; }
        @Override default long getDischargeRate(ItemStack stack) { return 0L; }

        default boolean hasPower(ItemStack stack) {
            return getCharge(stack) >= CONSUMPTION;
        }

        default boolean barVisible(ItemStack stack) {
            return getCharge(stack) < MAX_POWER;
        }

        default int barWidth(ItemStack stack) {
            long charge = getCharge(stack);
            return (int) Math.max(charge > 0 ? 1 : 0, Math.round(13.0D * charge / MAX_POWER));
        }

        default void addChargeLine(List<Component> tooltip, ItemStack stack) {
            tooltip.add(Component.literal("Charge: " + shortNumber(getCharge(stack)) + " / " + shortNumber(MAX_POWER))
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    /** {@code BobMathUtil.getShortNumber}: 1.5k, 2.5M, ... */
    public static String shortNumber(long value) {
        if (value >= 1_000_000_000L) return String.format(Locale.US, "%.1fG", value / 1e9D);
        if (value >= 1_000_000L) return String.format(Locale.US, "%.1fM", value / 1e6D);
        if (value >= 1_000L) return String.format(Locale.US, "%.1fk", value / 1e3D);
        return Long.toString(value);
    }

    private static Item.Properties properties() {
        return new Item.Properties().durability(1);
    }

    public static final class ElecSword extends HbmSwordItem implements Powered {
        ElecSword() {
            super(MeleeSpecials.ELEC, 12.5F - 1F, AdvancedToolRegistration.SWORD_SPEED, properties());
        }

        @Override public boolean canOperate(ItemStack stack) { return hasPower(stack); }
        @Override public boolean canBeDepleted() { return false; }
        @Override public boolean isBarVisible(ItemStack stack) { return barVisible(stack); }
        @Override public int getBarWidth(ItemStack stack) { return barWidth(stack); }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return hasPower(stack) ? super.getDestroySpeed(stack, state) : 1.0F;
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            boolean powered = hasPower(stack);
            if (!powered) return true;
            boolean result = super.hurtEnemy(stack, target, attacker);
            if (!attacker.level().isClientSide) dischargeBattery(stack, CONSUMPTION);
            return result;
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
            if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F && hasPower(stack)) dischargeBattery(stack, CONSUMPTION);
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            addChargeLine(tooltip, stack);
            super.appendHoverText(stack, level, tooltip, flag);
        }
    }

    public static final class ElecPickaxe extends HbmPickaxeItem implements Powered {
        ElecPickaxe() {
            super(MeleeSpecials.ELEC, 6F - 1F, AdvancedToolRegistration.PICKAXE_SPEED, properties());
        }

        @Override public boolean canOperate(ItemStack stack) { return hasPower(stack); }
        @Override public boolean canBeDepleted() { return false; }
        @Override public boolean isBarVisible(ItemStack stack) { return barVisible(stack); }
        @Override public int getBarWidth(ItemStack stack) { return barWidth(stack); }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return hasPower(stack) ? super.getDestroySpeed(stack, state) : 1.0F;
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (!hasPower(stack)) return true;
            boolean result = super.hurtEnemy(stack, target, attacker);
            if (!attacker.level().isClientSide) dischargeBattery(stack, CONSUMPTION);
            return result;
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
            if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F && hasPower(stack)) dischargeBattery(stack, CONSUMPTION);
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            addChargeLine(tooltip, stack);
            super.appendHoverText(stack, level, tooltip, flag);
        }
    }

    public static final class ElecAxe extends HbmAxeItem implements Powered {
        ElecAxe() {
            super(MeleeSpecials.ELEC, 10F - 1F, AdvancedToolRegistration.AXE_SPEED, properties());
        }

        @Override public boolean canOperate(ItemStack stack) { return hasPower(stack); }
        @Override public boolean canBeDepleted() { return false; }
        @Override public boolean isBarVisible(ItemStack stack) { return barVisible(stack); }
        @Override public int getBarWidth(ItemStack stack) { return barWidth(stack); }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return hasPower(stack) ? super.getDestroySpeed(stack, state) : 1.0F;
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (!hasPower(stack)) return true;
            boolean result = super.hurtEnemy(stack, target, attacker);
            if (!attacker.level().isClientSide) dischargeBattery(stack, CONSUMPTION);
            return result;
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
            if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F && hasPower(stack)) dischargeBattery(stack, CONSUMPTION);
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            addChargeLine(tooltip, stack);
            super.appendHoverText(stack, level, tooltip, flag);
        }
    }

    public static final class ElecShovel extends HbmShovelItem implements Powered {
        ElecShovel() {
            super(MeleeSpecials.ELEC, 5F - 1F, AdvancedToolRegistration.SHOVEL_SPEED, properties());
        }

        @Override public boolean canOperate(ItemStack stack) { return hasPower(stack); }
        @Override public boolean canBeDepleted() { return false; }
        @Override public boolean isBarVisible(ItemStack stack) { return barVisible(stack); }
        @Override public int getBarWidth(ItemStack stack) { return barWidth(stack); }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return hasPower(stack) ? super.getDestroySpeed(stack, state) : 1.0F;
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (!hasPower(stack)) return true;
            boolean result = super.hurtEnemy(stack, target, attacker);
            if (!attacker.level().isClientSide) dischargeBattery(stack, CONSUMPTION);
            return result;
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
            if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F && hasPower(stack)) dischargeBattery(stack, CONSUMPTION);
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            addChargeLine(tooltip, stack);
            super.appendHoverText(stack, level, tooltip, flag);
        }
    }
}
