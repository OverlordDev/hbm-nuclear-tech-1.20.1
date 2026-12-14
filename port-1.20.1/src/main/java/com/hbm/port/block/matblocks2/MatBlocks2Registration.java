package com.hbm.port.block.matblocks2;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.source.HazardBlock;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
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
public final class MatBlocks2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;

    static {
        add("lithium", Lithium::new);
        add("magnetized_tungsten", () -> new Block(metal(75)));
        add("polymer", () -> new Block(stone(3, 10)));
        add("red_phosphorus", FallingHazard::new);
        add("rubber", () -> new Block(stone(3, 15)));
        add("schrabidate", () -> new Schrab(600));
        add("schrabidium", () -> new Schrab(600));
        add("schrabidium_cluster", () -> new RotatedPillarBlock(stone(5, 60000)));
        add("schrabidium_fuel", () -> new Schrab(600));
        add("schraranium", () -> new Schrab(250));
        add("solinium", () -> new Schrab(600));
        add("starmetal", () -> new Block(metal(400)));
        add("tcalloy", () -> new Block(metal(70)));
        add("tritium", () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().strength(3, 2).sound(SoundType.GLASS)));
        add("white_phosphorus", () -> new HazardBlock(stone(5, 10)));
        add("yellowcake", FallingHazard::new);
    }

    private MatBlocks2Registration() { }

    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties metal(float resistance) {
        return stone(5, resistance).sound(SoundType.METAL);
    }

    private static void add(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register("block_" + name, factory);
        // The original rarity list repeats schraranium and omits schrabidium.
        Rarity rarity = switch (name) {
            case "schraranium", "schrabidate", "solinium", "schrabidium_fuel", "schrabidium_cluster" -> Rarity.RARE;
            default -> Rarity.COMMON;
        };
        ITEMS.register("block_" + name, () -> {
            Item.Properties properties = new Item.Properties().rarity(rarity);
            return switch (name) {
                case "lithium" -> new HazardStorageItem(block.get(), properties, HazardStorageItem.Effect.HYDROACTIVE, 1);
                case "white_phosphorus" -> new HazardStorageItem(block.get(), properties, HazardStorageItem.Effect.HOT, 5);
                case "schrabidium_fuel" -> new HazardStorageItem(block.get(), properties, HazardStorageItem.Effect.BLINDING, 5);
                case "schraranium", "schrabidate", "schrabidium", "solinium" ->
                        new HazardStorageItem(block.get(), properties, HazardStorageItem.Effect.BLINDING, 50);
                default -> new BlockItem(block.get(), properties);
            };
        });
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
        bus.addListener(MatBlocks2Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }

    private static final class FallingHazard extends FallingBlock {
        FallingHazard() {
            super(Properties.of().strength(5, 10).sound(SoundType.SAND));
        }

        @Override
        protected int getDelayAfterPlace() {
            return HazardRegistry.getBlockRadiation(this) > 0 ? HazardBlock.TICK_RATE : super.getDelayAfterPlace();
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            float rad = HazardRegistry.getBlockRadiation(this) * 0.1F;
            if (rad > 0) {
                RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(), rad);
                level.scheduleTick(pos, this, HazardBlock.TICK_RATE);
            }
            super.tick(state, level, pos, random);
        }
    }

    private static final class Lithium extends Block {
        Lithium() {
            super(metal(10));
        }

        @Override
        public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            react(level, pos);
        }

        @Override
        public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moved) {
            react(level, pos);
        }

        private void react(Level level, BlockPos pos) {
            if (level.isClientSide || !level.getBlockState(pos).is(this)) return;
            for (Direction face : Direction.values()) {
                if (!level.getFluidState(pos.relative(face)).is(FluidTags.WATER)) continue;
                level.destroyBlock(pos, false);
                level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        15, false, Level.ExplosionInteraction.BLOCK);
                return;
            }
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (level.isRainingAt(pos.above())) level.addParticle(ParticleTypes.LARGE_SMOKE,
                    pos.getX() + random.nextFloat(), pos.getY() + 1, pos.getZ() + random.nextFloat(), 0, 0, 0);
        }
    }

    private static final class Schrab extends HazardBlock {
        Schrab(float resistance) {
            super(metal(resistance));
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            for (Direction face : Direction.values()) {
                if (!level.isEmptyBlock(pos.relative(face))) continue;
                Fog.spawn(offset(random, pos.getX(), face.getStepX()), offset(random, pos.getY(), face.getStepY()),
                        offset(random, pos.getZ(), face.getStepZ()));
            }
        }

        private static double offset(RandomSource random, int origin, int step) {
            return origin + 0.5 + (step == 0 ? random.nextDouble() * 3 - 1.5 : step * (0.5 + random.nextDouble()));
        }
    }

    private static final class Fog {
        static void spawn(double x, double y, double z) {
            Particle particle = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.MYCELIUM, x, y, z, 0, 0, 0);
            if (particle != null) particle.setColor(0, 1, 1);
        }
    }
}
