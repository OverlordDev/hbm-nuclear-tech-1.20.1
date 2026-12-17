package com.hbm.port.machine.assembly;

import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.sound.LoopAudio;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ResourceLocationException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityMachineAssemblyMachine}. Slots, power accounting, progress, upgrade
 * math, output blocking, blueprint-pool gating and the sided automation rules are taken from the
 * original, including its 4,000 mB input/output tanks ({@code ModuleMachineAssembler.setupTanks}
 * conformance and the {@code max(fill, 2 x recipe amount, 4_000)} resize; fluids are consumed
 * and produced once per completed operation). The 3 x 3 x 3 dummyable body and its eight
 * inventory/power/fluid port cells are migrated in {@code dummyable3} (see
 * {@link AssemblyBlock}); the wall charger item is not part of this port (the battery slot
 * is inert).
 *
 * <p>The original recipe is selected manually in {@code GUIScreenRecipeSelector}. This port keeps
 * the stored recipe and the blueprint pool rule, and provides a deterministic cycle button at the
 * original selector position; the first recipe of a freshly inserted blueprint pool is selected
 * automatically so a blueprint alone is enough to start.</p>
 */
public class AssemblyEntity extends BlockEntity implements IEnergyReceiver, IFluidStandardTransceiver, WorldlyContainer, MenuProvider, IUpgradeInfoProvider {
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_BLUEPRINT = 1;
    public static final int SLOT_UPGRADE = 2;
    public static final int SLOT_INPUT = 4;
    public static final int INPUT_COUNT = 12;
    public static final int SLOT_OUTPUT = 16;
    public static final int SLOT_COUNT = 17;
    public static final long BASE_MAX_POWER = 100_000L;
    /** {@code new FluidTank(Fluids.NONE, 4_000)} for both recipe tanks. */
    public static final int TANK_CAPACITY = 4_000;
    public static final int DATA_INPUT_FILL = 8;
    public static final int DATA_INPUT_TYPE = 9;
    public static final int DATA_OUTPUT_FILL = 10;
    public static final int DATA_OUTPUT_TYPE = 11;
    public static final int DATA_COUNT = 12;
    /** Original slots_io = 4..16; the battery, blueprint and upgrade slots are not automation-accessible. */
    private static final int[] SLOTS_IO = {4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};

    /** {@code inputTank}: the recipe fluid input, conformed every tick to the selected recipe. */
    public final HbmFluidTank inputTank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
    /** {@code outputTank}: the recipe fluid output, conformed every tick to the selected recipe. */
    public final HbmFluidTank outputTank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
    private final HbmFluidTank[] inputTanks = {inputTank};
    private final HbmFluidTank[] outputTanks = {outputTank};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private long power;
    private long maxPower = BASE_MAX_POWER;
    private double progress;
    private boolean didProcess;
    /** Server loop state for the original {@code ELECTRIC_MOTOR_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    private String recipe = "null";
    private boolean loaded = true;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int powerBits = (int) Math.min(power, Integer.MAX_VALUE);
            int maxPowerBits = (int) Math.min(maxPower, Integer.MAX_VALUE);
            return switch (index) {
                case 0 -> ShortSync.low(powerBits);
                case 1 -> ShortSync.high(powerBits);
                case 2 -> (int) Math.round(progress * 1000D);
                case 3 -> didProcess ? 1 : 0;
                case 4 -> ShortSync.low(maxPowerBits);
                case 5 -> ShortSync.high(maxPowerBits);
                case 6 -> recipeIndex();
                case 7 -> availableRecipes().size();
                case DATA_INPUT_FILL -> inputTank.getFill();
                case DATA_INPUT_TYPE -> inputTank.getTankType().getId();
                case DATA_OUTPUT_FILL -> outputTank.getFill();
                case DATA_OUTPUT_TYPE -> outputTank.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    /** The model fills the whole 3 x 3 x 3 body, so it must not be culled with the core cell. */
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(2, 3, 2));
    }

    public AssemblyEntity(BlockPos pos, BlockState state) { super(AssemblyRegistration.ASSEMBLY_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AssemblyEntity entity) {
        entity.tick();
    }

    /** Original updateEntity server branch, minus the port/audio/battery code that is not ported. */
    public void tick() {
        if (level == null || level.isClientSide) return;
        if (maxPower <= 0) maxPower = 1_000_000L;

        AssemblyRecipe selected = getRecipe();
        if (selected == null) {
            if (!"null".equals(recipe) && !recipe.isEmpty()) {
                recipe = "null";
                progress = 0D;
            }
            ensureRecipeSelected();
            selected = getRecipe();
        }
        if (selected != null) maxPower = selected.power() * 100L;
        maxPower = Math.max(Math.max(power, maxPower), BASE_MAX_POWER);

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the maxPower recompute.
        long powerBeforeBattery = power;
        power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, power, maxPower);
        if (power != powerBeforeBattery) this.setChanged();

        int speedLevel = upgradeLevel(MachineUpgradeItem.UpgradeType.SPEED);
        int powerLevel = upgradeLevel(MachineUpgradeItem.UpgradeType.POWER);
        int overdriveLevel = upgradeLevel(MachineUpgradeItem.UpgradeType.OVERDRIVE);

        double speed = 1D;
        double pow = 1D;
        speed += speedLevel / 3D;
        speed += overdriveLevel;
        pow -= powerLevel * 0.25D;
        pow += speedLevel;
        pow += overdriveLevel * 10D / 3D;

        long oldPower = power;
        double oldProgress = progress;
        boolean oldDidProcess = didProcess;
        boolean changedBattery = false;
        didProcess = update(speed, pow);
        if (items.get(SLOT_BATTERY).is(com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_alloyed"))) {
            items.set(SLOT_BATTERY, new ItemStack(
                    com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_machined")));
            changedBattery = true;
        }
        if (oldPower != power || oldProgress != progress || oldDidProcess != didProcess || changedBattery) setChanged();
        // The client animates the arms from this flag.
        if (oldDidProcess != didProcess && level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        this.loopAudio.tick(this.level, this.worldPosition, this.didProcess, LoopAudio.MOTOR);
    }

    /** ModuleMachineBase.update with the original pool check, auto-switch group and process call. */
    private boolean update(double speed, double powerMultiplier) {
        AssemblyRecipe selected = getRecipe();
        if (selected != null && selected.pool() != null && !selected.pool().equals(BlueprintItem.pool(items.get(SLOT_BLUEPRINT)))) {
            didProcess = false;
            progress = 0D;
            recipe = "null";
            return false;
        }

        setupTanks(selected);

        if (selected != null && canProcess(selected, speed, powerMultiplier)) {
            process(selected, speed, powerMultiplier);
            return true;
        }
        progress = 0D;
        return false;
    }

    /**
     * {@code ModuleMachineAssembler.setupTanks}: conform both tanks to the recipe fluids
     * (pressure 0, a type change voids the tank) and resize a used tank to
     * {@code max(fill, 2 x recipe amount, 4_000)}; an unused tank is reset.
     */
    private void setupTanks(@Nullable AssemblyRecipe selected) {
        if (selected == null) return;
        conform(inputTank, selected.effectiveInputFluid());
        conform(outputTank, selected.outputFluid());
        if (selected.effectiveInputFluid() != null) {
            inputTank.changeTankSize(Math.max(Math.max(inputTank.getFill(), selected.effectiveInputFluidAmount() * 2), TANK_CAPACITY));
        }
        if (selected.outputFluid() != null) {
            outputTank.changeTankSize(Math.max(Math.max(outputTank.getFill(), selected.outputFluidAmount() * 2), TANK_CAPACITY));
        }
    }

    private static void conform(HbmFluidTank tank, @Nullable HbmFluid fluid) {
        if (fluid == null) {
            tank.resetTank();
            return;
        }
        tank.setTankType(fluid);
        tank.withPressure(0);
    }

    /** ModuleMachineBase.canProcess, including the original auto-switch group restart. */
    public boolean canProcess(AssemblyRecipe selected, double speed, double powerMultiplier) {
        if (selected == null) return false;

        if (selected.group() != null && !items.get(SLOT_INPUT).isEmpty()) {
            ItemStack itemToSwitchBy = items.get(SLOT_INPUT);
            for (AssemblyRecipe next : AssemblyRecipes.inGroup(level, selected.group())) {
                if (next.getId().toString().equals(recipe) || next.inputCount() == 0) continue;
                if (next.input(0).test(itemToSwitchBy)) {
                    recipe = next.getId().toString();
                    return false;
                }
            }
        }

        if (powerMultiplier != 1D && power < selected.power() * powerMultiplier) return false;
        if (powerMultiplier == 1D && power < selected.power()) return false;
        if (!hasInput(selected)) return false;
        return canFitOutput(selected);
    }

    private boolean hasInput(AssemblyRecipe selected) {
        int count = Math.min(selected.inputCount(), INPUT_COUNT);
        for (int i = 0; i < count; i++) {
            if (!selected.matchesInput(i, items.get(SLOT_INPUT + i), true)) return false;
        }
        return selected.effectiveInputFluid() == null || inputTank.getFill() >= selected.effectiveInputFluidAmount();
    }

    private boolean canFitOutput(AssemblyRecipe selected) {
        ItemStack existing = items.get(SLOT_OUTPUT);
        if (!existing.isEmpty()) {
            ItemStack single = selected.output();
            if (!ItemStack.isSameItemSameTags(existing, single)) return false;
            if (existing.getCount() + single.getCount() > existing.getMaxStackSize()) return false;
        }
        return selected.outputFluid() == null
                || outputTank.getFill() + selected.outputFluidAmount() <= outputTank.getMaxFill();
    }

    private void process(AssemblyRecipe selected, double speed, double powerMultiplier) {
        power -= powerMultiplier == 1D ? selected.power() : (long) (selected.power() * powerMultiplier);
        double step = Math.min(speed / selected.duration(), 1D);
        progress += step;

        if (progress >= 1D) {
            consumeInput(selected);
            produceItem(selected);
            if (canProcess(selected, speed, powerMultiplier)) progress -= 1D;
            else progress = 0D;
        }
    }

    private void consumeInput(AssemblyRecipe selected) {
        int count = Math.min(selected.inputCount(), INPUT_COUNT);
        for (int i = 0; i < count; i++) {
            ItemStack stack = items.get(SLOT_INPUT + i);
            stack.shrink(selected.count(i));
            if (stack.isEmpty()) items.set(SLOT_INPUT + i, ItemStack.EMPTY);
        }
        if (selected.effectiveInputFluid() != null) {
            inputTank.setFill(inputTank.getFill() - selected.effectiveInputFluidAmount());
        }
    }

    private void produceItem(AssemblyRecipe selected) {
        ItemStack output = selected.output();
        ItemStack existing = items.get(SLOT_OUTPUT);
        if (existing.isEmpty()) items.set(SLOT_OUTPUT, output);
        else existing.grow(output.getCount());
        if (selected.outputFluid() != null) {
            outputTank.setFill(outputTank.getFill() + selected.outputFluidAmount());
        }
    }

    private int upgradeLevel(MachineUpgradeItem.UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE + 1);
        return this.upgradeManager.getLevel(type);
    }

    @Nullable
    public AssemblyRecipe getRecipe() {
        if (level == null || recipe == null || recipe.isEmpty() || "null".equals(recipe)) return null;
        try {
            ResourceLocation id = new ResourceLocation(recipe);
            if (id.equals(com.hbm.port.block.machines3.Machines3Registration.STRAND_RECIPE)) {
                return com.hbm.port.block.machines3.Machines3Registration.strandRecipe();
            }
            return level.getRecipeManager().byKey(id)
                    .filter(candidate -> candidate instanceof AssemblyRecipe)
                    .map(candidate -> (AssemblyRecipe) candidate)
                    .orElse(null);
        } catch (ResourceLocationException exception) {
            return null;
        }
    }

    public String getRecipeId() { return recipe; }

    public void setRecipe(@Nullable String id) {
        this.recipe = id == null || id.isEmpty() ? "null" : id;
        this.progress = 0D;
        setChanged();
    }

    public List<AssemblyRecipe> availableRecipes() {
        return AssemblyRecipes.available(level, BlueprintItem.pool(items.get(SLOT_BLUEPRINT)));
    }

    /** Index of the stored recipe in the deterministic available list, or -1. */
    public int recipeIndex() {
        if (level == null) return -1;
        List<AssemblyRecipe> available = availableRecipes();
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().equals(recipe)) return i;
        }
        return -1;
    }

    public void cycleRecipe(int direction) {
        if (level == null || level.isClientSide) return;
        List<AssemblyRecipe> available = availableRecipes();
        if (available.isEmpty()) {
            recipe = "null";
            progress = 0D;
            setChanged();
            return;
        }
        int index = recipeIndex();
        int next = index < 0 ? (direction >= 0 ? 0 : available.size() - 1) : Math.floorMod(index + direction, available.size());
        recipe = available.get(next).getId().toString();
        progress = 0D;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    private void ensureRecipeSelected() {
        if (level == null || level.isClientSide) return;
        if (!"null".equals(recipe) && !recipe.isEmpty()) return;
        List<AssemblyRecipe> available = availableRecipes();
        if (available.isEmpty()) return;
        recipe = available.get(0).getId().toString();
        progress = 0D;
    }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machine_assembly_machine"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new AssemblyMenu(id, inventory, this, data); }

    public ContainerData data() { return data; }
    public long power() { return power; }
    public long maxPower() { return maxPower; }
    public double progress() { return progress; }
    public boolean didProcess() { return didProcess; }

    @Override public long getPower() { return power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return maxPower; }

    /** Original {@code getAllTanks}: the input tank, then the output tank. */
    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{inputTank, outputTank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return inputTanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return outputTanks; }

    @Override public boolean isLoaded() { return loaded && !isRemoved() && level != null; }
    @Override public void onChunkUnloaded() { loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { loaded = false; super.setRemoved(); }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        if (slot == SLOT_BLUEPRINT && level != null && !level.isClientSide) ensureRecipeSelected();
        setChanged();
    }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** Original isItemValidForSlot. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return true;
        if (slot == SLOT_BLUEPRINT) return stack.getItem() instanceof BlueprintItem;
        if (slot == SLOT_UPGRADE || slot == SLOT_UPGRADE + 1) return stack.getItem() instanceof MachineUpgradeItem;
        if (slot >= SLOT_INPUT && slot <= SLOT_OUTPUT - 1) return isRecipeInputValid(slot, stack);
        return false;
    }

    /** ModuleMachineBase.isItemValid, including the auto-switch group on the first input. */
    private boolean isRecipeInputValid(int slot, ItemStack stack) {
        AssemblyRecipe selected = getRecipe();
        if (selected == null) return false;
        int index = slot - SLOT_INPUT;
        int count = Math.min(selected.inputCount(), INPUT_COUNT);
        for (int i = 0; i < count; i++) {
            if (i == index && selected.matchesInput(i, stack, false)) return true;
        }
        if (selected.group() != null && index == 0) {
            for (AssemblyRecipe next : AssemblyRecipes.inGroup(level, selected.group())) {
                if (next.inputCount() > 0 && next.input(0).test(stack)) return true;
            }
        }
        return false;
    }

    /** ModuleMachineBase.isSlotClogged: an input slot holding an item the current recipe rejects. */
    public boolean isSlotClogged(int slot) {
        if (slot < SLOT_INPUT || slot > SLOT_OUTPUT - 1) return false;
        ItemStack stack = items.get(slot);
        if (stack.isEmpty()) return false;
        return !isRecipeInputValid(slot, stack);
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    /** Original canExtractItem: the output and every clogged input slot. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT || isSlotClogged(slot); }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        inputTank.readFromNBT(tag, "i");
        outputTank.readFromNBT(tag, "o");
        power = tag.getLong("power");
        maxPower = tag.contains("maxPower") ? tag.getLong("maxPower") : BASE_MAX_POWER;
        progress = tag.getDouble("progress");
        recipe = tag.contains("recipe") ? tag.getString("recipe") : "null";
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        inputTank.writeToNBT(tag, "i");
        outputTank.writeToNBT(tag, "o");
        tag.putLong("power", power);
        tag.putLong("maxPower", maxPower);
        tag.putDouble("progress", progress);
        tag.putString("recipe", recipe);
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        inputTank.writeToNBT(tag, "i");
        outputTank.writeToNBT(tag, "o");
        tag.putLong("power", power);
        tag.putLong("maxPower", maxPower);
        tag.putDouble("progress", progress);
        tag.putBoolean("didProcess", didProcess);
        tag.putString("recipe", recipe);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        inputTank.readFromNBT(tag, "i");
        outputTank.readFromNBT(tag, "o");
        power = tag.getLong("power");
        maxPower = tag.getLong("maxPower");
        progress = tag.getDouble("progress");
        didProcess = tag.getBoolean("didProcess");
        recipe = tag.getString("recipe");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); loaded = true; handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_assembly_machine"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_SPEED, "+" + (level * 100 / 3) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 50) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 25) + "%"));
        }
        if (type == UpgradeType.OVERDRIVE) {
            info.add(IUpgradeInfoProvider.blinkYes());
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        upgrades.put(UpgradeType.OVERDRIVE, 3);
        return upgrades;
    }

}
