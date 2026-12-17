package com.hbm.port.material.tool.elec;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the four electric tools. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ElecToolsGameTests {
    private static final List<String> IDS = List.of("elec_sword", "elec_pickaxe", "elec_axe", "elec_shovel");

    private static ItemStack stack(String id) {
        return new ItemStack(ElecTools.item(id));
    }

    @GameTest(template = "empty")
    public static void toolsAreBatteryItemsWithTheOriginalValues(GameTestHelper helper) {
        for (String id : IDS) {
            Item item = ElecTools.item(id);
            if (!(item instanceof IBatteryItem battery)) { helper.fail(id + " is not a battery item"); return; }
            ItemStack stack = stack(id);
            if (stack.getMaxStackSize() != 1) { helper.fail(id + " must not stack"); return; }
            if (battery.getMaxCharge(stack) != 500_000L || battery.getChargeRate(stack) != 1_000L
                    || battery.getDischargeRate(stack) != 0L) {
                helper.fail(id + " has the wrong power values"); return;
            }
            if (battery.getCharge(stack) != 500_000L) { helper.fail(id + " must spawn fully charged"); return; }
            if (item.canBeDepleted() || stack.isBarVisible()) { helper.fail(id + " must start with no bar and never deplete"); return; }
            battery.dischargeBattery(stack, 250_000L);
            if (battery.getCharge(stack) != 250_000L || !stack.isBarVisible() || stack.getBarWidth() != 7) {
                helper.fail(id + " did not show the half charge: " + stack.getBarWidth()); return;
            }
            battery.dischargeBattery(stack, 900_000L);
            if (battery.getCharge(stack) != 0L) { helper.fail(id + " charge went below zero"); return; }
            battery.chargeBattery(stack, 1_500L);
            if (battery.getCharge(stack) != 1_500L) { helper.fail(id + " did not charge"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void miningCostsChargeAndEmptyToolsAreSlow(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockState stone = Blocks.STONE.defaultBlockState();
        ItemStack pick = stack("elec_pickaxe");
        Item item = pick.getItem();
        float fast = item.getDestroySpeed(pick, stone);
        if (fast < 20F) { helper.fail("A charged drill must mine fast: " + fast); return; }
        item.mineBlock(pick, helper.getLevel(), stone, pos, player);
        if (((IBatteryItem) item).getCharge(pick) != 499_900L) { helper.fail("One block must cost 100 HE: " + ((IBatteryItem) item).getCharge(pick)); return; }
        // Air-like blocks (hardness 0) are free.
        item.mineBlock(pick, helper.getLevel(), Blocks.TORCH.defaultBlockState(), pos, player);
        if (((IBatteryItem) item).getCharge(pick) != 499_900L) { helper.fail("Zero hardness blocks must be free"); return; }
        ((IBatteryItem) item).setCharge(pick, 99L);
        if (item.getDestroySpeed(pick, stone) != 1.0F) { helper.fail("An empty drill must mine at hand speed"); return; }
        item.mineBlock(pick, helper.getLevel(), stone, pos, player);
        if (((IBatteryItem) item).getCharge(pick) != 99L) { helper.fail("An empty drill must not drain further"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hittingCostsCharge(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        Pig pig = helper.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(2, 1, 2));
        ItemStack sword = stack("elec_sword");
        Item item = sword.getItem();
        item.hurtEnemy(sword, pig, player);
        if (((IBatteryItem) item).getCharge(sword) != 499_900L) { helper.fail("One hit must cost 100 HE"); return; }
        ((IBatteryItem) item).setCharge(sword, 50L);
        item.hurtEnemy(sword, pig, player);
        if (((IBatteryItem) item).getCharge(sword) != 50L) { helper.fail("An empty stunstick must not drain"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesExist(GameTestHelper helper) {
        for (String name : IDS) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isEmpty()) {
                helper.fail("Missing recipe " + name); return;
            }
        }
        helper.succeed();
    }
}
