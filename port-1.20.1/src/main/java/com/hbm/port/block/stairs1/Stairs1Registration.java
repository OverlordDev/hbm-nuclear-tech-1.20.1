package com.hbm.port.block.stairs1;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.AsphaltBlock;
import com.hbm.port.block.deco.Deco2Registration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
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
public final class Stairs1Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Block>> VISIBLE = new ArrayList<>();
    private static boolean registered;

    public static final RegistryObject<Block> PINK_LOG = wood("pink_log", () -> new RotatedPillarBlock(wood().strength(0.5F, 2)));
    public static final RegistryObject<Block> PINK_PLANKS = wood("pink_planks", () -> new Block(wood()));
    public static final RegistryObject<Block> PINK_STAIRS = wood("pink_stairs",
            () -> new StairBlock(() -> PINK_PLANKS.get().defaultBlockState(), wood()));
    public static final RegistryObject<Block> PINK_DOUBLE_SLAB = wood("pink_double_slab", () -> new Block(wood()));
    public static final RegistryObject<Block> PINK_SLAB = wood("pink_slab", PinkSlab::new);

    static {
        visible("asphalt_stairs", AsphaltStairs::new);
        stairs("brick_compound", Deco2Registration.BRICK_COMPOUND);
        stairs("brick_ducrete", Deco2Registration.BRICK_DUCRETE);
        stairs("brick_fire", HbmPort.BRICK_FIRE);
        stairs("brick_light", Deco2Registration.BRICK_LIGHT);
        stairs("brick_obsidian", Deco2Registration.BRICK_OBSIDIAN);
        stairs("concrete_asbestos", Deco2Registration.CONCRETE_ASBESTOS);
        stairs("ducrete_smooth", Deco2Registration.DUCRETE_SMOOTH);
        stairs("ducrete", Deco2Registration.DUCRETE);
        stairs("reinforced_brick", Deco2Registration.REINFORCED_BRICK);
        visible("brick_asbestos_stairs", () -> new StoneStairs(5, 1000));
        visible("lightstone_bricks_stairs", () -> new StoneStairs(2, 15));
        visible("lightstone_tile_stairs", () -> new StoneStairs(2, 15));
    }

    private Stairs1Registration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Stairs1Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) VISIBLE.forEach(event::accept);
    }

    private static void stairs(String id, RegistryObject<Block> base) {
        visible(id + "_stairs", () -> new StairBlock(() -> base.get().defaultBlockState(), Properties.copy(base.get())));
    }

    private static void visible(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        VISIBLE.add(block);
    }

    private static Properties wood() {
        return Properties.of().sound(SoundType.WOOD).ignitedByLava().strength(0, 0);
    }

    private static RegistryObject<Block> wood(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override public int getBurnTime(ItemStack stack, RecipeType<?> type) { return 300; }
        });
        return block;
    }

    private static final class PinkSlab extends SlabBlock {
        PinkSlab() { super(wood()); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            return state != null && state.getValue(TYPE) == SlabType.DOUBLE ? PINK_DOUBLE_SLAB.get().defaultBlockState() : state;
        }
    }

    // The missing base blocks cannot supply StairBlock's delegated explosion resistance.
    private static final class StoneStairs extends StairBlock {
        private final float resistance;

        StoneStairs(float hardness, float resistance) {
            super(Blocks.STONE::defaultBlockState, Properties.of().strength(hardness, resistance).requiresCorrectToolForDrops());
            this.resistance = resistance;
        }

        @Override public float getExplosionResistance() { return resistance; }
    }

    static final class AsphaltStairs extends StairBlock {
        AsphaltStairs() {
            super(() -> Deco2Registration.ASPHALT.get().defaultBlockState(), Properties.copy(Deco2Registration.ASPHALT.get()));
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            Block asphalt = Deco2Registration.ASPHALT.get();
            asphalt.stepOn(level, pos, asphalt.defaultBlockState(), entity);
        }

        @Override
        public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
            int boost = (int) ((AsphaltBlock.SPEED - 1) * 100);
            lines.add(Component.literal("Increases speed by " + boost + "%").withStyle(ChatFormatting.BLUE));
        }
    }
}
