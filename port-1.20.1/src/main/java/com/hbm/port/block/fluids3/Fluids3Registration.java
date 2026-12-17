package com.hbm.port.block.fluids3;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.SellafieldBlock;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Fluids3Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, HbmPort.MOD_ID);
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, HbmPort.MOD_ID);
    private static boolean registered;

    public enum Kind {
        ACID(2500, 1500, 2773, 5, 4, 5, MapColor.COLOR_PURPLE),
        TOXIC(2500, 2000, 2773, 15, 4, 15, MapColor.COLOR_GREEN),
        SULFURIC_ACID(1840, 1000, 273, 0, 8, 5, MapColor.WATER),
        SCHRABIDIC(31200, 500, 273, 0, 4, 15, MapColor.COLOR_CYAN),
        MUD(2500, 3000, 2773, 5, 4, 15, MapColor.COLOR_ORANGE),
        CORIUM(600000, 12000, 1500, 10, 5, 30, MapColor.COLOR_BROWN),
        RAD_LAVA(3000, 3000, 1300, 15, 4, 15, MapColor.FIRE),
        VOLCANIC_LAVA(3000, 3000, 1300, 15, 4, 15, MapColor.FIRE);

        final int density, viscosity, temperature, luminosity, capacity, tickRate;
        final MapColor color;
        final String id;
        final RegistryObject<FluidType> type;
        final RegistryObject<HazardFluid> fluid;
        public final RegistryObject<HazardBlock> block;

        Kind(int density, int viscosity, int temperature, int luminosity, int capacity, int tickRate, MapColor color) {
            this.density = density;
            this.viscosity = viscosity;
            this.temperature = temperature;
            this.luminosity = luminosity;
            this.capacity = capacity;
            this.tickRate = tickRate;
            this.color = color;
            id = name().toLowerCase(java.util.Locale.ROOT);
            type = TYPES.register(id + "_fluid", this::makeType);
            fluid = FLUIDS.register(id + "_fluid", () -> new HazardFluid(this));
            block = BLOCKS.register(id + "_block", () -> new HazardBlock(this));
            ITEMS.register(id + "_block", () -> new BlockItem(block.get(), new Item.Properties()));
            if (bucketId() != null) {
                ITEMS.register(bucketId(), () -> new net.minecraft.world.item.BucketItem(fluid,
                        new Item.Properties().stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET)));
            }
        }

        /** {@code ItemModBucket}: acid, toxic waste, sulfuric acid, schrabidic acid and mud have buckets. */
        String bucketId() {
            // Compared by name: this runs inside the constructor, when the constants are still unassigned.
            return switch (name()) {
                case "SCHRABIDIC" -> "bucket_schrabidic_acid";
                case "ACID", "TOXIC", "SULFURIC_ACID", "MUD" -> "bucket_" + name().toLowerCase(java.util.Locale.ROOT);
                default -> null;
            };
        }

        boolean lava() { return this == RAD_LAVA || this == VOLCANIC_LAVA; }

        // BlockFluidBase schedules the field directly, even for subclasses overriding tickRate(World).
        int delay() { return this == CORIUM ? 30 : viscosity / 200; }

        private FluidType makeType() {
            String texture = "block/" + (this == SCHRABIDIC ? "schrabidic_acid" : id);
            return new FluidType(FluidType.Properties.create().descriptionId("block.hbm." + id + "_block")
                    .density(density).viscosity(viscosity).temperature(temperature).lightLevel(luminosity)
                    .canDrown(this == SULFURIC_ACID).canSwim(this == SULFURIC_ACID)) {
                @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new IClientFluidTypeExtensions() {
                        @Override public ResourceLocation getStillTexture() { return new ResourceLocation("hbm", texture + "_still"); }
                        @Override public ResourceLocation getFlowingTexture() { return new ResourceLocation("hbm", texture + "_flowing"); }
                    });
                }
            };
        }
    }

    
    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        Kind.values();
        for (String ore : List.of("diamond", "emerald", "radgem", "uranium_scorched", "schrabidium")) {
            String id = "ore_sellafield_" + ore;
            boolean gem = !ore.equals("uranium_scorched") && !ore.equals("schrabidium");
            var block = BLOCKS.register(id, () -> new SellafieldBlock(BlockBehaviour.Properties.of()
                    .strength(5).requiresCorrectToolForDrops()) {
                @Override public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean xp) {
                    super.spawnAfterBreak(state, level, pos, tool, xp);
                    if (gem && xp && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0) {
                        popExperience(level, pos, level.random.nextIntBetweenInclusive(3, 7));
                    }
                }
            });
            ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        }
        bus.addListener((net.minecraftforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() != net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES) return;
            for (Kind kind : Kind.values()) {
                if (kind.bucketId() != null) event.accept(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, kind.bucketId())));
            }
        });
        // The mod buckets of the original FluidContainerRegistry.register(): mud holds watz.
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            for (String[] entry : new String[][]{{"bucket_mud", "WATZ"}, {"bucket_schrabidic_acid", "SCHRABIDIC"}, {"bucket_sulfuric_acid", "SULFURIC_ACID"}}) {
                Item bucket = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, entry[0]));
                com.hbm.port.api.fluid.HbmFluid fluid = com.hbm.port.api.fluid.HbmFluids.fromName(entry[1]);
                com.hbm.port.fluid.container.FluidContainerRegistry.register(new com.hbm.port.fluid.container.FluidContainer(
                        new net.minecraft.world.item.ItemStack(bucket), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET), fluid, 1_000));
            }
        }));
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private Fluids3Registration() { }
}
