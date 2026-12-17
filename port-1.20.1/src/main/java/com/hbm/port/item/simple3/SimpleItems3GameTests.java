package com.hbm.port.item.simple3;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for fertilizer, fuse, polaroid and the dead man's explosive. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SimpleItems3GameTests {
    @GameTest(template = "empty")
    public static void itemsAreRegistered(GameTestHelper helper) {
        for (String id : List.of("powder_fertilizer", "fuse", "polaroid", "detonator_de")) {
            if (SimpleItems3.item(id) == null) { helper.fail("Missing " + id); return; }
        }
        if (new ItemStack(SimpleItems3.item("polaroid")).getMaxStackSize() != 1
                || new ItemStack(SimpleItems3.item("detonator_de")).getMaxStackSize() != 1
                || new ItemStack(SimpleItems3.item("fuse")).getMaxStackSize() != 64) {
            helper.fail("Stack sizes are wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fertilizerGrowsTheWholeCube(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos farm = new BlockPos(2, 1, 2);
        for (int dx = -1; dx <= 1; dx++) helper.setBlock(farm.offset(dx, 0, 0), Blocks.FARMLAND);
        for (int dx = -1; dx <= 1; dx++) helper.setBlock(farm.offset(dx, 1, 0), Blocks.MELON_STEM.defaultBlockState().setValue(StemBlock.AGE, 0));
        ItemStack stack = new ItemStack(SimpleItems3.item("powder_fertilizer"), 2);
        BlockPos abs = helper.absolutePos(farm);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
        stack.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit));
        int grown = 0;
        for (int dx = -1; dx <= 1; dx++) {
            if (helper.getLevel().getBlockState(abs.offset(dx, 1, 0)).getValue(StemBlock.AGE) > 0) grown++;
        }
        if (grown != 3) { helper.fail("Only " + grown + " of 3 crops grew"); return; }
        if (stack.getCount() != 1) { helper.fail("One powder must be consumed, left " + stack.getCount()); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void polaroidProtectsTheWeak(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack stack = new ItemStack(SimpleItems3.item("polaroid"));
        player.setHealth(4F);
        stack.getItem().inventoryTick(stack, helper.getLevel(), player, 0, true);
        var effect = player.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
        if (effect == null || effect.getAmplifier() != 2) { helper.fail("No resistance III below five hearts: " + effect); return; }
        player.removeAllEffects();
        player.setHealth(20F);
        stack.getItem().inventoryTick(stack, helper.getLevel(), player, 0, true);
        if (player.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE) != null) {
            helper.fail("Healthy holders must not get resistance"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void droppedDetonatorExplodes(GameTestHelper helper) {
        ItemStack stack = new ItemStack(SimpleItems3.item("detonator_de"));
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        ItemEntity drop = new ItemEntity(helper.getLevel(), pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, stack);
        helper.getLevel().addFreshEntity(drop);
        boolean handled = stack.getItem().onEntityItemUpdate(stack, drop);
        if (!handled || !drop.isRemoved()) { helper.fail("The dropped detonator was not consumed by the blast"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesExist(GameTestHelper helper) {
        for (String name : List.of("fuse", "polaroid", "detonator_de", "powder_fertilizer", "powder_fertilizer_ash")) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isEmpty()) {
                helper.fail("Missing recipe " + name); return;
            }
        }
        helper.succeed();
    }
}
