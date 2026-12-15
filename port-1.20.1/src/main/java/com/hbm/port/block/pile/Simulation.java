package com.hbm.port.block.pile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class Simulation {
    final PileEntity owner;
    final Direction.Axis axis;
    final int up, left, right, depth, width, height;
    final List<Bore> fuel = new ArrayList<>(), vents = new ArrayList<>(), controls = new ArrayList<>();
    final List<List<Bore>> groups = List.of(fuel, vents, controls);
    double highestHeat;
    static boolean melting;

    Simulation(PileEntity owner, Direction.Axis axis, int up, int down, int left, int right, int depth) {
        this.owner = owner;
        this.axis = axis;
        this.up = up;
        this.left = left;
        this.right = right;
        this.depth = depth;
        width = left + right + 1;
        height = up + down + 1;
    }

    final class Bore {
        final BlockPos entry;
        final Direction dir;
        final int type, length, index;
        final ItemStack[] rods;
        double heat, incoming, outgoing, control = 1;
        int air;

        Bore(BlockPos p, Direction d) {
            entry = p.immutable();
            dir = d;
            type = d.getAxis().isVertical() ? 2 : d.getAxis() == axis ? 0 : 1;
            length = type == 2 ? height : type == 0 ? depth : width;
            rods = new ItemStack[length];
            Arrays.fill(rods, ItemStack.EMPTY);
            // The original rotates the channel's own direction about UP, including vertical controls.
            Direction r = d.getAxis().isVertical() ? d : d.getClockWise();
            BlockPos delta = p.subtract(owner.getBlockPos());
            index = left + delta.getX() * r.getStepX() + delta.getZ() * r.getStepZ();
        }

        void push(ItemStack stack) {
            for (int i = 0; i < length && !stack.isEmpty(); i++) {
                ItemStack old = rods[i];
                rods[i] = stack;
                stack = old;
            }
            drop(stack);
            owner.setChanged();
        }

        void drop(ItemStack stack) {
            if (stack.isEmpty()) return;
            stack.removeTagKey("depletion");
            Vec3 at = Vec3.atCenterOf(entry.relative(dir, length));
            Level l = owner.getLevel();
            l.addFreshEntity(new ItemEntity(l, at.x, at.y, at.z, stack));
        }

        void eject() {
            for (ItemStack stack : rods) drop(stack);
            Arrays.fill(rods, ItemStack.EMPTY);
        }

        void react() {
            outgoing = 0;
            for (int i = 0; i < length; i++) {
                if (rods[i].getItem() instanceof Rod.RodItem item) {
                    double n = item.rod.output(incoming / length);
                    heat += item.rod.heat * n;
                    outgoing += n;
                    rods[i] = item.rod.react(rods[i], n);
                }
            }
            incoming = 0;
        }

        void save(CompoundTag n, String k) {
            n.putInt(k + "_x", entry.getX());
            n.putInt(k + "_y", entry.getY());
            n.putInt(k + "_z", entry.getZ());
            n.putByte(k + "_d", (byte) dir.ordinal());
            if (type == 0) {
                ListTag list = new ListTag();
                for (int i = 0; i < length; i++) if (!rods[i].isEmpty()) {
                    CompoundTag t = rods[i].save(new CompoundTag());
                    t.putByte("slot", (byte) i);
                    list.add(t);
                }
                n.put(k + "items", list);
                n.putDouble(k + "heat", heat);
                n.putDouble(k + "neutrons", incoming);
            } else if (type == 1) n.putInt(k + "air", air);
            else n.putDouble(k + "control", control);
        }

        Bore(CompoundTag n, String k) {
            this(new BlockPos(n.getInt(k + "_x"), n.getInt(k + "_y"), n.getInt(k + "_z")), Direction.from3DDataValue(n.getByte(k + "_d")));
            ListTag list = n.getList(k + "items", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompound(i);
                int slot = t.getByte("slot");
                if (slot >= 0 && slot < length) rods[slot] = ItemStack.of(t);
            }
            heat = n.getDouble(k + "heat");
            incoming = n.getDouble(k + "neutrons");
            air = n.getInt(k + "air");
            if (type == 2) control = n.getDouble(k + "control");
        }
    }

    Simulation(PileEntity owner, CompoundTag n) {
        this(owner, n.getInt("orientation") == 0 ? Direction.Axis.Z : Direction.Axis.X, n.getInt("up"),
                n.getInt("height") - n.getInt("up") - 1, n.getInt("left"), n.getInt("right"), n.getInt("depth"));
        for (int g = 0; g < groups.size(); g++) {
            String prefix = "fvc".substring(g, g + 1);
            for (int i = 0; i < n.getByte(prefix + "c"); i++) groups.get(g).add(new Bore(n, prefix + i));
        }
    }

    void save(CompoundTag n) {
        n.putInt("height", height);
        n.putInt("width", width);
        n.putInt("depth", depth);
        n.putInt("up", up);
        n.putInt("left", left);
        n.putInt("right", right);
        n.putInt("orientation", axis == Direction.Axis.Z ? 0 : 1);
        for (int g = 0; g < groups.size(); g++) {
            String prefix = "fvc".substring(g, g + 1);
            List<Bore> group = groups.get(g);
            n.putByte(prefix + "c", (byte) group.size());
            for (int i = 0; i < group.size(); i++) group.get(i).save(n, prefix + i);
        }
    }

    Bore find(int type, BlockPos p) {
        for (Bore b : groups.get(type)) if (p.equals(b.entry)) return b;
        return null;
    }

    boolean drill(BlockPos p, Direction d, Player player) {
        Level l = owner.getLevel();
        Bore bore = new Bore(p, d);
        List<Bore> list = groups.get(bore.type);
        Bore existing = find(bore.type, p);
        boolean remove = existing != null && existing.dir == d;
        if (remove) {
            existing.eject();
            list.remove(existing);
        } else {
            for (int i = 0; i < bore.length; i++) {
                BlockState s = l.getBlockState(p.relative(d, i));
                if (!s.is(PileRegistration.PILE.get())) return PileBrick.error(player, "Foreign block in reactor", false);
                int role = s.getValue(PileBlock.ROLE);
                if (role != 0) return PileBrick.error(player, switch (role) {
                    case 8 -> "Cannot drill along edge";
                    case 1 -> "Cannot intersect core";
                    case 2 -> "Cannot intersect channel";
                    default -> "Cannot intersect channel IO";
                }, false);
            }
            list.add(bore);
        }
        for (int i = 0; i < bore.length; i++) {
            int role = i == 0 ? 3 + bore.type * 2 : i == bore.length - 1 ? Math.min(7, 4 + bore.type * 2) : 2;
            l.setBlockAndUpdate(p.relative(d, i), PileBlock.state(remove ? 0 : role));
        }
        l.playSound(null, p, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1, remove ? 0.75F : 1.25F);
        owner.setChanged();
        return true;
    }

    void ejectAll() { fuel.forEach(Bore::eject); }

    void tick() {
        if (fuel.isEmpty() && vents.isEmpty()) return;
        double[] output = new double[width], control = new double[width];
        boolean[] occupied = new boolean[width], controlled = new boolean[width];
        for (Bore b : fuel) {
            b.react();
            if (b.index >= 0 && b.index < width) {
                occupied[b.index] = true;
                output[b.index] += b.outgoing;
            }
        }
        for (Bore b : controls) if (!occupied[b.index]) {
            controlled[b.index] = true;
            control[b.index] += b.control;
        }
        for (Bore b : fuel) {
            if (b.index < 0 || b.index >= width) continue;
            b.incoming = output[b.index];
            if (b.index == 0 || b.index == width - 1) continue;
            for (int sign = -1; sign <= 1; sign += 2) {
                double mult = 1;
                for (int i = b.index + sign; i > 0 && i < width - 1; i += sign) {
                    if (controlled[i]) mult *= depth < 4 ? 0 : Mth.clamp(control[i] / (depth - 1), 0, 0.5);
                    b.incoming += output[i] * mult;
                }
            }
        }
        for (Bore vent : vents) if (vent.air > 0) {
            double fraction = vent.air / 1000D;
            for (Bore b : fuel) if (Math.abs(b.entry.getY() - vent.entry.getY()) <= 1) b.heat *= 1 - fraction * 0.05;
            vent.air -= (int) Math.ceil(fraction * 5);
        }
        highestHeat = 0;
        for (Bore b : fuel) {
            b.heat = Math.max(20, b.heat * 0.999);
            highestHeat = Math.max(highestHeat, b.heat);
        }
        owner.setChanged();
        if (highestHeat > 800) meltdown();
    }

    private void meltdown() {
        Level l = owner.getLevel();
        double x = 0, z = 0;
        for (Bore b : fuel) {
            x += b.entry.getX() + 0.5 + b.dir.getStepX() * (b.length - 1) / 2D;
            z += b.entry.getZ() + 0.5 + b.dir.getStepZ() * (b.length - 1) / 2D;
        }
        l.setBlockAndUpdate(owner.getBlockPos(), PileRegistration.BRICK.get().defaultBlockState());
        melting = true;
        try {
            l.explode(null, x / fuel.size(), owner.getBlockPos().getY() + up, z / fuel.size(), 15, true, Level.ExplosionInteraction.BLOCK);
        } finally {
            melting = false;
        }
    }
}
