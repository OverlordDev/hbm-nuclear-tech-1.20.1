package com.hbm.port.block.door2;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.door3.ElevatorEntity;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Doors3GameTests {
    private static Block check(GameTestHelper h, String name, float hardness, float resistance) {
        ResourceLocation id = new ResourceLocation("hbm", name);
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        h.assertTrue(block != null && block != Blocks.AIR && ForgeRegistries.ITEMS.getValue(id) == block.asItem(), name + " registry");
        h.assertTrue(block.defaultDestroyTime() == hardness && block.getExplosionResistance() == resistance
                && block.defaultBlockState().getSoundType() == SoundType.STONE, name + " strength / sound");
        return block;
    }

    private static BlockHitResult hit(BlockPos p) { return new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false); }

    private static boolean place(Block block, Player player, BlockPos p) {
        return ((BlockItem) block.asItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(block), hit(p))).consumesAction();
    }

    @GameTest(template = "empty") public static void slidingBlast(GameTestHelper h) {
        door(h, "sliding_blast_door", 10, 750, 24, 7, 4, 28, 20, 2, 0);
    }
    @GameTest(template = "empty") public static void slidingSeal(GameTestHelper h) {
        door(h, "sliding_seal_door", 10, 1000, 20, 1, 2, 2, 2, 3, 0);
    }
    @GameTest(template = "empty") public static void transitionSeal(GameTestHelper h) {
        door(h, "transition_seal", 10, 1000, 480, 26, 24, 624, 401, 0, 2);
    }
    @GameTest(template = "empty") public static void vaultDoor(GameTestHelper h) {
        door(h, "vault_door", 10, 1000, 120, 5, 5, 30, 10, 7, 1);
    }
    @GameTest(template = "empty") public static void waterDoor(GameTestHelper h) {
        door(h, "water_door", 5, 50, 60, 3, 3, 9, 9, 2, 0);
    }

    private static void door(GameTestHelper h, String name, int hardness, int resistance, int ticks, int width,
            int height, int cells, int open, int skins, int sill) {
        var block = (GenericDoorBlock) check(h, name, hardness, resistance);
        var level = h.getLevel();
        var player = h.makeMockPlayer();
        player.setYRot(0);
        BlockPos base = h.absolutePos(new BlockPos(2, 1, 2)).atY(278);
        BlockPos corner = base.east(width / 2).above(height - 1);
        BlockPos obstruction = block.type == DoorType.VAULT_DOOR ? base.south().west(2) : corner;
        level.setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
        h.assertTrue(!place(block, player, base), name + " obstruction");
        level.removeBlock(obstruction, false);
        h.assertTrue(place(block, player, base), name + " placement");
        var door = (GenericDoorEntity) level.getBlockEntity(base);
        h.assertTrue(door != null && door.type.cells.size() == cells && level.getBlockState(corner).is(block)
                && level.getBlockState(base.west((width-1)/2)).is(block) && level.getBlockState(obstruction).is(block), name + " footprint");
        h.assertTrue(block.core(level, corner, level.getBlockState(corner)) == door && !door.remoteToggle(), name + " lookup / remote");
        var drops = Block.getDrops(level.getBlockState(corner), level, corner, null, null, ItemStack.EMPTY);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1, name + " loot");
        player.setShiftKeyDown(true);
        h.assertTrue(door.type.skins.length == skins && block.onToolUse(level, player, corner, Direction.UP, 0, 0, 0,
                SpecialToolType.SCREWDRIVER) == (skins > 0), name + " skins");
        player.setShiftKeyDown(false);
        door.setPins(123);
        door.lock();
        door.load(door.saveWithoutMetadata());
        door.tryToggle(player);
        h.assertTrue(door.state == 0 && !door.tryToggle(124) && door.tryToggle(123) && !door.tryToggle(123), name + " lock");
        for (int i = 1; i <= ticks; i++) {
            door.tick();
            if (i < ticks) h.assertTrue(door.state == 3, name + " early finish");
            if (door.type == DoorType.WATER_DOOR && (i == 37 || i == 38)) {
                h.assertTrue(level.getBlockState(base.west()).getValue(GenericDoorBlock.OPEN) == (i == 38), "water range");
            }
        }
        int count = 0;
        for (BlockPos offset : door.type.cells) {
            BlockPos p = base.offset(offset);
            var part = level.getBlockState(p);
            h.assertTrue(part.is(block) && block.core(level, p, part) == door, name + " segment " + offset);
            if (part.getValue(GenericDoorBlock.OPEN)) count++;
        }
        BlockPos passage = base.above(sill);
        h.assertTrue(door.state == 1 && door.ticks == ticks && count == open
                && level.getBlockState(passage).getCollisionShape(level, passage).isEmpty(), name + " opening " + count);
        door.unlock();
        level.setBlockAndUpdate(corner.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        door.tick();
        level.removeBlock(corner.above(), false);
        door.tick();
        h.assertTrue(door.state == 2, name + " falling edge");
        for (int i = 0; i < ticks; i++) door.tick();
        h.assertTrue(door.state == 0 && !level.getBlockState(passage).getCollisionShape(level, passage).isEmpty(), name + " closure");
        level.setBlockAndUpdate(corner.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        door.tick();
        h.assertTrue(door.state == 3, name + " powered");
        level.removeBlock(corner.above(), false);
        level.removeBlock(corner, false);
        for (BlockPos offset : door.type.cells) h.assertTrue(level.isEmptyBlock(base.offset(offset)), name + " dismantle");
        h.succeed();
    }

    private static <T extends BlockEntity> void tick(ServerLevel level, BlockPos p, BlockEntityType<T> type) {
        var state = level.getBlockState(p);
        state.getTicker(level, type).tick(level, p, state, type.getBlockEntity(level, p));
    }

    @GameTest(template = "empty") public static void cargoElevator(GameTestHelper h) {
        var level = h.getLevel();
        var block = check(h, "cargo_elevator", 5, 10);
        var player = h.makeMockPlayer();
        player.setYRot(0);
        BlockPos p = h.absolutePos(new BlockPos(2, 1, 2)).atY(260);
        h.assertTrue(place(block, player, p.north()) && place(block, player, p.north().above()), "stack placement");
        tick(level, p.above(), ElevatorEntity.type());
        var lift = (ElevatorEntity) level.getBlockEntity(p);
        h.assertTrue(lift.height() == 1 && level.getBlockEntity(p.above()) == null, "merge aligned layers");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
        level.getBlockState(p).use(level, player, InteractionHand.MAIN_HAND, hit(p));
        h.assertTrue(lift.height() == 2 && player.getMainHandItem().isEmpty(), "extend and consume");
        level.getBlockState(p).use(level, player, InteractionHand.MAIN_HAND, hit(p));
        for (int i = 0; i < 10; i++) tick(level, p, ElevatorEntity.type());
        h.assertTrue(Math.abs(lift.extension(1) - 1) < 1E-8, "2 blocks per second");
        lift.load(lift.saveWithoutMetadata());
        for (int i = 0; i < 10; i++) tick(level, p, ElevatorEntity.type());
        BlockPos top = p.above(2);
        h.assertTrue(lift.extension(1) == 2 && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                && level.getBlockState(top).getCollisionShape(level, top).bounds().getYsize() == .25, "moving platform");
        var corner = top.west().north();
        var drops = Block.getDrops(level.getBlockState(corner), level, corner, null, null, ItemStack.EMPTY);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 3, "layer drops");
        level.removeBlock(corner, false);
        for (BlockPos cell : BlockPos.betweenClosed(p.north().west(), top.south().east())) h.assertTrue(level.isEmptyBlock(cell), "cleanup");
        h.succeed();
    }

    @GameTest(template = "empty") public static void sealController(GameTestHelper h) { seal(h, 1, 244); }
    @GameTest(template = "empty") public static void sealFrame(GameTestHelper h) { seal(h, 6, 246); }
    @GameTest(template = "empty") public static void sealHatch(GameTestHelper h) { seal(h, 2, 248); }

    private static void seal(GameTestHelper h, int r, int y) {
        var level = h.getLevel();
        var frame = check(h, "seal_frame", 10, 100);
        var control = check(h, "seal_controller", 10, 100);
        var hatch = check(h, "seal_hatch", Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY);
        var center = h.absolutePos(new BlockPos(2, 1, 2)).atY(y);
        BlockPos p = center.north(r);
        var player = h.makeMockPlayer();
        player.setYRot(0);
        h.assertTrue(place(control, player, p) && !((BombBlock) control).explode(level, p).wasSuccessful(), "incomplete perimeter");
        for (BlockPos cell : BlockPos.betweenClosed(center.offset(-r, 0, -r), center.offset(r, 0, r))) {
            int distance = Math.max(Math.abs(cell.getX() - center.getX()), Math.abs(cell.getZ() - center.getZ()));
            if (!cell.equals(p) && distance == r) level.setBlockAndUpdate(cell, frame.defaultBlockState());
        }
        if (r > 1) level.setBlockAndUpdate(center.east(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.removeBlock(p.above(), false);
        h.assertTrue(level.getBlockState(center).is(hatch) && (r == 1 || level.getBlockState(center.east()).is(Blocks.STONE)), "rising edge / obstruction");
        level.getBlockState(p).use(level, player, InteractionHand.MAIN_HAND, hit(p));
        h.assertTrue(level.isEmptyBlock(center) && ((BombBlock) control).explode(level, p).wasSuccessful(), "manual and remote toggle");
        var entity = level.getBlockEntity(center);
        entity.load(entity.saveWithoutMetadata());
        tick(level, center, entity.getType());
        h.assertTrue(level.getBlockState(center).is(hatch), "controller binding");
        level.removeBlock(center.south(r), false);
        tick(level, center, entity.getType());
        h.assertTrue(level.isEmptyBlock(center), "orphan cleanup");
        for (BlockPos cell : BlockPos.betweenClosed(center.offset(-r, 0, -r), center.offset(r, 0, r))) level.removeBlock(cell, false);
        h.succeed();
    }

    @GameTest(template = "empty") public static void doorAssembly(GameTestHelper h) {
        recipe(h, "seal_frame", 100, 1, 1, 1);
        recipe(h, "seal_controller", 100, 1, 1, 4, 4);
        recipe(h, "sliding_blast_door", 200, 16, 8, 4, 4, 16, 2);
        recipe(h, "sliding_seal_door", 200, 12, 4, 2, 4, 2);
        recipe(h, "transition_seal", 1200, 16, 64, 36, 32, 16, 4);
        recipe(h, "vault_door", 600, 32, 32, 8, 12, 32, 3);
        recipe(h, "water_door", 200, 16, 4, 1);
        h.succeed();
    }

    private static void recipe(GameTestHelper h, String name, int duration, int... counts) {
        var recipe = (AssemblyRecipe) h.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "assembly/" + name)).orElseThrow();
        h.assertTrue(recipe.duration() == duration && recipe.power() == 100 && recipe.inputCount() == counts.length
                && recipe.output().is(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", name))), name + " recipe");
        for (int i = 0; i < counts.length; i++) h.assertTrue(recipe.count(i) == counts[i] && recipe.input(i).getItems().length > 0, name + " slot " + i);
    }
}
