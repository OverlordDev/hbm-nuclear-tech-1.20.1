package com.hbm.port.material.tool;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.material.tool.ability.AbilityItems;
import com.hbm.port.material.tool.ability.AvailableAbilities;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IBaseAbility;
import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@link PickaxeItem} with the exact float attack damage of the original {@code ItemToolAbility}.
 * The 1.20.1 pickaxe constructor accepts the damage as an {@code int}, but the original titanium
 * pickaxe total is 4.5, so the main-hand attack damage modifier is rebuilt from the stored float.
 *
 * <p>The constructor argument is the 1.20.1 attack damage modifier (total minus the player's
 * base 1). No movement speed modifier is emitted, matching the original {@code movement = 0}.</p>
 *
 * <p>The HBM ability layer lives in {@link IAbilityTool}: area/harvest abilities run from
 * {@link #onBlockStartBreak} and weapon abilities from {@link #hurtEnemy}, as the original
 * {@code ItemToolAbility} did. Attack damage, attack speed, durability and enchantability are
 * unchanged.</p>
 */
public class HbmPickaxeItem extends PickaxeItem implements IAbilityTool {
    private final float attackDamageModifier;
    private final float attackSpeedModifier;
    private final AvailableAbilities abilities = new AvailableAbilities().addToolAbilities();

    public HbmPickaxeItem(Tier tier, float attackDamageModifier, float attackSpeedModifier) {
        this(tier, attackDamageModifier, attackSpeedModifier, new Item.Properties());
    }

    /** Overload for the advanced tools, whose 1.7.10 stack size of one is not implied by uses 0. */
    public HbmPickaxeItem(Tier tier, float attackDamageModifier, float attackSpeedModifier, Item.Properties properties) {
        super(tier, (int) attackDamageModifier, attackSpeedModifier, properties);
        this.attackDamageModifier = attackDamageModifier;
        this.attackSpeedModifier = attackSpeedModifier;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    @Override public AvailableAbilities abilities() { return abilities; }

    public HbmPickaxeItem addAbility(IBaseAbility ability, int level) {
        AbilityItems.addAbility(this, ability, level);
        return this;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier",
                attackDamageModifier, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier",
                attackSpeedModifier, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        return AbilityItems.onBlockStartBreak(this, stack, pos, player);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return AbilityItems.isCorrectToolForDrops(this, stack, state, super.isCorrectToolForDrops(stack, state));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        AbilityItems.applyWeaponAbilities(this, stack, target, attacker);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return AbilityItems.isFoil(this, stack, super.isFoil(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        AbilityItems.appendHoverText(this, tooltip);
    }
}
