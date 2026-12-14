package com.hbm.port.block.door2;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.machine.keyforgemisc.KeyForgeMiscRegistration;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Doors2GameTests {
    @GameTest(template = "empty") public static void cargo(GameTestHelper h) {
        check(h, "cargo_door", DoorType.CARGO_DOOR, 5, 50, 60, 3, 3, 0, 6, 1);
    }
    @GameTest(template = "empty") public static void fire(GameTestHelper h) {
        check(h, "fire_door", DoorType.FIRE_DOOR, 10, 1000, 160, 4, 3, 0, 12, 5);
    }
    @GameTest(template = "empty") public static void vehicle(GameTestHelper h) {
        check(h, "large_vehicle_door", DoorType.LARGE_VEHICLE_DOOR, 10, 1000, 60, 7, 6, 0, 42, 4);
    }
    @GameTest(template = "empty") public static void containment(GameTestHelper h) {
        check(h, "qe_containment", DoorType.QE_CONTAINMENT, 10, 1000, 160, 3, 3, 0, 9, 3);
    }
    @GameTest(template = "empty") public static void slider(GameTestHelper h) {
        check(h, "qe_sliding_door", DoorType.QE_SLIDING, 10, 1000, 10, 2, 2, 0, 4, 5);
    }
    @GameTest(template = "empty") public static void airlock(GameTestHelper h) {
        check(h, "round_airlock_door", DoorType.ROUND_AIRLOCK_DOOR, 10, 1000, 60, 4, 4, 0, 16, 3);
    }
    @GameTest(template = "empty") public static void secure(GameTestHelper h) {
        check(h, "secure_access_door", DoorType.SECURE_ACCESS_DOOR, 20, 2000, 120, 5, 5, 0, 21, 4);
    }
    @GameTest(template = "empty") public static void hatch(GameTestHelper h) {
        check(h, "silo_hatch", DoorType.SILO_HATCH, 10, 100, 60, 5, 1, 2, 9, 0);
    }
    @GameTest(template = "empty") public static void largeHatch(GameTestHelper h) {
        check(h, "silo_hatch_large", DoorType.SILO_HATCH_LARGE, 10, 100, 60, 7, 1, 3, 21, 0);
    }

    private static void check(GameTestHelper h, String name, DoorType type, int hardness, int resistance, int duration,
            int width, int height, int offset, int moving, int skins) {
        var level = h.getLevel();
        var id = new ResourceLocation("hbm", name);
        var block = (GenericDoorBlock) ForgeRegistries.BLOCKS.getValue(id);
        h.assertTrue(block != null && block.type == type && ForgeRegistries.ITEMS.getValue(id) == block.asItem(), name + " registration");
        h.assertTrue(block.defaultDestroyTime() == hardness && block.getExplosionResistance() == resistance
                && block.defaultBlockState().getSoundType() == SoundType.STONE, name + " strength / sound");
        var player = h.makeMockPlayer();
        player.setYRot(0);
        BlockPos core = h.absolutePos(new BlockPos(2, 1, 2)).atY(210 + type.ordinal() * 8);
        BlockPos start = core.north(offset);
        var hit = new BlockHitResult(Vec3.atCenterOf(start), Direction.UP, start, false);
        var item = (BlockItem) block.asItem();
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item), hit);
        BlockPos end = core.east(width / 2).above(height - 1).south(offset);
        level.setBlockAndUpdate(end, Blocks.STONE.defaultBlockState());
        h.assertTrue(!item.place(context).consumesAction() && level.isEmptyBlock(start), name + " obstructed placement");
        level.removeBlock(end, false);
        h.assertTrue(item.place(context).consumesAction(), name + " placement");
        var door = (GenericDoorEntity) level.getBlockEntity(core);
        h.assertTrue(door != null && door.type == type && type.cells.size() == width * height * (2 * offset + 1), name + " footprint");
        var part = level.getBlockState(end);
        h.assertTrue(part.is(block) && block.core(level, end, part) == door, name + " far corner");
        var drops = Block.getDrops(part, level, end, null, null, ItemStack.EMPTY);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(item) && drops.get(0).getCount() == 1, name + " drop");
        h.assertTrue(type.skins.length == skins, name + " skin count");
        player.setShiftKeyDown(true);
        h.assertTrue(block.onToolUse(level, player, end, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER) == (skins > 0)
                && door.skin == (skins > 1 ? 1 : 0), name + " screwdriver");
        player.setShiftKeyDown(false);
        door.setPins(1234);
        door.lock();
        door.load(door.saveWithoutMetadata());
        level.setBlockAndUpdate(end.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        door.tick();
        h.assertTrue(door.isLocked() && door.getPins() == 1234 && door.getMod() == .1 && door.state == 0
                && !door.remoteToggle() && !door.tryToggle(1235), name + " lock");
        level.removeBlock(end.above(), false);
        door.tick();
        door.tryToggle(player);
        h.assertTrue(door.state == 0, name + " empty hand bypassed lock");
        var key = new ItemStack(KeyForgeMiscRegistration.KEY.get());
        ItemKeyPin.setPins(key, 1234);
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        part.use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(end), Direction.UP, end, false));
        h.assertTrue(door.state == 3 && !door.tryToggle(1234), name + " key / moving interlock");
        for (int i = 1; i < duration; i++) {
            door.tick();
            if (offset > 0 && (i == 19 || i == 20)) {
                h.assertTrue(level.getBlockState(core.north()).getValue(GenericDoorBlock.OPEN) == (i == 20), name + " hatch threshold");
            }
        }
        h.assertTrue(door.state == 3 && door.ticks == duration - 1, name + " early finish");
        door.tick();
        h.assertTrue(door.state == 1 && door.ticks == duration, name + " opening duration");
        int open = 0;
        for (int i = 0; i < type.cells.size(); i++) {
            BlockPos p = core.offset(type.delta(i, Direction.NORTH));
            var state = level.getBlockState(p);
            h.assertTrue(state.is(block) && block.core(level, p, state) == door, name + " orphan " + p);
            if (state.getValue(GenericDoorBlock.OPEN)) open++;
        }
        h.assertTrue(open == moving, name + " open cells " + open);
        BlockPos passage = type == DoorType.SECURE_ACCESS_DOOR ? core.above(2) : core;
        var shape = level.getBlockState(passage).getCollisionShape(level, passage);
        h.assertTrue(type == DoorType.QE_SLIDING ? shape.bounds().getXsize() == .125 : shape.isEmpty(), name + " passage");
        h.assertTrue(door.tryToggle(1234), name + " passcode");
        for (int i = 0; i < duration; i++) door.tick();
        h.assertTrue(door.state == 0 && door.ticks == 0 && !level.getBlockState(passage).getCollisionShape(level, passage).isEmpty(), name + " closed");
        door.unlock();
        level.setBlockAndUpdate(end.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(!door.tryToggle(player), name + " power lock");
        door.tick();
        h.assertTrue(door.state == 3, name + " redstone opening");
        for (int i = 0; i < duration; i++) door.tick();
        level.removeBlock(end.above(), false);
        door.tick();
        h.assertTrue(door.state == 2, name + " falling edge");
        for (int i = 0; i < duration; i++) door.tick();
        h.assertTrue(block.explode(level, end).wasSuccessful() == (offset > 0), name + " remote eligibility");
        level.removeBlock(end, false);
        for (BlockPos p : type.cells) h.assertTrue(level.isEmptyBlock(core.offset(p)), name + " dismantle " + p);
        player.setYRot(90);
        BlockPos westStart = core.east(offset);
        var rotatedHit = new BlockHitResult(Vec3.atCenterOf(westStart), Direction.UP, westStart, false);
        h.assertTrue(item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item), rotatedHit)).consumesAction(), name + " rotated placement");
        BlockPos corner = core.south(width / 2).above(height - 1).west(offset);
        h.assertTrue(level.getBlockState(corner).is(block) && level.getBlockState(corner).getValue(GenericDoorBlock.FACING) == Direction.EAST,
                name + " rotated footprint");
        level.removeBlock(core, false);
        h.assertTrue(level.isEmptyBlock(corner), name + " core dismantle");
        h.succeed();
    }

    @GameTest(template = "empty") public static void hatchAssembly(GameTestHelper h) {
        for (String name : new String[]{"silo_hatch", "silo_hatch_large"}) {
            var recipe = (AssemblyRecipe) h.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "assembly/" + name)).orElseThrow();
            boolean large = name.endsWith("large");
            int[] counts = large ? new int[]{6, 8, 2, 16, 8} : new int[]{4, 4, 2, 16, 4};
            String[] inputs = {"hbm:plate_welded_steel", "hbm:plate_polymer", "hbm:motor", "hbm:bolt_steel", "minecraft:green_dye"};
            h.assertTrue(recipe.duration() == (large ? 300 : 200) && recipe.power() == 100 && recipe.inputCount() == 5
                    && recipe.output().is(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", name))), name + " assembly");
            for (int i = 0; i < inputs.length; i++) {
                ItemStack input = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(inputs[i])));
                h.assertTrue(recipe.input(i).test(input) && recipe.count(i) == counts[i], name + " input " + inputs[i]);
            }
        }
        h.succeed();
    }
}
