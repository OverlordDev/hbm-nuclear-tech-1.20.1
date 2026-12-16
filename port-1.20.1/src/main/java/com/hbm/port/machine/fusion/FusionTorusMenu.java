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
 * Port of {@code ContainerFusionTorus}: the battery slot at (8, 82), the blueprint slot at
 * (71, 81), the output slot at (130, 36) and the original player inventory at (35, 162) and
 * (35, 220).
 *
 * <p>The original selects the recipe through the recipe selector with a blueprint in slot 1.
 * Blueprints are not ported, so the two menu buttons cycle the ten default recipes instead; the
 * selector button of the screen calls them. Slot 0 stays inert because {@code IBatteryItem} is not
 * ported.</p>
 */
public class FusionTorusMenu extends AbstractContainerMenu {
    public static final int BUTTON_NEXT_RECIPE = 0;
    public static final int BUTTON_PREVIOUS_RECIPE = 1;

    private final Container container;
    private final ContainerData data;

    public FusionTorusMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FusionTorusEntity.INVENTORY_SIZE), new SimpleContainerData(FusionData.TORUS_COUNT));
    }

    public FusionTorusMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(FusionRegistration.FUSION_TORUS_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, FusionTorusEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, FusionData.TORUS_COUNT);

        this.addSlot(new Slot(container, FusionTorusEntity.SLOT_BATTERY, 8, 82) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        this.addSlot(new Slot(container, FusionTorusEntity.SLOT_BLUEPRINT, 71, 81) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        this.addSlot(new Slot(container, FusionTorusEntity.SLOT_OUTPUT, 130, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 35 + col * 18, 162 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 35 + col * 18, 220));
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container instanceof FusionTorusEntity torus ? torus.stillValid(player) : this.container.stillValid(player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof FusionTorusEntity torus) || !torus.stillValid(player)) return false;
        int count = FusionRecipes.ALL.size();
        int current = FusionRecipes.indexOf(torus.recipe);
        if (id == BUTTON_NEXT_RECIPE) torus.setRecipe(FusionRecipes.nameAt((current + 1) % count));
        else if (id == BUTTON_PREVIOUS_RECIPE) torus.setRecipe(FusionRecipes.nameAt((current - 1 + count) % count));
        else return false;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index <= FusionTorusEntity.SLOT_OUTPUT) {
            if (!this.moveItemStackTo(stack, FusionTorusEntity.SLOT_OUTPUT + 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    public long power() { return FusionData.readLong(this.data, FusionData.POWER); }
    public long klystronEnergy() { return FusionData.readLong(this.data, FusionData.KLYSTRON_ENERGY); }
    public long plasmaEnergy() { return FusionData.readLong(this.data, FusionData.PLASMA_ENERGY); }
    public double fuelConsumption() { return FusionData.readDouble(this.data, FusionData.FUEL_CONSUMPTION); }
    public float temperature() { return this.data.get(FusionData.TEMPERATURE) / 100F; }
    public double progress() { return FusionData.readDouble(this.data, FusionData.PROGRESS); }
    public double bonus() { return FusionData.readDouble(this.data, FusionData.BONUS); }
    public int recipeIndex() { return this.data.get(FusionData.RECIPE) - 1; }
    public boolean didProcess() { return this.data.get(FusionData.DID_PROCESS) != 0; }
    public int connections() { return this.data.get(FusionData.CONNECTIONS); }
    public int tankFill(int tank) { return FusionData.readInt2(this.data, FusionData.TANK0_FILL + tank * 3); }
    public int tankType(int tank) { return this.data.get(FusionData.TANK0_TYPE + tank * 3); }
    public int coolantFill(int tank) { return FusionData.readInt2(this.data, FusionData.COOLANT0_FILL + tank * 2); }
    public long maxPower() { return FusionTorusEntity.MAX_POWER; }
    public int tankCapacity() { return FusionTorusEntity.TANK_CAPACITY; }
}
