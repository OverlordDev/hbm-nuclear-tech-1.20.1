package com.hbm.port.machine.fusion;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFusionKlystron}.
 *
 * <p>All values are the original ones: 1,000,000 KyU maximum output, a 2,500 mB/tick compressed air
 * draw from a 150,000 mB tank, a buffer of {@code max(1,000,000, outputTarget * 100)} HE, the
 * {@code getSpeedScaled} power and air factors, the {@code outputTarget / 50} cutoff and the
 * single-receiver klystron push into the torus.</p>
 *
 * <p>The port has no {@code IBatteryItem}, so the battery slot is inert and slot charging is
 * omitted. The three original {@code TilePort} connection cells are collapsed into the single
 * block, which accepts cables and pipes on every face.</p>
 */
public class FusionKlystronEntity extends BlockEntity implements WorldlyContainer, IEnergyReceiver, IFluidStandardReceiver, net.minecraft.world.MenuProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 4, worldPosition.getY(), worldPosition.getZ() - 4,
                worldPosition.getX() + 5, worldPosition.getY() + 5, worldPosition.getZ() + 5);
    }

    public static final long MAX_OUTPUT = 1_000_000L;
    public static final int AIR_CONSUMPTION = 2_500;
    public static final int AIR_TANK = AIR_CONSUMPTION * 60;
    public static final int INVENTORY_SIZE = 1;

    public long outputTarget;
    public long output;
    public long power;
    public long maxPower;
    /** Original client fan animation: {@code fan/prevFan/fanSpeed}. */
    public float fan;
    public float prevFan;
    public float fanSpeed;
    public static final float FAN_ACCELERATION = 0.125F;
    private int syncTimer;
    private boolean syncedActive;

    public final HbmFluidTank compair = new HbmFluidTank(HbmFluids.AIR, AIR_TANK);

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (inRange(index, FusionData.KL_POWER, 5)) return FusionData.word(power, index - FusionData.KL_POWER);
            if (inRange(index, FusionData.KL_MAX_POWER, 5)) return FusionData.word(maxPower, index - FusionData.KL_MAX_POWER);
            if (inRange(index, FusionData.KL_OUTPUT, 5)) return FusionData.word(output, index - FusionData.KL_OUTPUT);
            if (inRange(index, FusionData.KL_TARGET, 5)) return FusionData.word(outputTarget, index - FusionData.KL_TARGET);
            if (inRange(index, FusionData.KL_POS, 5)) return FusionData.word(worldPosition.asLong(), index - FusionData.KL_POS);
            return switch (index) {
                case FusionData.KL_AIR_FILL -> FusionData.word(compair.getFill(), 0);
                case FusionData.KL_AIR_FILL + 1 -> FusionData.word(compair.getFill(), 1);
                case FusionData.KL_AIR_TYPE -> compair.getTankType().getId();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) { }

        @Override public int getCount() { return FusionData.KLYSTRON_COUNT; }
    };

    public FusionKlystronEntity(BlockPos pos, BlockState state) {
        super(FusionRegistration.FUSION_KLYSTRON_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionKlystronEntity klystron) {
        klystron.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, FusionKlystronEntity klystron) {
        klystron.tickClientAnimation();
    }

    /** Original client branch of {@code updateEntity}: the fan driven by synced output/target. */
    public void tickClientAnimation() {
        double mult = FusionTorusEntity.getSpeedScaled(this.outputTarget, this.output);
        if (this.output > 0) this.fanSpeed += FAN_ACCELERATION * mult;
        else this.fanSpeed -= FAN_ACCELERATION;
        this.fanSpeed = Math.max(0F, Math.min(5F * (float) mult, this.fanSpeed));
        this.prevFan = this.fan;
        this.fan += this.fanSpeed;
        if (this.fan >= 360F) {
            this.fan -= 360F;
            this.prevFan -= 360F;
        }
    }

    public ContainerData data() { return this.data; }

    /** {@code TileEntityFusionKlystron.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        ServerLevel server = (ServerLevel) this.level;

        this.maxPower = Math.max(1_000_000L, this.outputTarget * 100L);
        // Library.chargeTEFromItems(slots, 0, power, maxPower); slot 0 is the only inventory slot.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, 0, this.power, this.maxPower);
        if (this.power != powerBeforeBattery) this.setChanged();
        this.output = 0L;

        double powerFactor = FusionTorusEntity.getSpeedScaled(this.maxPower, this.power);
        double airFactor = FusionTorusEntity.getSpeedScaled(this.compair.getMaxFill(), this.compair.getFill());
        double factor = Math.min(powerFactor, airFactor);

        long powerReq = (long) Math.ceil(this.outputTarget * factor);
        int airReq = (int) Math.ceil(AIR_CONSUMPTION * factor);

        if (this.outputTarget > 0 && this.power >= powerReq && this.compair.getFill() >= airReq) {
            this.output = powerReq;
            this.power -= powerReq;
            this.compair.setFill(this.compair.getFill() - airReq);
        }

        if (this.output < this.outputTarget / 50) this.output = 0L;

        BlockPos node = nodePos(this.worldPosition, FusionKlystronBlock.facing(this.getBlockState()));
        FusionNodes.getOrCreate(server, FusionNodes.Kind.KLYSTRON, node);
        FusionNodes.addProvider(server, FusionNodes.Kind.KLYSTRON, node, this);
        provideKyU(server, node, this.output);
        boolean active = this.output > 0;
        if (++this.syncTimer >= 100 || active != this.syncedActive) {
            this.syncTimer = 0;
            this.syncedActive = active;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
        if (this.output > 0) this.setChanged();
    }

    /**
     * The klystron node of the original {@code handleKNode}. The original core sits in the middle
     * of an eight-block body and its node is four blocks behind it; the port's single block stands
     * in for the back of that body, so the node is the one cell behind it (the torus port cell).
     */
    public static BlockPos nodePos(BlockPos pos, Direction facing) {
        return pos.relative(facing.getOpposite()).above(2);
    }

    /**
     * {@code TileEntityFusionKlystron.provideKyU}: adds the output to the first loaded torus of
     * the klystron net and reports whether one was found.
     */
    public static boolean provideKyU(ServerLevel level, BlockPos nodePos, long output) {
        boolean connected = false;
        List<Object> receivers = FusionNodes.receivers(level, FusionNodes.Kind.KLYSTRON, nodePos);
        for (Object member : receivers) {
            if (member instanceof FusionTorusEntity torus && torus.isLoaded() && !torus.isRemoved()) {
                torus.addKlystronEnergy(output);
                connected = true;
                break;
            }
        }
        return connected;
    }

    public void setOutputTarget(long target) {
        this.outputTarget = Math.max(0L, Math.min(target, MAX_OUTPUT));
        this.setChanged();
    }

    /// MENU AND INVENTORY ///

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm.fusion_klystron");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionKlystronMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return INVENTORY_SIZE; }
    @Override public boolean isEmpty() { return this.items.get(0).isEmpty(); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    /** {@code TileEntityMachineBase.isUseableByPlayer}: the block entity itself, 12 blocks. */
    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) return false;
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 12D * 12D;
    }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return Math.max(this.maxPower, 1_000_000L); }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.compair}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.compair}; }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }

    /// NBT AND SYNC ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
        this.outputTarget = tag.getLong("outputTarget");
        this.compair.readFromNBT(tag, "t");
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
        tag.putLong("outputTarget", this.outputTarget);
        this.compair.writeToNBT(tag, "t");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        tag.putLong("syncOutput", this.output);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        this.load(tag);
        this.output = tag.getLong("syncOutput");
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net,
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    private static boolean inRange(int value, int start, int length) {
        return value >= start && value < start + length;
    }
}
