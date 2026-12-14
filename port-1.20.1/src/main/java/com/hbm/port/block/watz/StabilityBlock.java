package com.hbm.port.block.watz;

import com.hbm.port.sound.HbmSounds;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class StabilityBlock extends Block {
    static final BooleanProperty BOLTED = BooleanProperty.create("bolted");

    StabilityBlock() {
        super(WatzRegistration.metal());
        registerDefaultState(defaultBlockState().setValue(BOLTED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(BOLTED); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(BOLTED) || !player.getItemInHand(hand).is(WatzRegistration.TOOL.get())) return InteractionResult.PASS;
        Item bolt = WatzRegistration.BOLT.get();
        var items = player.getInventory().items;
        if (items.stream().filter(s -> s.is(bolt)).mapToInt(ItemStack::getCount).sum() < 4) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            int needed = 4;
            for (ItemStack stack : items) {
                if (stack.is(bolt)) needed -= stack.split(needed).getCount();
                if (needed == 0) break;
            }
            level.setBlockAndUpdate(pos, state.setValue(BOLTED, true));
            level.playSound(null, player.blockPosition(), HbmSounds.get("item.boltgun"), SoundSource.PLAYERS, 1, 1);
            Vec3 p = hit.getLocation().relative(hit.getDirection(), .25);
            server.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static final class RivetedItem extends BlockItem {
        RivetedItem() { super(WatzRegistration.END.get(), new Item.Properties()); }
        @Override public void registerBlocks(Map<Block, Item> map, Item item) { }
        @Override public String getDescriptionId() { return "block.hbm.watz_end_bolted"; }
        @Override protected BlockState getPlacementState(BlockPlaceContext context) {
            return getBlock().defaultBlockState().setValue(BOLTED, true);
        }
    }
}
