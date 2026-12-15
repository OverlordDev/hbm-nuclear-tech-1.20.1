package com.hbm.port.machine.bedrock;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the bedrock-ore fragment items: the flattened port form of
 * {@code ModItems.bedrock_ore_fragment}, whose 1.7.10 variants were selected by material
 * metadata. Only the materials {@code ItemBedrockOreNew.extract} can produce are registered.
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} on the mod bus.</p>
 */
public final class BedrockRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModItems.bedrock_ore_fragment} variants, one per {@link BedrockMaterial}. */
    public static final Map<BedrockMaterial, RegistryObject<Item>> FRAGMENTS = new LinkedHashMap<>();

    static {
        for (BedrockMaterial material : BedrockMaterial.values()) {
            FRAGMENTS.put(material, ITEMS.register(material.fragmentId(),
                    () -> new BedrockFragmentItem(new Item.Properties(), material)));
        }
    }

    private static boolean registered;

    private BedrockRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(BedrockRegistration::addCreativeItems);
    }

    /** The fragment item of one material, for {@code ItemBedrockOreNew.extract}. */
    public static Item fragment(BedrockMaterial material) {
        return FRAGMENTS.get(material).get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            FRAGMENTS.values().forEach(event::accept);
        }
    }
}
