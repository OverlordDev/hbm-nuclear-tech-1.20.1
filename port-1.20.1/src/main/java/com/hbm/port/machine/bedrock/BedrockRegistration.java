package com.hbm.port.machine.bedrock;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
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
 * Registration of the bedrock-ore fragment items: the flattened port form of
 * {@code ModItems.bedrock_ore_fragment}, whose 1.7.10 variants were selected by material
 * metadata. Only the materials {@code ItemBedrockOreNew.extract} can produce are registered.
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * {@link #register(IEventBus)} entry point; the {@code registered} guard makes a second call
 * harmless. Merge call: {@code BedrockRegistration.register(modBus)}.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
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

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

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
