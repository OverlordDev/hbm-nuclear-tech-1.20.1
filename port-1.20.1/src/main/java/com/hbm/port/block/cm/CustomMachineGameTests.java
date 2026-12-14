package com.hbm.port.block.cm;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidReceiver;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.energy.PowerNode;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CustomMachineGameTests {
    private enum Kind { CUBE, TANK, PORT, PILLAR }

    private record Spec(String id, String texture, Kind kind) {
        Block block() { return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, this.id)); }
        Item item() { return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, this.id)); }
    }

    private static final String[] MATERIALS = {"steel", "alloy", "desh", "tcalloy"};
    private static final String[] ENGINES = {"standard", "desh", "bismuth"};
    private static final String[] CIRCUITS = {"aluminium", "copper", "red_copper", "gold", "schrabidium"};
    private static final List<String> TANKS = List.of("cm_tank", "cm_tank_alloy", "cm_tank_desh", "cm_tank_tcalloy");
    private static final List<String> PORTS = List.of("cm_port", "cm_port_alloy", "cm_port_desh", "cm_port_tcalloy");
    private static final List<Spec> SPECS = specs();

    private static List<Spec> specs() {
        List<Spec> list = new ArrayList<>();
        addFamily(list, "cm_block", MATERIALS, Kind.CUBE);
        addFamily(list, "cm_sheet", MATERIALS, Kind.CUBE);
        addFamily(list, "cm_engine", ENGINES, Kind.CUBE);
        addFamily(list, "cm_tank", MATERIALS, Kind.TANK);
        addFamily(list, "cm_circuit", CIRCUITS, Kind.CUBE);
        addFamily(list, "cm_port", MATERIALS, Kind.PORT);
        list.add(new Spec("cm_flux", null, Kind.PILLAR));
        list.add(new Spec("cm_heat", null, Kind.PILLAR));
        if (list.size() != 26) throw new IllegalStateException("Expected 26 cm ids, got " + list.size());
        return List.copyOf(list);
    }

    private static void addFamily(List<Spec> list, String base, String[] enums, Kind kind) {
        for (int i = 0; i < enums.length; i++) {
            list.add(new Spec(i == 0 ? base : base + "_" + enums[i], base + "_" + enums[i], kind));
        }
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(String path) {
        Block block = ForgeRegistries.BLOCKS.getValue(id(path));
        if (block == null) throw new IllegalStateException("Missing block hbm:" + path);
        return block;
    }

    private static ItemStack stack(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(id(path));
        if (item == null) throw new IllegalStateException("Missing item hbm:" + path);
        return new ItemStack(item);
    }

    private static Set<String> keys(CompoundTag tag) {
        return Set.copyOf(tag.getAllKeys());
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmRegistrationAndCreative(GameTestHelper h) {
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, id("cm1_mineable"));
        BlockEntityType<?> portType = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(id("cm_port"));
        h.assertTrue(portType == CustomMachineRegistration.CM_PORT_ENTITY.get(), "cm_port tile entity type id");
        for (Spec s : SPECS) {
            Block block = s.block();
            BlockState state = block.defaultBlockState();
            h.assertTrue(state.is(tag), s.id + " in cm1_mineable");
            h.assertTrue(block.getDescriptionId().equals("block.hbm." + s.id), s.id + " desc " + block.getDescriptionId());
            h.assertTrue(s.item() instanceof BlockItem item && item.getBlock() == block && block.asItem() == item, s.id + " item");
            h.assertTrue(block.getLootTable().equals(id("blocks/" + s.id)), s.id + " loot id " + block.getLootTable());
            if (s.kind == Kind.TANK) {
                h.assertTrue(block instanceof CmTankBlock, s.id + " tank class");
            } else if (s.kind == Kind.PORT) {
                h.assertTrue(block instanceof CmPortBlock && portType.isValid(state), s.id + " port class/type");
            } else {
                h.assertTrue(block.getClass() == Block.class && !(block instanceof EntityBlock), s.id + " plain class");
            }
        }
        h.assertTrue(CustomMachineRegistration.BLOCKS_BY_ID.size() == 26 && CustomMachineRegistration.ITEMS_BY_ID.size() == 26, "registered id count");
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.FUNCTIONAL_BLOCKS);
        MutableHashedLinkedMap<ItemStack, CreativeModeTab.TabVisibility> entries = new MutableHashedLinkedMap<>();
        BuildCreativeModeTabContentsEvent event = new BuildCreativeModeTabContentsEvent(tab,
                CreativeModeTabs.FUNCTIONAL_BLOCKS, new CreativeModeTab.ItemDisplayParameters(
                FeatureFlags.DEFAULT_FLAGS, false, h.getLevel().registryAccess()), entries);
        CustomMachineRegistration.addCreativeItems(event);
        Set<Item> accepted = new HashSet<>();
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> entry : event.getEntries()) accepted.add(entry.getKey().getItem());
        for (Spec s : SPECS) h.assertTrue(accepted.contains(s.item()), s.id + " creative");
        h.assertTrue(accepted.size() == SPECS.size(), "creative size " + accepted.size());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmStrengthSoundAndLight(GameTestHelper h) {
        BlockPos pos = h.absolutePos(BlockPos.ZERO);
        for (Spec s : SPECS) {
            Block block = s.block();
            BlockState state = block.defaultBlockState();
            h.assertTrue(block.defaultDestroyTime() == 5.0F && block.getExplosionResistance() == 10.0F, s.id + " strength");
            h.assertTrue(state.getDestroySpeed(h.getLevel(), pos) == 5.0F, s.id + " destroy speed");
            h.assertTrue(state.getExplosionResistance(h.getLevel(), pos, null) == 10.0F, s.id + " blast resistance");
            h.assertTrue(state.getLightEmission() == 0 && block.getLightEmission(state, h.getLevel(), pos) == 0, s.id + " light");
            h.assertTrue(state.getSoundType() == SoundType.STONE, s.id + " sound");
            h.assertTrue(state.requiresCorrectToolForDrops(), s.id + " tool");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmShapesAndOcclusion(GameTestHelper h) {
        BlockPos pos = h.absolutePos(BlockPos.ZERO);
        for (Spec s : SPECS) {
            BlockState state = s.block().defaultBlockState();
            h.assertTrue(state.getShape(h.getLevel(), pos).equals(Shapes.block()), s.id + " outline");
            h.assertTrue(state.getCollisionShape(h.getLevel(), pos).equals(Shapes.block()), s.id + " collision");
            if (s.kind == Kind.TANK) {
                h.assertTrue(!state.canOcclude() && !state.isSolidRender(h.getLevel(), pos), s.id + " non-occluding");
                h.assertTrue(state.getLightBlock(h.getLevel(), pos) == 0 && state.propagatesSkylightDown(h.getLevel(), pos), s.id + " glass light");
                h.assertTrue(state.getShadeBrightness(h.getLevel(), pos) == 1.0F, s.id + " shade");
            } else {
                h.assertTrue(state.canOcclude() && state.isSolidRender(h.getLevel(), pos), s.id + " opaque");
                h.assertTrue(state.getLightBlock(h.getLevel(), pos) == 15 && !state.propagatesSkylightDown(h.getLevel(), pos), s.id + " opaque light");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmTankCullsOnlyAgainstTanks(GameTestHelper h) {
        for (String a : TANKS) {
            BlockState state = block(a).defaultBlockState();
            for (String b : TANKS) h.assertTrue(state.skipRendering(block(b).defaultBlockState(), Direction.UP), a + " culls " + b);
            for (Spec other : SPECS) {
                if (other.kind == Kind.TANK) continue;
                h.assertTrue(!state.skipRendering(other.block().defaultBlockState(), Direction.UP), a + " against " + other.id);
            }
            h.assertTrue(!state.skipRendering(Blocks.STONE.defaultBlockState(), Direction.UP)
                    && !state.skipRendering(Blocks.GLASS.defaultBlockState(), Direction.UP), a + " against vanilla");
        }
        for (Spec s : SPECS) {
            if (s.kind == Kind.TANK) continue;
            h.assertTrue(!s.block().defaultBlockState().skipRendering(block("cm_tank").defaultBlockState(), Direction.UP), s.id + " culled by tank");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmDropsRequirePickaxe(GameTestHelper h) {
        BlockPos pos = h.absolutePos(BlockPos.ZERO);
        Player player = h.makeMockPlayer();
        Item[] pickaxes = {Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.GOLDEN_PICKAXE,
                Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE};
        for (Spec s : SPECS) {
            BlockState state = s.block().defaultBlockState();
            h.assertTrue(state.requiresCorrectToolForDrops(), s.id + " requires tool");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.assertTrue(!player.hasCorrectToolForDrops(state), s.id + " bare hand harvest gate");
            for (Item wrong : new Item[]{Items.IRON_SHOVEL, Items.IRON_AXE, Items.IRON_HOE}) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(wrong));
                h.assertTrue(!player.hasCorrectToolForDrops(state), s.id + " wrong tool harvest gate " + wrong);
            }
            for (Item pickaxe : pickaxes) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(pickaxe));
                h.assertTrue(player.hasCorrectToolForDrops(state), s.id + " pickaxe harvest gate " + pickaxe);
                List<ItemStack> drops = Block.getDrops(state, h.getLevel(), pos, null, null, new ItemStack(pickaxe));
                h.assertTrue(drops.size() == 1 && drops.get(0).is(s.item()) && drops.get(0).getCount() == 1, s.id + " pickaxe drops " + drops);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmFluxHeatAndTankHaveNoTileEntity(GameTestHelper h) {
        List<String> sample = new ArrayList<>(TANKS);
        sample.addAll(List.of("cm_flux", "cm_heat", "cm_block", "cm_sheet", "cm_engine", "cm_circuit"));
        for (int i = 0; i < sample.size(); i++) {
            String id = sample.get(i);
            BlockPos pos = new BlockPos(1 + i % 4, 1, 1 + i / 4);
            h.setBlock(pos, block(id));
            h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(pos)) == null, id + " has a tile entity");
            h.assertTrue(!(block(id) instanceof EntityBlock), id + " is an EntityBlock");
        }
        for (Spec s : SPECS) {
            h.assertTrue((s.kind == Kind.PORT) == (s.block() instanceof EntityBlock), s.id + " EntityBlock presence");
        }
        // Only the four cm_port variants carry a tile entity; flux, heat and tank store no capacity, rate, priority or NBT.
        for (String id : PORTS) h.assertTrue(block(id) instanceof CmPortBlock, id);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmPortEntityFlagsAndNbt(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos corePos = h.absolutePos(new BlockPos(4, 2, 3));
        Set<String> baseKeys = Set.of("inv", "power", "conductor", "fluid", "metal", "heat");
        Set<String> linkedKeys = Set.of("inv", "power", "conductor", "fluid", "metal", "heat", "hasPos", "pX", "pY", "pZ");
        for (String id : PORTS) {
            h.setBlock(pos, block(id));
            BlockEntity be = h.getBlockEntity(pos);
            h.assertTrue(be instanceof CmPortEntity && be.getType() == CustomMachineRegistration.CM_PORT_ENTITY.get(), id + " entity");
            CmPortEntity port = (CmPortEntity) be;
            h.assertTrue(port.inventory && port.power && !port.conductor && port.fluid && !port.moltenMetal && !port.heat, id + " flags");
            h.assertTrue(port.getCore() == null && port.getEnergyHandler() == null && port.getFluidCore() == null, id + " unlinked");
            h.assertTrue(!port.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent()
                    && !port.getCapability(ForgeCapabilities.ENERGY, Direction.UP).isPresent()
                    && !port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).isPresent(), id + " unlinked caps");
            CompoundTag plain = port.saveWithoutMetadata();
            h.assertTrue(keys(plain).equals(baseKeys), id + " base keys " + keys(plain));
            h.assertTrue(plain.getBoolean("inv") && plain.getBoolean("power") && !plain.getBoolean("conductor")
                    && plain.getBoolean("fluid") && !plain.getBoolean("metal") && !plain.getBoolean("heat"), id + " base flags");
            port.cachedPosition = corePos;
            CompoundTag linked = port.saveWithoutMetadata();
            h.assertTrue(keys(linked).equals(linkedKeys), id + " linked keys " + keys(linked));
            h.assertTrue(linked.getBoolean("hasPos") && linked.getInt("pX") == corePos.getX()
                    && linked.getInt("pY") == corePos.getY() && linked.getInt("pZ") == corePos.getZ(), id + " pos nbt");
            CmPortEntity restored = new CmPortEntity(h.absolutePos(pos), block(id).defaultBlockState());
            restored.load(linked);
            h.assertTrue(corePos.equals(restored.cachedPosition) && restored.inventory && restored.power && restored.fluid, id + " restore");
            CompoundTag tampered = linked.copy();
            for (String key : baseKeys) tampered.putBoolean(key, false);
            tampered.putBoolean("conductor", true);
            tampered.putBoolean("metal", true);
            tampered.putBoolean("heat", true);
            tampered.putBoolean("hasPos", false);
            CmPortEntity cleared = new CmPortEntity(h.absolutePos(pos), block(id).defaultBlockState());
            cleared.load(tampered);
            h.assertTrue(!cleared.inventory && !cleared.power && !cleared.fluid && cleared.conductor && cleared.moltenMetal && cleared.heat
                    && cleared.cachedPosition == null, id + " load flags");
            h.getLevel().destroyBlock(h.absolutePos(pos), false);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmPortCachedLinkAndStaleCleanup(GameTestHelper h) {
        BlockPos portPos = new BlockPos(1, 1, 1);
        BlockPos corePos = new BlockPos(2, 1, 1);
        BlockPos secondPortPos = new BlockPos(1, 1, 2);
        h.setBlock(portPos, CustomMachineRegistration.CM_PORT.get());
        h.setBlock(secondPortPos, CustomMachineRegistration.CM_PORT_ALLOY.get());
        CmPortEntity port = (CmPortEntity) h.getBlockEntity(portPos);
        CmPortEntity second = (CmPortEntity) h.getBlockEntity(secondPortPos);
        h.setBlock(corePos, CustomMachineRegistration.CM_TEST_CORE.get());
        CmTestCore.CoreEntity core = (CmTestCore.CoreEntity) h.getBlockEntity(corePos);
        h.assertTrue(port.getCore() == null, "BlockCMPort has no findCore fallback; an unlinked port must not search neighbours");
        port.cachedPosition = h.absolutePos(corePos);
        h.assertTrue(port.getCore() == core, "cachedPosition resolves the core");
        h.getLevel().destroyBlock(h.absolutePos(corePos), false);
        h.assertTrue(port.getCore() == null && port.cachedPosition == null, "missing core clears cachedPosition");
        port.cachedPosition = h.absolutePos(secondPortPos);
        h.assertTrue(port.getCore() == null && port.cachedPosition == null, "another proxy is rejected and cleared");
        second.cachedPosition = h.absolutePos(portPos);
        h.assertTrue(second.getCore() == null && second.cachedPosition == null, "mutual proxy links are rejected");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmPortForwardsEnergyFluidAndItems(GameTestHelper h) {
        BlockPos portPos = new BlockPos(1, 1, 1);
        BlockPos corePos = new BlockPos(4, 1, 1);
        h.setBlock(portPos, CustomMachineRegistration.CM_PORT.get());
        h.setBlock(corePos, CustomMachineRegistration.CM_TEST_CORE.get());
        CmPortEntity port = (CmPortEntity) h.getBlockEntity(portPos);
        CmTestCore.CoreEntity core = (CmTestCore.CoreEntity) h.getBlockEntity(corePos);
        port.cachedPosition = h.absolutePos(corePos);
        h.assertTrue(port.getCore() == core && port.getEnergyHandler() == core && port.getFluidCore() == core, "delegation");
        IEnergyHandler handler = port.getEnergyHandler();
        h.assertTrue(handler != null && ((IEnergyReceiver) handler).transferPower(400L) == 0L && core.power == 400L, "energy transfer " + core.power);
        h.assertTrue(((IEnergyReceiver) handler).transferPower(900L) == 300L && core.power == 1000L, "energy clamp " + core.power);
        IFluidReceiver fluid = (IFluidReceiver) port.getFluidCore();
        h.assertTrue(fluid.getDemand(HbmFluids.FLUE, 0) == 1000L, "fluid demand");
        h.assertTrue(fluid.transferFluid(HbmFluids.FLUE, 0, 250L) == 0L && core.tank.getFill() == 250, "fluid transfer " + core.tank.getFill());
        h.assertTrue(fluid.getDemand(HbmFluids.FLUE, 0) == 750L, "fluid demand after");
        LazyOptional<IItemHandler> coreItems = core.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST);
        LazyOptional<IItemHandler> portItems = port.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST);
        h.assertTrue(coreItems.isPresent() && portItems.isPresent() && coreItems.orElse(null) == portItems.orElse(null), "item capability");
        IItemHandler items = portItems.orElse(null);
        h.assertTrue(items != null && items.insertItem(0, new ItemStack(Items.IRON_INGOT, 5), false).isEmpty()
                && core.items.getStackInSlot(0).getCount() == 5, "item insert");
        port.inventory = false;
        port.power = false;
        port.fluid = false;
        h.assertTrue(port.getEnergyHandler() == null && port.getFluidCore() == null
                && !port.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST).isPresent()
                && !port.getCapability(ForgeCapabilities.ENERGY, Direction.WEST).isPresent()
                && !port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).isPresent(), "flag gating");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmPortEnergyNetLinkage(GameTestHelper h) {
        UniNodespace.clearAll();
        BlockPos westPos = new BlockPos(0, 1, 1);
        BlockPos cablePos = new BlockPos(1, 1, 1);
        BlockPos portPos = new BlockPos(2, 1, 1);
        BlockPos corePos = new BlockPos(3, 1, 1);
        h.setBlock(westPos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        PowerTestContent.ProviderEntity provider = (PowerTestContent.ProviderEntity) h.getBlockEntity(westPos);
        provider.power = 1000L;
        h.setBlock(portPos, CustomMachineRegistration.CM_PORT.get());
        h.setBlock(corePos, CustomMachineRegistration.CM_TEST_CORE.get());
        CmPortEntity port = (CmPortEntity) h.getBlockEntity(portPos);
        CmTestCore.CoreEntity core = (CmTestCore.CoreEntity) h.getBlockEntity(corePos);
        port.cachedPosition = h.absolutePos(corePos);
        h.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        CableEntity cable = (CableEntity) h.getBlockEntity(cablePos);
        cable.tick(h.getLevel());
        UniNodespace.tick(h.getLevel());
        PowerNode node = cable.getNode();
        h.assertTrue(node != null && node.hasValidNet(), "cable net");
        PowerNet net = node.net;
        h.assertTrue(net.providerCount() == 1 && net.receiverCount() == 1, "subscribed " + net.providerCount() + "/" + net.receiverCount());
        h.assertTrue(provider.power == 0L && core.power == 1000L, "energy flow provider=" + provider.power + " core=" + core.power);
        UniNodespace.clearAll();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmPortFluidNetLinkageAndFlags(GameTestHelper h) {
        FluidNodespace.clearAll();
        ServerLevel level = h.getLevel();
        BlockPos westPos = new BlockPos(0, 1, 1);
        BlockPos ductPos = new BlockPos(1, 1, 1);
        BlockPos portPos = new BlockPos(2, 1, 1);
        BlockPos corePos = new BlockPos(3, 1, 1);
        h.setBlock(westPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) h.getBlockEntity(westPos);
        provider.tank.setFill(600);
        h.setBlock(portPos, CustomMachineRegistration.CM_PORT_DESH.get());
        h.setBlock(corePos, CustomMachineRegistration.CM_TEST_CORE.get());
        CmPortEntity port = (CmPortEntity) h.getBlockEntity(portPos);
        CmTestCore.CoreEntity core = (CmTestCore.CoreEntity) h.getBlockEntity(corePos);
        port.cachedPosition = h.absolutePos(corePos);
        port.fluid = false;
        h.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        FluidDuctEntity duct = (FluidDuctEntity) h.getBlockEntity(ductPos);
        duct.setFluidType(HbmFluids.FLUE);
        duct.tick(level);
        FluidNodespace.tick(level);
        h.assertTrue(duct.getNode() != null && duct.getNode().hasValidNet(), "duct net");
        h.assertTrue(duct.getNode().net.receiverCount() == 0 && core.tank.getFill() == 0 && provider.tank.getFill() == 600, "fluid=false gate");
        port.fluid = true;
        for (int i = 0; i < FluidNodespace.HANDLER_REFRESH_INTERVAL; i++) FluidNodespace.tick(level);
        h.assertTrue(duct.getNode().net.receiverCount() == 1, "receiver after refresh " + duct.getNode().net.receiverCount());
        h.assertTrue(provider.tank.getFill() == 0 && core.tank.getFill() == 600, "fluid flow provider=" + provider.tank.getFill() + " core=" + core.tank.getFill());
        FluidNodespace.clearAll();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmAssetsMatchOriginalLayout(GameTestHelper h) throws IOException {
        for (Spec s : SPECS) {
            JsonObject state = assetJson("/assets/hbm/blockstates/" + s.id + ".json");
            h.assertTrue(state.getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString().equals("hbm:block/" + s.id), s.id + " blockstate");
            JsonObject model = assetJson("/assets/hbm/models/block/" + s.id + ".json");
            JsonObject textures = model.getAsJsonObject("textures");
            if (s.kind == Kind.PILLAR) {
                String prefix = (s.id.equals("cm_flux") ? "cm_flux_" : "cm_heat_");
                h.assertTrue(model.get("parent").getAsString().equals("minecraft:block/cube_column"), s.id + " parent");
                h.assertTrue(textures.get("end").getAsString().equals("hbm:block/" + prefix + "top")
                        && textures.get("side").getAsString().equals("hbm:block/" + prefix + "side"), s.id + " pillar textures");
                h.assertTrue(textureExists(prefix + "top") && textureExists(prefix + "side"), s.id + " pngs");
            } else {
                h.assertTrue(model.get("parent").getAsString().equals("minecraft:block/cube_all"), s.id + " parent");
                h.assertTrue(textures.get("all").getAsString().equals("hbm:block/" + s.texture), s.id + " texture");
                h.assertTrue(textureExists(s.texture), s.id + " png");
                if (s.kind == Kind.TANK) h.assertTrue(model.has("render_type") && model.get("render_type").getAsString().equals("minecraft:cutout"), s.id + " cutout");
                else h.assertTrue(!model.has("render_type"), s.id + " no render_type");
            }
            JsonObject item = assetJson("/assets/hbm/models/item/" + s.id + ".json");
            h.assertTrue(item.get("parent").getAsString().equals("hbm:block/" + s.id), s.id + " item model");
            JsonObject loot = assetJson("/data/hbm/loot_tables/blocks/" + s.id + ".json");
            h.assertTrue(loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject()
                    .get("name").getAsString().equals("hbm:" + s.id), s.id + " loot table");
        }
        Set<String> values = new HashSet<>();
        assetJson("/data/hbm/tags/blocks/cm1_mineable.json").getAsJsonArray("values").forEach(e -> values.add(e.getAsString()));
        Set<String> expected = SPECS.stream().map(s -> "hbm:" + s.id).collect(Collectors.toSet());
        h.assertTrue(values.equals(expected) && values.size() == 26, "cm1_mineable " + values);
        boolean referenced = false;
        for (JsonElement e : assetJson("/data/minecraft/tags/blocks/mineable/pickaxe.json").getAsJsonArray("values")) {
            if (e.getAsString().equals("#hbm:cm1_mineable")) referenced = true;
        }
        h.assertTrue(referenced, "pickaxe tag reference");
        h.succeed();
    }

    private static boolean textureExists(String name) {
        return CustomMachineGameTests.class.getResource("/assets/hbm/textures/block/" + name + ".png") != null;
    }

    private static JsonObject assetJson(String path) throws IOException {
        try (InputStream stream = CustomMachineGameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @GameTest(template = "empty", batch = "cm1")
    public static void cmRecipesMatchOriginal(GameTestHelper h) {
        checkRecipe(h, "cm_block", 4, new String[]{" I ", "IPI", " I "}, Map.of('I', stack("ingot_steel"), 'P', stack("plate_cast_steel")));
        for (String variant : MATERIALS) {
            String suffix = variant.equals("steel") ? "" : "_" + variant;
            checkRecipe(h, "cm_sheet" + suffix, 16, new String[]{"BB", "BB"}, Map.of('B', stack("cm_block" + suffix)));
            checkRecipe(h, "cm_tank" + suffix, 4, new String[]{" B ", "BGB", " B "},
                    Map.of('B', stack("cm_block" + suffix), 'G', new ItemStack(Items.GLASS)));
            checkRecipe(h, "cm_port" + suffix, 1, new String[]{"P", "B", "P"},
                    Map.of('P', stack("plate_iron"), 'B', stack("cm_block" + suffix)));
        }
        String[] engineIds = {"cm_engine", "cm_engine_desh", "cm_engine_bismuth"};
        String[] motors = {"motor", "motor_desh", "motor_bismuth"};
        for (int i = 0; i < ENGINES.length; i++) {
            checkRecipe(h, engineIds[i], 1, new String[]{" I ", "IMI", " I "}, Map.of('I', stack("ingot_steel"), 'M', stack(motors[i])));
        }
        String[] circuitIds = {"cm_circuit", "cm_circuit_copper", "cm_circuit_red_copper", "cm_circuit_gold", "cm_circuit_schrabidium"};
        String[] circuits = {"circuit_vacuum_tube", "circuit_analog", "circuit_basic", "circuit_advanced", "circuit_bismoid"};
        for (int i = 0; i < CIRCUITS.length; i++) {
            checkRecipe(h, circuitIds[i], 1, new String[]{" I ", "IMI", " I "}, Map.of('I', stack("ingot_steel"), 'M', stack(circuits[i])));
        }
        checkRecipe(h, "cm_heat", 1, new String[]{"PCP", "PCP", "PCP"}, Map.of('P', stack("plate_polymer"), 'C', stack("ingot_copper")));
        Set<String> registered = h.getLevel().getRecipeManager().getRecipeIds()
                .filter(r -> r.getNamespace().equals(HbmPort.MOD_ID) && r.getPath().startsWith("cm1/"))
                .map(ResourceLocation::getPath).collect(Collectors.toSet());
        h.assertTrue(registered.size() == 22 && !registered.contains("cm1/cm_flux") && !registered.contains("cm1/cm_block_alloy")
                && !registered.contains("cm1/cm_block_desh") && !registered.contains("cm1/cm_block_tcalloy"), "cm1 recipe ids " + registered);
        h.succeed();
    }

    private static void checkRecipe(GameTestHelper h, String result, int count, String[] pattern, Map<Character, ItemStack> keys) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player player) { return true; }
            @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int column = 0; column < pattern[row].length(); column++) {
                char key = pattern[row].charAt(column);
                if (key != ' ') grid.setItem(row * 3 + column, keys.get(key).copy());
            }
        }
        CraftingRecipe recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElse(null);
        h.assertTrue(recipe != null, result + " recipe missing");
        ItemStack out = recipe.assemble(grid, h.getLevel().registryAccess());
        Item expected = ForgeRegistries.ITEMS.getValue(id(result));
        h.assertTrue(expected != null && out.is(expected) && out.getCount() == count, result + " got " + out + " expected " + count);
    }
}
