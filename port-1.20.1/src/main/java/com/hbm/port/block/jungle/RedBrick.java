package com.hbm.port.block.jungle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

public final class RedBrick extends Block {
    static final IntegerProperty META = IntegerProperty.create("meta", 0, 15);

    RedBrick() {
        super(JungleRegistration.stone(0, 10000));
        registerDefaultState(defaultBlockState().setValue(META, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(META); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (player != null && Math.abs(player.getX() - pos.getX()) < 2 && Math.abs(player.getZ() - pos.getZ()) < 2) {
            if (player.getEyeY() - pos.getY() > 2) facing = Direction.UP;
            if (pos.getY() - player.getEyeY() > 0) facing = Direction.DOWN;
        }
        return defaultBlockState().setValue(META, facing.get3DDataValue());
    }

    public static void corruptedImpact(ServerLevel level, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(JungleRegistration.RED.get()) || state.getValue(META) != 15) return;
        Direction dir = hit.getDirection().getOpposite();
        BlockPos base = pos.offset(dir.getStepX() * 4, -12, dir.getStepZ() * 4);
        BlockState wall = state.setValue(META, 6);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y < 15; y++) {
            boolean edgeX = Math.abs(x) == 4;
            boolean edgeZ = Math.abs(z) == 4;
            boolean cap = y == 0 || y == 14;
            // Leave the entrance wall intact except for the two doorway blocks.
            if (!cap && y >= 10 && edgeX != edgeZ && x * dir.getStepX() + z * dir.getStepZ() == -4) continue;
            level.setBlockAndUpdate(base.offset(x, y, z), cap || edgeX || edgeZ ? wall : Blocks.AIR.defaultBlockState());
        }
        level.destroyBlock(pos.below(), false);
        level.destroyBlock(pos, false);
        Block pedestalBlock = ForgeRegistries.BLOCKS.getValue(JungleRegistration.id("pedestal"));
        if (pedestalBlock == null) return;
        BlockPos pedestalPos = base.above();
        level.setBlockAndUpdate(pedestalPos, pedestalBlock.defaultBlockState());
        var pedestal = level.getBlockEntity(pedestalPos);
        if (pedestal != null) {
            var tag = pedestal.saveWithoutMetadata();
            tag.put("item", shaftReward(level.random).save(new CompoundTag()));
            pedestal.load(tag);
            pedestal.setChanged();
            level.sendBlockUpdated(pedestalPos, level.getBlockState(pedestalPos), level.getBlockState(pedestalPos), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * The shaft pedestal roll of {@code TEMPORARY_GLUNCH_BEYOND_BLACK_ROOM_ITEM_POOL}:
     * aberrator part x2 (weight 10), folly part x2 (10) and the secret blueprint folder
     * x1 (10), over whichever of those items the port has registered.
     */
    public static ItemStack shaftReward(RandomSource random) {
        record Entry(String id, int count, int weight) { }
        var entries = new java.util.ArrayList<Entry>();
        for (var entry : new Entry[]{new Entry("item_secret_aberrator", 2, 10), new Entry("item_secret_folly", 2, 10),
                new Entry("blueprint_folder_secret", 1, 10)}) {
            Item item = ForgeRegistries.ITEMS.getValue(JungleRegistration.id(entry.id));
            if (item != null && item != net.minecraft.world.item.Items.AIR) entries.add(entry);
        }
        int total = entries.stream().mapToInt(Entry::weight).sum();
        if (total <= 0) return ItemStack.EMPTY;
        int roll = random.nextInt(total);
        for (var entry : entries) {
            if (roll < entry.weight()) {
                return new ItemStack(ForgeRegistries.ITEMS.getValue(JungleRegistration.id(entry.id)), entry.count());
            }
            roll -= entry.weight();
        }
        return ItemStack.EMPTY;
    }
}
