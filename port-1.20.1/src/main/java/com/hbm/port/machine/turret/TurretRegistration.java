package com.hbm.port.machine.turret;

import com.hbm.port.client.tesr.Render2BlockItem;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the first turret slice: the seven conventional/light turrets, the AI chip
 * ({@code turret_chip}), the shared turret menu and the CargoShell recipe serializer; the second
 * turret slice is registered through {@link Turret2Registration}.
 *
 * <p>Original block ids and values: {@code turret_chekhov} (5 / 10), {@code turret_friendly}
 * (5 / 10), {@code turret_jeremy} (5 / 600), {@code turret_richard} (5 / 600), {@code turret_howard}
 * (5 / 60), {@code turret_howard_damaged} (5 / 600, texture {@code block_rust}) and
 * {@code turret_maxwell} (5 / 60); every one of them is {@code Material.iron} in the original, which
 * is mapped to a metal sound, a pickaxe requirement and the original {@code block_steel} /
 * {@code block_rust} textures. All seven share the turret menu.</p>
 *
 * <p>{@code HbmPort} is not modified: {@code HbmPort} already calls
 * {@link #register(IEventBus)} on the mod event bus.</p>
 */
public final class TurretRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();

    /* ------------------------------------------------------------------ blocks */

    public static final RegistryObject<Block> TURRET_CHEKHOV = turret("turret_chekhov", 10F,
            TurretChekhovEntity::new, true);
    public static final RegistryObject<Block> TURRET_FRIENDLY = turret("turret_friendly", 10F,
            TurretFriendlyEntity::new, true);
    public static final RegistryObject<Block> TURRET_JEREMY = turret("turret_jeremy", 600F,
            TurretJeremyEntity::new, true);
    public static final RegistryObject<Block> TURRET_RICHARD = turret("turret_richard", 600F,
            TurretRichardEntity::new, true);
    public static final RegistryObject<Block> TURRET_HOWARD = turret("turret_howard", 60F,
            TurretHowardEntity::new, true);
    public static final RegistryObject<Block> TURRET_HOWARD_DAMAGED = turret("turret_howard_damaged", 600F,
            TurretHowardDamagedEntity::new, false);
    public static final RegistryObject<Block> TURRET_MAXWELL = turret("turret_maxwell", 60F,
            TurretMaxwellEntity::new, true);

    /** Invisible {@code BlockDummyable} shell shared by the dummyable turrets; no item, no loot. */
    public static final RegistryObject<Block> TURRET_PART = BLOCKS.register("turret_part",
            () -> new TurretPartBlock(BlockBehaviour.Properties.of().strength(5F, 10F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    /* ------------------------------------------------------------------ block entities */

    public static final RegistryObject<BlockEntityType<TurretChekhovEntity>> TURRET_CHEKHOV_ENTITY =
            entity("turret_chekhov", TurretChekhovEntity::new, TURRET_CHEKHOV);
    public static final RegistryObject<BlockEntityType<TurretFriendlyEntity>> TURRET_FRIENDLY_ENTITY =
            entity("turret_friendly", TurretFriendlyEntity::new, TURRET_FRIENDLY);
    public static final RegistryObject<BlockEntityType<TurretJeremyEntity>> TURRET_JEREMY_ENTITY =
            entity("turret_jeremy", TurretJeremyEntity::new, TURRET_JEREMY);
    public static final RegistryObject<BlockEntityType<TurretRichardEntity>> TURRET_RICHARD_ENTITY =
            entity("turret_richard", TurretRichardEntity::new, TURRET_RICHARD);
    public static final RegistryObject<BlockEntityType<TurretHowardEntity>> TURRET_HOWARD_ENTITY =
            entity("turret_howard", TurretHowardEntity::new, TURRET_HOWARD);
    public static final RegistryObject<BlockEntityType<TurretHowardDamagedEntity>> TURRET_HOWARD_DAMAGED_ENTITY =
            entity("turret_howard_damaged", TurretHowardDamagedEntity::new, TURRET_HOWARD_DAMAGED);
    public static final RegistryObject<BlockEntityType<TurretMaxwellEntity>> TURRET_MAXWELL_ENTITY =
            entity("turret_maxwell", TurretMaxwellEntity::new, TURRET_MAXWELL);

    /* ------------------------------------------------------------------ menu */

    /** One shared menu; the screen picks the original GUI texture from the synced turret id. */
    public static final RegistryObject<MenuType<TurretMenu>> TURRET_MENU = MENUS.register("turret",
            () -> IForgeMenuType.create((id, inventory, buffer) -> new TurretMenu(id, inventory, buffer)));

    /** Original CargoShellCraftingHandler serializer. */
    public static final RegistryObject<RecipeSerializer<?>> CARGO_SHELL_RECIPE = RECIPE_SERIALIZERS.register(
            "cargo_shell", () -> new SimpleCraftingRecipeSerializer<>(CargoShellRecipe::new));

    /* ------------------------------------------------------------------ AI chip */

    /** Original {@code ModItems.turret_chip}: {@code new ItemTurretChip()} stack size 1. */
    public static final RegistryObject<Item> TURRET_CHIP = ITEMS.register("turret_chip",
            () -> new ItemTurretChip(new Item.Properties().stacksTo(1)));

    /* ------------------------------------------------------------------ .50 BMG ammo */

    public static final RegistryObject<Item> AMMO_BMG50_SP = ammo("ammo_bmg50_sp", com.hbm.port.weapon.EnumAmmo.BMG50_SP);
    public static final RegistryObject<Item> AMMO_BMG50_FMJ = ammo("ammo_bmg50_fmj", com.hbm.port.weapon.EnumAmmo.BMG50_FMJ);
    public static final RegistryObject<Item> AMMO_BMG50_JHP = ammo("ammo_bmg50_jhp", com.hbm.port.weapon.EnumAmmo.BMG50_JHP);
    public static final RegistryObject<Item> AMMO_BMG50_AP = ammo("ammo_bmg50_ap", com.hbm.port.weapon.EnumAmmo.BMG50_AP);
    public static final RegistryObject<Item> AMMO_BMG50_DU = ammo("ammo_bmg50_du", com.hbm.port.weapon.EnumAmmo.BMG50_DU);

    static {
        CREATIVE_ITEMS.add(TURRET_CHIP);
    }

    private static RegistryObject<Block> turret(String name, float resistance,
            TurretBaseBlock.EntityFactory factory, boolean hasGui) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new TurretBaseBlock(
                BlockBehaviour.Properties.of().strength(5F, resistance).sound(SoundType.METAL)
                        .noOcclusion().requiresCorrectToolForDrops(),
                factory, hasGui));
        CREATIVE_ITEMS.add(ITEMS.register(name, () -> new Render2BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static <T extends TurretEntity> RegistryObject<BlockEntityType<T>> entity(String name,
            BlockEntityType.BlockEntitySupplier<T> supplier, RegistryObject<Block> block) {
        return BLOCK_ENTITIES.register(name,
                () -> BlockEntityType.Builder.of(supplier, block.get()).build(null));
    }

    /**
     * Original {@code ammo_standard} stack size 64; the item is built during the item event and is
     * the canonical {@code EnumAmmo.*.item()} instance shared with the Sedna magazines and press.
     */
    private static RegistryObject<Item> ammo(String name, com.hbm.port.weapon.EnumAmmo type) {
        RegistryObject<Item> registered = ITEMS.register(name, type::asItem);
        CREATIVE_ITEMS.add(registered);
        return registered;
    }

    private static boolean registered;

    private TurretRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        TurretNetwork.register();
        modBus.addListener(TurretRegistration::addCreativeItems);
        Turret2Registration.register(modBus);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (RegistryObject<Item> item : CREATIVE_ITEMS) event.accept(item);
        }
    }

    /** Every item this slice registers, in creative-tab order. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_ITEMS) items.add(item.get());
        return items;
    }

    /** The seven turret blocks, in registration order. */
    public static List<Block> blocks() {
        return List.of(TURRET_CHEKHOV.get(), TURRET_FRIENDLY.get(), TURRET_JEREMY.get(),
                TURRET_RICHARD.get(), TURRET_HOWARD.get(), TURRET_HOWARD_DAMAGED.get(),
                TURRET_MAXWELL.get());
    }

    /** The matching block entity types, in the same order as {@link #blocks()}. */
    public static List<BlockEntityType<?>> entityTypes() {
        return List.of(TURRET_CHEKHOV_ENTITY.get(), TURRET_FRIENDLY_ENTITY.get(),
                TURRET_JEREMY_ENTITY.get(), TURRET_RICHARD_ENTITY.get(), TURRET_HOWARD_ENTITY.get(),
                TURRET_HOWARD_DAMAGED_ENTITY.get(), TURRET_MAXWELL_ENTITY.get());
    }
}
