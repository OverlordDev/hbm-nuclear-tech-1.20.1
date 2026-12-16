package com.hbm.port.machine.mixer;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineMixer}.
 *
 * <p>Values are the original ones: five slots, three tanks (two 16,000 mB inputs, one 24,000 mB
 * output), {@code maxPower = 10_000}, the base {@code consumption = 50} and the original upgrade
 * formulas. The operation is the original tick step: {@code canProcess} conforms the input tanks
 * to the selected recipe and sets {@code processTime}, then each active tick increments
 * {@code progress} by one, draws {@code consumption}, shrinks {@code processTime} by
 * {@code processTime * speed / 4} and divides it by {@code overdrive + 1} before comparing
 * {@code progress >= processTime}. The original ordering is kept verbatim, including the quirk
 * that {@code processTime} is reset from the recipe every tick before it is shortened.</p>
 *
 * <p>Deviations, all documented in {@code merge/mixer/NOTES.md}:
 * {@code Library.chargeTEFromItems} is omitted because the port has no {@code IBatteryItem} API,
 * so the battery slot is inert; {@code TilePort}/{@code setupAllPorts} are replaced by the single
 * passive top-shell proxy; {@code networkPackNT} is replaced by {@link ContainerData};
 * {@code UpgradeManagerNT.checkSlots} has no equivalent and the two upgrade slots are read
 * directly (SPEED 3, POWER 3, OVERDRIVE 6, exactly like {@code getValidUpgrades}); the upgrade
 * info provider, the client rotation animation, {@code IFluidCopiable} and {@code IControlReceiver}
 * are not ported because those systems or items do not exist in this slice.</p>
 */
public class MixerEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 3, worldPosition.getZ() + 1);
    }

    /** {@code maxPower = 10_000}. */
    public static final long MAX_POWER = 10_000L;
    /** {@code new FluidTank(Fluids.NONE, 16_000)} twice and {@code 24_000} for the output. */
    public static final int INPUT_TANK_CAPACITY = 16_000;
    public static final int OUTPUT_TANK_CAPACITY = 24_000;
    /** {@code super(5)}. */
    public static final int INVENTORY_SIZE = 5;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_ITEM_INPUT = 1;
    public static final int SLOT_FLUID_ID = 2;
    public static final int SLOT_UPGRADE_A = 3;
    public static final int SLOT_UPGRADE_B = 4;

    /** {@code getValidUpgrades()}: SPEED 3, POWER 3, OVERDRIVE 6. */
    public static final int MAX_SPEED_LEVEL = 3;
    public static final int MAX_POWER_LEVEL = 3;
    public static final int MAX_OVERDRIVE_LEVEL = 6;

    public static final int DATA_POWER = 0;
    public static final int DATA_MAX_POWER = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_PROCESS_TIME = 3;
    public static final int DATA_RECIPE_INDEX = 4;
    public static final int DATA_WAS_ON = 5;
    public static final int DATA_TANK_FILL = 6;
    public static final int DATA_TANK_TYPE = 9;
    public static final int DATA_RECIPE_COUNT = 12;
    public static final int DATA_COUNT = 13;

    /** {@code tanks[0]}, {@code tanks[1]} and {@code tanks[2]} in the original order. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, INPUT_TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, INPUT_TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, OUTPUT_TANK_CAPACITY)
    };

    public long power;
    public int progress;
    public int processTime;
    public int recipeIndex;
    public boolean wasOn;
    /** Client-side render rotation (original {@code rotation}/{@code prevRotation}). */
    public float rotation;
    public float prevRotation;
    private boolean renderSyncInit;
    private boolean syncedWasOn;
    private final int[] syncedTankType = new int[3];
    private final int[] syncedTankFill = new int[3];

    private int consumption = 50;
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER) return (int) power;
            if (index == DATA_MAX_POWER) return (int) MAX_POWER;
            if (index == DATA_PROGRESS) return progress;
            if (index == DATA_PROCESS_TIME) return processTime;
            if (index == DATA_RECIPE_INDEX) return recipeIndex;
            if (index == DATA_WAS_ON) return wasOn ? 1 : 0;
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + 3) return tanks[index - DATA_TANK_FILL].getFill();
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + 3) return tanks[index - DATA_TANK_TYPE].getTankType().getId();
            if (index == DATA_RECIPE_COUNT) return recipes().size();
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MixerEntity(BlockPos pos, BlockState state) {
        super(MixerRegistration.MACHINE_MIXER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MixerEntity mixer) {
        mixer.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, MixerEntity mixer) {
        mixer.clientTick();
    }

    /** Original client {@code updateEntity} branch: +20 degrees per tick while active, wrapped. */
    public void clientTick() {
        this.prevRotation = this.rotation;
        if (this.wasOn) this.rotation += 20F;
        if (this.rotation >= 360F) {
            this.rotation -= 360F;
            this.prevRotation -= 360F;
        }
    }

    /** Pushes the render-sync fields ({@code wasOn} and the three tanks) when they changed. */
    private void syncRenderState() {
        boolean changed = !this.renderSyncInit || this.syncedWasOn != this.wasOn;
        for (int i = 0; i < 3; i++) {
            int type = this.tanks[i].getTankType().getId();
            int fill = this.tanks[i].getFill();
            changed |= this.syncedTankType[i] != type || this.syncedTankFill[i] != fill;
            this.syncedTankType[i] = type;
            this.syncedTankFill[i] = fill;
        }
        this.syncedWasOn = this.wasOn;
        this.renderSyncInit = true;
        if (changed && this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** Compact render update: {@code wasOn} plus the three tanks under their original NBT keys. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("r3wasOn", this.wasOn);
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].writeToNBT(tag, Integer.toString(i));
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.wasOn = tag.getBoolean("r3wasOn");
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].readFromNBT(tag, Integer.toString(i));
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    /** {@code TileEntityMachineMixer.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the port pass.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());

        this.applyFluidIdentifier();

        int speedLevel = Math.min(upgradeLevel(UpgradeType.SPEED), MAX_SPEED_LEVEL);
        int powerLevel = Math.min(upgradeLevel(UpgradeType.POWER), MAX_POWER_LEVEL);
        int overLevel = Math.min(upgradeLevel(UpgradeType.OVERDRIVE), MAX_OVERDRIVE_LEVEL);

        this.consumption = 50;
        this.consumption += speedLevel * 150;
        this.consumption = (int) (this.consumption - this.consumption * powerLevel * 0.25D);
        this.consumption *= (overLevel * 3 + 1);

        this.wasOn = this.canProcess();

        if (this.wasOn) {
            this.progress++;
            this.power -= this.getConsumption();

            this.processTime -= this.processTime * speedLevel / 4;
            this.processTime /= (overLevel + 1);

            if (this.processTime <= 0) this.processTime = 1;

            if (this.progress >= this.processTime) {
                this.process();
                this.progress = 0;
            }
        } else {
            this.progress = 0;
        }

        this.setChanged();
        this.syncRenderState();
    }

    /** {@code tanks[2].setType(2, slots)}: the fluid ID slot retypes the output tank. */
    private void applyFluidIdentifier() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (type != this.tanks[2].getTankType()) this.tanks[2].setTankType(type);
    }

    public List<MixerRecipe> recipes() {
        return MixerRecipes.forOutput(this.level, this.tanks[2].getTankType());
    }

    /** {@code canProcess}, including its tank conformance side effects. */
    public boolean canProcess() {
        List<MixerRecipe> recipes = recipes();
        if (recipes.isEmpty()) {
            this.recipeIndex = 0;
            return false;
        }

        this.recipeIndex = this.recipeIndex % recipes.size();
        MixerRecipe recipe = recipes.get(this.recipeIndex);

        this.tanks[0].setTankType(recipe.input1() != null ? recipe.input1().fluid() : HbmFluids.NONE);
        this.tanks[1].setTankType(recipe.input2() != null ? recipe.input2().fluid() : HbmFluids.NONE);

        if (recipe.input1() != null && this.tanks[0].getFill() < recipe.input1().amount()) return false;
        if (recipe.input2() != null && this.tanks[1].getFill() < recipe.input2().amount()) return false;

        /* the original checks power after the fluid conformance so the tanks are set even while idle */
        if (this.power < this.getConsumption()) return false;

        if (recipe.outputAmount() + this.tanks[2].getFill() > this.tanks[2].getMaxFill()) return false;

        if (recipe.solidInput() != null) {
            ItemStack stack = this.items.get(SLOT_ITEM_INPUT);
            if (stack.isEmpty()) return false;
            if (!recipe.solidInput().test(stack) || recipe.solidCount() > stack.getCount()) return false;
        }

        this.processTime = recipe.duration();
        return true;
    }

    /** {@code process}: consume the recipe inputs and add the output to the third tank. */
    protected void process() {
        List<MixerRecipe> recipes = recipes();
        if (recipes.isEmpty()) return;
        MixerRecipe recipe = recipes.get(this.recipeIndex % recipes.size());

        if (recipe.input1() != null) this.tanks[0].setFill(this.tanks[0].getFill() - recipe.input1().amount());
        if (recipe.input2() != null) this.tanks[1].setFill(this.tanks[1].getFill() - recipe.input2().amount());
        if (recipe.solidInput() != null) this.removeItem(SLOT_ITEM_INPUT, recipe.solidCount());
        this.tanks[2].setFill(this.tanks[2].getFill() + recipe.outputAmount());
    }

    public int getConsumption() {
        return this.consumption;
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code receiveControl} with the {@code toggle} key: advance the selected recipe. */
    public void cycleRecipe(int direction) {
        if (this.level == null || this.level.isClientSide) return;
        int count = recipes().size();
        if (count <= 1) return;
        this.recipeIndex = Math.floorMod(this.recipeIndex + direction, count);
        this.progress = 0;
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
    }

    public ContainerData data() {
        return this.data;
    }

    /** Tank by GUI index: 0 and 1 inputs, 2 output. */
    public HbmFluidTank tank(int index) {
        return this.tanks[index];
    }

    /// PORTS ///

    /** {@code getPorts()}: the six {@code TilePortShapes.mixer} definitions. */
    public List<MixerLayout.Port> getPorts() {
        return MixerLayout.ports(this.worldPosition);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineMixer"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MixerMenu(id, inventory, this, this.data);
    }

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

    @Override public boolean stillValid(Player player) { return net.minecraft.world.Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: the solid input slot only. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_ITEM_INPUT}; }

    /** {@code isItemValidForSlot}. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return BatterySlots.isBatteryItem(stack);
        if (slot == SLOT_FLUID_ID) return stack.getItem() instanceof ItemFluidIdentifier;

        if (slot == SLOT_ITEM_INPUT) {
            List<MixerRecipe> recipes = recipes();
            if (recipes.isEmpty()) return false;
            MixerRecipe recipe = recipes.get(this.recipeIndex % recipes.size());
            if (recipe.solidInput() == null) return false;
            /* the original matchesRecipe(stack, true) ignores the stack size here */
            return recipe.solidInput().test(stack);
        }

        return stack.getItem() instanceof MachineUpgradeItem;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** The original has no {@code canExtractItem} override, so the accessible input may be taken. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_ITEM_INPUT;
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[2]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[1]}; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.progress = tag.getInt("progress");
        this.processTime = tag.getInt("processTime");
        this.recipeIndex = tag.getInt("recipe");
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].readFromNBT(tag, Integer.toString(i));
        if (tag.contains("r3wasOn")) this.wasOn = tag.getBoolean("r3wasOn");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putInt("progress", this.progress);
        tag.putInt("processTime", this.processTime);
        tag.putInt("recipe", this.recipeIndex);
        for (int i = 0; i < this.tanks.length; i++) this.tanks[i].writeToNBT(tag, Integer.toString(i));
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_mixer"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 300) + "%"));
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
        upgrades.put(UpgradeType.OVERDRIVE, 6);
        return upgrades;
    }

}
