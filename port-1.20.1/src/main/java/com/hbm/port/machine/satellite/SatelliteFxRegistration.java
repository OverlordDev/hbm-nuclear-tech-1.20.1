package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the satellite effect entities. Called from
 * {@link SatelliteRegistration#register(IEventBus)}, so {@code HbmPort} stays untouched.
 *
 * <p>The registry ids are the original {@code EntityMappings} names: {@code entity_laser_blast}
 * for {@code EntityDeathBlast} and {@code entity_miner_lander} for {@code EntitySatellitePod},
 * both with the original 1,000 block tracking range (64 chunks in 1.20.1). The precision laser
 * needs no entity of its own: the 1.7.10 {@code EntityOrbitalLaser} exploded in its constructor,
 * so the port calls the same explosion directly.</p>
 */
public final class SatelliteFxRegistration {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code EntityDeathBlast} / {@code entity_laser_blast}. */
    public static final RegistryObject<EntityType<SatelliteDeathBlastEntity>> DEATH_BLAST = ENTITY_TYPES.register(
            "entity_laser_blast", () -> EntityType.Builder.<SatelliteDeathBlastEntity>of(
                            SatelliteDeathBlastEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("entity_laser_blast"));

    /** {@code EntitySatellitePod} / {@code entity_miner_lander}. */
    public static final RegistryObject<EntityType<SatelliteCargoPodEntity>> CARGO_POD = ENTITY_TYPES.register(
            "entity_miner_lander", () -> EntityType.Builder.<SatelliteCargoPodEntity>of(
                            SatelliteCargoPodEntity::new, MobCategory.MISC)
                    .sized(0.95F, 5.25F)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("entity_miner_lander"));

    private static boolean registered;

    private SatelliteFxRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ENTITY_TYPES.register(modBus);
    }
}
