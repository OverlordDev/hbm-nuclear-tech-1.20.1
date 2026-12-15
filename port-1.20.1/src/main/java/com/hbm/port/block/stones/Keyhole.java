package com.hbm.port.block.stones;

import static com.hbm.port.block.stones.StonesRegistration.block;
import static com.hbm.port.block.stones.StonesRegistration.item;

import com.hbm.port.block.door.DoorRegistration;
import com.hbm.port.block.jungle.JungleRegistration;
import com.hbm.port.block.ladders.LootPile;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

class Keyhole extends Rock {
    // Matches RedBrick's legacy directional metadata, including the two vertical placements.
    static final IntegerProperty META = IntegerProperty.create("meta", 0, 15);
    private static final List<Direction> WALLS = List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH);

    Keyhole() { this(0); }
    private Keyhole(float resistance) { super(0, resistance); }

    static final class Brick extends Keyhole {
        Brick() { super(10000); }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(META); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState brick = JungleRegistration.RED.get().getStateForPlacement(context);
            return defaultBlockState().setValue(META, brick.getValue(META));
        }
    }

    @Override public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(this instanceof Brick ? JungleRegistration.RED.get() : Blocks.STONE);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Direction face = hit.getDirection();
        ItemStack held = player.getItemInHand(hand);
        boolean cracked = held.is(item("key_red_cracked"));
        if (face.getAxis().isVertical() || (!cracked && !held.is(item("key_red")))) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            if (cracked) held.shrink(1);
            generate(server, pos.relative(face, -4).below(2), face, this instanceof Brick);
            BlockState door = DoorRegistration.DOOR_RED.get().defaultBlockState().setValue(DoorBlock.FACING, face.getOpposite());
            level.setBlock(pos.below(), door, UPDATE_CLIENTS);
            level.setBlockAndUpdate(pos, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            HbmSounds.playAt(player, "block.lockOpen", 1, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void generate(ServerLevel level, BlockPos center, Direction entrance, boolean black) {
        BlockState brick = JungleRegistration.RED.get().defaultBlockState();
        RandomSource random = level.random;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y <= 4; y++) {
            boolean edgeX = Math.abs(x) == 4, edgeZ = Math.abs(z) == 4, cap = y == 0 || y == 4;
            BlockPos pos = center.offset(x, y, z);
            int meta = 6;
            if (!edgeX && !edgeZ) {
                if (!cap) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    continue;
                }
                if (!black) meta = y == 0 ? 1 : 0;
            } else if (!cap && edgeX != edgeZ) {
                Direction inward = edgeX ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
                if (black && inward == entrance.getOpposite()) continue;
                if (!black) meta = inward.get3DDataValue();
            }
            level.setBlockAndUpdate(pos, brick.setValue(META, meta));
        }
        if (black) {
            pedestal(level, center.above(), new ItemStack(item("clay_tablet")));
            for (Direction dir : WALLS) if (random.nextBoolean()) {
                int roll = random.nextInt(31);
                String part = roll < 10 ? "item_secret_selenium_steel" : roll < 20 ? "item_secret_controller"
                        : roll < 30 ? "item_secret_canister" : "blueprint_folder_secret";
                pedestal(level, center.above().relative(dir, 2), new ItemStack(item(part), roll < 10 ? 4 : 1));
            }
            if (center.getY() >= 15) level.setBlockAndUpdate(center.above(2).relative(entrance, -4), brick.setValue(META, 15));
        } else {
            decorate(level, center, random);
        }
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(center.offset(-4, 0, -4), center.offset(5, 5, 5)))) {
            drop.discard();
        }
    }

    private static void decorate(ServerLevel level, BlockPos center, RandomSource random) {
        Direction wall = WALLS.get(random.nextInt(4));
        level.setBlockAndUpdate(center.above(2).relative(wall, 4), block("stone_keyhole_meta").defaultBlockState()
                .setValue(META, wall.getOpposite().get3DDataValue()));
        for (Direction dir : WALLS) for (int offset : new int[]{-2, 2}) {
            level.setBlockAndUpdate(center.above(2).relative(dir, 3).relative(dir.getClockWise(), offset),
                    Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, dir.getOpposite()));
        }
        if (random.nextInt(4) == 0) {
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                if (random.nextBoolean()) level.setBlockAndUpdate(center.offset(x, 3, z), Blocks.COBWEB.defaultBlockState());
            }
        }
        BlockState red = block("concrete_colored_red").defaultBlockState();
        if (random.nextInt(4) == 0) {
            for (int x : new int[]{-2, 2}) for (int z : new int[]{-2, 2}) for (int y = 1; y <= 3; y++) {
                level.setBlockAndUpdate(center.offset(x, y, z), red);
            }
        }
        if (random.nextInt(4) == 0) {
            for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) {
                level.setBlockAndUpdate(center.offset(x, 0, z), Blocks.NETHERRACK.defaultBlockState());
                level.setBlockAndUpdate(center.offset(x, 1, z), Blocks.FIRE.defaultBlockState());
            }
        }
        if (random.nextInt(4) == 0) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                if (x != 0 || z != 0) level.setBlockAndUpdate(center.offset(x, 0, z), red);
            }
        }
        if (random.nextInt(4) == 0) {
            for (Direction dir : WALLS) for (int offset : new int[]{-2, -1, 1, 2}) {
                level.setBlockAndUpdate(center.relative(dir, 3).relative(dir.getClockWise(), offset), Blocks.LAVA.defaultBlockState());
            }
        }
        BlockPos pos = center.above();
        if (random.nextInt(20) == 0) {
            level.setBlockAndUpdate(pos, block("deco_loot").defaultBlockState());
            String suit = random.nextInt(5) == 0 || !available("trenchmaster_helmet") ? "ncrpa_" : "trenchmaster_";
            if (level.getBlockEntity(pos) instanceof LootPile pile) {
                for (String slot : List.of("helmet", "plate", "legs", "boots")) {
                    pile.addItem(new ItemStack(item(suit + slot)), 0, 0, 0);
                }
            }
        } else {
            pedestal(level, pos, redReward(random));
        }
    }

    private static boolean available(String name) { return item(name) != null && item(name) != Items.AIR; }

    private record Pool(int weight, String... names) { }
    private static final List<Pool> RED = List.of(
            new Pool(10, "ballistic_gauntlet", "armor_polish", "bandaid", "serum", "quartz_plutonium", "morning_glory",
                    "spider_milk", "ink", "heart_container", "black_diamond", "scrumpy"),
            new Pool(5, "wild_p", "card_aos", "card_qos", "starmetal_sword", "gem_alexandrite", "crackpipe", "flask_infusion", "boxcar", "book_of_"),
            new Pool(1, "gun_hangman", "gun_mas36", "item_secret_folly", "weapon_mod_special_nickel", "weapon_mod_special_doubloons"));

    private static ItemStack redReward(RandomSource random) {
        int total = 0;
        ItemStack result = ItemStack.EMPTY;
        for (Pool pool : RED) for (String name : pool.names()) {
            if (!available(name)) continue;
            total += pool.weight();
            if (random.nextInt(total) < pool.weight()) result = new ItemStack(item(name));
        }
        return result;
    }

    private static void pedestal(ServerLevel level, BlockPos pos, ItemStack stack) {
        BlockState state = block("pedestal").defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var entity = level.getBlockEntity(pos);
        if (entity == null || stack.isEmpty()) return;
        CompoundTag tag = entity.saveWithoutMetadata();
        tag.put("item", stack.save(new CompoundTag()));
        entity.load(tag);
        entity.setChanged();
        level.sendBlockUpdated(pos, state, state, UPDATE_CLIENTS);
    }
}
