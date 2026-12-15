package com.hbm.port.block.pile;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class PileDevice extends Block implements EntityBlock, ISpecialToolable {
    static final List<String> ids = List.of("pile_device", "pile_device_vent", "pile_device_control");
    static final IntegerProperty META = IntegerProperty.create("meta", 0, 11);
    PileDevice() { super(PileRegistration.metal(5).noOcclusion()); }

    static final class DeviceItem extends BlockItem {
        final int type;
        DeviceItem(int type) { super(PileRegistration.DEVICE.get(), new Item.Properties()); this.type = type; }
        @Override public String getDescriptionId() { return "block.hbm." + ids.get(type); }
        @Override public void registerBlocks(Map<Block, Item> map, Item item) {
            if (type == 0) super.registerBlocks(map, item);
        }
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(META); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new DeviceEntity(p, s); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
        return (level, pos, state, tile) -> ((DeviceEntity) tile).tick();
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        int type = ((DeviceItem) c.getItemInHand().getItem()).type;
        int face = Math.max(0, c.getClickedFace().ordinal() - 2);
        if (type == 2 && face == 0) face = c.getHorizontalDirection().getOpposite().ordinal() - 2;
        return defaultBlockState().setValue(META, type * 4 + face);
    }

    @Override public ItemStack getCloneItemStack(BlockGetter l, BlockPos p, BlockState s) {
        return new ItemStack(PileRegistration.item(ids.get(s.getValue(META) / 4)));
    }

    @Override public VoxelShape getBlockSupportShape(BlockState s, BlockGetter l, BlockPos p) {
        int meta = s.getValue(META);
        if (meta / 4 == 1) return Shapes.empty();
        return switch (meta % 4) {
            case 0 -> box(0, 0, 0, 16, 16, 8);
            case 1 -> box(0, 0, 8, 16, 16, 16);
            case 2 -> box(0, 0, 0, 8, 16, 16);
            default -> box(8, 0, 0, 16, 16, 16);
        };
    }

    @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() || s.getValue(META) >= 4 || SpecialToolType.getType(stack) == SpecialToolType.HAND_DRILL) return InteractionResult.PASS;
        if (!l.isClientSide && l.getBlockEntity(p) instanceof DeviceEntity e && e.travel <= 0 && !e.loading) {
            if (e.stack.isEmpty() && stack.getItem() instanceof Rod.RodItem) {
                e.stack = stack.split(1);
                HbmSounds.play(l, p.getX()+0.5, p.getY()+0.5, p.getZ()+0.5, "item.upgradePlug", 1, 1);
            } else e.loading = true;
            e.sync();
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override public boolean onToolUse(Level l, Player player, BlockPos p, Direction side, float x, float y, float z, SpecialToolType tool) {
        int m = l.getBlockState(p).getValue(META);
        Direction face = m >= 8 ? Direction.UP : Direction.from3DDataValue(m % 4 + 2);
        BlockPos q = p.relative(face.getOpposite());
        return l.getBlockState(q).getBlock() instanceof PileBlock b && b.onToolUse(l, player, q, face, x, y, z, tool);
    }
}
