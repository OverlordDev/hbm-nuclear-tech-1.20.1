package com.hbm.port.machine.bedrock;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the bedrock-ore fragment items: the flattened port form of
 * {@code ModItems.bedrock_ore_fragment}, whose 1.7.10 variants were selected by material
 * metadata. Only the materials {@code ItemBedrockOreNew.extract} can produce are registered.
 *
 * <p>The bedrock2 slice adds {@code ModBlocks.ore_bedrock} ({@code BlockBedrockOreTE}:
 * {@code Material.rock}, unbreakable, resistance 1,000,000, no drops, no creative tab) with its
 * block entity (original id {@code tileentity_bedrock_ore} in {@code TileMappings}) and the
 * {@code hbm:bedrock_ore_feature} worldgen feature type. The original did register a block item
 * ({@code ItemBlockBase}) but on a null creative tab, so the port registers the item without
 * putting it in any tab.</p>
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} on the mod bus (already wired by the
 * bedrock1 slice, so the merge needs no {@code HbmPort} change).</p>
 */
public final class BedrockRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModItems.bedrock_ore_fragment} variants, one per {@link BedrockMaterial}. */
    public static final Map<BedrockMaterial, RegistryObject<Item>> FRAGMENTS = new LinkedHashMap<>();

    /** {@code ModBlocks.ore_bedrock}: unbreakable, resistance 1,000,000, stone sound, no drops. */
    public static final RegistryObject<Block> ORE_BEDROCK = BLOCKS.register("ore_bedrock",
            () -> new BedrockOreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(-1.0F, 1_000_000.0F)
                    .sound(SoundType.STONE).noLootTable().pushReaction(PushReaction.BLOCK)));
    /** The block item of {@code ore_bedrock} (in no creative tab, like the original null tab). */
    public static final RegistryObject<Item> ORE_BEDROCK_ITEM = ITEMS.register("ore_bedrock",
            () -> new BlockItem(ORE_BEDROCK.get(), new Item.Properties()));
    /** {@code TileEntityBedrockOre} ({@code tileentity_bedrock_ore} in the original). */
    public static final RegistryObject<BlockEntityType<BedrockOreEntity>> ORE_BEDROCK_ENTITY = BLOCK_ENTITIES.register("ore_bedrock",
            () -> BlockEntityType.Builder.of(BedrockOreEntity::new, ORE_BEDROCK.get()).build(null));

    public static final ResourceLocation FEATURE_ID = new ResourceLocation(HbmPort.MOD_ID, "bedrock_ore_feature");
    public static final BedrockOreFeature FEATURE = new BedrockOreFeature(BedrockOreFeatureConfig.CODEC);

    static {
        for (BedrockMaterial material : BedrockMaterial.values()) {
            FRAGMENTS.put(material, ITEMS.register(material.fragmentId(),
                    () -> new BedrockFragmentItem(new Item.Properties(), material)));
        }
    }

    private static boolean registered;
    private static boolean featureRegistered;

    private BedrockRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(BedrockRegistration::addCreativeItems);
        modBus.addListener(BedrockRegistration::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (featureRegistered || !event.getRegistryKey().equals(Registries.FEATURE)) return;
        featureRegistered = true;
        event.register(Registries.FEATURE, FEATURE_ID, () -> FEATURE);
    }

    /** The fragment item of one material, for {@code ItemBedrockOreNew.extract}. */
    public static Item fragment(BedrockMaterial material) {
        return FRAGMENTS.get(material).get();
    }

    /** The single {@code hbm:bedrock_ore} item, for resource stacks carried by ore blocks. */
    public static Item bedrockOreItem() {
        return SlopperRadiolysisRegistration.BEDROCK_ORE.get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            FRAGMENTS.values().forEach(event::accept);
        }
    }
}
