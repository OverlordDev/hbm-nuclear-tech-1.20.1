package com.hbm.port.machine.fusion;
import com.hbm.port.api.energy.BatterySlots;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerMachinePlasmaForge}: the battery slot at (152, 82), the blueprint slot at
 * (35, 81), the booster at (98, 116), the 4 x 3 input grid at (8, 18), the take-only output at
 * (116, 36) and the original player inventory at (8, 162) for the 176 x 244
 * {@code gui_fusion_plasmaforge.png}.
 *
 * <p>The battery and blueprint slots are inert ports, like the stage 1 klystron battery slot:
 * {@code IBatteryItem} and the blueprint item are not part of the port, so the forge buffer is fed
 * from the energy network and every ported recipe is always selectable.</p>
 */
public class FusionPlasmaForgeMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public FusionPlasmaForgeMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FusionPlasmaForgeEntity.INVENTORY_SIZE), new SimpleContainerData(Fusion2Data.FORGE_COUNT));
    }

    public FusionPlasmaForgeMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(FusionStage2Registration.FUSION_PLASMA_FORGE_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, FusionPlasmaForgeEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, Fusion2Data.FORGE_COUNT);

        this.addSlot(new Slot(container, FusionPlasmaForgeEntity.SLOT_BATTERY, 152, 82) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        this.addSlot(new Slot(container, FusionPlasmaForgeEntity.SLOT_BLUEPRINT, 35, 81) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        this.addSlot(new Slot(container, FusionPlasmaForgeEntity.SLOT_BOOSTER, 98, 116) {
            @Override public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(FusionPlasmaForgeEntity.SLOT_BOOSTER, stack);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {
                int slot = FusionPlasmaForgeEntity.SLOT_INPUT_FIRST + col + row * 4;
                this.addSlot(new Slot(container, slot, 8 + col * 18, 18 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return container.canPlaceItem(this.getContainerSlot(), stack);
                    }
                });
            }
        }

        this.addSlot(new Slot(container, FusionPlasmaForgeEntity.SLOT_OUTPUT, 116, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 162 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 220));
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container instanceof FusionPlasmaForgeEntity forge ? forge.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code ContainerMachinePlasmaForge.transferStackInSlot}: booster first, then the inputs. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < FusionPlasmaForgeEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, FusionPlasmaForgeEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (FusionForgeRecipes.boosterFor(stack) != null) {
            if (!this.moveItemStackTo(stack, FusionPlasmaForgeEntity.SLOT_BOOSTER, FusionPlasmaForgeEntity.SLOT_BOOSTER + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, FusionPlasmaForgeEntity.SLOT_INPUT_FIRST,
                FusionPlasmaForgeEntity.SLOT_INPUT_FIRST + FusionPlasmaForgeEntity.INPUT_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public long power() { return FusionData.readLong(this.data, Fusion2Data.PF_POWER); }
    public long maxPower() { return Math.max(FusionData.readLong(this.data, Fusion2Data.PF_MAX_POWER), FusionPlasmaForgeEntity.MIN_MAX_POWER); }
    public long plasma() { return FusionData.readLong(this.data, Fusion2Data.PF_PLASMA); }
    public double progress() { return FusionData.readDouble(this.data, Fusion2Data.PF_PROGRESS); }
    public int recipeIndex() { return this.data.get(Fusion2Data.PF_RECIPE); }
    public boolean didProcess() { return this.data.get(Fusion2Data.PF_DID_PROCESS) != 0; }
    public boolean connected() { return this.data.get(Fusion2Data.PF_CONNECTED) != 0; }
    public int booster() { return FusionData.readInt2(this.data, Fusion2Data.PF_BOOSTER); }
    public int maxBooster() { return FusionData.readInt2(this.data, Fusion2Data.PF_MAX_BOOSTER); }
    public int tankFill() { return FusionData.readInt2(this.data, Fusion2Data.PF_TANK_FILL); }
    public int tankType() { return this.data.get(Fusion2Data.PF_TANK_TYPE); }
    public net.minecraft.core.BlockPos pos() { return net.minecraft.core.BlockPos.of(FusionData.readLong(this.data, Fusion2Data.PF_POS)); }
}
