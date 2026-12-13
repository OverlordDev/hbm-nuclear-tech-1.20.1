package com.hbm.port.material.tool.special;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Port of {@code com.hbm.items.tool.ItemTooling} for the screwdriver and the hand drill.
 *
 * <p>Original values: {@code new ItemTooling(ToolType.SCREWDRIVER, 100)},
 * {@code (SCREWDRIVER, 0)}, {@code (HAND_DRILL, 100)} and {@code (HAND_DRILL, 0)}. A durability of
 * 0 is the desh "unbreakable" variant: {@code ItemCraftingDegradation} applied
 * {@code setMaxDamage(0)}, and {@code onItemUse} only damaged the stack when
 * {@code getMaxDamage() > 0}. The durability-100 variants wear exactly one point per successful
 * tool action.</p>
 *
 * <p>1.7.10 dispatched to {@code IToolable.onScrew}; a ported block opts in through
 * {@link ISpecialToolable}. Because no 1.7.10 {@code IToolable} block is ported yet, the screwdriver
 * also falls back to rotating a horizontally facing block, which is the behaviour the original
 * screwdriver had on machine blocks. The hand drill has no generic fallback: its original
 * {@code HAND_DRILL} action only ever existed on {@code IToolable} blocks (e.g. MachinePress
 * dismantling).</p>
 *
 * <p>{@code ItemCraftingDegradation.hasContainerItem}/{@code getContainerItem} are preserved through
 * the 1.20.1 crafting-remainder hooks: using the tool in a recipe returns the same tool with one
 * extra damage point. {@code setNoRepair()} is preserved by leaving
 * {@link #isValidRepairItem(ItemStack, ItemStack)} {@code false}.</p>
 */
public class SpecialToolItem extends Item {
    private final SpecialToolType toolType;

    public SpecialToolItem(SpecialToolType toolType, int durability) {
        super(durability > 0
                ? new Item.Properties().stacksTo(1).durability(durability)
                : new Item.Properties().stacksTo(1));
        this.toolType = toolType;
    }

    public SpecialToolType toolType() {
        return this.toolType;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        float hitX = (float) (context.getClickLocation().x - pos.getX());
        float hitY = (float) (context.getClickLocation().y - pos.getY());
        float hitZ = (float) (context.getClickLocation().z - pos.getZ());

        if (!this.applyTool(level, player, pos, side, hitX, hitY, hitZ)) return InteractionResult.PASS;

        ItemStack stack = context.getItemInHand();
        if (!level.isClientSide && this.getMaxDamage() > 0) {
            stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(context.getHand()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** One {@code IToolable.onScrew} dispatch plus the port's screwdriver rotation fallback. */
    protected boolean applyTool(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ISpecialToolable toolable
                && toolable.onToolUse(level, player, pos, side, hitX, hitY, hitZ, this.toolType)) {
            return true;
        }
        return this.toolType == SpecialToolType.SCREWDRIVER && rotateHorizontal(level, pos, state);
    }

    /**
     * Rotates a block that has a horizontal facing, clockwise. This is the port's stand-in for the
     * 1.7.10 screwdriver machine-rotation actions, which lived in each block's {@code onScrew}.
     */
    protected static boolean rotateHorizontal(Level level, BlockPos pos, BlockState state) {
        DirectionProperty property = null;
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            property = BlockStateProperties.HORIZONTAL_FACING;
        } else if (state.hasProperty(BlockStateProperties.FACING)
                && isHorizontal(BlockStateProperties.FACING)) {
            property = BlockStateProperties.FACING;
        }
        if (property == null || !state.hasProperty(property)) return false;

        Direction rotated = state.getValue(property).getClockWise();
        if (!level.isClientSide) level.setBlockAndUpdate(pos, state.setValue(property, rotated));
        return true;
    }

    private static boolean isHorizontal(DirectionProperty property) {
        for (Direction direction : property.getPossibleValues()) {
            if (direction.getAxis().isVertical()) return false;
        }
        return true;
    }

    /** {@code ItemCraftingDegradation.hasContainerItem}. */
    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    /** {@code ItemCraftingDegradation.getContainerItem}: the tool itself, one point more worn. */
    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        ItemStack remainder = stack.copy();
        if (this.getMaxDamage() > 0) remainder.setDamageValue(remainder.getDamageValue() + 1);
        return remainder;
    }

    /** {@code setNoRepair()}: the original tools cannot be repaired in an anvil. */
    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return false;
    }
}
