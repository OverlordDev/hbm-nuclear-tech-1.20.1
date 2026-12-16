package com.hbm.port.block.tanks;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.material.armor.FueledArmorItem;
import com.hbm.port.material.armor.powered.DeshArmorItem;
import com.hbm.port.material.tool.special.BlowtorchItem;
import com.hbm.port.material.tool.special.ChainsawItem;
import com.hbm.port.weapon.sedna2.ItemGunChemthrower;
import com.hbm.port.weapon.sedna2.ItemGunDrill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class RefuelerEntity extends BlockEntity implements IFluidStandardReceiver {
    final HbmFluidTank tank = new HbmFluidTank(HbmFluids.KEROSENE, 100);
    private final HbmFluidTank[] tanks = {tank};
    private int operatingTime;
    boolean operating;
    double previousFill, displayedFill;
    private int syncedAmount;
    private HbmFluid syncedType = HbmFluids.KEROSENE;

    RefuelerEntity(BlockPos pos, BlockState state) { super(TanksRegistration.STATION.get(), pos, state); }

    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return tanks; }
    @Override public boolean isLoaded() { return level != null && !isRemoved(); }
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side == getBlockState().getValue(RefuelerBlock.FACING).getOpposite() && type == tank.getTankType();
    }

    @Override public long transferFluid(HbmFluid type, int pressure, long amount) {
        long left = IFluidStandardReceiver.super.transferFluid(type, pressure, amount);
        if (left != amount) setChanged();
        return left;
    }

    static void tick(Level level, BlockPos pos, BlockState state, RefuelerEntity station) {
        int before = station.tank.getFill();
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos).contract(0, .5, 0))) {
            station.fill(player.getMainHandItem());
            for (ItemStack armor : player.getArmorSlots()) station.fill(armor);
        }
        boolean active = before > station.tank.getFill();
        if (active) {
            station.setChanged();
            if (station.operatingTime++ % 20 == 0) level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .2F, .5F);
        } else station.operatingTime = 0;
        if (station.operating != active || station.syncedAmount != station.tank.getFill() || station.syncedType != station.tank.getTankType()) {
            station.operating = active;
            station.syncedAmount = station.tank.getFill();
            station.syncedType = station.tank.getTankType();
            level.sendBlockUpdated(pos, state, state, 2);
        }
    }

    void fill(ItemStack stack) {
        HbmFluid type = tank.getTankType();
        int amount = tank.getFill();
        if (amount <= 0 || stack.isEmpty()) return;
        if (stack.getItem() instanceof BlowtorchItem torch) tank.setFill(torch.tryFill(type, amount, stack));
        else if (stack.getItem() instanceof ChainsawItem saw) tank.setFill(saw.tryFill(type, amount, stack));
        else if (stack.getItem() instanceof ItemGunChemthrower chem) tank.setFill(chem.tryFill(type, amount, stack));
        else if (stack.getItem() instanceof ItemGunDrill drill) tank.setFill(drill.tryFill(type, amount, stack));
        else if (stack.getItem() instanceof FueledArmorItem armor) {
            boolean accepts = armor instanceof DeshArmorItem ? type == HbmFluids.STEAM : type == HbmFluids.DIESEL || type == HbmFluids.DIESEL_CRACK;
            if (accepts) tank.setFill(armor.tryFill(stack, amount));
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        tank.readFromNBT(tag, "t");
        operating = tag.getBoolean("operating");
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag data = saveWithoutMetadata();
        data.putBoolean("operating", operating);
        return data;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tank.writeToNBT(tag, "t");
    }
}
