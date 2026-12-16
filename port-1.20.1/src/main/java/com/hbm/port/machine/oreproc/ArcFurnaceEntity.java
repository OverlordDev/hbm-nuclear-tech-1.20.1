package com.hbm.port.machine.oreproc;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.foundry.FoundryUtil;
import com.hbm.port.machine.foundry.MoltenMaterial;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenShapes;
import com.hbm.port.machine.foundry.MoltenStack;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineArcFurnaceLarge}.
 *
 * <p>All original values are kept: thirty slots (three electrodes, one battery, one upgrade, a
 * 4 x 5 input grid and a five-slot input queue), a 2,500,000 HE buffer, a consumption of
 * {@code 1000 * 5^upgrade}, a duration of {@code 400 / (2 * upgrade + 1)} ticks, the
 * {@code 120 / (upgrade * 0.5 + 1)} cooldown, the {@code 1 / (60 / (upgrade * 0.5 + 1))} lid step
 * and the 128-block (82,944 quanta) molten capacity. Electrodes wear one point per operation and
 * turn into their burnt variant at 10/100/500/1500 points.</p>
 *
 * <p>The molten bath is the foundry's {@link MoltenStack} type, so the original automatic pour into
 * a foundry basin/crucible is preserved through {@link FoundryUtil#pourFullStack}. As in 1.7.10 the
 * automatic pour only runs while the lid is open, and a shovel right-click empties the bath into
 * {@code scraps} (see {@link ArcFurnaceBlock}).</p>
 *
 * <p>Not ported, documented in {@code merge/oreproc/NOTES.md}: battery charging (no
 * {@code IBatteryItem}), the lid/electrode audio and particle effects, the client-side lid
 * interpolation, the {@code IControlReceiver} packet in favour of a menu button, the six
 * {@code TileEntityProxyCombo} port cells and the unused {@code distributeInput} /
 * {@code collectRequested} helpers.</p>
 */
public class ArcFurnaceEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyReceiver, IUpgradeInfoProvider {
    public static final int SLOT_ELECTRODE_0 = 0;
    public static final int SLOT_ELECTRODE_1 = 1;
    public static final int SLOT_ELECTRODE_2 = 2;
    public static final int SLOT_BATTERY = 3;
    public static final int SLOT_UPGRADE = 4;
    public static final int SLOT_INPUT_START = 5;
    public static final int SLOT_INPUT_END = 24;
    public static final int SLOT_QUEUE_START = 25;
    public static final int SLOT_QUEUE_END = 29;
    public static final int INVENTORY_SIZE = 30;

    /** {@code maxPower}. */
    public static final long MAX_POWER = 2_500_000L;
    /** {@code maxLiquid = MaterialShapes.BLOCK.q(128)}. */
    public static final int MAX_LIQUID = MoltenShapes.BLOCK.q(128);
    /** {@code getMaxInputSize()}: 1, 4, 8 or 16 by speed-upgrade level. */
    public static final int[] MAX_INPUT_SIZE = {1, 4, 8, 16};

    public static final byte ELECTRODE_NONE = 0;
    public static final byte ELECTRODE_FRESH = 1;
    public static final byte ELECTRODE_USED = 2;
    public static final byte ELECTRODE_DEPLETED = 3;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_PROGRESSING = 3;
    public static final int DATA_LIQUID_MODE = 4;
    public static final int DATA_LID = 5;
    public static final int DATA_LIQUID_COUNT = 6;
    public static final int DATA_LIQUID_START = 7;
    public static final int MAX_SYNCED_LIQUIDS = 64;
    public static final int DATA_COUNT = DATA_LIQUID_START + MAX_SYNCED_LIQUIDS * 3;

    private static final int[] SLOTS_IO = createSlotsIo();

    public long power;
    public float progress;
    public boolean isProgressing;
    public boolean hasMaterial;
    public int delay;
    public int upgrade;
    public boolean liquidMode;
    public float lid;
    public final byte[] electrodes = new byte[3];
    public final List<MoltenStack> liquids = new ArrayList<>();

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;
    private int syncTimer;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            long stored = Math.max(0L, Math.min(power, MAX_POWER));
            if (index == DATA_POWER_LOW) return ShortSync.low((int) stored);
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) stored);
            if (index == DATA_PROGRESS) return Math.round(progress * 1_000F);
            if (index == DATA_PROGRESSING) return isProgressing ? 1 : 0;
            if (index == DATA_LIQUID_MODE) return liquidMode ? 1 : 0;
            if (index == DATA_LID) return Math.round(lid * 1_000F);
            if (index == DATA_LIQUID_COUNT) return Math.min(liquids.size(), MAX_SYNCED_LIQUIDS);
            if (index >= DATA_LIQUID_START && index < DATA_COUNT) {
                int entry = (index - DATA_LIQUID_START) / 3;
                int part = (index - DATA_LIQUID_START) % 3;
                if (entry >= liquids.size()) return 0;
                MoltenStack stack = liquids.get(entry);
                return switch (part) {
                    case 0 -> stack.material.id();
                    case 1 -> ShortSync.low(stack.amount);
                    default -> ShortSync.high(stack.amount);
                };
            }
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ArcFurnaceEntity(BlockPos pos, BlockState state) {
        super(OreProcRegistration.MACHINE_ARC_FURNACE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcFurnaceEntity furnace) {
        furnace.tick();
    }

    /** {@code TileEntityMachineArcFurnaceLarge.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.upgrade = this.upgradeLevel(UpgradeType.SPEED);
        this.isProgressing = false;
        // Library.chargeTEFromItems(slots, 3, power, maxPower), after the port pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        boolean changed = this.power != powerBeforeBattery;

        if (this.lid > 0F) changed |= this.loadIngredients();

        if (this.power > 0L) {
            boolean ingredients = this.hasIngredients();
            boolean electrodes = this.hasElectrodes();
            int consumption = (int) (1_000 * Math.pow(5, this.upgrade));

            if (ingredients && electrodes && this.delay <= 0 && this.liquids.isEmpty()) {
                if (this.lid > 0F) {
                    this.lid -= 1F / (60F / (this.upgrade * 0.5F + 1F));
                    if (this.lid < 0F) this.lid = 0F;
                    this.progress = 0F;
                    changed = true;
                } else if (this.power >= consumption) {
                    int duration = 400 / (this.upgrade * 2 + 1);
                    this.progress += 1F / duration;
                    this.isProgressing = true;
                    this.power -= consumption;
                    changed = true;
                    if (this.progress >= 1F) {
                        this.process();
                        this.progress = 0F;
                        this.delay = (int) (120 / (this.upgrade * 0.5F + 1F));
                    }
                }
            } else {
                if (this.delay > 0) this.delay--;
                this.progress = 0F;
                if (this.lid < 1F) {
                    this.lid += 1F / (60F / (this.upgrade * 0.5F + 1F));
                    if (this.lid > 1F) this.lid = 1F;
                    changed = true;
                }
            }

            this.hasMaterial = ingredients;
        }

        this.decideElectrodeState();
        if (!this.hasMaterial) this.hasMaterial = this.hasIngredients();

        if (!this.liquids.isEmpty() && this.lid > 0F && this.level != null) {
            Direction facing = this.getBlockState().getValue(ArcFurnaceBlock.FACING);
            FoundryUtil.pourFullStack(this.level,
                    this.worldPosition.getX() + 0.5D + facing.getStepX() * 2.875D,
                    this.worldPosition.getY() + 1.25D,
                    this.worldPosition.getZ() + 0.5D + facing.getStepZ() * 2.875D,
                    6, true, this.liquids, MoltenShapes.INGOT.q(1));
        }
        int before = this.liquids.size();
        this.liquids.removeIf(stack -> stack.amount <= 0);
        if (this.liquids.size() != before) changed = true;

        if (changed) this.setChanged();
        if (++this.syncTimer >= 150) {
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** Moves items from the five queue slots into the 4 x 5 input grid. */
    public boolean loadIngredients() {
        boolean changed = false;

        for (int queue = SLOT_QUEUE_START; queue <= SLOT_QUEUE_END; queue++) {
            ItemStack source = this.items.get(queue);
            if (source.isEmpty()) continue;
            ArcFurnaceRecipe recipe = ArcFurnaceRecipes.getOutput(this.level, source, this.liquidMode);
            if (recipe == null) continue;
            int max = this.getMaxInputSize();
            int recipeMax = this.liquidMode ? max : source.getMaxStackSize() / recipe.solidOutput().getCount();
            max = Math.min(max, recipeMax);

            for (int slot = SLOT_INPUT_START; slot <= SLOT_INPUT_END; slot++) {
                ItemStack existing = this.items.get(slot);
                if (existing.isEmpty()) continue;
                if (!ItemStack.isSameItemSameTags(source, existing)) continue;
                int toMove = Math.min(Math.min(existing.getMaxStackSize() - existing.getCount(), source.getCount()),
                        max - existing.getCount());
                if (toMove > 0) {
                    source.shrink(toMove);
                    existing.grow(toMove);
                    changed = true;
                    if (source.isEmpty()) break;
                }
            }

            if (!this.items.get(queue).isEmpty()) {
                for (int slot = SLOT_INPUT_START; slot <= SLOT_INPUT_END; slot++) {
                    if (!this.items.get(slot).isEmpty()) continue;
                    ItemStack queued = this.items.get(queue);
                    int toMove = Math.min(max, queued.getCount());
                    ItemStack placed = queued.copy();
                    placed.setCount(toMove);
                    this.items.set(slot, placed);
                    queued.shrink(toMove);
                    if (queued.isEmpty()) this.items.set(queue, ItemStack.EMPTY);
                    changed = true;
                    if (this.items.get(queue).isEmpty()) break;
                }
            }
        }

        return changed;
    }

    /** {@code decideElectrodeState}. */
    public void decideElectrodeState() {
        for (int i = 0; i < 3; i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty()) {
                if (isBurntElectrode(stack)) {
                    this.electrodes[i] = ELECTRODE_DEPLETED;
                    continue;
                }
                if (isElectrode(stack)) {
                    if (this.isProgressing || ArcElectrodeItem.getDurability(stack) > 0) this.electrodes[i] = ELECTRODE_USED;
                    else this.electrodes[i] = ELECTRODE_FRESH;
                    continue;
                }
            }
            this.electrodes[i] = ELECTRODE_NONE;
        }
    }

    /** {@code process}: solid outputs replace the input stack, liquid outputs fill the bath. */
    public void process() {
        for (int slot = SLOT_INPUT_START; slot <= SLOT_INPUT_END; slot++) {
            ItemStack input = this.items.get(slot);
            if (input.isEmpty()) continue;
            ArcFurnaceRecipe recipe = ArcFurnaceRecipes.getOutput(this.level, input, this.liquidMode);
            if (recipe == null) continue;

            if (!this.liquidMode && recipe.hasSolid()) {
                int amount = input.getCount();
                ItemStack output = recipe.solidOutput();
                output.setCount(output.getCount() * amount);
                this.items.set(slot, output);
            }

            if (this.liquidMode && recipe.hasLiquid()) {
                List<MoltenStack> outputs = recipe.fluidOutput();
                while (!this.items.get(slot).isEmpty() && this.items.get(slot).getCount() > 0) {
                    int liquid = getStackAmount(this.liquids);
                    int toAdd = getStackAmount(outputs);
                    if (liquid + toAdd <= MAX_LIQUID) {
                        ItemStack consumed = this.items.get(slot);
                        consumed.shrink(1);
                        if (consumed.isEmpty()) this.items.set(slot, ItemStack.EMPTY);
                        for (MoltenStack stack : outputs) this.addToStack(new MoltenStack(stack.material, stack.amount));
                    } else {
                        break;
                    }
                }
            }
        }

        for (int i = 0; i < 3; i++) {
            ItemStack electrode = this.items.get(i);
            if (!isElectrode(electrode)) continue;
            if (ArcElectrodeItem.damage(electrode)) {
                ItemStack burnt = new ItemStack(OreProcRegistration.ARC_ELECTRODE_BURNT.get());
                burnt.setDamageValue(electrode.getDamageValue());
                this.items.set(i, burnt);
            }
        }
    }

    public boolean hasIngredients() {
        for (int slot = SLOT_INPUT_START; slot <= SLOT_INPUT_END; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.isEmpty()) continue;
            ArcFurnaceRecipe recipe = ArcFurnaceRecipes.getOutput(this.level, stack, this.liquidMode);
            if (recipe == null) continue;
            if (this.liquidMode && recipe.hasLiquid()) return true;
            if (!this.liquidMode && recipe.hasSolid()) return true;
        }
        return false;
    }

    public boolean hasElectrodes() {
        for (int i = 0; i < 3; i++) if (!isElectrode(this.items.get(i))) return false;
        return true;
    }

    public int getMaxInputSize() { return MAX_INPUT_SIZE[Math.min(this.upgrade, 3)]; }

    public void addToStack(MoltenStack addition) {
        for (MoltenStack stack : this.liquids) {
            if (stack.material == addition.material) {
                stack.amount += addition.amount;
                return;
            }
        }
        this.liquids.add(addition.copy());
    }

    public static int getStackAmount(List<MoltenStack> stacks) {
        int amount = 0;
        for (MoltenStack stack : stacks) amount += stack.amount;
        return amount;
    }

    public void clearLiquids() {
        this.liquids.clear();
        this.setChanged();
    }

    public static boolean isElectrode(ItemStack stack) {
        return !stack.isEmpty() && stack.is(OreProcRegistration.ARC_ELECTRODE.get());
    }

    public static boolean isBurntElectrode(ItemStack stack) {
        return !stack.isEmpty() && stack.is(OreProcRegistration.ARC_ELECTRODE_BURNT.get());
    }

    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE);
        return this.upgradeManager.getLevel(type);
    }

    public void toggleLiquidMode() {
        this.liquidMode = !this.liquidMode;
        this.setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.machineArcFurnaceLarge"); }
    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ArcFurnaceMenu(id, inventory, this, this.data);
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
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

    /** {@code isItemValidForSlot}: electrodes in 0..2, recipe inputs everywhere above 4. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < 3) return isElectrode(stack);
        if (slot > 4) {
            ArcFurnaceRecipe recipe = ArcFurnaceRecipes.getOutput(this.level, stack, this.liquidMode);
            if (recipe == null) return false;
            return this.liquidMode ? recipe.hasLiquid() : recipe.hasSolid();
        }
        return false;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }

    /** {@code canExtractItem}. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (slot < 3) return this.lid >= 1F && !isElectrode(stack);
        if (slot > 4 && slot < SLOT_QUEUE_START) return this.lid > 0F && ArcFurnaceRecipes.getOutput(this.level, stack, this.liquidMode) == null;
        if (slot >= SLOT_QUEUE_START) return ArcFurnaceRecipes.getOutput(this.level, stack, this.liquidMode) == null;
        return false;
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.liquidMode = tag.getBoolean("liquidMode");
        this.progress = tag.getFloat("progress");
        this.lid = tag.getFloat("lid");
        this.delay = tag.getInt("delay");

        int count = tag.getShort("count");
        this.liquids.clear();
        for (int i = 0; i < count; i++) {
            MoltenMaterial material = MoltenMaterials.byId(tag.getInt("m" + i));
            if (material != null) this.liquids.add(new MoltenStack(material, tag.getInt("a" + i)));
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putBoolean("liquidMode", this.liquidMode);
        tag.putFloat("progress", this.progress);
        tag.putFloat("lid", this.lid);
        tag.putInt("delay", this.delay);

        int count = this.liquids.size();
        tag.putShort("count", (short) count);
        for (int i = 0; i < count; i++) {
            MoltenStack stack = this.liquids.get(i);
            tag.putInt("m" + i, stack.material.id());
            tag.putInt("a" + i, stack.amount);
        }
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("power", this.power);
        tag.putFloat("progress", this.progress);
        tag.putFloat("lid", this.lid);
        tag.putBoolean("progressing", this.isProgressing);
        tag.putBoolean("liquidMode", this.liquidMode);
        tag.putBoolean("hasMaterial", this.hasMaterial);
        byte[] electrodeState = this.electrodes.clone();
        tag.putByteArray("electrodes", electrodeState);
        tag.putInt("liquidCount", this.liquids.size());
        for (int i = 0; i < this.liquids.size(); i++) {
            tag.putInt("liquidId" + i, this.liquids.get(i).material.id());
            tag.putInt("liquidAmount" + i, this.liquids.get(i).amount);
        }
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.power = tag.getLong("power");
        this.progress = tag.getFloat("progress");
        this.lid = tag.getFloat("lid");
        this.isProgressing = tag.getBoolean("progressing");
        this.liquidMode = tag.getBoolean("liquidMode");
        this.hasMaterial = tag.getBoolean("hasMaterial");
        byte[] electrodeState = tag.getByteArray("electrodes");
        System.arraycopy(electrodeState, 0, this.electrodes, 0, Math.min(electrodeState.length, 3));
        this.liquids.clear();
        int count = tag.getInt("liquidCount");
        for (int i = 0; i < count; i++) {
            MoltenMaterial material = MoltenMaterials.byId(tag.getInt("liquidId" + i));
            if (material != null) this.liquids.add(new MoltenStack(material, tag.getInt("liquidAmount" + i)));
        }
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 3, this.worldPosition.getY(), this.worldPosition.getZ() - 3,
                this.worldPosition.getX() + 4, this.worldPosition.getY() + 6, this.worldPosition.getZ() + 4);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return this.handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.loaded = true;
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }

    private static int[] createSlotsIo() {
        int[] slots = new int[3 + 20 + 5];
        for (int i = 0; i < 3; i++) slots[i] = i;
        for (int i = 0; i < 25; i++) slots[3 + i] = SLOT_INPUT_START + i;
        return slots;
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_arc_furnace"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (100 - 100 / (level * 2 + 1)) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + ((int) Math.pow(5, level) * 100 - 100) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        return upgrades;
    }

}
