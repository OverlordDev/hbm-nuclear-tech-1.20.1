package com.hbm.port.block.utility;

import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.rbmk.RbmkFuelRodItem;
import com.hbm.port.material.pwr.PwrFuel;
import com.hbm.port.material.pwr.PwrFuelRegistration;
import com.hbm.port.material.pwr.PwrFuels;
import com.hbm.port.material.waste.DepletedFuelItem;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.radiation.RadiationData;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

class UtilityEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    final NonNullList<ItemStack> items;
    final String id;
    final int capacity;
    int stock, signal, timer;
    float reading;
    boolean output, spiders;
    Component name;

    static UtilityEntity create(BlockPos pos, BlockState state) {
        return switch (((UtilityBlock) state.getBlock()).id) {
            case "machine_well" -> new DerrickEntity(pos, state);
            case "heater_electric" -> new HeaterEntity.Electric(pos, state);
            case "heater_oilburner" -> new HeaterEntity.Burner(pos, state);
            default -> new UtilityEntity(pos, state);
        };
    }

    UtilityEntity(BlockPos pos, BlockState state) {
        super(UtilityRegistration.ENTITIES.get(((UtilityBlock) state.getBlock()).id).get(), pos, state);
        UtilityBlock block = (UtilityBlock) state.getBlock();
        items = NonNullList.withSize(block.slots, ItemStack.EMPTY);
        id = block.id;
        capacity = switch (id) {
            case "mass_storage_wood" -> 100;
            case "mass_storage" -> 10_000;
            case "mass_storage_desh" -> 100_000;
            case "mass_storage_alloy" -> 1_000_000;
            default -> 0;
        };
    }

    void tick() {
        if (capacity > 0) {
            int red = stock * 15 / capacity;
            if (signal != red) {
                signal = red;
                setChanged();
            }
            ItemStack input = getItem(0);
            if (getItem(1).isEmpty()) stock = 0;
            else if (!input.isEmpty() && ItemStack.isSameItemSameTags(input, getItem(1)) && stock < capacity) {
                stock += removeItem(0, Math.min(capacity - stock, input.getCount())).getCount();
            }
            if (output) provide(true);
        } else if (id.equals("machine_waste_drum")) cool();
        else if (id.equals("geiger")) {
            timer = (timer + 1) % 10;
            if (timer == 0) {
                reading = radiation();
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
            if (timer % 5 == 0) {
                int[] choices = clicks(reading);
                int click = reading > 0 ? choices[level.random.nextInt(choices.length)] : level.random.nextInt(50) == 0 ? 1 : 0;
                if (click > 0) sound("geiger" + click, 1);
            }
        }
    }

    float radiation() {
        return RadiationData.get(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    }

    static int[] clicks(float r) {
        int[] candidates = new int[3];
        int n = 0;
        if (r < 1) candidates[n++] = 0;
        if (r < 5) candidates[n++] = 0;
        if (r < 10) candidates[n++] = 1;
        for (int i = 2; i <= 5; i++) if (r > (i - 1) * 5 && r < (i + 1) * 5) candidates[n++] = i;
        if (r > 25) candidates[n++] = 6;
        return java.util.Arrays.copyOf(candidates, n);
    }

    void provide(boolean full) {
        ItemStack filter = getItem(1), out = getItem(2);
        if (stock == 0 || filter.isEmpty() || !out.isEmpty() && !ItemStack.isSameItemSameTags(filter, out)) return;
        int count = Math.min(stock, Math.min(full ? filter.getMaxStackSize() : 1, filter.getMaxStackSize() - out.getCount()));
        if (count <= 0) return;
        stock -= count;
        setItem(2, filter.copyWithCount(out.getCount() + count));
    }

    static Item cooled(ItemStack stack) {
        if (stack.getItem() instanceof DepletedFuelItem waste && waste.hot()) {
            String key = ForgeRegistries.ITEMS.getKey(waste).getPath();
            return WasteRegistration.depletedFuel(key.substring(0, key.length() - WasteRegistration.HOT_SUFFIX.length()));
        }
        for (PwrFuel fuel : PwrFuels.ALL) if (stack.is(PwrFuelRegistration.hot(fuel))) return PwrFuelRegistration.depleted(fuel);
        return null;
    }

    private void cool() {
        if (isEmpty()) return;
        int water = 0;
        for (Direction dir : Direction.values()) if (level.getBlockState(worldPosition.relative(dir)).is(Blocks.WATER)) water++;
        if (water == 0) return;
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof RbmkFuelRodItem rod) {
                rod.updateHeat(level, stack, 0.025D);
                rod.provideHeat(level, stack, 20D, 0.025D);
                setChanged();
            } else if (level.random.nextInt(72000 / water) == 0) {
                Item result = cooled(stack);
                if (result != null) setItem(i, new ItemStack(result));
            }
        }
    }

    void sound(String key, float volume) {
        level.playSound(null, worldPosition, UtilityRegistration.AUDIO.get(key).get(), SoundSource.BLOCKS, volume,
                this instanceof SteelCrateItem.Held ? 0.8F : 1F);
    }

    @Override public void startOpen(Player player) {
        if (capacity > 0) sound("storageopen", 0.5F);
        if (id.equals("crate_steel")) {
            sound("crateopen", 1);
            if (spiders) {
                for (int i = 0; i < 3; i++) {
                    CaveSpider spider = new CaveSpider(EntityType.CAVE_SPIDER, level);
                    spider.moveTo(worldPosition.getX() + level.random.nextGaussian() * 2, worldPosition.getY() + 1,
                            worldPosition.getZ() + level.random.nextGaussian() * 2, level.random.nextFloat(), 0);
                    spider.setTarget(player);
                    level.addFreshEntity(spider);
                }
                spiders = false;
                setChanged();
            }
        }
    }

    @Override public void stopOpen(Player player) {
        if (capacity > 0) sound("storageclose", 0.5F);
        if (id.equals("crate_steel")) sound("crateclose", 1);
    }

    @Override public Component getDisplayName() { return name == null ? getBlockState().getBlock().getName() : name; }
    @Override public AbstractContainerMenu createMenu(int index, Inventory inventory, Player player) {
        return new UtilityMenu(index, inventory, this);
    }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public int getContainerSize() { return items.size(); }
    @Override public int getMaxStackSize() { return id.equals("machine_waste_drum") ? 1 : 64; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        items.set(slot, stack);
        if (this instanceof DerrickEntity && slot >= 5 && stack.getItem() instanceof MachineUpgradeItem) sound("upgradeplug", 1);
        setChanged();
    }
    @Override public int[] getSlotsForFace(Direction side) {
        return capacity > 0 ? new int[]{0, 2} : IntStream.range(0, items.size()).toArray();
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (id.equals("machine_waste_drum")) return stack.getItem() instanceof RbmkFuelRodItem || cooled(stack) != null;
        if (this instanceof DerrickEntity) return slot != 2 && slot != 4;
        if (this instanceof HeaterEntity.Burner) return slot != 1;
        return capacity == 0 || slot == 0;
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack) && (capacity == 0 || getItem(1).isEmpty() || ItemStack.isSameItemSameTags(stack, getItem(1)));
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (capacity > 0) return slot == 2;
        if (this instanceof DerrickEntity) return slot == 2 || slot == 4;
        if (this instanceof HeaterEntity.Burner) return slot == 1;
        if (!id.equals("machine_waste_drum")) return true;
        return stack.getItem() instanceof RbmkFuelRodItem ? RbmkFuelRodItem.getCoreHeat(stack) < 50
                && RbmkFuelRodItem.getHullHeat(stack) < 50 : cooled(stack) == null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        if (name != null) tag.putString("CustomName", Component.Serializer.toJson(name));
        if (spiders) tag.putBoolean("spiders", true);
        if (capacity > 0) {
            tag.putInt("stack", stock);
            tag.putInt("redstone", signal);
            tag.putBoolean("output", output);
        }
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        if (tag.contains("CustomName")) name = Component.Serializer.fromJson(tag.getString("CustomName"));
        spiders = tag.getBoolean("spiders");
        stock = Math.max(0, Math.min(capacity, tag.getInt("stack")));
        signal = tag.getInt("redstone");
        output = tag.getBoolean("output");
    }
}
