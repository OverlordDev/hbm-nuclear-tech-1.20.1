package com.hbm.port.energy.wiring2;

import com.hbm.port.energy.wiring.WiringBlock;
import com.hbm.port.energy.wiring.WiringEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

final class Pylon extends WiringBlock {
    static final IntegerProperty INDEX = IntegerProperty.create("part", 0, 125);
    final boolean large;
    final boolean transformer;

    Pylon(Properties properties, boolean large, boolean transformer) {
        super(properties, large ? 100 : 45, large ? 1 : 0, large ? 1 : 0, large ? 14 : 7);
        this.large = large;
        this.transformer = transformer;
    }

    @Override protected IntegerProperty part() { return INDEX; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = super.getStateForPlacement(ctx);
        if (state == null || !large) return state;
        return state.setValue(FACING, Direction.fromYRot(ctx.getRotation() * 2).getOpposite());
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(INDEX) == 0 ? new Entity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Wiring2Registration.PYLON.get(), WiringEntity::serverTick);
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter world, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Connection Type: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(large ? "Quadruple" : "Triple").withStyle(ChatFormatting.YELLOW)));
        lines.add(Component.literal("Connection Range: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(large ? "100m" : "45m").withStyle(ChatFormatting.YELLOW)));
        if (large) lines.add(Component.literal("This pylon requires a substation!").withStyle(ChatFormatting.GOLD));
    }

    static final class Entity extends WiringEntity {
        private final Pylon block;

        Entity(BlockPos pos, BlockState state) {
            super(Wiring2Registration.PYLON.get(), pos, state);
            block = (Pylon) state.getBlock();
        }

        @Override protected int width() { return block.large ? 4 : 3; }
        @Override protected Vec3 point() { return mount(0); }
        @Override protected Vec3 mount(int index) {
            Vec3 center = Vec3.atBottomCenterOf(worldPosition);
            if (!block.large) return center.add(0, 7.5, 0).relative(facing(), index);
            int turns = switch (facing()) {
                case WEST -> 1;
                case SOUTH -> 2;
                case EAST -> 3;
                default -> 0;
            };
            double angle = turns * Math.PI / 4;
            double side = index < 2 ? 3.375 : -3.375;
            return center.add(side * Math.cos(angle), 11.5 + (index % 2 == 0 ? 0.8125 : -0.8125), -side * Math.sin(angle));
        }

        @Override public boolean canConnect(Direction side) {
            return block.large ? side != null : block.transformer && side == facing().getOpposite();
        }

        @Override protected Direction[] sides() {
            return block.transformer ? new Direction[] {facing().getOpposite()} : new Direction[0];
        }
    }
}
