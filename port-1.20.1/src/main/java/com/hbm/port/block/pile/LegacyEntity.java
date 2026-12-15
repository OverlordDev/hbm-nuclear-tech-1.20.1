package com.hbm.port.block.pile;

import com.hbm.port.block.pile.Channel.Kind;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.radiation.RadiationContamination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class LegacyEntity extends BlockEntity {
    /** Non-528 fuel life ({@code TileEntityPileFuel.maxProgress} with {@code enable528} off). */
    static final int LIFE = 50000, LITHIUM = 30000;

    /** {@code TileEntityPileFuel.maxProgress}: 75000 in 528 mode, 50000 otherwise. */
    public static int life() { return HbmConfig.enable528() ? 75000 : LIFE; }

    /** {@code TileEntityPileBreedingFuel.maxProgress}: 50000 in 528 mode, 30000 otherwise. */
    public static int lithiumLife() { return HbmConfig.enable528() ? 50000 : LITHIUM; }

    final Kind kind;
    int progress, heat, neutrons, lastNeutrons, maxNeutrons = 10;

    LegacyEntity(BlockPos p, BlockState s) {
        super(PileRegistration.LEGACY.get(), p, s);
        kind = ((Channel) s.getBlock()).kind;
        if (kind == Kind.FUEL && (s.getValue(Channel.META) & 8) != 0) progress = life() - 1000;
    }

    public void applyFan() {
        if (kind == Kind.FUEL) {
            heat -= heat * 0.025;
            setChanged();
        }
    }

    void tick() {
        BlockState s = getBlockState();
        int m = s.getValue(Channel.META);
        int flux = neutrons;
        neutrons = 0;
        switch (kind) {
            case SOURCE, PLUTONIUM -> emit(12, kind == Kind.SOURCE ? 1 : 2);
            case DETECTOR -> {
                if ((m & 8) != 0 ? flux >= maxNeutrons : flux < maxNeutrons && lastNeutrons < maxNeutrons) {
                    Channel.toggle(level, worldPosition, s);
                }
            }
            case LITHIUM -> {
                progress += flux;
                if (flux > 0) emit(2, 1);
                if (progress >= lithiumLife()) level.setBlockAndUpdate(worldPosition, Kind.TRITIUM.state(m));
                else if (flux != 0) setChanged();
            }
            case FUEL -> {
                int old = progress;
                heat -= heat * ((m & 4) == 0 ? 0.05 : 0.065);
                int reaction = (int) (flux * (1 - heat / 1000D * 0.5));
                progress += reaction;
                if (reaction > 0) {
                    heat += reaction;
                    emit(12, Math.max(1, reaction / 4));
                }
                if (Mth.clamp(old * 16 / life(), 0, 15) != Mth.clamp(progress * 16 / life(), 0, 15)) {
                    level.updateNeighborsAt(worldPosition, s.getBlock());
                }
                if ((m & 8) != 0) progress = Math.max(progress, life() - 1000);
                else if (progress >= life() - 1000) level.setBlockAndUpdate(worldPosition, Kind.FUEL.state(m | 8));
                Vec3 at = Vec3.atCenterOf(worldPosition);
                if (heat >= 1000) {
                    level.explode(null, at.x, at.y, at.z, 4, true, Level.ExplosionInteraction.BLOCK);
                    Block gas = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "gas_radon_dense"));
                    if (gas != null) level.setBlockAndUpdate(worldPosition, gas.defaultBlockState());
                }
                if (level.random.nextFloat() * 2 <= heat / 1000F) {
                    ((ServerLevel) level).sendParticles(ParticleTypes.SMOKE, at.x - 0.25 + level.random.nextDouble() * 0.5,
                            at.y + 0.5, at.z - 0.25 + level.random.nextDouble() * 0.5, 0, 0, 0.05, 0, 1);
                }
                if (progress >= life()) level.setBlockAndUpdate(worldPosition, Kind.PLUTONIUM.state(m & 7));
                else if (!isRemoved()) setChanged();
            }
            default -> { }
        }
        lastNeutrons = flux;
    }

    private float angle() { return (float) (Math.PI * 2 * level.random.nextDouble()); }
    private void emit(int count, int flux) {
        for (int i = 0; i < count; i++) ray(new Vec3(1, 0, 0).zRot(angle()).yRot(angle()).xRot(angle()), flux);
    }

    void ray(Vec3 vector, double flux) {
        BlockPos p = worldPosition;
        // PileNeutronHandler mutates the origin at each step and exits before block checks on a missing tile.
        for (float i = 1; i <= 5; i += 0.5F) {
            BlockPos q = BlockPos.containing(Vec3.atCenterOf(p).add(vector.scale(i)));
            if (p.equals(q)) continue;
            p = q;
            BlockEntity tile = level.getBlockEntity(p);
            if (tile == null) return;
            BlockState s = tile.getBlockState();
            if (tile instanceof LegacyEntity e) {
                if (e.kind != Kind.SOURCE && e.kind != Kind.PLUTONIUM) {
                    e.neutrons += (int) Math.floor(flux);
                    e.setChanged();
                    if (e.kind != Kind.DETECTOR || (s.getValue(Channel.META) & 8) == 0) return;
                }
            } else {
                ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
                if (id != null && id.getNamespace().equals("hbm")) {
                    String path = id.getPath();
                    if (path.equals("block_boron") || s.is(Kind.ROD.block.get()) && (s.getValue(Channel.META) & 8) == 0) return;
                    if (path.matches("concrete(_smooth|_asbestos|_colored.*)?|brick_concrete")) flux *= 0.25;
                }
            }
            int x = (int) (p.getX()+0.5), y = (int) (p.getY()+0.5), z = (int) (p.getZ()+0.5);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(x,y,z,x,y,z))) {
                RadiationContamination.contaminate(entity, RadiationContamination.ContaminationType.CREATIVE, (float) (flux / 4));
            }
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (kind == Kind.DETECTOR) tag.putInt("maxNeutrons", maxNeutrons);
        if (kind == Kind.FUEL) tag.putInt("heat", heat);
        if (kind == Kind.FUEL || kind == Kind.LITHIUM) {
            tag.putInt("progress", progress);
            tag.putInt("neutrons", neutrons);
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        heat = tag.getInt("heat");
        progress = tag.getInt("progress");
        neutrons = tag.getInt("neutrons");
        lastNeutrons = 0;
        maxNeutrons = tag.contains("maxNeutrons") ? tag.getInt("maxNeutrons") : 10;
    }
}
