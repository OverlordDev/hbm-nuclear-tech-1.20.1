package com.hbm.port.block.machines4;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Machines4Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "hbm");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "hbm");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "hbm");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "hbm");
    public static final RegistryObject<Block> ARMOR = block("machine_armor_table", () -> new Table(true));
    public static final RegistryObject<Block> WEAPON = block("machine_weapon_table", () -> new Table(false));
    public static final RegistryObject<Block> TELEPORTER = block("machine_teleporter", MachineTeleporter::new);
    public static final RegistryObject<Block> ANCHOR = block("teleanchor", () -> new Block(properties(10)));
    public static final RegistryObject<Block> JAMMER = block("field_disturber", MachineFieldDisturber::new);
    public static final RegistryObject<Item> LINKER = ITEMS.register("linker", TeleLink::new);
    public static final RegistryObject<Item> REMOTE = ITEMS.register("anchor_remote", AnchorRemote::new);
    public static final RegistryObject<BlockEntityType<TeleporterEntity>> ENTITY = ENTITIES.register("machine_teleporter",
            () -> BlockEntityType.Builder.of(TeleporterEntity::new, TELEPORTER.get()).build(null));
    static final RegistryObject<MenuType<TableMenu>> ARMOR_MENU = menu("machine_armor_table", true);
    static final RegistryObject<MenuType<TableMenu>> WEAPON_MENU = menu("machine_weapon_table", false);
    private static boolean registered;

    static BlockBehaviour.Properties properties(float resistance) {
        return BlockBehaviour.Properties.of().strength(5, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        var block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<MenuType<TableMenu>> menu(String name, boolean armor) {
        return MENUS.register(name, () -> IForgeMenuType.create((id, inv, buf) -> new TableMenu(id, inv, armor)));
    }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(Machines4Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ARMOR.get());
            event.accept(WEAPON.get());
            event.accept(TELEPORTER.get());
            event.accept(ANCHOR.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LINKER.get());
            event.accept(REMOTE.get());
        }
    }

    private static final class Table extends Block {
        private final boolean armor;

        Table(boolean armor) {
            super(Machines4Registration.properties(10));
            this.armor = armor;
        }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (player.isShiftKeyDown()) return InteractionResult.PASS;
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new TableMenu(id, inv, armor),
                    Component.translatable(armor ? "container.armortable" : "container.weaponstable")));
            return InteractionResult.CONSUME;
        }
    }
}
