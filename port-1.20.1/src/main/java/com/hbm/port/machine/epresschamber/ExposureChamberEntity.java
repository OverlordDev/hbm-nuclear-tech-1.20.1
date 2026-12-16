package com.hbm.port.machine.epresschamber;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.epresschamber.ExposureChamberRecipes.Recipe;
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

/**
 * Port of {@code TileEntityMachineExposureChamber}.
 *
 * <p>Values are the original ones: a 1,000,000 HE buffer, 10,000 HE and 200 ticks per operation,
 * eight particles per capsule, and the original upgrade formulas</p>
 *
 * <pre>
 * processTime = 200 - 200 / 4 * speed
 * consumption = 10000 * (speed / 2 + 1) / (power + 1) * (overdrive * 2 + 1)
 * processTime = processTime * (power / 2 + 1) / (overdrive + 1)
 * </pre>
 *
 * <p>The slots are 0 particle capsule, 1 the consumed particle used as the internal reference,
 * 2 the empty capsule, 3 ingredient, 4 output, 5 battery and 6..7 upgrades, like the original
 * comment block. The original keeps the reference particle as a zero-sized stack in slot 1; 1.20
 * treats a zero-sized stack as empty everywhere, so the reference lives in {@link #particleType}, is
 * excluded from the inventory, and is persisted as the {@code particle} tag. It is documented in
 * {@code merge/epresschamber/NOTES.md}.</p>
 *
 * <p>The chamber never emits radiation in the original either: {@code RadiationUtil} is not touched
 * by this tile entity, the only "radiation" involved is the particle capsule item itself. The port
 * keeps that: no chunk radiation, no entity radiation. The rotating magnet animation, the beam
 * particles and the TESR are cosmetic and not ported.</p>
 */
public class ExposureChamberEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyReceiver, IUpgradeInfoProvider {
    /** {@code maxPower}. */
    public static final long MAX_POWER = 1_000_000L;
    /** {@code processTimeBase}. */
    public static final int PROCESS_TIME_BASE = 200;
    /** {@code consumptionBase}. */
    public static final int CONSUMPTION_BASE = 10_000;
    /** {@code maxParticles}. */
    public static final int MAX_PARTICLES = 8;
    /** {@code super(8)}. */
    public static final int INVENTORY_SIZE = 8;

    public static final int SLOT_PARTICLE = 0;
    public static final int SLOT_CONTAINER = 2;
    public static final int SLOT_INGREDIENT = 3;
    public static final int SLOT_OUTPUT = 4;
    public static final int SLOT_BATTERY = 5;
    public static final int SLOT_UPGRADE_A = 6;
    public static final int SLOT_UPGRADE_B = 7;

    public static final int DATA_ON = 0;
    public static final int DATA_PROGRESS = 1;
    public static final int DATA_PROCESS_TIME = 2;
    public static final int DATA_CONSUMPTION = 3;
    public static final int DATA_POWER_LOW = 4;
    public static final int DATA_POWER_HIGH = 5;
    public static final int DATA_PARTICLES = 6;
    public static final int DATA_COUNT = 7;

    public long power;
    public int progress;
    public int processTime = PROCESS_TIME_BASE;
    public int consumption = CONSUMPTION_BASE;
    public int savedParticles;
    public boolean isOn;

    /** The original zero-sized slot 1 stack: the capsule type the stored particles came from. */
    private ItemStack particleType = ItemStack.EMPTY;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private CompoundTag lastSync;
    private int syncTimer;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, Integer.MAX_VALUE));
            return switch (index) {
                case DATA_ON -> isOn ? 1 : 0;
                case DATA_PROGRESS -> progress;
                case DATA_PROCESS_TIME -> processTime;
                case DATA_CONSUMPTION -> consumption;
                case DATA_POWER_LOW -> ShortSync.low(stored);
                case DATA_POWER_HIGH -> ShortSync.high(stored);
                case DATA_PARTICLES -> savedParticles;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ExposureChamberEntity(BlockPos pos, BlockState state) {
        super(EPressChamberRegistration.EXPOSURE_CHAMBER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ExposureChamberEntity chamber) {
        chamber.tick();
    }

    /** {@code updateEntity}, server side, minus the port and animation code. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        boolean oldOn = this.isOn;
        int oldProgress = this.progress;
        int oldParticles = this.savedParticles;
        long oldPower = this.power;

        this.isOn = false;
        this.power = this.chargeFromItems();

        int speedLevel = this.upgradeLevel(UpgradeType.SPEED);
        int powerLevel = this.upgradeLevel(UpgradeType.POWER);
        int overdriveLevel = this.upgradeLevel(UpgradeType.OVERDRIVE);

        this.consumption = CONSUMPTION_BASE;
        this.processTime = PROCESS_TIME_BASE - PROCESS_TIME_BASE / 4 * speedLevel;
        this.consumption *= speedLevel / 2 + 1;
        this.processTime *= powerLevel / 2 + 1;
        this.consumption /= powerLevel + 1;
        this.processTime /= overdriveLevel + 1;
        this.consumption *= overdriveLevel * 2 + 1;

        if (this.particleType.isEmpty() && !this.items.get(SLOT_PARTICLE).isEmpty()
                && !this.items.get(SLOT_INGREDIENT).isEmpty() && this.savedParticles <= 0) {
            Recipe recipe = this.getRecipe(this.items.get(SLOT_PARTICLE), this.items.get(SLOT_INGREDIENT));

            if (recipe != null) {
                ItemStack container = this.items.get(SLOT_PARTICLE).getCraftingRemainingItem();
                boolean canStore = false;

                if (container.isEmpty()) {
                    canStore = true;
                } else if (this.items.get(SLOT_CONTAINER).isEmpty()) {
                    this.items.set(SLOT_CONTAINER, container.copy());
                    canStore = true;
                } else if (this.items.get(SLOT_CONTAINER).getItem() == container.getItem()
                        && this.items.get(SLOT_CONTAINER).getDamageValue() == container.getDamageValue()
                        && this.items.get(SLOT_CONTAINER).getCount() < this.items.get(SLOT_CONTAINER).getMaxStackSize()) {
                    this.items.get(SLOT_CONTAINER).grow(1);
                    canStore = true;
                }

                if (canStore) {
                    this.particleType = this.items.get(SLOT_PARTICLE).copy();
                    this.particleType.setCount(1);
                    this.items.get(SLOT_PARTICLE).shrink(1);
                    if (this.items.get(SLOT_PARTICLE).isEmpty()) this.items.set(SLOT_PARTICLE, ItemStack.EMPTY);
                    this.savedParticles = MAX_PARTICLES;
                }
            }
        }

        if (!this.particleType.isEmpty() && this.savedParticles > 0 && this.power >= this.consumption) {
            Recipe recipe = this.getRecipe(this.particleType, this.items.get(SLOT_INGREDIENT));

            if (recipe != null && this.canStoreOutput(recipe)) {
                this.progress++;
                this.power -= this.consumption;
                this.isOn = true;

                if (this.progress >= this.processTime) {
                    this.progress = 0;
                    this.savedParticles--;
                    this.items.get(SLOT_INGREDIENT).shrink(1);
                    if (this.items.get(SLOT_INGREDIENT).isEmpty()) this.items.set(SLOT_INGREDIENT, ItemStack.EMPTY);

                    ItemStack result = ExposureChamberRecipes.output(recipe);
                    if (this.items.get(SLOT_OUTPUT).isEmpty()) this.items.set(SLOT_OUTPUT, result.copy());
                    else this.items.get(SLOT_OUTPUT).grow(result.getCount());
                }
            } else {
                this.progress = 0;
            }
        } else {
            this.progress = 0;
        }

        if (this.savedParticles <= 0) this.particleType = ItemStack.EMPTY;

        if (oldOn != this.isOn || oldProgress != this.progress || oldParticles != this.savedParticles
                || oldPower != this.power) this.setChanged();
        this.sendSync();
    }

    private boolean canStoreOutput(Recipe recipe) {
        ItemStack result = ExposureChamberRecipes.output(recipe);
        if (result.isEmpty()) return false;
        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        return output.getItem() == result.getItem() && output.getDamageValue() == result.getDamageValue()
                && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    public Recipe getRecipe(ItemStack particle, ItemStack ingredient) {
        return ExposureChamberRecipes.getRecipe(particle, ingredient);
    }

    /** {@code UpgradeManagerNT.checkSlots(this, slots, 6, 7)} + {@code getLevel}: capped at 3. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code Library.chargeTEFromItems(slots, 5, power, maxPower)}. */
    private long chargeFromItems() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.isEmpty()) return this.power;
        if (stack.getItem() instanceof ItemBatteryCreative) return MAX_POWER;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batCharge = battery.getCharge(stack);
            long batRate = battery.getDischargeRate(stack);
            long toDischarge = Math.min(Math.min(MAX_POWER - this.power, batRate), batCharge);
            battery.dischargeBattery(stack, toDischarge);
            return this.power + toDischarge;
        }
        return this.power;
    }

    /** The particle capsule currently loaded as the machine's reference, {@code slots[1]} in 1.7.10. */
    public ItemStack particleType() { return this.particleType; }

    private void sendSync() {
        this.syncTimer++;
        CompoundTag tag = this.makeSyncTag();
        if (!tag.equals(this.lastSync) || this.syncTimer >= 20) {
            this.lastSync = tag;
            this.syncTimer = 0;
            if (this.level != null) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
            }
        }
    }

    private CompoundTag makeSyncTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("isOn", this.isOn);
        tag.putInt("progress", this.progress);
        tag.putInt("processTime", this.processTime);
        tag.putInt("consumption", this.consumption);
        tag.putLong("power", this.power);
        tag.putByte("savedParticles", (byte) this.savedParticles);
        return tag;
    }

    private void applySync(CompoundTag tag) {
        this.isOn = tag.getBoolean("isOn");
        this.progress = tag.getInt("progress");
        this.processTime = tag.getInt("processTime");
        this.consumption = tag.getInt("consumption");
        this.power = tag.getLong("power");
        this.savedParticles = tag.getByte("savedParticles");
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.exposureChamber"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ExposureChamberMenu(id, inventory, this, this.data);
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
    @Override public void clearContent() { this.items.clear(); this.particleType = ItemStack.EMPTY; this.setChanged(); }

    /** {@code isItemValidForSlot}: the original capsule/ingredient cross check. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_PARTICLE && !this.items.get(SLOT_PARTICLE).isEmpty()) return true;
        if (slot == SLOT_INGREDIENT && !this.items.get(SLOT_INGREDIENT).isEmpty()) return true;

        ItemStack particle = !this.particleType.isEmpty() ? this.particleType : this.items.get(SLOT_PARTICLE);

        if (slot == SLOT_PARTICLE && particle.isEmpty() && !this.items.get(SLOT_INGREDIENT).isEmpty()) {
            return this.getRecipe(stack, this.items.get(SLOT_INGREDIENT)) != null;
        }
        if (slot == SLOT_INGREDIENT && !particle.isEmpty() && this.items.get(SLOT_INGREDIENT).isEmpty()) {
            return this.getRecipe(this.items.get(SLOT_PARTICLE), stack) != null;
        }
        if (particle.isEmpty() && this.items.get(SLOT_INGREDIENT).isEmpty()) {
            for (Recipe recipe : ExposureChamberRecipes.recipes()) {
                if (slot == SLOT_PARTICLE && recipe.matchesParticle(stack)) return true;
                if (slot == SLOT_INGREDIENT && recipe.matchesIngredient(stack)) return true;
            }
        }
        return false;
    }

    @Override public int[] getSlotsForFace(Direction side) {
        return new int[]{SLOT_PARTICLE, SLOT_CONTAINER, SLOT_INGREDIENT, SLOT_OUTPUT};
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_CONTAINER || slot == SLOT_OUTPUT;
    }

    /// ENERGY ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    /// NBT AND SYNC ///

    /** Original keys: {@code progress}, {@code power}, {@code savedParticles}; plus {@code particle}. */
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.progress = tag.getInt("progress");
        this.power = tag.getLong("power");
        this.savedParticles = tag.getInt("savedParticles");
        this.particleType = tag.contains("particle") ? ItemStack.of(tag.getCompound("particle")) : ItemStack.EMPTY;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putInt("progress", this.progress);
        tag.putLong("power", this.power);
        tag.putInt("savedParticles", this.savedParticles);
        if (!this.particleType.isEmpty()) tag.put("particle", this.particleType.save(new CompoundTag()));
    }

    @Override public CompoundTag getUpdateTag() { return this.makeSyncTag(); }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) this.applySync(tag);
    }

    @Override public void handleUpdateTag(CompoundTag tag) { this.applySync(tag); }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 8, this.worldPosition.getY(), this.worldPosition.getZ() - 8,
                this.worldPosition.getX() + 9, this.worldPosition.getY() + 5, this.worldPosition.getZ() + 9);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_exposure_chamber"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 50) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (100 - 100 / (level + 1)) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "+" + (level * 50) + "%"));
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
