package com.hbm.port.block.deco6;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

class PartEmitter extends BaseEntityBlock implements ISpecialToolable {
    PartEmitter() { this(Deco6Registration.stone(5, 20)); }
    PartEmitter(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new EmitterEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide && !(this instanceof BlockEmitter)) return null;
        return createTickerHelper(type, EmitterEntity.type(state), EmitterEntity::tick);
    }

    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (!(level.getBlockEntity(pos) instanceof EmitterEntity e)) return false;
        boolean light = this instanceof BlockEmitter;
        if (tool == SpecialToolType.HAND_DRILL) e.effect = (e.effect + 1) % (light ? 5 : 4);
        else if (light && tool == SpecialToolType.SCREWDRIVER) e.girth += .125F;
        else if (light && tool == SpecialToolType.DEFUSER) e.girth = Math.max(.125F, e.girth - .125F);
        else return false;
        e.sync();
        return true;
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        if (this instanceof BlockEmitter) {
            lines.add(Component.literal("Use screwdriver to widen beam").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal("Use defuser to narrow beam").withStyle(ChatFormatting.GOLD));
        }
        lines.add(Component.literal("Use hand drill to cycle special effects").withStyle(ChatFormatting.GOLD));
        if (this instanceof BlockEmitter) lines.add(Component.literal("Use dye to change color").withStyle(ChatFormatting.GOLD));
    }
}
