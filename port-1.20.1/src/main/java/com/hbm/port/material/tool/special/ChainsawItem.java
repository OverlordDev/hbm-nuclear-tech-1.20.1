package com.hbm.port.material.tool.special;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.material.tool.ability.AbilityItems;
import com.hbm.port.material.tool.ability.AvailableAbilities;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IBaseAbility;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.items.tool.ItemChainsaw} / {@code ItemToolAbilityFueled}.
 *
 * <p>Original construction: {@code new ItemChainsaw(25, -0.05, tMatChainsaw, EnumToolType.AXE, 5000,
 * 1, 250, DIESEL, DIESEL_CRACK, KEROSENE, BIOFUEL, GASOLINE, GASOLINE_LEADED, PETROIL,
 * PETROIL_LEADED, COALGAS, COALGAS_LEADED)} with {@code tMatChainsaw = (harvest 3, uses 1500,
 * efficiency 50, damage 22, enchantability 0)} and the abilities SILK 0, RECURSION 2, CHAINSAW 1,
 * BEHEADER 0.</p>
 *
 * <p>The fuel tank is the durability: {@code ItemToolAbilityFueled} called {@code setMaxDamage(1)}
 * and overrode {@code setDamage} to subtract {@code damage * consumption} from the 5,000 mB tank.
 * The port keeps {@code maxDamage = 1} (so the stack is a damageable single item with the same NBT
 * shape) and converts every durability point into one mB of fuel in {@link #mineBlock} and
 * {@link #hurtEnemy}. {@code canBeDepleted()} is false so the nominal one-point durability can never
 * break the item through a vanilla path; the bar shows the fuel level instead, exactly like the
 * original {@code showDurabilityBar}/{@code getDurabilityForDisplay}.</p>
 *
 * <p>Attack damage: the 1.7.10 {@code ItemToolAbility.getItemAttributeModifiers} put the constructor
 * value 25 straight into the attack-damage modifier (base player damage 1 on top), so the port also
 * uses 25 as the modifier. The original movement modifier ({@code -0.05}, operation 1) is kept as a
 * multiply-total movement-speed modifier. Attack speed did not exist in 1.7.10; the port uses the
 * vanilla axe value of -3.0, like the other ported axes.</p>
 *
 * <p>Only the fuels that exist in the port are listed in {@link #ACCEPTED_FUELS}: DIESEL and
 * KEROSENE. The other eight original ids are not registered yet, so they cannot be accepted; this is
 * recorded in {@code merge/tools/NOTES.md}.</p>
 */
public class ChainsawItem extends AxeItem implements IAbilityTool, com.hbm.port.api.fluid.IFillableItem {
    /** {@code ItemToolAbilityFueled.maxFuel}. */
    public static final int MAX_FUEL = 5_000;
    /** {@code ItemToolAbilityFueled.consumption}. */
    public static final int CONSUMPTION = 1;
    /** {@code ItemToolAbilityFueled.fillRate}. */
    public static final int FILL_RATE = 250;
    /** The original accepted fuels that exist in the port. */
    public static final HbmFluid[] ACCEPTED_FUELS = {HbmFluids.DIESEL, HbmFluids.KEROSENE};

    /** {@code MainRegistry.tMatChainsaw}: harvest 3, uses 1500, efficiency 50, enchantability 0. */
    public static final Tier CHAINSAW_TIER = new Tier() {
        @Override public int getUses() { return 1_500; }
        @Override public float getSpeed() { return 50.0F; }
        @Override public float getAttackDamageBonus() { return 0.0F; }
        @Override public int getLevel() { return 3; }
        @Override public int getEnchantmentValue() { return 0; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    };

    /** 1.7.10 used the same modifier UUID for the movement modifier; a fixed one is enough here. */
    private static final UUID MOVEMENT_SPEED_UUID = UUID.fromString("6f2f0f43-9f6b-4c26-9c62-5d9c3f1b2a71");
    private static final float ATTACK_DAMAGE = 25.0F;
    private static final float ATTACK_SPEED = -3.0F;
    private static final float MOVEMENT = -0.05F;

    private final AvailableAbilities abilities = new AvailableAbilities().addToolAbilities();

    public ChainsawItem() {
        super(CHAINSAW_TIER, ATTACK_DAMAGE, ATTACK_SPEED, new Item.Properties().durability(1));
        this.addAbility(IToolHarvestAbility.SILK, 0);
        this.addAbility(IToolAreaAbility.RECURSION, 2);
        this.addAbility(ChainsawWeaponAbility.CHAINSAW, 1);
        this.addAbility(com.hbm.port.material.tool.ability.IWeaponAbility.BEHEADER, 0);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    @Override public AvailableAbilities abilities() { return this.abilities; }

    public ChainsawItem addAbility(IBaseAbility ability, int level) {
        AbilityItems.addAbility(this, ability, level);
        return this;
    }

    // region fuel

    /**
     * {@code ItemToolAbilityFueled.getFill}; a fresh stack, or a missing fuel key, starts full.
     * 1.7.10 only initialised a completely absent tag, but ability presets are written to the same
     * tag in 1.20.1, so a tag without the key must not read as an empty tank.
     */
    public int getFuel(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains("fuel")) {
            setFuel(stack, MAX_FUEL);
            return MAX_FUEL;
        }
        return stack.getTag().getInt("fuel");
    }

    /** {@code ItemToolAbilityFueled.setFill}. */
    public void setFuel(ItemStack stack, int fuel) {
        stack.getOrCreateTag().putInt("fuel", Math.max(0, Math.min(fuel, MAX_FUEL)));
    }

    @Override
    public boolean acceptsFluid(HbmFluid fluid, ItemStack stack) {
        return acceptsFluid(fluid);
    }

    @Override
    public boolean providesFluid(HbmFluid fluid, ItemStack stack) {
        return false;
    }

    @Override
    public int tryEmpty(HbmFluid fluid, int amount, ItemStack stack) {
        return amount;
    }

    /** {@code acceptsFluid(FluidType, ItemStack)}. */
    public boolean acceptsFluid(HbmFluid fluid) {
        for (HbmFluid accepted : ACCEPTED_FUELS) {
            if (accepted == fluid) return true;
        }
        return false;
    }

    /** {@code tryFill}; returns the amount that did not fit. */
    @Override
    public int tryFill(HbmFluid fluid, int amount, ItemStack stack) {
        if (!acceptsFluid(fluid)) return amount;

        int toFill = Math.min(amount, FILL_RATE);
        toFill = Math.min(toFill, MAX_FUEL - getFuel(stack));
        setFuel(stack, getFuel(stack) + toFill);
        return amount - toFill;
    }

    /** {@code ItemToolAbilityFueled.getEmptyTool}. */
    public ItemStack getEmptyTool() {
        ItemStack stack = new ItemStack(this);
        stack.setTag(new CompoundTag());
        setFuel(stack, 0);
        return stack;
    }

    @Override public boolean canOperate(ItemStack stack) { return getFuel(stack) >= CONSUMPTION; }

    @Override public boolean canBeDepleted() { return false; }

    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) { return false; }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (!canOperate(stack)) return 1.0F;
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F) {
            consumeFuel(stack, CONSUMPTION);
        }
        return true;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        AbilityItems.applyWeaponAbilities(this, stack, target, attacker);
        if (!attacker.level().isClientSide) consumeFuel(stack, CONSUMPTION);
        return true;
    }

    private void consumeFuel(ItemStack stack, int amount) {
        setFuel(stack, getFuel(stack) - amount);
    }

    // endregion fuel

    // region tool behaviour

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        return AbilityItems.onBlockStartBreak(this, stack, pos, player);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return AbilityItems.isCorrectToolForDrops(this, stack, state, super.isCorrectToolForDrops(stack, state));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return AbilityItems.isFoil(this, stack, super.isFoil(stack));
    }

    // endregion tool behaviour

    // region display

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getFuel(stack) < MAX_FUEL;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int fuel = getFuel(stack);
        return Math.max(fuel > 0 ? 1 : 0, Math.round(13.0F * fuel / MAX_FUEL));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Fuel: " + String.format(Locale.US, "%,d", getFuel(stack))
                + "/" + String.format(Locale.US, "%,d", MAX_FUEL) + "mB").withStyle(ChatFormatting.GOLD));
        for (HbmFluid fluid : ACCEPTED_FUELS) {
            tooltip.add(Component.literal("- " + Component.translatable(fluid.getUnlocalizedName()).getString())
                    .withStyle(ChatFormatting.YELLOW));
        }
        AbilityItems.appendHoverText(this, tooltip);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);

        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier",
                ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier",
                ATTACK_SPEED, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(MOVEMENT_SPEED_UUID, "Tool modifier",
                MOVEMENT, AttributeModifier.Operation.MULTIPLY_TOTAL));
        return builder.build();
    }

    // endregion display
}
