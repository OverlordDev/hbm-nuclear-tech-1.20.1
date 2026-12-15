package com.hbm.port.block.bombs2;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Bombs2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Block> EMP_BOMB = block("emp_bomb", () -> new BombFloat(true));
    public static final RegistryObject<Block> FLOAT_BOMB = block("float_bomb", () -> new BombFloat(false));
    public static final RegistryObject<Block> FISSURE_BOMB = block("fissure_bomb", BlockFissureBomb::new);
    public static final RegistryObject<Block> FLAME_WAR = block("flame_war", BombFlameWar::new);
    public static final RegistryObject<Block> CRASHED_BOMB = block("crashed_bomb", BlockCrashedBomb::new);
    public static final RegistryObject<Block> DET_MINER = block("det_miner", () -> new ExplosiveCharge(false));
    public static final RegistryObject<Block> DET_NUKE = block("det_nuke", () -> new ExplosiveCharge(true));
    public static final RegistryObject<Block> FIREWORKS = block("fireworks", BlockFireworks::new);
    static final RegistryObject<BlockEntityType<DudEntity>> DUD = TILES.register("tileentity_crashed_balefire",
            () -> BlockEntityType.Builder.of(DudEntity::new, CRASHED_BOMB.get()).build(null));
    static final RegistryObject<BlockEntityType<FireworksBattery>> BATTERY = TILES.register("tileentity_firework_box",
            () -> BlockEntityType.Builder.of(FireworksBattery::new, FIREWORKS.get()).build(null));
    static final RegistryObject<EntityType<BombEffect>> WAVE = ENTITIES.register("entity_emp_blast", () -> EntityType.Builder
            .<BombEffect>of(BombEffect::new, MobCategory.MISC).sized(1.5F, 1.5F).fireImmune().build("entity_emp_blast"));
    static final RegistryObject<EntityType<BombEffect>> ROCKET = ENTITIES.register("entity_firework_ball", () -> EntityType.Builder
            .<BombEffect>of(BombEffect::new, MobCategory.MISC).clientTrackingRange((300 + 15) / 16).updateInterval(1).build("entity_firework_ball"));
    static final RegistryObject<EntityType<Shrapnel>> SHRAPNEL = ENTITIES.register("entity_shrapnel", () -> EntityType.Builder
            .<Shrapnel>of(Shrapnel::new, MobCategory.MISC).sized(0.25F, 0.25F).fireImmune().build("entity_shrapnel"));
    private static boolean registered;
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, HbmPort.MOD_ID);
    static final RegistryObject<SimpleParticleType> MUKE = PARTICLES.register("muke", () -> new SimpleParticleType(true));
    static final RegistryObject<SimpleParticleType> MUKE_BF = PARTICLES.register("muke_bf", () -> new SimpleParticleType(true));

    static void mushroom(ServerLevel level, Vec3 center, boolean balefire) {
        var effect = balefire || level.random.nextInt(100) == 0 ? MUKE_BF.get() : MUKE.get();
        for (var player : level.players()) {
            if (player.distanceToSqr(center) <= 250 * 250) {
                level.sendParticles(player, effect, true, center.x, center.y, center.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private Bombs2Registration() { }

    static Properties iron(float hardness, float resistance) {
        // ModBlocks never overrides Block's default stone step sound for these iron blocks.
        return Properties.of().strength(hardness, resistance).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> block(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TILES.register(bus);
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        bus.addListener(Bombs2Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        for (RegistryObject<Block> block : BLOCKS.getEntries()) {
            if (block == CRASHED_BOMB) {
                for (int type = 0; type < 4; type++) event.accept(BlockCrashedBomb.stack(type));
            } else event.accept(block.get());
        }
    }
}
