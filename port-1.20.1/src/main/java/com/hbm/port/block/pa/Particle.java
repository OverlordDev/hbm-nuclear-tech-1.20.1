package com.hbm.port.block.pa;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class Particle {
    public enum PAState {
        IDLE(0x8080ff), RUNNING(0xffff00), SUCCESS(0x00ff00), PAUSE_UNLOADED(0x808080),
        CRASH_DEFOCUS, CRASH_DERAIL, CRASH_CANNOT_ENTER, CRASH_NOCOOL, CRASH_NOPOWER,
        CRASH_NOCOIL, CRASH_OVERSPEED, CRASH_UNDERSPEED, CRASH_NORECIPE;

        public final int color;
        PAState() { this(0xff0000); }
        PAState(int color) { this.color = color; }
    }

    public static final int maxDefocus = 1000;
    private final PAEntity source;
    public BlockPos pos;
    public Direction dir;
    public int momentum, defocus, distanceTraveled;
    public boolean invalid;
    public final ItemStack input1, input2;

    public Particle(PAEntity source, BlockPos pos, Direction dir, ItemStack first, ItemStack second) {
        this.source = source;
        this.pos = pos;
        this.dir = dir;
        input1 = first;
        input2 = second;
    }

    void crash(PAState state) { invalid = true; source.state = state; }
    void move(BlockPos exit) { pos = exit; source.lastSpeed = momentum; }
    public void addDistance(int distance) { distanceTraveled += distance; }
    public void resetDistance() { distanceTraveled = 0; }
    public void focus(int amount) { defocus = Math.max(0, defocus - amount); }
    public void defocus(int amount) {
        defocus += amount;
        if (defocus > maxDefocus) crash(PAState.CRASH_DEFOCUS);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        tag.putByte("dir", (byte) dir.get3DDataValue());
        tag.putInt("momentum", momentum);
        tag.putInt("defocus", defocus);
        tag.putInt("dist", distanceTraveled);
        tag.put("input1", input1.save(new CompoundTag()));
        tag.put("input2", input2.save(new CompoundTag()));
        return tag;
    }

    static Particle load(PAEntity source, CompoundTag tag) {
        Particle p = new Particle(source, new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")),
                Direction.from3DDataValue(tag.getByte("dir")), ItemStack.of(tag.getCompound("input1")), ItemStack.of(tag.getCompound("input2")));
        p.momentum = tag.getInt("momentum");
        p.defocus = tag.getInt("defocus");
        p.distanceTraveled = tag.getInt("dist");
        return p;
    }

    record Recipe(String first, String second, int momentum, String output1, String output2) {
        private static final Recipe[] DEFAULTS = {
                new Recipe("particle_hydrogen", "particle_copper", 300, "particle_amat", null),
                new Recipe("particle_amat", "particle_amat", 400, "particle_aschrab", null),
                new Recipe("particle_aschrab", "particle_aschrab", 10_000, "particle_dark", null),
                new Recipe("particle_hydrogen", "particle_amat", 2500, "particle_muon", null),
                new Recipe("particle_hydrogen", "particle_lead", 6500, "particle_higgs", null),
                new Recipe("particle_muon", "particle_higgs", 5000, "particle_tachyon", null),
                new Recipe("particle_muon", "particle_dark", 12_500, "particle_strange", null),
                new Recipe("particle_strange", "powder_magic", 12_500, "particle_sparkticle", "dust"),
                // Exp1: proto singularity and degenerate matter collisions; miscitems1 adds digamma.
                new Recipe("particle_copper", "billet_u238", 10_000, "singularity_proto", "nuclear_waste_tiny"),
                new Recipe("particle_sparkticle", "particle_higgs", 70_000, "particle_digamma", null),
                new Recipe("item_expensive_gold_dust", "ingot_schrabidium", 10_000, "item_expensive_degenerate_matter", null),
                new Recipe("minecraft:chicken", "minecraft:chicken", 100, "nugget", "nugget")
        };

        static ItemStack stack(String name) {
            if (name == null) return ItemStack.EMPTY;
            ResourceLocation id = name.contains(":") ? new ResourceLocation(name) : new ResourceLocation("hbm", name);
            return new ItemStack(ForgeRegistries.ITEMS.getValue(id));
        }

        static Recipe match(Particle p) {
            for (Recipe r : DEFAULTS) {
                ItemStack a = stack(r.first), b = stack(r.second);
                if (p.input1.is(a.getItem()) && p.input2.is(b.getItem()) || p.input2.is(a.getItem()) && p.input1.is(b.getItem())) return r;
            }
            return null;
        }
    }
}
