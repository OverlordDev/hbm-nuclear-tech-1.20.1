package com.hbm.port.material.tool;

import com.hbm.port.material.tool.ability.AbilityItems;
import com.hbm.port.material.tool.ability.AvailableAbilities;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IBaseAbility;
import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plain {@link AxeItem} plus the HBM ability layer. The constructor values, attributes, durability
 * and enchantability are exactly those of the vanilla axe the port already used; only the ability
 * hooks are added.
 */
public class HbmAxeItem extends AxeItem implements IAbilityTool {
    private final AvailableAbilities abilities = new AvailableAbilities().addToolAbilities();

    public HbmAxeItem(Tier tier, float attackDamage, float attackSpeed) {
        this(tier, attackDamage, attackSpeed, new Item.Properties());
    }

    /** Overload for the advanced tools, whose 1.7.10 stack size of one is not implied by uses 0. */
    public HbmAxeItem(Tier tier, float attackDamage, float attackSpeed, Item.Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }

    @Override public AvailableAbilities abilities() { return abilities; }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    public HbmAxeItem addAbility(IBaseAbility ability, int level) {
        AbilityItems.addAbility(this, ability, level);
        return this;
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
