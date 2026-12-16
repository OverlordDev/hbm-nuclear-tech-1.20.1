package com.hbm.port.machine.welder;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineArcWelder}. The eight machine slots
 * keep the original coordinates: inputs (17/35/53, 36), output (107, 36), battery (152, 72),
 * fluid identifier (17, 63) and the two upgrades (89/107, 63). The player inventory uses the
 * original 176 x 204 layout at (8, 122) and (8, 180).
 *
 * <p>The output uses {@code SlotCraftingOutput}, so it refuses manual placement; the battery and
 * identifier are plain slots; the two upgrade slots only accept {@link MachineUpgradeItem}, like
 * {@code SlotUpgrade}. 1.20 syncs {@link ContainerData} as shorts, so all longs are split into
 * 15-bit words with {@link ShortSync}.</p>
 */
public class ArcWelderMenu extends AbstractContainerMenu {
    /** The eight machine slots of the original container. */
    public static final int MACHINE_SLOTS = ArcWelderEntity.INVENTORY_SIZE;

    private final Container container;
    private final ContainerData data;

    public ArcWelderMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ArcWelderEntity.INVENTORY_SIZE),
                new SimpleContainerData(ArcWelderEntity.DATA_COUNT), null);
    }

    public ArcWelderMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(ArcWelderEntity.INVENTORY_SIZE),
                new SimpleContainerData(ArcWelderEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public ArcWelderMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private ArcWelderMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(WelderRegistration.MACHINE_ARC_WELDER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof ArcWelderEntity welder) target = welder;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, ArcWelderEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ArcWelderEntity.DATA_COUNT);

        addSlot(new Slot(target, ArcWelderEntity.SLOT_INPUT_1, 17, 36));
        addSlot(new Slot(target, ArcWelderEntity.SLOT_INPUT_2, 35, 36));
        addSlot(new Slot(target, ArcWelderEntity.SLOT_INPUT_3, 53, 36));
        addSlot(new Slot(target, ArcWelderEntity.SLOT_OUTPUT, 107, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, ArcWelderEntity.SLOT_BATTERY, 152, 72));
        addSlot(new Slot(target, ArcWelderEntity.SLOT_FLUID_ID, 17, 63));
        addSlot(upgradeSlot(target, ArcWelderEntity.SLOT_UPGRADE_SPEED, 89, 63));
        addSlot(upgradeSlot(target, ArcWelderEntity.SLOT_UPGRADE_POWER, 107, 63));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    /** {@code SlotUpgrade}: accepts machine upgrades only. */
    private static Slot upgradeSlot(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        };
    }

    public long power() { return ShortSync.join(this.data.get(ArcWelderEntity.DATA_POWER_LOW), this.data.get(ArcWelderEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return ShortSync.join(this.data.get(ArcWelderEntity.DATA_MAX_POWER_LOW), this.data.get(ArcWelderEntity.DATA_MAX_POWER_HIGH)); }
    public long consumption() { return ShortSync.join(this.data.get(ArcWelderEntity.DATA_CONSUMPTION_LOW), this.data.get(ArcWelderEntity.DATA_CONSUMPTION_HIGH)); }
    public int progress() { return this.data.get(ArcWelderEntity.DATA_PROGRESS); }
    public int processTime() { return Math.max(1, this.data.get(ArcWelderEntity.DATA_PROCESS_TIME)); }
    public int tankFill() { return this.data.get(ArcWelderEntity.DATA_TANK_FILL); }
    public int tankCapacity() { return ArcWelderEntity.TANK_CAPACITY; }
    public int tankTypeId() { return this.data.get(ArcWelderEntity.DATA_TANK_TYPE); }
    /** Synced {@code GuiInfoContainer.getUpgradeInfo} lines for the (78, 67) info panel. */
    public List<String> upgradeInfoLines() {
        UpgradeType[] types = UpgradeType.values();
        int[] levels = new int[types.length];
        for (int i = 0; i < types.length; i++) levels[i] = this.data.get(ArcWelderEntity.DATA_UPGRADE_BASE + i);
        return IUpgradeInfoProvider.getUpgradeInfo(levels);
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ArcWelderEntity welder ? welder.stillValid(player) : this.container.stillValid(player);
    }

    /**
     * {@code transferStackInSlot}: machine slots out; upgrades into 6..7, fluid identifiers into 5,
     * everything else into the three input slots. The original also routed {@code IBatteryItem}
     * into slot 4; that API is not ported, so no item takes the battery route.
     */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, ArcWelderEntity.SLOT_UPGRADE_SPEED, ArcWelderEntity.SLOT_UPGRADE_POWER + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, ArcWelderEntity.SLOT_FLUID_ID, ArcWelderEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, ArcWelderEntity.SLOT_INPUT_1, ArcWelderEntity.SLOT_INPUT_3 + 1, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
