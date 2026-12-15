package com.hbm.port.item.deton;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.nuke.NukeLoreItem;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the detonation consumables and the defuser: the {@code det_cord} and
 * {@code det_charge} blocks, {@code ingot_semtex} ({@code ItemLemon(4, 5, true)}; the wolf-food
 * flag has no 1.20.1 equivalent, nutrition and saturation are exact), the throwable
 * {@code stick_dynamite} ({@code ItemGrenadeDynamite(3)}), the {@code defuser}
 * ({@code ItemDefuser(ToolType.DEFUSER, 100)}) and the four {@code flame_*} lore items the Flame
 * War recipe needs. {@code ingot_c4} and {@code stick_tnt} / {@code stick_semtex} / {@code stick_c4}
 * already exist in the port (chemblk and plain3 slices) and are not re-registered here.
 *
 * <p>Both blocks use the original {@code ModBlocks} values (Material.iron, hardness 0.1F,
 * resistance 0) with the bombs2 iron-block property pattern. {@link #onConstruct} self-registers
 * this slice for the isolated worktree; the guard makes a merge-time explicit
 * {@code DetonRegistration.register(modBus)} call a no-op.</p>
 */
public final class DetonRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.det_cord = new DetCord(Material.iron)}: 0.1F / 0, non-occluding cord. */
    public static final RegistryObject<Block> DET_CORD = BLOCKS.register("det_cord",
            () -> new DetCordBlock(BlockBehaviour.Properties.of().strength(0.1F, 0F)
                    .sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.det_charge = new ExplosiveCharge(Material.iron)}: 0.1F / 0. */
    public static final RegistryObject<Block> DET_CHARGE = BLOCKS.register("det_charge",
            () -> new DetChargeBlock(BlockBehaviour.Properties.of().strength(0.1F, 0F)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> DET_CORD_ITEM = blockItem(DET_CORD);
    public static final RegistryObject<Item> DET_CHARGE_ITEM = blockItem(DET_CHARGE);

    /** {@code ModItems.ingot_semtex = new ItemLemon(4, 5, true)} with its desc tooltip. */
    public static final RegistryObject<Item> INGOT_SEMTEX = ITEMS.register("ingot_semtex",
            () -> new NukeLoreItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(4).saturationMod(5.0F).build())));
    /** {@code ModItems.stick_dynamite = new ItemGrenadeDynamite(3)}. */
    public static final RegistryObject<Item> STICK_DYNAMITE = ITEMS.register("stick_dynamite",
            StickDynamiteItem::new);
    /** {@code ModItems.defuser = new ItemDefuser(ToolType.DEFUSER, 100)}; registers the DEFUSER type. */
    public static final RegistryObject<Item> DEFUSER = ITEMS.register("defuser", () -> {
        DefuserItem item = new DefuserItem();
        SpecialToolType.DEFUSER.register(item);
        return item;
    });
    /** {@code ModItems.flame_pony = new ItemCustomLore()}. */
    public static final RegistryObject<Item> FLAME_PONY = ITEMS.register("flame_pony",
            () -> new NukeLoreItem(new Item.Properties()));
    /** {@code ModItems.flame_conspiracy = new ItemCustomLore()}. */
    public static final RegistryObject<Item> FLAME_CONSPIRACY = ITEMS.register("flame_conspiracy",
            () -> new NukeLoreItem(new Item.Properties()));
    /** {@code ModItems.flame_politics = new ItemCustomLore()}. */
    public static final RegistryObject<Item> FLAME_POLITICS = ITEMS.register("flame_politics",
            () -> new NukeLoreItem(new Item.Properties()));
    /** {@code ModItems.flame_opinion = new ItemCustomLore()}. */
    public static final RegistryObject<Item> FLAME_OPINION = ITEMS.register("flame_opinion",
            () -> new NukeLoreItem(new Item.Properties()));

    /** {@code EntityMappings}: {@code entity_grenade_bouncy_generic}, 0.25 hitbox. */
    public static final RegistryObject<EntityType<DynamiteStickEntity>> DYNAMITE_ENTITY = ENTITY_TYPES.register(
            "entity_grenade_bouncy_generic", () -> EntityType.Builder
                    .<DynamiteStickEntity>of(DynamiteStickEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(15)
                    .updateInterval(1)
                    .build("entity_grenade_bouncy_generic"));

    private static boolean registered;

    private DetonRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(DetonRegistration::addCreativeItems);
    }

    private static RegistryObject<Item> blockItem(RegistryObject<Block> block) {
        return ITEMS.register(block.getId().getPath(),
                () -> new BlockItem(block.get(), new Item.Properties()));
    }

    /** Everything this slice contributes to the creative screen, in registration order. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        items.add(DET_CORD_ITEM.get());
        items.add(DET_CHARGE_ITEM.get());
        items.add(INGOT_SEMTEX.get());
        items.add(STICK_DYNAMITE.get());
        items.add(DEFUSER.get());
        items.add(FLAME_PONY.get());
        items.add(FLAME_CONSPIRACY.get());
        items.add(FLAME_POLITICS.get());
        items.add(FLAME_OPINION.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            // Original nukeTab / weaponTab blocks and tools.
            event.accept(DET_CORD_ITEM.get());
            event.accept(DET_CHARGE_ITEM.get());
            event.accept(STICK_DYNAMITE.get());
            event.accept(DEFUSER.get());
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            // Original partsTab ingredients.
            event.accept(INGOT_SEMTEX.get());
            event.accept(FLAME_PONY.get());
            event.accept(FLAME_CONSPIRACY.get());
            event.accept(FLAME_POLITICS.get());
            event.accept(FLAME_OPINION.get());
        }
    }

    /** Self-registration for the isolated worktree; the guard makes a later explicit call a no-op. */
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Bootstrap {
        private Bootstrap() { }

        @SubscribeEvent
        public static void onConstruct(FMLConstructModEvent event) {
            DetonRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
}
