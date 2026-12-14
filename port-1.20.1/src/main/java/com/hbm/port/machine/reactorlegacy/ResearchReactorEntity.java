package com.hbm.port.machine.reactorlegacy;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.radiation.RadiationData;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Port of the pre-stub {@code com.hbm.tileentity.machine.TileEntityReactorResearch} (the last
 * functional revision of the legacy research reactor; the 1.7.10 snapshot in this worktree still
 * has the same fields, GUI and NBT but only pushed a packet and did not tick the reaction).
 *
 * <p>Original values: 12 plate slots, {@code maxHeat = 50,000}, {@code speed = 0.04} per tick,
 * heat {@code + outFlux * 2}, water cooling {@code heat -= heat * 0.07 * water / 12}, dry decay
 * {@code -1}, and the 12-entry neighbour table. Radiation is {@code heat / 50,000 * 50} RAD/s to
 * the reactor's own chunk unless all four lateral cells at {@code y + 1} block it.</p>
 *
 * <p>The inherited 1.20 {@link BlockEntity#level} name clashes with the original control-rod
 * {@code double level} field, so that field is called {@link #controlLevel}; the NBT keys stay the
 * original {@code level} and {@code targetLevel}.</p>
 */
public class ResearchReactorEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    /** {@code super(12)}. */
    public static final int INVENTORY_SIZE = 12;
    public static final int ROD_SLOTS = 12;
    /** {@code TileEntityReactorResearch.maxHeat}. */
    public static final int MAX_HEAT = 50_000;
    /** {@code speed = 0.04}. */
    public static final double SPEED = 0.04D;

    public static final int DATA_HEAT_LOW = 0;
    public static final int DATA_HEAT_HIGH = 1;
    public static final int DATA_WATER = 2;
    public static final int DATA_LEVEL = 3;
    public static final int DATA_TARGET_LEVEL = 4;
    public static final int DATA_FLUX_LOW = 5;
    public static final int DATA_FLUX_HIGH = 6;
    public static final int DATA_COUNT = 7;

    /** {@code TileEntityReactorResearch.heat}. */
    public int heat;
    /** {@code TileEntityReactorResearch.water}. */
    public byte water;
    /** Original {@code level}; renamed because {@link BlockEntity#level} is the world. */
    public double controlLevel;
    /** {@code TileEntityReactorResearch.targetLevel}. */
    public double targetLevel;
    /** {@code slotFlux[12]}. */
    public final int[] slotFlux = new int[ROD_SLOTS];
    /** {@code totalFlux}. */
    public int totalFlux;

    /** {@code getNeighboringSlots}, index for index. */
    private static final int[][] NEIGHBOURS = {
            {1, 5}, {0, 6}, {3, 7}, {2, 4, 8}, {3, 9}, {0, 6, 10},
            {1, 5, 11}, {2, 8}, {3, 7, 9}, {4, 8}, {5, 11}, {6, 10}
    };

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_HEAT_LOW -> ShortSync.low(heat);
                case DATA_HEAT_HIGH -> ShortSync.high(heat);
                case DATA_WATER -> water;
                case DATA_LEVEL -> (int) Math.round(controlLevel * 10000D);
                case DATA_TARGET_LEVEL -> (int) Math.round(targetLevel * 10000D);
                case DATA_FLUX_LOW -> ShortSync.low(totalFlux);
                case DATA_FLUX_HIGH -> ShortSync.high(totalFlux);
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ResearchReactorEntity(BlockPos pos, BlockState state) {
        super(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ResearchReactorEntity reactor) {
        reactor.tick();
    }

    /** {@code updateEntity}: rod control, reaction, water cooling, meltdown and radiation. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.rodControl();

        this.totalFlux = 0;
        if (this.controlLevel > 0) this.reaction();

        if (this.heat > 0) {
            this.water = this.getWater();
            if (this.water > 0) {
                // Original compound assignment: heat = (int) (heat - heat * (float) 0.07 * water / 12)
                this.heat -= this.heat * 0.07F * this.water / 12F;
            } else if (this.water == 0) {
                this.heat -= 1;
            }
            if (this.heat < 0) this.heat = 0;
        }

        if (this.heat > MAX_HEAT) {
            this.explode();
            return;
        }

        if (this.controlLevel > 0 && this.heat > 0 && !this.isShielded()) {
            float rad = (float) this.heat / (float) MAX_HEAT * 50F;
            RadiationData.increment(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                    this.worldPosition.getZ(), rad);
        }

        if (this.heat > 0 || this.totalFlux != 0 || this.controlLevel != this.targetLevel) this.setChanged();
    }

    /** {@code reaction}: plate fuels react, feed their neighbours and deplete into waste. */
    private void reaction() {
        for (int i = 0; i < ROD_SLOTS; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) {
                this.slotFlux[i] = 0;
                continue;
            }

            if (stack.getItem() instanceof PlateFuelItem rod) {
                int outFlux = rod.react(stack, this.slotFlux[i]);
                this.heat += outFlux * 2;
                this.slotFlux[i] = 0;
                this.totalFlux += outFlux;

                int[] neighbours = NEIGHBOURS[i];
                if (PlateFuelItem.getLifeTime(stack) > rod.lifeTime) {
                    ItemStack waste = ReactorLegacyRegistration.wastePlate(rod.type());
                    this.items.set(i, waste);
                }

                for (int neighbour : neighbours) this.slotFlux[neighbour] += (int) (outFlux * this.controlLevel);
                continue;
            }

            this.slotFlux[i] = 0;
        }
    }

    /** {@code getWater}: below, two above, and three cells on each of the four sides; max 14. */
    public byte getWater() {
        byte count = 0;
        if (this.level == null) return count;
        for (byte d = 0; d < 6; d++) {
            Direction dir = Direction.values()[d];
            if (d < 2) {
                if (isWater(this.worldPosition.offset(0, 1 + dir.getStepY() * 2, 0))) count++;
            } else {
                for (byte i = 0; i < 3; i++) {
                    if (isWater(this.worldPosition.offset(dir.getStepX(), i, dir.getStepZ()))) count++;
                }
            }
        }
        return count;
    }

    private boolean isWater(BlockPos pos) {
        return this.level != null && this.level.getBlockState(pos).is(Blocks.WATER);
    }

    /** {@code isSubmerged}: water on all four lateral cells at {@code y + 1}. */
    public boolean isSubmerged() {
        if (this.level == null) return false;
        return isWater(this.worldPosition.east().above()) || isWater(this.worldPosition.west().above())
                || isWater(this.worldPosition.north().above()) || isWater(this.worldPosition.south().above());
    }

    /** {@code blocksRad} for the four lateral {@code y + 1} cells. */
    public boolean isShielded() {
        return this.blocksRad(this.worldPosition.east().above())
                && this.blocksRad(this.worldPosition.west().above())
                && this.blocksRad(this.worldPosition.north().above())
                && this.blocksRad(this.worldPosition.south().above());
    }

    private boolean blocksRad(BlockPos pos) {
        if (this.level == null) return false;
        BlockState state = this.level.getBlockState(pos);
        if (state.is(Blocks.WATER)) {
            FluidState fluid = state.getFluidState();
            if (fluid.getType() == Fluids.WATER && fluid.isSource()) return true;
        }
        if (state.is(HbmPort.BLOCK_LEAD.get())
                || state.is(ReactorLegacyRegistration.MACHINE_REACTOR.get())
                || state.is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get())) return true;
        return state.getBlock().getExplosionResistance() >= 100F;
    }

    /** {@code explode}: clear the plates, remove the coolant, power-18 explosion, then steel scrap. */
    private void explode() {
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, ItemStack.EMPTY);
        if (this.level == null) return;

        BlockPos core = this.worldPosition;
        this.level.removeBlock(core, false);

        for (byte d = 0; d < 6; d++) {
            Direction dir = Direction.values()[d];
            if (d < 2) {
                BlockPos pos = core.offset(0, 1 + dir.getStepY() * 2, 0);
                if (isWater(pos)) this.level.removeBlock(pos, false);
            } else {
                for (byte i = 0; i < 3; i++) {
                    BlockPos pos = core.offset(dir.getStepX(), i, dir.getStepZ());
                    if (isWater(pos)) this.level.removeBlock(pos, false);
                }
            }
        }

        this.level.explode(null, core.getX(), core.getY(), core.getZ(), 18.0F, Level.ExplosionInteraction.TNT);
        this.level.setBlockAndUpdate(core, DecoRegistration.DECO_STEEL.get().defaultBlockState());
        this.level.setBlockAndUpdate(core.above(2), DecoRegistration.DECO_STEEL.get().defaultBlockState());
        RadiationData.increment(this.level, core.getX(), core.getY(), core.getZ(), 50F);
    }

    /// CONTROL RODS ///

    public void setTarget(double target) { this.targetLevel = target; }

    /** {@code receiveControl}: the GUI sends the percentage as the menu button id. */
    public boolean handleButton(Player player, int percent) {
        double dx = this.worldPosition.getX() - player.getX();
        double dy = this.worldPosition.getY() - player.getY();
        double dz = this.worldPosition.getZ() - player.getZ();
        if (Math.sqrt(dx * dx + dy * dy + dz * dz) >= 20D) return false;
        this.setTarget(Math.max(0, Math.min(100, percent)) / 100D);
        this.setChanged();
        return true;
    }

    /** {@code rodControl}: move 0.04 per tick toward the target and clamp exactly onto it. */
    public void rodControl() {
        if (this.controlLevel < this.targetLevel) {
            this.controlLevel += SPEED;
            if (this.controlLevel >= this.targetLevel) this.controlLevel = this.targetLevel;
        }
        if (this.controlLevel > this.targetLevel) {
            this.controlLevel -= SPEED;
            if (this.controlLevel <= this.targetLevel) this.controlLevel = this.targetLevel;
        }
    }

    /** {@code getDisplayData}: flux and the original temperature conversion. */
    public int[] getDisplayData() {
        return new int[]{this.totalFlux, (int) Math.round(this.heat * 0.00002D * 980D + 20D)};
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.reactorResearch");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ResearchReactorMenu(id, inventory, this, this.data);
    }

    public ContainerData data() { return this.data; }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public int[] getSlotsForFace(Direction side) {
        return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
    }

    /** {@code isItemValidForSlot}: {@code i < 12 && i <= 0}, plate fuel in slot 0. */
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == 0 && stack.getItem() instanceof PlateFuelItem;
    }

    /** {@code canExtractItem}: depleted plates only, from any of the twelve slots. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot < ROD_SLOTS && stack.getItem() instanceof WastePlateItem;
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.heat = tag.getInt("heat");
        this.water = tag.getByte("water");
        this.controlLevel = tag.getDouble("level");
        this.targetLevel = tag.getDouble("targetLevel");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("heat", this.heat);
        tag.putByte("water", this.water);
        tag.putDouble("level", this.controlLevel);
        tag.putDouble("targetLevel", this.targetLevel);
    }

    /** For tests and the merge notes: the twelve flux values as a copy. */
    public int[] fluxSnapshot() { return this.slotFlux.clone(); }
}
