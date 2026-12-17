package com.hbm.port.material.tool.special;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.items.tool.ItemBlowtorch}: the gas blowtorch and the acetylene welding
 * torch.
 *
 * <p>Original numbers, kept exactly:</p>
 * <ul>
 *   <li>blowtorch: {@code Fluids.GAS}, 4,000 mB tank, 250 mB per successful tool action, starts
 *       full.</li>
 *   <li>acetylene torch: {@code Fluids.UNSATURATEDS} 8,000 mB and {@code Fluids.OXYGEN} 16,000 mB,
 *       20 mB + 10 mB per successful tool action, starts full.</li>
 *   <li>{@code IFillableItem.tryFill} accepts at most 50 mB per call.</li>
 *   <li>No durability; the durability bar displays the remaining fill fraction.</li>
 * </ul>
 *
 * <p>Fill is stored the way the original stored it: one integer tag per fluid, keyed by the numeric
 * fluid id ({@code Integer.toString(type.getID())}). The original also migrated legacy name keys;
 * that branch only existed for worlds carried over from older HBM versions, so the port starts at
 * the id keys directly. The fill is only initialised when the stack has no tag at all, matching
 * {@code getFill}: a stack with a tag but without the key reads 0 (that is how
 * {@code ItemBlowtorch.getEmptyTool} produced an empty tool).</p>
 *
 * <p>Right-click: the original required enough gas before calling
 * {@code IToolable.onScrew(..., ToolType.TORCH)} and then spent the gas; the port also routes
 * {@link ISpecialRepairable} blocks through the same action, because the original 1.7.10
 * {@code MachineFluidTank}/{@code MachineRefinery}/{@code BlockLanternBehemoth} implemented their
 * torch repair inside {@code onScrew}. Repair consumes the block's repair materials from the
 * player's inventory and the same gas cost as any other torch action.</p>
 */
public class BlowtorchItem extends Item implements com.hbm.port.api.fluid.IFillableItem {
    /** {@code Fluids.GAS} capacity of the blowtorch. */
    public static final int GAS_CAPACITY = 4_000;
    /** Gas spent per blowtorch tool action. */
    public static final int GAS_COST = 250;
    /** {@code Fluids.UNSATURATEDS} capacity of the acetylene torch. */
    public static final int UNSATURATEDS_CAPACITY = 8_000;
    /** {@code Fluids.UNSATURATEDS} spent per acetylene torch action. */
    public static final int UNSATURATEDS_COST = 20;
    /** {@code Fluids.OXYGEN} capacity of the acetylene torch. */
    public static final int OXYGEN_CAPACITY = 16_000;
    /** {@code Fluids.OXYGEN} spent per acetylene torch action. */
    public static final int OXYGEN_COST = 10;
    /** {@code ItemBlowtorch.tryFill}: at most 50 mB per fill call. */
    public static final int FILL_RATE = 50;

    private final boolean acetylene;

    public BlowtorchItem(boolean acetylene) {
        super(new Item.Properties().stacksTo(1));
        this.acetylene = acetylene;
    }

    public boolean isAcetylene() {
        return this.acetylene;
    }

    /** {@code FluidType} whose tank this variant has, or {@code null} for the other variant. */
    public HbmFluid[] fluids() {
        return this.acetylene
                ? new HbmFluid[] {HbmFluids.UNSATURATEDS, HbmFluids.OXYGEN}
                : new HbmFluid[] {HbmFluids.GAS};
    }

    /** {@code getMaxFill(FluidType)}. */
    public static int getMaxFill(HbmFluid fluid) {
        if (fluid == HbmFluids.GAS) return GAS_CAPACITY;
        if (fluid == HbmFluids.UNSATURATEDS) return UNSATURATEDS_CAPACITY;
        if (fluid == HbmFluids.OXYGEN) return OXYGEN_CAPACITY;
        return 0;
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
        if (fluid == null) return false;
        return this.acetylene
                ? fluid == HbmFluids.UNSATURATEDS || fluid == HbmFluids.OXYGEN
                : fluid == HbmFluids.GAS;
    }

    /** {@code getFill(ItemStack, FluidType)}; a fresh stack, or a missing key, is at full capacity. */
    public int getFill(ItemStack stack, HbmFluid fluid) {
        if (!stack.hasTag()) {
            initNbt(stack);
        }
        String key = Integer.toString(fluid.getId());
        CompoundTag tag = stack.getTag();
        if (!tag.contains(key)) setFill(stack, fluid, getMaxFill(fluid));
        return tag.getInt(key);
    }

    /** {@code setFill(ItemStack, FluidType, int)}. */
    public void setFill(ItemStack stack, HbmFluid fluid, int fill) {
        stack.getOrCreateTag().putInt(Integer.toString(fluid.getId()), fill);
    }

    /** {@code initNBT}: both torch variants start full. */
    public void initNbt(ItemStack stack) {
        stack.setTag(new CompoundTag());
        for (HbmFluid fluid : this.fluids()) {
            setFill(stack, fluid, getMaxFill(fluid));
        }
    }

    /** {@code tryFill}; returns the amount that did not fit. */
    @Override
    public int tryFill(HbmFluid fluid, int amount, ItemStack stack) {
        if (!acceptsFluid(fluid)) return amount;

        int toFill = Math.min(amount, FILL_RATE);
        toFill = Math.min(toFill, getMaxFill(fluid) - getFill(stack, fluid));
        setFill(stack, fluid, getFill(stack, fluid) + toFill);
        return amount - toFill;
    }

    /** {@code ItemBlowtorch.getEmptyTool}. */
    public ItemStack getEmptyTool() {
        ItemStack stack = new ItemStack(this);
        stack.setTag(new CompoundTag());
        for (HbmFluid fluid : this.fluids()) {
            setFill(stack, fluid, 0);
        }
        return stack;
    }

    /** The gas check at the top of {@code onItemUse}. */
    public boolean hasFuel(ItemStack stack) {
        if (this.acetylene) {
            return getFill(stack, HbmFluids.UNSATURATEDS) >= UNSATURATEDS_COST
                    && getFill(stack, HbmFluids.OXYGEN) >= OXYGEN_COST;
        }
        return getFill(stack, HbmFluids.GAS) >= GAS_COST;
    }

    /** The post-action fuel deduction of {@code onItemUse}. */
    public void consumeFuel(ItemStack stack) {
        if (this.acetylene) {
            setFill(stack, HbmFluids.UNSATURATEDS,
                    getFill(stack, HbmFluids.UNSATURATEDS) - UNSATURATEDS_COST);
            setFill(stack, HbmFluids.OXYGEN, getFill(stack, HbmFluids.OXYGEN) - OXYGEN_COST);
        } else {
            setFill(stack, HbmFluids.GAS, getFill(stack, HbmFluids.GAS) - GAS_COST);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        ItemStack stack = context.getItemInHand();
        if (!hasFuel(stack)) return InteractionResult.PASS;

        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        BlockState state = level.getBlockState(pos);
        float hitX = (float) (context.getClickLocation().x - pos.getX());
        float hitY = (float) (context.getClickLocation().y - pos.getY());
        float hitZ = (float) (context.getClickLocation().z - pos.getZ());

        boolean handled = false;
        if (state.getBlock() instanceof ISpecialToolable toolable) {
            handled = toolable.onToolUse(level, player, pos, side, hitX, hitY, hitZ, SpecialToolType.TORCH);
        }
        if (!handled && state.getBlock() instanceof ISpecialRepairable repairable) {
            handled = tryRepair(repairable, level, pos, state, player);
        }
        if (!handled) return InteractionResult.PASS;

        if (!level.isClientSide) consumeFuel(stack);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Port of {@code IRepairable.tryRepairMultiblock}: damaged, all repair materials present, then
     * consume them and repair. The original overlay message has no ported GUI, so a missing material
     * simply leaves the action unused like any other failed {@code onScrew}.
     */
    public static boolean tryRepair(ISpecialRepairable repairable, Level level, BlockPos pos, BlockState state,
            Player player) {
        if (!repairable.isDamaged(level, pos, state)) return false;

        List<ItemStack> materials = repairable.getRepairMaterials(level, pos, state);
        if (materials == null || !hasMaterials(player, materials)) return false;

        if (!level.isClientSide) {
            consumeMaterials(player, materials);
            repairable.repair(level, pos, state, player);
        }
        return true;
    }

    /** InventoryUtil.doesPlayerHaveAStacks(player, list, false). */
    public static boolean hasMaterials(Player player, List<ItemStack> materials) {
        List<ItemStack> inventory = new ArrayList<>();
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty()) inventory.add(stack.copy());
        }
        for (ItemStack required : materials) {
            if (required.isEmpty()) continue;
            int remaining = required.getCount();
            for (ItemStack candidate : inventory) {
                if (remaining <= 0) break;
                if (candidate.isEmpty() || !ItemStack.isSameItemSameTags(candidate, required)) continue;
                int taken = Math.min(remaining, candidate.getCount());
                candidate.shrink(taken);
                remaining -= taken;
            }
            if (remaining > 0) return false;
        }
        return true;
    }

    /** InventoryUtil.doesPlayerHaveAStacks(player, list, true). */
    public static void consumeMaterials(Player player, List<ItemStack> materials) {
        for (ItemStack required : materials) {
            if (required.isEmpty()) continue;
            int remaining = required.getCount();
            for (ItemStack candidate : player.getInventory().items) {
                if (remaining <= 0) break;
                if (candidate.isEmpty() || !ItemStack.isSameItemSameTags(candidate, required)) continue;
                int taken = Math.min(remaining, candidate.getCount());
                candidate.shrink(taken);
                remaining -= taken;
            }
        }
    }

    /** {@code getDurabilityForDisplay}: the bar shows the remaining fill fraction. */
    public float fillFraction(ItemStack stack) {
        if (this.acetylene) {
            return Math.min((float) getFill(stack, HbmFluids.UNSATURATEDS) / UNSATURATEDS_CAPACITY,
                    (float) getFill(stack, HbmFluids.OXYGEN) / OXYGEN_CAPACITY);
        }
        return (float) getFill(stack, HbmFluids.GAS) / GAS_CAPACITY;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return fillFraction(stack) < 1.0F;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        float fraction = fillFraction(stack);
        return Math.max(fraction > 0.0F ? 1 : 0, Math.round(13.0F * fraction));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.acetylene) {
            tooltip.add(Component.literal(gauge(stack, HbmFluids.UNSATURATEDS)).withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.literal(gauge(stack, HbmFluids.OXYGEN)).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.literal(gauge(stack, HbmFluids.GAS)).withStyle(ChatFormatting.YELLOW));
        }
    }

    /** {@code getFillGauge}: "Fluid: 4,000 / 4,000". */
    private static String gauge(ItemStack stack, HbmFluid fluid) {
        BlowtorchItem torch = (BlowtorchItem) stack.getItem();
        return Component.translatable(fluid.getUnlocalizedName()).getString() + ": "
                + String.format(Locale.US, "%,d", torch.getFill(stack, fluid)) + " / "
                + String.format(Locale.US, "%,d", getMaxFill(fluid));
    }
}
