package com.hbm.port.block.radio;

import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Port of {@code com.hbm.blocks.generic.LogicBlock}. */
public class LogicBlock extends Block implements EntityBlock {
    LogicBlock(Properties properties) {
        super(properties);
    }

    static Properties properties() {
        return Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops().noLootTable();
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TileEntityLogicBlock(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != RadioRegistration.LOGIC_ENTITY.get() ? null
                : (l, p, s, t) -> ((TileEntityLogicBlock) t).tick();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof TileEntityLogicBlock logic && logic.interaction != null) {
            // Original argument order: world, tile, x, y, z, player, side, subX, subY, subZ.
            logic.interaction.accept(new Object[]{level, logic, pos.getX(), pos.getY(), pos.getZ(), player,
                    hit.getDirection().get3DDataValue(), (float) (hit.getLocation().x - pos.getX()),
                    (float) (hit.getLocation().y - pos.getY()), (float) (hit.getLocation().z - pos.getZ())});
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    public static class TileEntityLogicBlock extends BlockEntity {
        public int phase = 0;
        public int timer = 0;
        public Block disguise;
        public int disguiseMeta;
        public String conditionID = "PLAYER_CUBE_5";
        public String actionID = "FODDER_WAVE";
        public String interactionID;
        public Function<TileEntityLogicBlock, Boolean> condition;
        public Consumer<TileEntityLogicBlock> action;
        public Consumer<Object[]> interaction;
        public Player player;
        /** {@code null} is the original {@code ForgeDirection.UNKNOWN}. */
        public Direction direction;
        boolean disguised = false;

        public TileEntityLogicBlock(BlockPos pos, BlockState state) {
            super(RadioRegistration.LOGIC_ENTITY.get(), pos, state);
        }

        public void tick() {
            if (level == null) return;
            if (!level.isClientSide) {
                if (action == null) action = LogicBlockActions.actions.get(actionID);
                if (condition == null) condition = LogicBlockConditions.conditions.get(conditionID);
                if (interaction == null && interactionID != null) interaction = LogicBlockInteractions.interactions.get(interactionID);
                if (action == null || condition == null) {
                    level.setBlock(worldPosition, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    return;
                }
                action.accept(this);
                if (condition.apply(this)) {
                    phase++;
                    timer = 0;
                } else {
                    timer++;
                }
            }
            if (!disguised) {
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                disguised = true;
            }
        }

        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putInt("phase", phase);
            tag.putString("actionID", actionID);
            tag.putString("conditionID", conditionID);
            if (interactionID != null) tag.putString("interactionID", interactionID);
            tag.putInt("direction", direction == null ? 6 : direction.get3DDataValue());
            if (disguise != null) {
                tag.putInt("disguiseMeta", disguiseMeta);
                tag.putString("disguise", BuiltInRegistries.BLOCK.getKey(disguise).toString());
            }
        }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            phase = tag.getInt("phase");
            actionID = tag.getString("actionID");
            conditionID = tag.getString("conditionID");
            if (tag.contains("interactionID")) interactionID = tag.getString("interactionID");
            int dir = tag.getInt("direction");
            direction = dir >= 0 && dir <= 5 ? Direction.from3DDataValue(dir) : null;
            if (tag.contains("disguise")) {
                disguiseMeta = tag.getInt("disguiseMeta");
                ResourceLocation id = ResourceLocation.tryParse(tag.getString("disguise"));
                disguise = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            }
        }

        @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
