package com.hbm.port.block.power3;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.tile.PortDef;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Charger extends HorizontalDirectionalBlock implements EntityBlock {
    Charger() { super(Power3Registration.properties().noOcclusion()); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> box(5, 4, 12, 11, 12, 16);
            case SOUTH -> box(5, 4, 0, 11, 12, 4);
            case WEST -> box(12, 4, 5, 16, 12, 11);
            case EAST -> box(0, 4, 5, 4, 12, 11);
            default -> box(5, 4, 5, 11, 12, 11);
        };
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Station(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != Power3Registration.STATION.get() ? null :
                (world, pos, block, tile) -> ((Station) tile).tick((ServerLevel) world);
    }

    static final class Station extends PowerReceiver {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS,
                EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        static final int DELAY = 20;
        private List<Player> players = List.of();
        private long demand;
        int usingTicks;
        int previousTicks;
        private int lastOp;

        Station(BlockPos pos, BlockState state) { super(Power3Registration.STATION.get(), pos, state); }

        @Override public CompoundTag getUpdateTag() {
            var tag = saveWithoutMetadata();
            tag.putInt("usingTicks", usingTicks);
            return tag;
        }

        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            previousTicks = usingTicks;
            usingTicks = tag.getInt("usingTicks");
        }

        @Override public boolean canConnect(Direction side) { return side == getBlockState().getValue(FACING).getOpposite(); }
        @Override public long getPower() { return 0; }
        @Override public void setPower(long power) { }
        @Override public long getMaxPower() { return demand; }

        private static long request(IBatteryItem battery, ItemStack stack) {
            return Math.min(battery.getMaxCharge(stack) - battery.getCharge(stack), battery.getChargeRate(stack));
        }

        private PortDef[] tilePorts;

        /** {@code getPorts()}: one port on the faced-away side, cached like the original. */
        @Override protected PortDef[] tilePorts() {
            if (this.tilePorts == null) {
                this.tilePorts = new PortDef[] {PortDef.make(worldPosition, getBlockState().getValue(FACING).getOpposite())};
            }
            return this.tilePorts;
        }

        void tick(ServerLevel world) {
            tickPorts(world);
            var p = worldPosition;
            int x = p.getX(), y = p.getY(), z = p.getZ();
            scan(world, world.getEntitiesOfClass(Player.class, new AABB(x, y, z, x + 1, y + 0.5, z + 1)));
        }

        void scan(ServerLevel world, List<Player> nearby) {
            players = nearby;
            demand = 0;
            for (Player player : players) {
                for (EquipmentSlot slot : SLOTS) {
                    ItemStack stack = player.getItemBySlot(slot);
                    if (stack.getItem() instanceof IBatteryItem battery) demand += request(battery, stack);
                }
            }
            boolean active = lastOp > 0;
            if (active) {
                lastOp--;
                if (world.getGameTime() % 20 == 0) {
                    world.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.2F, 0.5F);
                }
                var r = world.random;
                var dir = getBlockState().getValue(FACING).getOpposite();
                world.sendParticles(ParticleTypes.ENCHANTED_HIT,
                        worldPosition.getX() + 0.5 + r.nextDouble() * 0.0625 + dir.getStepX() * 0.75,
                        worldPosition.getY() + 0.1,
                        worldPosition.getZ() + 0.5 + r.nextDouble() * 0.0625 + dir.getStepZ() * 0.75,
                        0, -dir.getStepX() + r.nextGaussian() * 0.1, 0, -dir.getStepZ() + r.nextGaussian() * 0.1, 1);
            }
            int before = usingTicks;
            if (demand > 0 || active) {
                if (usingTicks < DELAY && ++usingTicks == 2) {
                    world.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 0.5F);
                }
            } else if (usingTicks > 0 && --usingTicks == 4) {
                world.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5F, 0.5F);
            }
            if (before != usingTicks || previousTicks != before) {
                world.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), UPDATE_CLIENTS);
            }
            previousTicks = before;
        }

        @Override public long transferPower(long power) {
            if (usingTicks < DELAY || power == 0) return power;
            for (Player player : players) {
                for (EquipmentSlot slot : SLOTS) {
                    ItemStack stack = player.getItemBySlot(slot);
                    if (stack.getItem() instanceof IBatteryItem battery) {
                        long amount = Math.min(request(battery, stack), Math.max(power / 5, 1));
                        battery.chargeBattery(stack, amount);
                        power -= amount;
                        lastOp = 4;
                    }
                }
            }
            return power;
        }
    }
}
