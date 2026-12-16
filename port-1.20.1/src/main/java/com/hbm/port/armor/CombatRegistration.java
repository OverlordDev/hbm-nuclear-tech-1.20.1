package com.hbm.port.armor;

import com.hbm.port.HbmPort;
import com.hbm.port.explosion.CombatNetwork;
import com.hbm.port.material.armor.ArmorRegistration;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.mask.MaskRegistration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The items this slice adds so the resistance checks can be satisfied: the asbestos set pieces
 * beyond the helmet that {@code masks} already registered ({@code asbestos_plate/legs/boots} on
 * {@code HBM_ASBESTOS} 20, {1,4,3,1}, 5, repair {@code asbestos_cloth}, textures
 * {@code asbestos_1}/{@code asbestos_2}), and the three armor mods the original mask/cladding
 * hooks use ({@code attachment_mask}, {@code attachment_mask_mono}, {@code cladding_iron}).
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} on the mod bus; {@link #onConstruct} also
 * self-registers from {@code FMLConstructModEvent} and the guard makes the second call a no-op.
 * The combat2 slice adds the {@code jackt}/{@code jackt2} chestplates ({@code ModArmor} on the
 * steel material, slot 1) and registers the explosion packet channel.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CombatRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, HbmPort.MOD_ID);

    /**
     * {@code HbmPotion.stability}: beneficial, 0xD0D0D0, no per-tick effect in the original. The
     * meds slice registered estradiol/taint/potionsickness only; {@code ArmorUtil}'s digamma
     * checks look this effect up by id, so it is registered here with the six items.
     */
    public static final RegistryObject<MobEffect> STABILITY_EFFECT = EFFECTS.register("stability",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xD0D0D0) { });
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    public static final RegistryObject<Item> ASBESTOS_PLATE = ITEMS.register("asbestos_plate",
            () -> new HbmArmorItem(MaskRegistration.ASBESTOS, ArmorItem.Type.CHESTPLATE,
                    "hbm:textures/armor/asbestos_1.png", new Properties().stacksTo(1)));
    public static final RegistryObject<Item> ASBESTOS_LEGS = ITEMS.register("asbestos_legs",
            () -> new HbmArmorItem(MaskRegistration.ASBESTOS, ArmorItem.Type.LEGGINGS,
                    "hbm:textures/armor/asbestos_1.png", "hbm:textures/armor/asbestos_2.png",
                    new Properties().stacksTo(1)));
    public static final RegistryObject<Item> ASBESTOS_BOOTS = ITEMS.register("asbestos_boots",
            () -> new HbmArmorItem(MaskRegistration.ASBESTOS, ArmorItem.Type.BOOTS,
                    "hbm:textures/armor/asbestos_1.png", new Properties().stacksTo(1)));
    public static final RegistryObject<Item> ATTACHMENT_MASK = ITEMS.register("attachment_mask",
            () -> new AttachmentMaskItem(false));
    public static final RegistryObject<Item> ATTACHMENT_MASK_MONO = ITEMS.register("attachment_mask_mono",
            () -> new AttachmentMaskItem(true));
    public static final RegistryObject<Item> CLADDING_IRON = ITEMS.register("cladding_iron",
            IronCladdingItem::new);
    /** {@code ModArmor(aMatSteel, 1)}: steel chestplate stats, own item and armor textures. */
    public static final RegistryObject<Item> JACKT = ITEMS.register("jackt",
            () -> new HbmArmorItem(ArmorRegistration.STEEL, ArmorItem.Type.CHESTPLATE,
                    "hbm:textures/armor/jackt.png", new Properties().stacksTo(1)));
    public static final RegistryObject<Item> JACKT2 = ITEMS.register("jackt2",
            () -> new HbmArmorItem(ArmorRegistration.STEEL, ArmorItem.Type.CHESTPLATE,
                    "hbm:textures/armor/jackt2.png", new Properties().stacksTo(1)));

    static {
        ITEM_MAP.put("asbestos_plate", ASBESTOS_PLATE);
        ITEM_MAP.put("asbestos_legs", ASBESTOS_LEGS);
        ITEM_MAP.put("asbestos_boots", ASBESTOS_BOOTS);
        ITEM_MAP.put("attachment_mask", ATTACHMENT_MASK);
        ITEM_MAP.put("attachment_mask_mono", ATTACHMENT_MASK_MONO);
        ITEM_MAP.put("cladding_iron", CLADDING_IRON);
        ITEM_MAP.put("jackt", JACKT);
        ITEM_MAP.put("jackt2", JACKT2);
    }

    private CombatRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener(CombatRegistration::addCreativeItems);
        CombatNetwork.register();
    }

    /** Self-registration for isolated worktrees; the HbmPort merge call stays a guarded no-op. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) creativeItems().forEach(event::accept);
    }
}
