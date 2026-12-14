package com.hbm.port.machine.press;

import com.hbm.port.sound.HbmSounds;

import com.hbm.port.item.ItemStamp;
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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of TileEntityMachinePress. Slots: 0 fuel, 1 stamp, 2 input, 3 output, 4..12 storage.
 * An adjacent burner press preheater quadruples acceleration.
 */
public class PressEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int MAX_SPEED = 400;
    public static final int PROGRESS_AT_MAX = 25;
    public static final int MAX_PRESS = 200;

    private final NonNullList<ItemStack> items = NonNullList.withSize(13, ItemStack.EMPTY);
    public int speed;
    public int burnTime;
    public int press;
    public double renderPress;
    public double lastPress;
    private int syncPress;
    private int turnProgress;
    boolean isRetracting;
    private int delay;
    private CompoundTag lastSync;
    private int syncTimer;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) { case 0 -> speed; case 1 -> burnTime; case 2 -> press; default -> 0; };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 3; }
    };

    public PressEntity(BlockPos pos, BlockState state) { super(PressRegistration.PRESS_ENTITY.get(), pos, state); }

    public static void tick(Level level, BlockPos pos, BlockState state, PressEntity press) {
        if (level.isClientSide) press.clientTick(); else press.serverTick(level);
    }

    private void serverTick(Level level) {
        int oldSpeed = speed, oldBurnTime = burnTime, oldPress = press;
        boolean canProcess = canProcess();
        if ((canProcess || isRetracting) && burnTime >= 200) {
            int acceleration = 1;
            for (Direction direction : Direction.values()) {
                if (level.getBlockState(worldPosition.relative(direction)).is(com.hbm.port.block.machines3.Machines3Registration.PREHEATER.get())) {
                    acceleration = 4;
                    break;
                }
            }
            speed += acceleration;
            if (speed > MAX_SPEED) speed = MAX_SPEED;
        } else if (speed > 0) {
            speed -= 1;
        }

        if (delay <= 0) {
            int stampSpeed = speed * PROGRESS_AT_MAX / MAX_SPEED;
            if (isRetracting) {
                press -= stampSpeed;
                if (press <= 0) {
                    isRetracting = false;
                    delay = 5;
                }
            } else if (canProcess) {
                press += stampSpeed;
                if (press >= MAX_PRESS) {
                    HbmSounds.play(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), "block.pressOperate", 1.5F, 1F);
                    completeOperation();
                }
            } else if (press > 0) {
                isRetracting = true;
            }
        } else {
            delay--;
        }

        ItemStack fuel = items.get(0);
        int fuelValue = fuel.isEmpty() ? 0 : ForgeHooks.getBurnTime(fuel, RecipeType.SMELTING);
        if (!fuel.isEmpty() && burnTime < 200 && fuelValue > 0) {
            burnTime += fuelValue;
            ItemStack container = fuel.getCraftingRemainingItem();
            if (fuel.getCount() == 1 && !container.isEmpty()) {
                items.set(0, container.copy());
            } else {
                fuel.shrink(1);
                if (fuel.isEmpty()) items.set(0, ItemStack.EMPTY);
            }
            setChanged();
        }

        if (oldSpeed != speed || oldBurnTime != burnTime || oldPress != press) setChanged();
        sendSync(level);
    }

    private void completeOperation() {
        ItemStack output = PressRecipes.getOutput(items.get(2), items.get(1));
        if (output.isEmpty()) {
            isRetracting = true;
            delay = 5;
            return;
        }
        ItemStack outputSlot = items.get(3);
        if (outputSlot.isEmpty()) items.set(3, output.copy()); else outputSlot.grow(output.getCount());
        ItemStack input = items.get(2);
        input.shrink(1);
        if (input.isEmpty()) items.set(2, ItemStack.EMPTY);

        ItemStack stamp = items.get(1);
        if (stamp.getMaxDamage() != 0) {
            stamp.setDamageValue(stamp.getDamageValue() + 1);
            if (stamp.getDamageValue() >= stamp.getMaxDamage()) items.set(1, ItemStack.EMPTY);
        }

        isRetracting = true;
        delay = 5;
        if (burnTime >= 200) burnTime -= 200; // only subtract fuel if the operation actually succeeded
        setChanged();
    }

    private void clientTick() {
        lastPress = renderPress;
        if (turnProgress > 0) {
            renderPress = renderPress + (syncPress - renderPress) / (double) turnProgress;
            --turnProgress;
        } else {
            renderPress = syncPress;
        }
    }

    private void sendSync(Level level) {
        syncTimer++;
        CompoundTag tag = makeSyncTag();
        if (!tag.equals(lastSync) || syncTimer >= 20) {
            lastSync = tag;
            syncTimer = 0;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    private CompoundTag makeSyncTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("speed", speed);
        tag.putInt("burnTime", burnTime);
        tag.putInt("press", press);
        return tag;
    }

    private void applySync(CompoundTag tag) {
        speed = tag.getInt("speed");
        burnTime = tag.getInt("burnTime");
        syncPress = tag.getInt("press");
        turnProgress = 2;
    }

    public boolean canProcess() {
        if (burnTime < 200) return false;
        if (items.get(1).isEmpty() || items.get(2).isEmpty()) return false;
        ItemStack output = PressRecipes.getOutput(items.get(2), items.get(1));
        if (output.isEmpty()) return false;
        if (items.get(3).isEmpty()) return true;
        ItemStack out = items.get(3);
        return out.getCount() + output.getCount() <= out.getMaxStackSize()
                && out.getItem() == output.getItem() && out.getDamageValue() == output.getDamageValue();
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 144D;
    }

    @Override public void clearContent() { items.clear(); setChanged(); }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.getItem() instanceof ItemStamp) return slot == 1;
        if (slot == 0) return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0;
        return slot == 2;
    }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 3; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.press"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new PressMenu(id, inventory, this, data); }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        press = tag.getInt("press");
        burnTime = tag.getInt("burnTime");
        speed = tag.getInt("speed");
        isRetracting = tag.getBoolean("ret");
        if (level != null && level.isClientSide) {
            syncPress = press;
            turnProgress = 2;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("press", press);
        tag.putInt("burnTime", burnTime);
        tag.putInt("speed", speed);
        tag.putBoolean("ret", isRetracting);
    }

    @Override public CompoundTag getUpdateTag() { return makeSyncTag(); }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) applySync(tag);
    }

    @Override public void handleUpdateTag(CompoundTag tag) { applySync(tag); }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 3, worldPosition.getZ() + 1);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate();
    }
}
