package com.hbm.port.block.crate;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code TileEntityCrateTungsten}. Laser energy heats the crate for 5 ticks (hot block state,
 * hot GUI texture, flame/smoke particles) and smelts every smeltable slot in place while preserving
 * stack size. {@code billet_polonium} turns into {@code billet_yharonite} above 10,000,000 energy.
 * Automation may only extract items that have no smelting recipe (and never polonium or while locked).
 */
final class TungstenCrateEntity extends CrateEntity implements LaserEnergyTarget {
    private int heatTimer;
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return index == 0 && isHot() ? 1 : 0;
        }

        @Override public void set(int index, int value) { }

        @Override public int getCount() {
            return 1;
        }
    };

    TungstenCrateEntity(BlockPos pos, BlockState state) {
        super(Crate2Registration.TUNGSTEN_ENTITY.get(), pos, state);
    }

    ContainerData data() {
        return data;
    }

    boolean isHot() {
        BlockState state = getBlockState();
        return state.hasProperty(TungstenCrateBlock.HOT) && state.getValue(TungstenCrateBlock.HOT);
    }

    @Override
    Component defaultTitle() {
        return Component.translatable("container.hbm.crateTungsten");
    }

    /** {@code TileEntityCrateTungsten.addEnergy}, without the unused world/direction arguments. */
    public void addEnergy(long energy) {
        heatTimer = 5;
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = getItem(i);
            if (stack.isEmpty()) continue;
            ItemStack result = smeltingResult(stack);
            if (isItem(stack, "billet_polonium") && energy > 10_000_000L) result = stack("billet_yharonite");
            // The original also repaired a damaged crucible above 10,000,000; item damage and the
            // crucible weapon are not part of the port.
            int size = stack.getCount();
            if (result != null && !result.isEmpty() && result.getCount() * size <= result.getMaxStackSize()) {
                ItemStack out = result.copy();
                out.setCount(out.getCount() * size);
                setItem(i, out);
            }
        }
        setChanged();
    }

    @Override
    public void addEnergy(Level level, BlockPos pos, long energy, Direction dir) {
        addEnergy(energy);
    }

    @Nullable
    private ItemStack smeltingResult(ItemStack stack) {
        if (level == null) return null;
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack.copyWithCount(1)), level)
                .map(recipe -> recipe.getResultItem(level.registryAccess())).orElse(null);
    }

    private static boolean isItem(ItemStack stack, String id) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getNamespace().equals("hbm") && key.getPath().equals(id);
    }

    private static ItemStack stack(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    void serverTick() {
        if (heatTimer > 0) heatTimer--;
        boolean hot = heatTimer > 0;
        BlockState state = getBlockState();
        if (state.getBlock() instanceof TungstenCrateBlock && state.getValue(TungstenCrateBlock.HOT) != hot) {
            level.setBlock(worldPosition, state.setValue(TungstenCrateBlock.HOT, hot), 3);
        }
    }

    void clientParticles() {
        if (level == null) return;
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof TungstenCrateBlock) || !state.getValue(TungstenCrateBlock.HOT)) return;
        double x = worldPosition.getX();
        double y = worldPosition.getY();
        double z = worldPosition.getZ();
        emit(x + level.random.nextDouble(), y + 1.1D, z + level.random.nextDouble());
        emit(x - 0.1D, y + level.random.nextDouble(), z + level.random.nextDouble());
        emit(x + 1.1D, y + level.random.nextDouble(), z + level.random.nextDouble());
        emit(x + level.random.nextDouble(), y + level.random.nextDouble(), z - 0.1D);
        emit(x + level.random.nextDouble(), y + level.random.nextDouble(), z + 1.1D);
    }

    private void emit(double px, double py, double pz) {
        level.addParticle(ParticleTypes.FLAME, px, py, pz, 0.0D, 0.0D, 0.0D);
        level.addParticle(ParticleTypes.SMOKE, px, py, pz, 0.0D, 0.0D, 0.0D);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
        if (locked() || isItem(stack, "billet_polonium")) return false;
        ItemStack result = smeltingResult(stack);
        return result == null || result.isEmpty();
    }
}
