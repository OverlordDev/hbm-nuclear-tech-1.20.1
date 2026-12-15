package com.hbm.port.block.ducts;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import com.hbm.port.machine.anvil.AnvilRecipes.OverlayType;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.util.ForgeSoundType;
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
public final class DuctsRegistration {
    static final SoundType PIPE = new ForgeSoundType(0.85F, 0.85F,
            () -> HbmSounds.get("block.pipePlaced"), SoundType.STONE::getStepSound,
            () -> HbmSounds.get("block.pipePlaced"), SoundType.STONE::getHitSound, SoundType.STONE::getFallSound);
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Block> BOX = BLOCKS.register("fluid_duct_box", DuctBlock.Box::new);
    public static final RegistryObject<Block> EXHAUST = BLOCKS.register("fluid_duct_exhaust", DuctBlock.Exhaust::new);
    public static final RegistryObject<Block> GAUGE = BLOCKS.register("fluid_duct_gauge", DuctBlock.Gauge::new);
    public static final RegistryObject<Block> PAINT = BLOCKS.register("fluid_duct_paintable", () -> new DuctBlock.Paint(false));
    public static final RegistryObject<Block> PAINT_EXHAUST = BLOCKS.register("fluid_duct_paintable_block_exhaust", () -> new DuctBlock.Paint(true));
    static final RegistryObject<BlockEntityType<DuctEntity>> ENTITY = TYPES.register("fluid_duct_box", () ->
            BlockEntityType.Builder.of(DuctEntity::create, BOX.get(), EXHAUST.get(), GAUGE.get(), PAINT.get(), PAINT_EXHAUST.get()).build(null));
    private static boolean registered;

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.getEntries().forEach(b -> ITEMS.register(b.getId().getPath(), () -> new BlockItem(b.get(), new Item.Properties())));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener(DuctsRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        BLOCKS.getEntries().forEach(b -> event.accept(b.get()));
        for (int meta = 1; meta < 15; meta++) {
            event.accept(stack(BOX.get(), meta, 1));
            if (meta % 3 == 0) event.accept(stack(EXHAUST.get(), meta, 1));
        }
    }

    static ItemStack stack(Block block, int meta, int count) {
        ItemStack stack = new ItemStack(block, count);
        if (meta != 0) stack.getOrCreateTagElement("BlockStateTag").putString("variant", Integer.toString(block == EXHAUST.get() ? meta / 3 : meta));
        return stack;
    }

    private static ItemStack plate(String name) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "plate_" + name)));
    }

    public static void appendRecipes(List<AnvilConstructionRecipe> recipes) {
        String[] materials = {"iron", "copper", "aluminium"};
        for (int i = 0; i < 15; i += 3) {
            for (int m = 0; m < 3; m++) {
                String tag = m == 2 ? "aluminum" : materials[m];
                ItemStack duct = stack(BOX.get(), i + m, 1);
                recipes.add(new AnvilConstructionRecipe(AnvilIngredient.tag("forge:plates/" + tag, 1),
                        new AnvilOutput(duct)).setTier(2).setOverlay(OverlayType.CONSTRUCTION));
                recipes.add(new AnvilConstructionRecipe(new AnvilIngredient(duct),
                        new AnvilOutput(plate(materials[m]))).setTier(2).setOverlay(OverlayType.RECYCLING));
            }
            ItemStack pipes = stack(EXHAUST.get(), i, 8);
            recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[] {AnvilIngredient.tag("forge:plates/iron", 1),
                    new AnvilIngredient(plate("polymer"))}, new AnvilOutput(pipes)).setTier(2).setOverlay(OverlayType.CONSTRUCTION));
            recipes.add(new AnvilConstructionRecipe(new AnvilIngredient(pipes), new AnvilOutput[] {
                    new AnvilOutput(plate("iron")), new AnvilOutput(plate("polymer"))}).setTier(2));
        }
    }
}
