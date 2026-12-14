package com.hbm.port.block.reactorleft;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidConnector;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.machine.rbmk.RbmkBoilerEntity;
import com.hbm.port.machine.rbmk.RbmkCoolerEntity;
import com.hbm.port.machine.rbmk.RbmkHeaterEntity;
import com.hbm.port.machine.rbmk.RbmkOutgasserEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class RbmkLoaderBlock extends Block implements IFluidConnector {
    RbmkLoaderBlock(Properties props) { super(props); }

    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side == Direction.UP ? type.hasTrait(FT_Heatable.class)
                : type.hasTrait(FT_Coolable.class) || type == HbmFluids.PERFLUOROMETHYL;
    }

    public IFluidUser resolve(BlockGetter level, BlockPos pos, HbmFluid type, Direction side) {
        if (!canConnect(type, side)) return null;
        for (int height = 1; height <= 2; height++) {
            BlockEntity column = level.getBlockEntity(pos.above(height));
            if (!(column instanceof RbmkBoilerEntity || column instanceof RbmkCoolerEntity
                    || column instanceof RbmkHeaterEntity || column instanceof RbmkOutgasserEntity)) continue;
            // The original checks the classic loader two below the column first.
            if (height == 1 && level.getBlockState(pos.below()).is(this)) continue;
            if (!column.isRemoved()) return (IFluidUser) column;
        }
        return null;
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        for (String line : Component.translatable(getDescriptionId() + ".desc").getString().split("\\$"))
            lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
    }
}
