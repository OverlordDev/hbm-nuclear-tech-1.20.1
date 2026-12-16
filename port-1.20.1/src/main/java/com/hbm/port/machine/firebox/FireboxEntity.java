package com.hbm.port.machine.firebox;

import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.ashpit.AshType;
import com.hbm.port.machine.ashpit.AshpitEntity;
import com.hbm.port.module.ModuleBurnTime;
import com.hbm.port.pollution.PollutionSources;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityFireboxBase} + {@code TileEntityHeaterFirebox}. The muffler/sound
 * and the rest of the original base class are not ported; the smoke tanks are sent to the fluid
 * network ({@code getSendingTanks} + horizontal smoke-only {@code canConnect}, pollution2
 * slice); the ash transfer to an
 * ash pit below (including {@code getAshFromFuel}) is. The pollution buffer is the ported
 * {@code TileEntityMachinePolluting} base with the original 50 mB smoke tanks and
 * {@code SOOT_PER_SECOND * 3} per 20 ticks. Everything else (burn module, heat production and
 * decay, slots) follows the original code.
 */
public class FireboxEntity extends TileEntityMachinePolluting implements WorldlyContainer, MenuProvider, IHeatSource, IFluidStandardSender {
    public static final int SLOT_FUEL_A = 0;
    public static final int SLOT_FUEL_B = 1;
    public static final int BASE_HEAT = 100;
    public static final double TIME_MULT = 1D;
    public static final int MAX_HEAT = 100_000;
    /** TileEntityHeaterFirebox.burnModule, values unchanged. */
    public static final ModuleBurnTime BURN_MODULE = new ModuleBurnTime()
            .setLigniteTimeMod(1.25)
            .setCoalTimeMod(1.25)
            .setCokeTimeMod(1.25)
            .setSolidTimeMod(1.5)
            .setRocketTimeMod(1.5)
            .setBalefireTimeMod(0.5)
            .setLigniteHeatMod(2)
            .setCoalHeatMod(2)
            .setCokeHeatMod(2)
            .setSolidHeatMod(3)
            .setRocketHeatMod(5)
            .setBalefireHeatMod(15);

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    public int maxBurnTime;
    public int burnTime;
    public int burnHeat;
    public int heatEnergy;
    public boolean wasOn;
    private int playersUsing;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> ShortSync.low(maxBurnTime);
                case 1 -> ShortSync.high(maxBurnTime);
                case 2 -> ShortSync.low(burnTime);
                case 3 -> ShortSync.high(burnTime);
                case 4 -> burnHeat;
                case 5 -> ShortSync.low(heatEnergy);
                case 6 -> ShortSync.high(heatEnergy);
                case 7 -> playersUsing;
                case 8 -> wasOn ? 1 : 0;
                case 9 -> ShortSync.low(getMaxHeat());
                case 10 -> ShortSync.high(getMaxHeat());
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 11; }
    };

    public FireboxEntity(BlockPos pos, BlockState state) { this(FireboxRegistration.FIREBOX_ENTITY.get(), pos, state); }

    protected FireboxEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state, 50); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FireboxEntity firebox) { firebox.tick(level, pos, state); }

    /** Module of the original subclass; heaters override this together with the values below. */
    public ModuleBurnTime getModule() { return BURN_MODULE; }
    public int getBaseHeat() { return BASE_HEAT; }
    public double getTimeMult() { return TIME_MULT; }
    public int getMaxHeat() { return MAX_HEAT; }

    /** TileEntityHeaterOven.tryPullHeat runs before the common firebox update; nothing by default. */
    protected void pullHeat(Level level, BlockPos pos) { }

    /** TileEntityFireboxBase.updateEntity, server side. */
    public void tick(Level level, BlockPos pos, BlockState state) {
        pullHeat(level, pos);

        this.wasOn = false;

        if (burnTime <= 0) {
            for (int i = SLOT_FUEL_A; i <= SLOT_FUEL_B; i++) {
                ItemStack stack = items.get(i);
                if (stack.isEmpty()) continue;

                int baseTime = getModule().getBurnTime(stack);
                if (baseTime <= 0) continue;

                feedAshpit(level, pos, stack, baseTime);
                maxBurnTime = burnTime = (int) (baseTime * getTimeMult());
                burnHeat = getModule().getBurnHeat(getBaseHeat(), stack);
                ItemStack remainder = stack.getCraftingRemainingItem();
                stack.shrink(1);
                if (stack.isEmpty()) items.set(i, remainder);

                this.wasOn = true;
                break;
            }
        } else {
            if (heatEnergy < getMaxHeat()) {
                burnTime--;
                if (level.getGameTime() % 20 == 0) this.emitPollution();
            }
            this.wasOn = true;
        }

        if (wasOn) {
            heatEnergy = Math.min(heatEnergy + burnHeat, getMaxHeat());
        } else {
            heatEnergy = Math.max(heatEnergy - Math.max(heatEnergy / 1000, 1), 0);
            burnHeat = 0;
        }

        setChanged();
        if (state.getValue(FireboxBlock.LIT) != wasOn) {
            level.setBlock(pos, state.setValue(FireboxBlock.LIT, wasOn), 3);
        }
    }

    /** {@code TileEntityFireboxBase}'s {@code pollute(SOOT, SOOT_PER_SECOND * 3)} hook. */
    public void emitPollution() {
        this.pollute(PollutionType.SOOT, PollutionSources.FIREBOX_SOOT);
    }

    /** {@code TileEntityFireboxBase.getSendingTanks}: the three smoke buffers. */
    @Override public HbmFluidTank[] getSendingTanks() { return this.getSmokeTanks(); }

    /** {@code TileEntityFireboxBase.getAllTanks}: the original returns no tanks here. */
    @Override public HbmFluidTank[] getAllTanks() { return HbmFluidTank.EMPTY_ARRAY; }

    /** {@code TileEntityFireboxBase.canConnect}: horizontal sides only, smoke types only. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && side.getAxis().isHorizontal()
                && (type == HbmFluids.SMOKE || type == HbmFluids.SMOKE_LEADED || type == HbmFluids.SMOKE_POISON);
    }

    /** Opens the GUI counter of the original; only the server menu changes it. */
    public void openInventory() {
        if (level != null && !level.isClientSide) playersUsing++;
    }

    public void closeInventory() {
        if (level != null && !level.isClientSide) playersUsing--;
    }

    public int playersUsing() { return playersUsing; }

    @Override public int getHeatStored() { return heatEnergy; }
    @Override public void useUpHeat(int heat) { heatEnergy = Math.max(0, heatEnergy - heat); }

    /** Burn time bonus lines of the original module tooltip. */
    public static List<Component> fuelBonuses() {
        List<Component> list = BURN_MODULE.getTimeDesc();
        list.addAll(BURN_MODULE.getHeatDesc());
        return list;
    }

    /**
     * TileEntityFireboxBase.getAshFromFuel: coke/coal/lignite become coal ash, logs/wood/saplings
     * wood ash, charcoal is the original special case for wood ash, everything else misc ash.
     */
    public static AshType getAshFromFuel(ItemStack stack) {
        if (stack.is(Items.CHARCOAL)) return AshType.WOOD;

        boolean coal = false;
        boolean wood = stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.SAPLINGS);
        for (TagKey<Item> tag : stack.getTags().toList()) {
            if (!tag.location().getNamespace().equals("forge")) continue;
            String path = tag.location().getPath();
            if (path.endsWith("coke") || path.endsWith("coal") || path.endsWith("lignite")) coal = true;
            else if (path.startsWith("log") || path.contains("wood") || path.contains("planks") || path.contains("sapling")) wood = true;
        }
        if (coal) return AshType.COAL;
        if (wood) return AshType.WOOD;
        return AshType.MISC;
    }

    /** Adds the unused base burn time of a consumed fuel item to the ashpit directly below, if any. */
    protected void feedAshpit(Level level, BlockPos pos, ItemStack fuel, int baseTime) {
        if (level.getBlockEntity(pos.below()) instanceof AshpitEntity ashpit) ashpit.addAsh(getAshFromFuel(fuel), baseTime);
    }

    public ContainerData data() { return data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.heater_firebox"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new FireboxMenu(id, inventory, this, data); }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** TileEntityFireboxBase.isItemValidForSlot: only fuel of the module. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return BURN_MODULE.getBurnTime(stack) > 0; }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_FUEL_A, SLOT_FUEL_B}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        maxBurnTime = tag.getInt("maxBurnTime");
        burnTime = tag.getInt("burnTime");
        burnHeat = tag.getInt("burnHeat");
        heatEnergy = tag.getInt("heatEnergy");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putInt("burnTime", burnTime);
        tag.putInt("burnHeat", burnHeat);
        tag.putInt("heatEnergy", heatEnergy);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
