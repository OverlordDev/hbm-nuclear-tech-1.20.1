package com.hbm.port.block.drone;

import com.hbm.port.block.crane.CranePatternMatcher;
import com.hbm.port.block.drone.DroneRegistration.Role;
import com.hbm.port.entity.drone.DroneEntityRegistration;
import com.hbm.port.entity.drone.EntityRequestDrone;
import com.hbm.port.entity.drone.EntityRequestDrone.DroneProgram;
import com.hbm.port.entity.drone.ItemDrone.Kind;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class DockEntity extends DroneNode implements WorldlyContainer, MenuProvider {
    private static final int[] NONE = {}, INPUT = {0,1,2,3,4,5,6,7,8}, OUTPUT = {9,10,11,12,13,14,15,16,17};
    private final NonNullList<ItemStack> items;
    public final CranePatternMatcher matcher = new CranePatternMatcher(9);
    private String name;

    DockEntity(Role role, BlockPos pos, BlockState state) {
        super(role, pos, state);
        items = NonNullList.withSize(role == Role.REQUESTER ? 18 : 9, ItemStack.EMPTY);
    }

    @Override public Component getDisplayName() {
        return name == null || name.isEmpty() ? Component.translatable("container.hbm.drone" + role.title) : Component.literal(name);
    }

    @Override public DroneMenu createMenu(int id, Inventory inv, Player player) { return new DroneMenu(id, inv, role, this); }
    @Override public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 128;
    }
    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int i) { return items.get(i); }
    @Override public ItemStack removeItemNoUpdate(int i) { return ContainerHelper.takeItem(items, i); }
    @Override public ItemStack removeItem(int i, int count) {
        ItemStack result = ContainerHelper.removeItem(items, i, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public void setItem(int i, ItemStack stack) {
        if (stack.getCount() > 64) stack.setCount(64);
        items.set(i, stack);
        setChanged();
    }
    @Override public void clearContent() {
        items.clear();
        java.util.Arrays.fill(matcher.modes(), null);
        setChanged();
    }
    @Override public int[] getSlotsForFace(Direction side) { return role == Role.PROVIDER ? INPUT : role == Role.REQUESTER ? OUTPUT : NONE; }
    @Override public boolean canPlaceItem(int i, ItemStack stack) { return role == Role.PROVIDER; }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, Direction side) { return canPlaceItem(i, stack); }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) { return role == Role.REQUESTER && i >= 9; }

    public record Request(ItemStack pattern, String mode) {
        public boolean matches(ItemStack input) {
            if (input.isEmpty()) return false;
            return switch (mode) {
                case "exact" -> input.is(pattern.getItem()) && input.getDamageValue() == pattern.getDamageValue();
                case "wildcard" -> input.is(pattern.getItem());
                default -> CranePatternMatcher.tagNames(input).contains(mode);
            };
        }
    }

    @Override List<Request> requests() {
        if (role != Role.REQUESTER) return List.of();
        List<Request> requests = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (getItem(i).isEmpty() || matcher.mode(i) == null) continue;
            Request request = new Request(getItem(i).copyWithCount(1), matcher.mode(i));
            if (!request.matches(getItem(i + 9))) requests.add(request);
        }
        return requests;
    }

    @Override List<ItemStack> offers() {
        return role == Role.PROVIDER ? items.stream().filter(s -> !s.isEmpty()).map(ItemStack::copy).toList() : List.of();
    }

    public ItemStack pickup(Request request) {
        if (role == Role.PROVIDER) for (int i = 0; i < 9; i++) {
            if (request.matches(getItem(i))) return removeItem(i, getItem(i).getCount());
        }
        return ItemStack.EMPTY;
    }

    // The drone keeps any remainder. Unloading does not consult the paired filter.
    public void unload(ItemStack cargo) {
        if (role != Role.REQUESTER) return;
        for (int i = 9; i < 18 && !cargo.isEmpty(); i++) {
            ItemStack slot = getItem(i);
            if (slot.is(cargo.getItem()) && slot.getDamageValue() == cargo.getDamageValue()) {
                int count = Math.min(cargo.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(count);
                cargo.shrink(count);
            }
        }
        for (int i = 9; i < 18 && !cargo.isEmpty(); i++) if (getItem(i).isEmpty()) setItem(i, cargo.split(cargo.getCount()));
        setChanged();
    }

    public boolean dock(ItemStack drone, ItemStack cargo) {
        if (role != Role.DOCK || drone.isEmpty()) return false;
        for (int i = 0; i < 9; i++) {
            ItemStack slot = getItem(i);
            if (slot.isEmpty()) setItem(i, drone.split(1));
            else if (slot.is(drone.getItem()) && slot.getDamageValue() == drone.getDamageValue() && slot.getCount() < 64) {
                slot.grow(1);
                drone.shrink(1);
            } else continue;
            if (!cargo.isEmpty() && i + 1 < 9 && getItem(i + 1).isEmpty()) setItem(i + 1, cargo.split(cargo.getCount()));
            setChanged();
            return true;
        }
        return false;
    }

    /**
     * Port of {@code TileEntityDroneDock.updateEntity} + {@code tryEmbark}: every 20 ticks
     * (after the network refresh, from {@link DroneNode#tick}) a dock holding a request drone
     * item plans a route and, only after the route succeeds, consumes one item and launches
     * the programmed request drone. The route legs already end at the provider, requester and
     * dock points, matching the original program construction.
     */
    @Override void onDispatchTick() {
        if (role != Role.DOCK) return;
        boolean hasDrone = false;
        for (int i = 0; i < getContainerSize(); i++) {
            if (getItem(i).is(DroneEntityRegistration.item(Kind.REQUEST))) {
                hasDrone = true;
                break;
            }
        }
        if (!hasDrone) return;
        var route = plan();
        if (route == null) return;
        for (int i = 0; i < getContainerSize(); i++) {
            if (getItem(i).is(DroneEntityRegistration.item(Kind.REQUEST))) {
                removeItem(i, 1);
                break;
            }
        }
        EntityRequestDrone drone = new EntityRequestDrone(level);
        drone.setPos(Vec3.atBottomCenterOf(getPoint()));
        drone.program.addAll(route.pickup());
        drone.program.add(route.request());
        drone.program.addAll(route.unload());
        drone.program.add(DroneProgram.UNLOAD);
        drone.program.addAll(route.dock());
        drone.program.add(DroneProgram.DOCK);
        level.addFreshEntity(drone);
        HbmSounds.play(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                worldPosition.getZ() + 0.5D, "block.storageOpen", 2.0F, 1.0F);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            if (getItem(i).isEmpty()) continue;
            CompoundTag entry = getItem(i).save(new CompoundTag());
            entry.putByte("slot", (byte) i);
            list.add(entry);
        }
        tag.put("items", list);
        if (name != null) tag.putString("name", name);
        if (role == Role.REQUESTER) matcher.writeToNBT(tag);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot >= 0 && slot < items.size()) items.set(slot, ItemStack.of(entry));
        }
        name = tag.getString("name");
        if (role == Role.REQUESTER) matcher.readFromNBT(tag);
    }
}
