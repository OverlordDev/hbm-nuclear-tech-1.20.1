package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.persist.IPersistentInfoProvider;
import com.hbm.port.api.persist.PersistentInfo;
import com.hbm.port.machine.battery.BatteryFormat;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.MachineFrackingTower}: a {@code BlockDummyable} with
 * dimensions {@code {3, 0, 0, 0, 0, 0}}, placement offset 0, hardness 5, resistance 20, Material.iron
 * and the {@code block_steel} texture. The 445-cell footprint is documented on
 * {@link FrackingTowerLayout}.
 *
 * <p>The block adds five boxes on top of the core column, so the shell count is 444. Only the core
 * carries a port in the original ({@code getAllPorts} returns the single {@code {0, 0, 0}} entry
 * with its four horizontals), so the shells have no block entity at all.</p>
 */
public class FrackingTowerBlock extends UtilMachineBlock implements IPersistentInfoProvider {
    public FrackingTowerBlock(Properties properties) { super(properties.noOcclusion()); }

    @Override public UtilMachineShape shape() { return FrackingTowerLayout.SHAPE; }
    @Override protected Block partBlock() { return UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get(); }

    @Override @Nullable protected BlockEntity createCore(BlockPos pos, BlockState state) {
        return new FrackingTowerEntity(pos, state);
    }

    @Override protected void createParts(Level level, BlockPos core, Direction facing) {
        UtilMachineShape shape = this.shape();
        for (BlockPos cell : shape.cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockState part = UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get().defaultBlockState()
                    .setValue(FrackingTowerPartBlock.DX, shape.dx(cell))
                    .setValue(FrackingTowerPartBlock.DY, shape.dy(cell))
                    .setValue(FrackingTowerPartBlock.DZ, shape.dz(cell));
            level.setBlock(core.offset(cell), part, 3);
        }
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code MachineFrackingTower.addInformation(persistent)}: stored power and the first two tanks. */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        list.add(Component.literal(BatteryFormat.shortNumber(persistentTag.getLong("power")) + "HE").withStyle(ChatFormatting.GREEN));
        for (int i = 0; i < 2; i++) list.add(PersistentInfo.tankLine(persistentTag, "t" + i));
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                UtilMachinesRegistration.MACHINE_FRACKING_TOWER_ENTITY.get(), FrackingTowerEntity::serverTick);
    }
}
