package com.hbm.port.machine;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.recipe.BlastFurnaceRecipe;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;

/**
 * Server-side processing state; the multiblock owns its inventory and fluid ports.
 *
 * <p>The two tanks are the single storage source, exactly like {@code tanks[0]} (AIRBLAST,
 * 4,000 mB) and {@code tanks[1]} (FLUE, 1,000 mB) of
 * {@code TileEntityMachineBlastFurnace}; both live at pressure 0. The Forge fluid capability,
 * the internal fluid net and the processing code all read and write these same objects.</p>
 */
public class BlastFurnaceProcess {
    public static final int MAX_FUEL = 1600 * 24;
    public static final int FUEL_PER_OPERATION = 800;
    public static final int MAX_AIR = 4000;
    public static final int MAX_FLUE = 1000;
    private final HbmFluidTank airTank = new HbmFluidTank(HbmFluids.AIRBLAST, MAX_AIR);
    private final HbmFluidTank flueTank = new HbmFluidTank(HbmFluids.FLUE, MAX_FLUE);
    private final HbmFluidTank[] tanks = {airTank, flueTank};
    private int fuel;
    private float progress, speed;
    private boolean working;

    public int fuel() { return fuel; }
    public int air() { return airTank.getFill(); }
    public int flue() { return flueTank.getFill(); }
    public float progress() { return progress; }
    public float speed() { return speed; }
    public boolean working() { return working; }
    public HbmFluidTank airTank() { return airTank; }
    public HbmFluidTank flueTank() { return flueTank; }
    public HbmFluidTank[] tanks() { return tanks; }
    public int fillAir(int amount) { int accepted = Math.min(Math.max(amount, 0), MAX_AIR - airTank.getFill()); airTank.setFill(airTank.getFill() + accepted); return accepted; }
    public int drainFlue(int amount) { int drained = Math.min(Math.max(amount, 0), flueTank.getFill()); flueTank.setFill(flueTank.getFill() - drained); return drained; }

    /** Returns the flue gas overflow so the owner can apply the original release effects. */
    public int tick(Level level, Container inventory, boolean tilted) {
        if (inventory.getContainerSize() < 5) throw new IllegalArgumentException("Blast furnace requires five slots");
        ItemStack fuelStack = inventory.getItem(0);
        int burn = fuelValue(fuelStack);
        if (burn > 0 && burn <= MAX_FUEL - fuel) {
            fuel += burn;
            fuelStack.shrink(1);
            inventory.setChanged();
        }
        SimpleContainer inputs = new SimpleContainer(inventory.getItem(1), inventory.getItem(2));
        BlastFurnaceRecipe recipe = level.getRecipeManager().getRecipeFor(HbmPort.BLAST_RECIPE_TYPE.get(), inputs, level).orElse(null);
        working = false; speed = 0;
        int overflow = 0;
        if (!tilted && recipe != null && fuel >= FUEL_PER_OPERATION && canOutput(inventory, recipe, level)) {
            speed = Math.min(5F, 1F + airTank.getFill() * 8F / MAX_AIR);
            working = true;
            progress += speed / recipe.duration();
            if (progress >= 1F) {
                putOutput(inventory, 3, recipe.getResultItem(level.registryAccess()));
                putOutput(inventory, 4, recipe.byproduct());
                ItemStack slot1 = inventory.getItem(1), slot2 = inventory.getItem(2);
                if (recipe.firstIngredientMatches(slot1) && recipe.secondIngredientMatches(slot2)) {
                    slot1.shrink(recipe.firstInputCount()); slot2.shrink(recipe.secondInputCount());
                } else {
                    slot2.shrink(recipe.firstInputCount()); slot1.shrink(recipe.secondInputCount());
                }
                progress = 0;
                fuel -= FUEL_PER_OPERATION;
                int produced = (int) (8 * (recipe.duration() / speed));
                int total = flueTank.getFill() + produced;
                overflow = Math.max(0, total - MAX_FLUE);
                flueTank.setFill(Math.min(MAX_FLUE, total));
                inventory.setChanged();
            }
        } else progress = 0;
        if (airTank.getFill() > 0) airTank.setFill((int) (airTank.getFill() * 0.95D));
        return overflow;
    }
    public static int fuelValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        // 1.7.10 TileEntityFurnace has a hardcoded 20000 for lava buckets; 1.20 vanilla fuel values do not.
        if (stack.is(Items.LAVA_BUCKET)) return 20000;
        return Math.max(0, ForgeHooks.getBurnTime(stack, RecipeType.SMELTING));
    }
    private static boolean canOutput(Container inventory, BlastFurnaceRecipe recipe, Level level) {
        return canFit(inventory.getItem(3), recipe.getResultItem(level.registryAccess())) && canFit(inventory.getItem(4), recipe.byproduct());
    }
    private static boolean canFit(ItemStack existing, ItemStack result) {
        return result.isEmpty() || existing.isEmpty() && result.getCount() <= result.getMaxStackSize()
                || ItemStack.isSameItemSameTags(existing, result) && existing.getCount() + result.getCount() <= existing.getMaxStackSize();
    }
    private static void putOutput(Container inventory, int slot, ItemStack result) {
        if (result.isEmpty()) return;
        ItemStack current = inventory.getItem(slot);
        if (current.isEmpty()) inventory.setItem(slot, result.copy()); else current.grow(result.getCount());
    }

    /** Original keys {@code fuel}/{@code air}/{@code flue}/{@code progress}; the tanks persist through them. */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("fuel", fuel); tag.putInt("air", airTank.getFill()); tag.putInt("flue", flueTank.getFill()); tag.putFloat("progress", progress);
        return tag;
    }
    public void load(CompoundTag tag) {
        fuel = Math.max(0, Math.min(MAX_FUEL, tag.getInt("fuel")));
        airTank.setFill(Math.max(0, Math.min(MAX_AIR, tag.getInt("air"))));
        flueTank.setFill(Math.max(0, Math.min(MAX_FLUE, tag.getInt("flue"))));
        float saved = tag.getFloat("progress");
        progress = Float.isFinite(saved) ? Math.max(0, Math.min(1, saved)) : 0;
        working = false; speed = 0;
    }
}
