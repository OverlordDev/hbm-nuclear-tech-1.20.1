package com.hbm.port.block.legacy2;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.machine.foundry.FoundryRegistration;
import com.hbm.port.machine.foundry.ItemScraps;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenShapes;
import com.hbm.port.machine.foundry.MoltenStack;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import com.hbm.port.machine.slopperradiolysis.RtgPellets.Pellet;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the legacy2 slice: registration ids and exact ModBlocks values, the old
 * boiler facing and scrap drop, both legacy blast furnaces' processing, fuel/RTG rules, extension
 * proxy, menus, NBT, the legacy recipe table, thermo bomb conversions/effects/trigger and the
 * blank RoR panel shape, tooltip and crafting recipe.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Legacy2GameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static ResourceLocation id(String path) { return new ResourceLocation("hbm", path); }
    private static Item item(String path) { return ForgeRegistries.ITEMS.getValue(id(path)); }
    private static ItemStack stack(String path) { return new ItemStack(item(path)); }
    private static ItemStack stack(String path, int count) { return new ItemStack(item(path), count); }
    private static Block block(String path) { return ForgeRegistries.BLOCKS.getValue(id(path)); }

    private static boolean place(ServerLevel level, BlockPos abs, Item item, Player player, float yaw) {
        player.setYRot(yaw);
        ItemStack stack = new ItemStack(item);
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        return ((BlockItem) stack.getItem()).place(context).consumesAction();
    }

    private static AbstractContainerMenu dummyMenu() {
        return new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
    }

    /**
     * Destructive radius-30 passes are run at y = 200 in the test cell's own chunk: above every
     * GameTest grid structure (the flat test world surface is near y = -60) but inside the build
     * height, so they stay in loaded chunks and never touch the shared grid or leftover high blocks.
     */
    private static BlockPos high(BlockPos abs) { return new BlockPos(abs.getX(), 200, abs.getZ()); }

    @GameTest(template = "empty", batch = "legacy2")
    public static void registryExactValuesAndIds(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        String[] ids = {"machine_boiler_off", "machine_difurnace_off", "machine_difurnace_extension",
                "machine_difurnace_rtg_off", "therm_endo", "therm_exo", "rbmk_display_blank"};
        float[] hardness = {5.0F, 5.0F, 5.0F, 5.0F, 5.0F, 5.0F, 3.0F};
        float[] resistance = {10.0F, 10.0F, 10.0F, 10.0F, 200.0F, 200.0F, 30.0F};
        BlockPos abs = h.absolutePos(POS);
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, id("legacy2_mineable"));
        for (int i = 0; i < ids.length; i++) {
            ResourceLocation key = id(ids[i]);
            Block b = ForgeRegistries.BLOCKS.getValue(key);
            if (b == null || b.asItem() == Items.AIR || b.asItem() != ForgeRegistries.ITEMS.getValue(key)) {
                h.fail(ids[i] + " block/item registration missing"); return;
            }
            BlockState state = b.defaultBlockState();
            boolean nonOpaque = i == 2 || i == 6;
            if (state.getDestroySpeed(level, abs) != hardness[i] || b.getExplosionResistance() != resistance[i]
                    || state.getSoundType() != SoundType.STONE || state.getLightEmission() != 0
                    || state.canOcclude() == nonOpaque || !state.is(tag)) {
                h.fail(ids[i] + " properties differ: hardness=" + state.getDestroySpeed(level, abs)
                        + " resistance=" + b.getExplosionResistance() + " sound=" + state.getSoundType()
                        + " light=" + state.getLightEmission() + " occludes=" + state.canOcclude() + " tagged=" + state.is(tag));
                return;
            }
        }
        Block on = ForgeRegistries.BLOCKS.getValue(id("machine_difurnace_on"));
        Block rtgOn = ForgeRegistries.BLOCKS.getValue(id("machine_difurnace_rtg_on"));
        if ((on != null && on != Blocks.AIR) || (rtgOn != null && rtgOn != Blocks.AIR)) {
            h.fail("separate _on block ids must not be registered in the port"); return;
        }
        int[] stateCounts = {
                Legacy2Registration.MACHINE_BOILER_OFF.get().getStateDefinition().getPossibleStates().size(),
                Legacy2Registration.MACHINE_DIFURNACE_OFF.get().getStateDefinition().getPossibleStates().size(),
                Legacy2Registration.MACHINE_DIFURNACE_EXTENSION.get().getStateDefinition().getPossibleStates().size(),
                Legacy2Registration.MACHINE_DIFURNACE_RTG_OFF.get().getStateDefinition().getPossibleStates().size(),
                Legacy2Registration.RBMK_DISPLAY_BLANK.get().getStateDefinition().getPossibleStates().size()};
        if (stateCounts[0] != 4 || stateCounts[1] != 16 || stateCounts[2] != 1 || stateCounts[3] != 8 || stateCounts[4] != 4) {
            h.fail("block state counts changed: " + java.util.Arrays.toString(stateCounts)); return;
        }
        BlockState litFurnace = Legacy2Registration.MACHINE_DIFURNACE_OFF.get().defaultBlockState().setValue(LegacyDiFurnaceBlock.LIT, true);
        BlockState litRtg = Legacy2Registration.MACHINE_DIFURNACE_RTG_OFF.get().defaultBlockState().setValue(LegacyDiFurnaceRtgBlock.LIT, true);
        if (litFurnace.getLightEmission() != 15 || litRtg.getLightEmission() != 15) { h.fail("lit state must emit light 15"); return; }
        if (Legacy2Registration.MACHINE_DIFURNACE_EXTENSION.get().defaultBlockState().getRenderShape() != RenderShape.ENTITYBLOCK_ANIMATED) {
            h.fail("extension must use its block entity renderer"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void boilerFacingDropsAndNoTile(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Player player = h.makeMockPlayer();
        float[] yaws = {0F, 90F, 180F, 270F};
        Direction[] expected = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int i = 0; i < yaws.length; i++) {
            if (!place(level, abs, Legacy2Registration.MACHINE_BOILER_OFF_ITEM.get(), player, yaws[i])) {
                h.fail("could not place machine_boiler_off at yaw " + yaws[i]); return;
            }
            BlockState state = level.getBlockState(abs);
            if (!state.is(Legacy2Registration.MACHINE_BOILER_OFF.get()) || state.getValue(LegacyBoilerBlock.FACING) != expected[i]) {
                h.fail("yaw " + yaws[i] + " gave " + state + " instead of " + expected[i]); return;
            }
            if (level.getBlockEntity(abs) != null) { h.fail("old boiler must not create a block entity"); return; }
            level.removeBlock(abs, false);
        }
        level.setBlockAndUpdate(abs, Legacy2Registration.MACHINE_BOILER_OFF.get().defaultBlockState());
        boolean sawMin = false, sawMax = false;
        for (int roll = 0; roll < 128; roll++) {
            List<ItemStack> drops = Block.getDrops(level.getBlockState(abs), level, abs, null);
            if (drops.size() != 1) { h.fail("old boiler must drop one scrap stack, got " + drops.size()); return; }
            ItemStack scrap = drops.get(0);
            if (!scrap.is(FoundryRegistration.SCRAPS) || scrap.getCount() < 3 || scrap.getCount() > 6
                    || scrap.getDamageValue() != MoltenMaterials.STEEL.id()) {
                h.fail("old boiler drop is not 3..6 steel scraps: " + scrap + " damage=" + scrap.getDamageValue()); return;
            }
            MoltenStack contents = ItemScraps.getMats(scrap);
            if (contents == null || contents.material != MoltenMaterials.STEEL || contents.amount != MoltenShapes.INGOT.q(1)) {
                h.fail("each dropped scrap item must hold one steel ingot worth"); return;
            }
            if (scrap.getCount() == 3) sawMin = true;
            if (scrap.getCount() == 6) sawMax = true;
        }
        if (!sawMin || !sawMax) { h.fail("scrap count did not cover the original 3..6 range in 128 rolls"); return; }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnacePlacementTickAndLitContinuity(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Player player = h.makeMockPlayer();
        if (!place(level, abs, Legacy2Registration.MACHINE_DIFURNACE_OFF_ITEM.get(), player, 90F)) {
            h.fail("could not place machine_difurnace_off"); return;
        }
        BlockState state = level.getBlockState(abs);
        if (state.getValue(LegacyDiFurnaceBlock.FACING) != Direction.EAST || state.getValue(LegacyDiFurnaceBlock.LIT) || state.getValue(LegacyDiFurnaceBlock.COVERED)) {
            h.fail("difurnace placement state wrong: " + state); return;
        }
        if (!(level.getBlockEntity(abs) instanceof LegacyDiFurnaceEntity furnace)) { h.fail("difurnace has no entity"); return; }
        if (LegacyDiFurnaceEntity.MAX_FUEL != 12800 || LegacyDiFurnaceEntity.PROCESSING_SPEED != 400) { h.fail("difurnace constants changed"); return; }

        furnace.setItem(0, new ItemStack(Items.IRON_INGOT, 2));
        furnace.setItem(1, new ItemStack(Items.COAL, 2));
        furnace.setItem(2, new ItemStack(Items.COAL_BLOCK));
        LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 1 || furnace.getFuel() != 1999 || furnace.getSideUpper() != 1
                || furnace.getSideLower() != 1 || furnace.getSideFuel() != 1) {
            h.fail("first tick state wrong: progress=" + furnace.getProgress() + " fuel=" + furnace.getFuel()); return;
        }
        state = level.getBlockState(abs);
        if (!state.getValue(LegacyDiFurnaceBlock.LIT) || state.getLightEmission() != 15) { h.fail("difurnace did not light on tick"); return; }
        if (furnace.getDiFurnaceProgressScaled(24) != 1 * 24 / 400 || furnace.getPowerRemainingScaled(52) != 1999 * 52 / 12800) {
            h.fail("scaled GUI values differ from the original formulas"); return;
        }
        for (int i = 0; i < 399; i++) LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 0 || furnace.getFuel() != 1600 || !furnace.getItem(3).is(HbmPort.INGOT_STEEL.get())
                || furnace.getItem(3).getCount() != 1 || !furnace.getItem(0).is(Items.IRON_INGOT) || furnace.getItem(0).getCount() != 1
                || !furnace.getItem(1).is(Items.COAL) || furnace.getItem(1).getCount() != 1) {
            h.fail("400-tick batch result wrong: progress=" + furnace.getProgress() + " fuel=" + furnace.getFuel() + " out=" + furnace.getItem(3)); return;
        }
        if (!level.getBlockState(abs).getValue(LegacyDiFurnaceBlock.LIT)) {
            h.fail("difurnace must stay lit across a batch boundary when it can process again"); return;
        }
        LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 1 || furnace.getFuel() != 1599) { h.fail("second batch did not continue"); return; }
        for (int i = 0; i < 399; i++) LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 0 || !furnace.getItem(0).isEmpty() || !furnace.getItem(1).isEmpty()
                || furnace.getItem(3).getCount() != 2 || level.getBlockState(abs).getValue(LegacyDiFurnaceBlock.LIT)) {
            h.fail("difurnace did not turn off after the last batch: lit=" + level.getBlockState(abs).getValue(LegacyDiFurnaceBlock.LIT)
                    + " out=" + furnace.getItem(3)); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnaceFuelTableAndCapacity(GameTestHelper h) {
        Object[][] fuels = {
                {new ItemStack(Items.COAL), 200}, {new ItemStack(Items.CHARCOAL), 200},
                {new ItemStack(Items.COAL_BLOCK), 2000}, {stack("block_coke"), 4000},
                {stack("block_coke_lignite"), 4000}, {stack("block_coke_petroleum"), 4000},
                {new ItemStack(Items.LAVA_BUCKET), 12800}, {new ItemStack(Items.BLAZE_ROD), 1000},
                {new ItemStack(Items.BLAZE_POWDER), 300}, {new ItemStack(HbmPort.LIGNITE.get()), 150},
                {new ItemStack(HbmPort.POWDER_LIGNITE.get()), 150}, {new ItemStack(HbmPort.POWDER_COAL.get()), 200},
                {new ItemStack(PyroCokerRegistration.COKE_COAL.get()), 400},
                {new ItemStack(PyroCokerRegistration.COKE_LIGNITE.get()), 400},
                {new ItemStack(PyroCokerRegistration.COKE_PETROLEUM.get()), 400},
                {new ItemStack(MissingItems2Registration.item("solid_fuel")), 400},
                {new ItemStack(Items.STONE), 0}, {new ItemStack(Items.IRON_INGOT), 0}};
        for (Object[] fuel : fuels) {
            int power = LegacyDiFurnaceEntity.getItemPower((ItemStack) fuel[0]);
            if (power != (Integer) fuel[1]) { h.fail("fuel " + fuel[0] + " gave " + power + " instead of " + fuel[1]); return; }
        }
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        level.setBlockAndUpdate(abs, Legacy2Registration.MACHINE_DIFURNACE_OFF.get().defaultBlockState());
        if (!(level.getBlockEntity(abs) instanceof LegacyDiFurnaceEntity furnace)) { h.fail("missing entity"); return; }
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT));
        furnace.setItem(1, new ItemStack(Items.COAL));
        furnace.setItem(2, new ItemStack(Items.LAVA_BUCKET));
        LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getFuel() != 12799 || !furnace.getItem(2).is(Items.BUCKET)) {
            h.fail("lava bucket must give 12800 fuel and leave an empty bucket: fuel=" + furnace.getFuel() + " slot=" + furnace.getItem(2)); return;
        }
        furnace.setItem(2, new ItemStack(Items.LAVA_BUCKET));
        LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getFuel() != 12798 || !furnace.getItem(2).is(Items.LAVA_BUCKET) || furnace.getItem(2).getCount() != 1) {
            h.fail("fuel above maxFuel - itemPower must not be consumed: fuel=" + furnace.getFuel() + " slot=" + furnace.getItem(2)); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnaceExtensionCoversAndTriplesProgress(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        BlockPos extAbs = abs.above();
        level.setBlockAndUpdate(extAbs, Legacy2Registration.MACHINE_DIFURNACE_EXTENSION.get().defaultBlockState());
        Player player = h.makeMockPlayer();
        if (!place(level, abs, Legacy2Registration.MACHINE_DIFURNACE_OFF_ITEM.get(), player, 0F)) {
            h.fail("could not place furnace under an existing extension"); return;
        }
        BlockState state = level.getBlockState(abs);
        if (!state.getValue(LegacyDiFurnaceBlock.COVERED)) { h.fail("furnace placed under extension must be covered"); return; }
        LegacyDiFurnaceEntity furnace = (LegacyDiFurnaceEntity) level.getBlockEntity(abs);
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT));
        furnace.setItem(1, new ItemStack(Items.COAL));
        furnace.setItem(2, new ItemStack(Items.COAL_BLOCK));
        LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 3 || furnace.getFuel() != 1999) {
            h.fail("extension must add 3 progress for 1 fuel: progress=" + furnace.getProgress() + " fuel=" + furnace.getFuel()); return;
        }
        for (int i = 0; i < 133; i++) LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 2 || furnace.getFuel() != 1866 || !furnace.getItem(3).is(HbmPort.INGOT_STEEL.get())
                || furnace.getItem(3).getCount() != 1 || !furnace.getItem(0).isEmpty() || !furnace.getItem(1).isEmpty()) {
            h.fail("covered furnace batch wrong: progress=" + furnace.getProgress() + " fuel=" + furnace.getFuel() + " out=" + furnace.getItem(3)); return;
        }
        level.removeBlock(extAbs, false);
        if (level.getBlockState(abs).getValue(LegacyDiFurnaceBlock.COVERED)) { h.fail("removing extension must clear covered"); return; }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnaceExtensionProxyAndMenu(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        BlockPos extAbs = abs.above();
        level.setBlockAndUpdate(abs, Legacy2Registration.MACHINE_DIFURNACE_OFF.get().defaultBlockState());
        level.setBlockAndUpdate(extAbs, Legacy2Registration.MACHINE_DIFURNACE_EXTENSION.get().defaultBlockState());
        LegacyDiFurnaceEntity furnace = (LegacyDiFurnaceEntity) level.getBlockEntity(abs);
        LegacyDiFurnaceExtensionEntity extension = (LegacyDiFurnaceExtensionEntity) level.getBlockEntity(extAbs);
        if (extension == null || extension.getCore() != furnace || LegacyDiFurnaceExtensionBlock.getCore(level, extAbs) != furnace) {
            h.fail("extension does not resolve the core below"); return;
        }
        BlockState extState = level.getBlockState(extAbs);
        if (extState.getCollisionShape(level, extAbs).bounds().equals(AABB.ofSize(Vec3.ZERO, 0, 0, 0))
                || extState.getCollisionShape(level, extAbs).max(Direction.Axis.X) != 1.0D) {
            h.fail("extension must keep a full cube collision shape"); return;
        }
        IItemHandler upHandler = extension.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElse(null);
        if (upHandler == null) { h.fail("extension did not proxy the item capability"); return; }
        ItemStack leftover = upHandler.insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        if (!leftover.isEmpty() || !furnace.getItem(0).is(Items.IRON_INGOT)) { h.fail("proxy insert into upper slot failed"); return; }
        furnace.cycleSide(1);
        if (furnace.getSideLower() != 2) { h.fail("cycleSide(1) did not move lower side to 2"); return; }
        leftover = upHandler.insertItem(1, new ItemStack(Items.COAL), false);
        if (!leftover.is(Items.COAL) || !furnace.getItem(1).isEmpty()) { h.fail("slot 1 must reject UP after cycling"); return; }
        IItemHandler northHandler = extension.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).resolve().orElse(null);
        if (northHandler == null || !northHandler.insertItem(1, new ItemStack(Items.COAL), false).isEmpty() || !furnace.getItem(1).is(Items.COAL)) {
            h.fail("slot 1 must accept NORTH after cycling"); return;
        }
        Player player = h.makeMockPlayer();
        var result = level.getBlockState(extAbs).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(extAbs), Direction.UP, extAbs, false));
        if (result == net.minecraft.world.InteractionResult.PASS) { h.fail("right-clicking the extension must open the core GUI"); return; }
        player.setShiftKeyDown(true);
        if (level.getBlockState(extAbs).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(extAbs), Direction.UP, extAbs, false)) != net.minecraft.world.InteractionResult.PASS) {
            h.fail("sneaking right-click on extension must pass"); return;
        }
        player.setShiftKeyDown(false);

        LegacyDiFurnaceMenu menu = (LegacyDiFurnaceMenu) furnace.createMenu(0, player.getInventory(), player);
        if (menu.slots.size() != 40 || menu.slots.get(3).mayPlace(new ItemStack(Items.IRON_INGOT))) {
            h.fail("difurnace menu slot layout wrong: " + menu.slots.size()); return;
        }
        for (int i = 0; i < 3; i++) furnace.setItem(i, ItemStack.EMPTY);
        for (int i = 4; i < menu.slots.size(); i++) menu.slots.get(i).set(ItemStack.EMPTY);
        menu.clicked(0, 1, ClickType.PICKUP, player);
        if (furnace.getSideUpper() != 2) { h.fail("right-clicking empty input slot 0 must cycle sideUpper"); return; }
        menu.slots.get(4).set(new ItemStack(Items.IRON_INGOT, 2));
        ItemStack moved = menu.quickMoveStack(player, 4);
        if (moved.isEmpty() || !furnace.getItem(0).is(Items.IRON_INGOT) || furnace.getItem(0).getCount() != 2) {
            h.fail("shift-click into difurnace input failed: slot0=" + furnace.getItem(0)); return;
        }
        LegacyDiFurnaceMenu client = new LegacyDiFurnaceMenu(0, player.getInventory());
        if (client.slots.size() != 40) { h.fail("client-side difurnace menu layout wrong"); return; }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnaceNbtRoundTrip(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        level.setBlockAndUpdate(abs, Legacy2Registration.MACHINE_DIFURNACE_OFF.get().defaultBlockState());
        LegacyDiFurnaceEntity furnace = (LegacyDiFurnaceEntity) level.getBlockEntity(abs);
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        furnace.setItem(1, new ItemStack(Items.COAL, 4));
        furnace.setItem(2, new ItemStack(Items.COAL_BLOCK, 2));
        furnace.setItem(3, new ItemStack(HbmPort.INGOT_STEEL.get(), 3));
        furnace.setCustomName("Legacy Test");
        furnace.cycleSide(0);
        furnace.cycleSide(1);
        furnace.cycleSide(2);
        LegacyDiFurnaceEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        CompoundTag tag = furnace.saveWithoutMetadata();
        if (!tag.contains("powerTime") || !tag.contains("cookTime") || tag.getByteArray("modes").length != 3
                || !tag.contains("items") || !"Legacy Test".equals(tag.getString("name"))) {
            h.fail("original NBT keys missing: " + tag); return;
        }
        LegacyDiFurnaceEntity restored = new LegacyDiFurnaceEntity(abs, furnace.getBlockState());
        restored.load(tag);
        if (restored.getProgress() != furnace.getProgress() || restored.getFuel() != furnace.getFuel()
                || restored.getSideUpper() != 2 || restored.getSideLower() != 2 || restored.getSideFuel() != 2
                || restored.getItem(0).getCount() != 5 || !restored.getItem(3).is(HbmPort.INGOT_STEEL.get())
                || restored.getItem(3).getCount() != 3 || !restored.getDisplayName().getString().equals("Legacy Test")) {
            h.fail("difurnace NBT round trip mismatch: " + restored.getDisplayName().getString() + " fuel=" + restored.getFuel()); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnaceRecipeTable(GameTestHelper h) {
        if (LegacyBlastRecipes.recipeCount() != 10) { h.fail("expected 10 ported legacy blast recipes, got " + LegacyBlastRecipes.recipeCount()); return; }
        List<Object[]> cases = new ArrayList<>();
        cases.add(new Object[]{new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COAL), "ingot_steel", 1});
        cases.add(new Object[]{stack("plate_iron"), stack("coke_coal"), "ingot_steel", 1});
        cases.add(new Object[]{stack("powder_iron"), stack("coke_lignite"), "ingot_steel", 1});
        cases.add(new Object[]{new ItemStack(Items.IRON_INGOT), stack("coke_petroleum"), "ingot_steel", 1});
        cases.add(new Object[]{stack("ore_gneiss_iron"), new ItemStack(Items.COAL), "ingot_steel", 2});
        cases.add(new Object[]{stack("ore_gneiss_iron"), stack("coke_coal"), "ingot_steel", 3});
        cases.add(new Object[]{new ItemStack(Blocks.IRON_ORE), new ItemStack(HbmPort.POWDER_FLUX.get()), "ingot_steel", 3});
        cases.add(new Object[]{new ItemStack(Blocks.IRON_ORE), stack("powder_coal"), "ingot_steel", 2});
        cases.add(new Object[]{stack("ingot_copper"), new ItemStack(Items.REDSTONE), "ingot_red_copper", 2});
        cases.add(new Object[]{stack("powder_copper"), new ItemStack(Items.REDSTONE), "ingot_red_copper", 2});
        cases.add(new Object[]{stack("ingot_tungsten"), stack("nugget_schrabidium"), "ingot_magnetized_tungsten", 1});
        ItemStack gasCanister = new ItemStack(ContainerRegistration.FLUID_CANISTER_FULL);
        FluidContainerItem.setFluid(gasCanister, HbmFluids.GASOLINE);
        cases.add(new Object[]{gasCanister, new ItemStack(Items.SLIME_BALL), "canister_napalm", 1});
        cases.add(new Object[]{stack("ingot_steel"), stack("nugget_technetium"), "ingot_tcalloy", 1});
        cases.add(new Object[]{stack("plate_gold"), stack("plate_mixed"), "plate_paa", 2});
        for (Object[] entry : cases) {
            ItemStack in1 = (ItemStack) entry[0];
            ItemStack in2 = (ItemStack) entry[1];
            ItemStack expect = stack((String) entry[2], (Integer) entry[3]);
            ItemStack out = LegacyBlastRecipes.getOutput(in1, in2);
            ItemStack swapped = LegacyBlastRecipes.getOutput(in2, in1);
            if (!ItemStack.isSameItemSameTags(out, expect) || out.getCount() != expect.getCount()
                    || !ItemStack.isSameItemSameTags(swapped, expect) || swapped.getCount() != expect.getCount()) {
                h.fail("legacy recipe " + in1 + " + " + in2 + " gave " + out + " (swapped " + swapped + "), expected " + expect); return;
            }
        }
        if (!LegacyBlastRecipes.getOutput(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE)).isEmpty()
                || !LegacyBlastRecipes.getOutput(new ItemStack(Items.GOLD_INGOT), stack("plate_mixed")).isEmpty()) {
            h.fail("legacy recipes accepted an unlisted pair"); return;
        }
        ItemStack wrongFluid = new ItemStack(ContainerRegistration.FLUID_CANISTER_FULL);
        FluidContainerItem.setFluid(wrongFluid, HbmFluids.DIESEL);
        if (!LegacyBlastRecipes.getOutput(wrongFluid, new ItemStack(Items.SLIME_BALL)).isEmpty()) {
            h.fail("canister with non-gasoline fluid must not make napalm"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnaceRtgProcessingThresholdAndSlots(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Player player = h.makeMockPlayer();
        if (!place(level, abs, Legacy2Registration.MACHINE_DIFURNACE_RTG_OFF_ITEM.get(), player, 0F)) {
            h.fail("could not place machine_difurnace_rtg_off"); return;
        }
        if (level.getBlockState(abs).getValue(LegacyDiFurnaceRtgBlock.FACING) != Direction.NORTH) { h.fail("rtg furnace facing"); return; }
        LegacyDiFurnaceRtgEntity furnace = (LegacyDiFurnaceRtgEntity) level.getBlockEntity(abs);
        if (LegacyDiFurnaceRtgEntity.TIME_REQUIRED != 1200 || LegacyDiFurnaceRtgEntity.MIN_HEAT != 15) { h.fail("rtg constants changed"); return; }
        furnace.setItem(0, new ItemStack(Items.IRON_INGOT));
        furnace.setItem(1, new ItemStack(Items.COAL));
        furnace.setItem(3, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.WEAK)));
        LegacyDiFurnaceRtgEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 0 || level.getBlockState(abs).getValue(LegacyDiFurnaceRtgBlock.LIT) || furnace.getPower() != 5) {
            h.fail("5 heat must not run the RTG furnace: progress=" + furnace.getProgress() + " power=" + furnace.getPower()); return;
        }
        furnace.setItem(3, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.STRONTIUM)));
        LegacyDiFurnaceRtgEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 15 || furnace.getPower() != 15 || !level.getBlockState(abs).getValue(LegacyDiFurnaceRtgBlock.LIT)) {
            h.fail("15 heat must advance 15 progress per tick: progress=" + furnace.getProgress() + " power=" + furnace.getPower()); return;
        }
        if (level.getBlockState(abs).getLightEmission() != 15) { h.fail("lit RTG furnace must emit light 15"); return; }
        for (int i = 0; i < 79; i++) LegacyDiFurnaceRtgEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        if (furnace.getProgress() != 0 || !furnace.getItem(2).is(HbmPort.INGOT_STEEL.get()) || furnace.getItem(2).getCount() != 1
                || !furnace.getItem(0).isEmpty() || !furnace.getItem(1).isEmpty()
                || !(furnace.getItem(3).getItem() instanceof RtgPelletItem)) {
            h.fail("RTG batch result wrong: progress=" + furnace.getProgress() + " out=" + furnace.getItem(2)); return;
        }
        if (furnace.canProcess()) { h.fail("empty inputs reported canProcess"); return; }

        furnace.setItem(0, new ItemStack(Items.IRON_INGOT));
        furnace.setItem(1, new ItemStack(Items.COAL));
        furnace.setItem(2, new ItemStack(Items.DIRT));
        furnace.setItem(3, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.GOLD)));
        if (furnace.canProcess()) { h.fail("different output item must block processing"); return; }
        furnace.setItem(2, ItemStack.EMPTY);
        if (!furnace.canProcess()) { h.fail("valid inputs with output room and gold pellet should process"); return; }
        if (!furnace.isItemValidForSlot(3, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.GOLD)))
                || furnace.isItemValidForSlot(0, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.GOLD)))
                || furnace.isItemValidForSlot(2, new ItemStack(Items.IRON_INGOT))
                || !furnace.isItemValidForSlot(3, new ItemStack(Items.DIRT))
                || furnace.canExtractItem(3, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.GOLD)), 1)
                || !furnace.canExtractItem(3, new ItemStack(Items.DIRT), 1)
                || !furnace.canExtractItem(2, new ItemStack(Items.IRON_INGOT), 1)
                || furnace.canExtractItem(0, new ItemStack(Items.IRON_INGOT), 1)) {
            h.fail("RTG slot validity/extraction rules differ from the original"); return;
        }
        if (!furnace.canInsertItem(0, new ItemStack(Items.IRON_INGOT), 1) || furnace.canInsertItem(0, new ItemStack(Items.IRON_INGOT), 0)
                || !furnace.canInsertItem(1, new ItemStack(Items.COAL), 1)) {
            h.fail("RTG side insertion defaults (UP) wrong"); return;
        }
        furnace.cycleSide(0);
        furnace.cycleSide(1);
        if (furnace.canInsertItem(0, new ItemStack(Items.IRON_INGOT), 1) || !furnace.canInsertItem(0, new ItemStack(Items.IRON_INGOT), 2)) {
            h.fail("RTG slot 0 side cycling wrong"); return;
        }
        IItemHandler up = furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElse(null);
        IItemHandler north = furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).resolve().orElse(null);
        if (up == null || north == null) { h.fail("RTG item capability missing"); return; }
        furnace.setItem(0, ItemStack.EMPTY);
        furnace.setItem(1, ItemStack.EMPTY);
        ItemStack rejected = up.insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        if (!rejected.is(Items.IRON_INGOT) || !furnace.getItem(0).isEmpty()) { h.fail("UP handler must reject slot 0 after cycling to NORTH"); return; }
        ItemStack accepted = north.insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        if (!accepted.isEmpty() || !furnace.getItem(0).is(Items.IRON_INGOT)) { h.fail("NORTH handler must accept slot 0"); return; }
        furnace.setItem(3, ItemStack.EMPTY);
        ItemStack pelletR = north.insertItem(3, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.GOLD)), false);
        if (!pelletR.isEmpty() || !(furnace.getItem(3).getItem() instanceof RtgPelletItem)) { h.fail("pellet insertion via handler failed"); return; }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void difurnaceRtgMenuAndNbt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        level.setBlockAndUpdate(abs, Legacy2Registration.MACHINE_DIFURNACE_RTG_OFF.get().defaultBlockState());
        LegacyDiFurnaceRtgEntity furnace = (LegacyDiFurnaceRtgEntity) level.getBlockEntity(abs);
        Player player = h.makeMockPlayer();
        LegacyDiFurnaceRtgMenu menu = (LegacyDiFurnaceRtgMenu) furnace.createMenu(0, player.getInventory(), player);
        if (menu.slots.size() != 45 || menu.slots.get(2).mayPlace(new ItemStack(Items.IRON_INGOT))) {
            h.fail("RTG menu slot layout wrong: " + menu.slots.size()); return;
        }
        for (int i = 9; i < menu.slots.size(); i++) menu.slots.get(i).set(ItemStack.EMPTY);
        menu.slots.get(9).set(new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.GOLD)));
        if (menu.quickMoveStack(player, 9).isEmpty() || !(furnace.getItem(3).getItem() instanceof RtgPelletItem)) {
            h.fail("shift-click must route pellets into slots 3..8"); return;
        }
        menu.slots.get(10).set(new ItemStack(Items.IRON_INGOT));
        if (menu.quickMoveStack(player, 10).isEmpty() || !furnace.getItem(0).is(Items.IRON_INGOT)) {
            h.fail("shift-click must route non-pellets into slots 0..2"); return;
        }
        furnace.setItem(0, ItemStack.EMPTY);
        furnace.setItem(1, ItemStack.EMPTY);
        menu.clicked(0, 1, ClickType.PICKUP, player);
        menu.clicked(1, 1, ClickType.PICKUP, player);
        if (furnace.getSideUpper() != 2 || furnace.getSideLower() != 2) { h.fail("RTG menu right-click side cycling failed"); return; }
        LegacyDiFurnaceRtgMenu client = new LegacyDiFurnaceRtgMenu(0, player.getInventory());
        if (client.slots.size() != 45) { h.fail("client-side RTG menu layout wrong"); return; }
        furnace.setItem(1, new ItemStack(Items.COAL, 2));
        furnace.setItem(2, new ItemStack(HbmPort.INGOT_STEEL.get(), 3));
        furnace.setItem(4, new ItemStack(SlopperRadiolysisRegistration.pellet(Pellet.STRONTIUM)));
        furnace.setCustomName("RTG Test");
        LegacyDiFurnaceRtgEntity.serverTick(level, abs, level.getBlockState(abs), furnace);
        CompoundTag tag = furnace.saveWithoutMetadata();
        if (!tag.contains("progress") || !tag.contains("speed") || tag.getByteArray("modes").length != 2 || !tag.contains("items")) {
            h.fail("RTG NBT keys missing: " + tag); return;
        }
        LegacyDiFurnaceRtgEntity restored = new LegacyDiFurnaceRtgEntity(abs, furnace.getBlockState());
        restored.load(tag);
        if (restored.getProgress() != furnace.getProgress() || restored.getProcessSpeed() != furnace.getProcessSpeed()
                || restored.getSideUpper() != 2 || restored.getSideLower() != 2
                || !restored.getItem(2).is(HbmPort.INGOT_STEEL.get()) || restored.getItem(2).getCount() != 3
                || !restored.getItem(4).is(SlopperRadiolysisRegistration.pellet(Pellet.STRONTIUM))
                || !restored.getDisplayName().getString().equals("RTG Test")) {
            h.fail("RTG NBT round trip mismatch"); return;
        }
        h.succeed();
    }

    private static void expect(ServerLevel level, BlockPos abs, Block input, Block expected, GameTestHelper h, String kind) {
        level.setBlockAndUpdate(abs, input.defaultBlockState());
        if (kind.equals("freeze")) LegacyThermoExplosion.freezeDest(level, abs); else LegacyThermoExplosion.scorchDest(level, abs);
        if (!level.getBlockState(abs).is(expected)) {
            h.fail(kind + "Dest(" + input + ") produced " + level.getBlockState(abs) + " instead of " + expected); return;
        }
    }

    /** All destructive radius-30 passes run sequentially in this one test, 110 blocks above its cell. */
    @GameTest(template = "empty", batch = "legacy2")
    public static void thermoConversionsDropsAndTrigger(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Block endo = Legacy2Registration.THERM_ENDO.get();
        Block exo = Legacy2Registration.THERM_EXO.get();
        for (Block b : List.of(endo, exo)) {
            List<ItemStack> drops = Block.getDrops(b.defaultBlockState(), level, abs, null);
            if (drops.size() != 1 || !drops.get(0).is(b.asItem())) { h.fail("thermo bomb must drop itself: " + drops); return; }
        }
        Object[][] freeze = {
                {Blocks.STONE, Blocks.PACKED_ICE}, {Blocks.COBBLESTONE, Blocks.PACKED_ICE},
                {Blocks.STONE_BRICKS, Blocks.PACKED_ICE}, {Blocks.GRASS_BLOCK, DecoRegistration.FROZEN_GRASS.get()},
                {Blocks.DIRT, DecoRegistration.FROZEN_DIRT.get()}, {Blocks.OAK_LOG, DecoRegistration.FROZEN_LOG.get()},
                {Blocks.OAK_PLANKS, DecoRegistration.FROZEN_PLANKS.get()}, {DecoRegistration.WASTE_LOG.get(), DecoRegistration.FROZEN_LOG.get()},
                {DecoRegistration.WASTE_PLANKS.get(), DecoRegistration.FROZEN_PLANKS.get()}, {Blocks.OAK_LEAVES, Blocks.SNOW_BLOCK},
                {Blocks.LAVA, Blocks.OBSIDIAN}, {Blocks.WATER, Blocks.ICE}};
        for (Object[] pair : freeze) {
            expect(level, abs, (Block) pair[0], (Block) pair[1], h, "freeze");
            if (!h.getLevel().getBlockState(abs).is((Block) pair[1])) return;
        }
        Object[][] scorch = {
                {Blocks.GRASS_BLOCK, Blocks.DIRT}, {DecoRegistration.FROZEN_GRASS.get(), Blocks.DIRT},
                {Blocks.DIRT, Blocks.NETHERRACK}, {DecoRegistration.FROZEN_DIRT.get(), Blocks.DIRT},
                {Blocks.NETHERRACK, Blocks.LAVA}, {Blocks.OAK_LOG, DecoRegistration.WASTE_LOG.get()},
                {Blocks.OAK_PLANKS, DecoRegistration.WASTE_PLANKS.get()}, {Blocks.STONE, Blocks.LAVA},
                {Blocks.COBBLESTONE, Blocks.LAVA}, {Blocks.STONE_BRICKS, Blocks.LAVA}, {Blocks.OBSIDIAN, Blocks.LAVA},
                {Blocks.OAK_LEAVES, Blocks.AIR}, {Blocks.WATER, Blocks.AIR}, {Blocks.PACKED_ICE, Blocks.WATER},
                {Blocks.ICE, Blocks.AIR}};
        for (Object[] pair : scorch) {
            expect(level, abs, (Block) pair[0], (Block) pair[1], h, "scorch");
            if (!h.getLevel().getBlockState(abs).is((Block) pair[1])) return;
        }
        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        BlockPos high = high(abs);
        level.setBlockAndUpdate(high, Blocks.STONE.defaultBlockState());
        LegacyThermoExplosion.freeze(level, high.getX(), high.getY(), high.getZ(), 15);
        if (!level.getBlockState(high).is(Blocks.PACKED_ICE)) { h.fail("freeze(15) did not convert adjacent stone"); return; }
        level.setBlockAndUpdate(high, Blocks.STONE.defaultBlockState());
        BlockState beforeScorch = level.getBlockState(high);
        LegacyThermoExplosion.scorch(level, high.getX(), high.getY(), high.getZ(), 15);
        if (!level.getBlockState(high).is(Blocks.LAVA)) {
            h.fail("scorch(15) did not convert adjacent stone: before=" + beforeScorch + " after=" + level.getBlockState(high)
                    + " high=" + high + " abs=" + abs + " y=" + high.getY()); return;
        }
        level.setBlockAndUpdate(high, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(high, endo.defaultBlockState());
        BombBlock.BombReturnCode code = ((BombBlock) endo).explode(level, high);
        if (code != BombBlock.BombReturnCode.DETONATED || !level.getBlockState(high).isAir()) {
            h.fail("therm_endo explode must return DETONATED and clear the block: " + code); return;
        }
        level.setBlockAndUpdate(high, exo.defaultBlockState());
        level.setBlockAndUpdate(high.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (!level.getBlockState(high).isAir()) { h.fail("therm_exo must detonate when powered"); return; }
        level.setBlockAndUpdate(high.east(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(high, endo.defaultBlockState());
        level.setBlockAndUpdate(high.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (!level.getBlockState(high).isAir()) { h.fail("therm_endo must detonate when powered"); return; }
        level.setBlockAndUpdate(high.east(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(high, exo.defaultBlockState());
        if (((BombBlock) exo).explode(level, high) != BombBlock.BombReturnCode.DETONATED || !level.getBlockState(high).isAir()) {
            h.fail("therm_exo explode failed"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void thermoEntityEffects(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Zombie zombie = h.spawn(EntityType.ZOMBIE, POS);
        LegacyThermoExplosion.setEntitiesOnFire(level, abs.getX() + 0.5D, abs.getY(), abs.getZ() + 0.5D, 20);
        MobEffectInstance weakness = zombie.getEffect(MobEffects.WEAKNESS);
        if (weakness == null || weakness.getAmplifier() != 4 || weakness.getDuration() != 15 * 20
                || zombie.getRemainingFireTicks() <= 0) {
            h.fail("setEntitiesOnFire must give weakness 4 for 300 ticks and set on fire"); return;
        }
        LegacyThermoExplosion.freezer(level, abs.getX(), abs.getY(), abs.getZ(), 20);
        MobEffectInstance frozenWeakness = zombie.getEffect(MobEffects.WEAKNESS);
        MobEffectInstance slowness = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        MobEffectInstance digSlow = zombie.getEffect(MobEffects.DIG_SLOWDOWN);
        if (frozenWeakness == null || frozenWeakness.getAmplifier() != 4 || frozenWeakness.getDuration() != 2 * 60 * 20
                || slowness == null || slowness.getAmplifier() != 2 || slowness.getDuration() != 90 * 20
                || digSlow == null || digSlow.getAmplifier() != 2 || digSlow.getDuration() != 3 * 60 * 20) {
            h.fail("freezer potion effects differ from weakness 2400/4, slowness 1800/2, dig slowdown 3600/2"); return;
        }
        if (!level.getBlockState(abs).is(Blocks.ICE) || !level.getBlockState(abs.above()).is(Blocks.ICE)
                || !level.getBlockState(abs.west()).is(Blocks.ICE) || !level.getBlockState(abs.west(2)).is(Blocks.ICE)
                || !level.getBlockState(abs.north()).is(Blocks.ICE) || !level.getBlockState(abs.south()).is(Blocks.ICE)
                || level.getBlockState(abs.east()).is(Blocks.ICE)) {
            h.fail("freezer did not place ice in the original -2..0 x, 0..2 y, -1..1 z box"); return;
        }
        zombie.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy2")
    public static void rbmkBlankPanelShapeTooltipAndCrafting(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Block blank = Legacy2Registration.RBMK_DISPLAY_BLANK.get();
        Player player = h.makeMockPlayer();
        float[] yaws = {0F, 90F, 180F, 270F};
        Direction[] expected = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        double[][] boxes = {{0, 0.25D, 1, 1}, {0, 0, 0.75D, 1}, {0, 0, 1, 0.75D}, {0.25D, 0, 1, 1}};
        for (int i = 0; i < yaws.length; i++) {
            if (!place(level, abs, Legacy2Registration.RBMK_DISPLAY_BLANK_ITEM.get(), player, yaws[i])) {
                h.fail("could not place rbmk_display_blank at yaw " + yaws[i]); return;
            }
            BlockState state = level.getBlockState(abs);
            if (!state.is(blank) || state.getValue(LegacyRbmkBlankPanelBlock.FACING) != expected[i]) {
                h.fail("blank panel yaw " + yaws[i] + " gave " + state); return;
            }
            if (level.getBlockEntity(abs) != null) { h.fail("blank panel must not create a tile entity"); return; }
            AABB box = state.getShape(level, abs).bounds();
            AABB collision = state.getCollisionShape(level, abs).bounds();
            double minX = boxes[i][0], minZ = boxes[i][1], maxX = boxes[i][2], maxZ = boxes[i][3];
            if (Math.abs(box.minX - minX) > 1e-6 || Math.abs(box.minZ - minZ) > 1e-6 || Math.abs(box.maxX - maxX) > 1e-6
                    || Math.abs(box.minZ - minZ) > 1e-6 || Math.abs(box.maxZ - maxZ) > 1e-6 || Math.abs(box.minY) > 1e-6
                    || Math.abs(box.maxY - 1.0D) > 1e-6 || !box.equals(collision)) {
                h.fail("blank panel " + expected[i] + " bounds " + box + " collision " + collision); return;
            }
            level.removeBlock(abs, false);
        }
        level.setBlockAndUpdate(abs, blank.defaultBlockState().setValue(LegacyRbmkBlankPanelBlock.FACING, Direction.NORTH));
        List<ItemStack> drops = Block.getDrops(level.getBlockState(abs), level, abs, null);
        if (drops.size() != 1 || !drops.get(0).is(blank.asItem())) { h.fail("blank panel must drop itself"); return; }
        List<Component> lines = new ArrayList<>();
        blank.appendHoverText(new ItemStack(blank), level, lines, TooltipFlag.Default.NORMAL);
        if (lines.isEmpty() || !lines.get(0).getString().equals(Component.translatable("block.hbm.rbmk_display_blank.desc").getString())) {
            h.fail("blank panel tooltip missing description: " + lines); return;
        }
        CraftingRecipe recipe = (CraftingRecipe) level.getRecipeManager().byKey(id("legacy2/rbmk_display_blank")).orElse(null);
        if (recipe == null) { h.fail("rbmk_display_blank crafting recipe missing"); return; }
        TransientCraftingContainer grid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        grid.setItem(0, new ItemStack(MissingItemsRegistration.item("ingot_boron")));
        grid.setItem(3, new ItemStack(item("concrete_asbestos")));
        ItemStack result = recipe.assemble(grid, level.registryAccess());
        if (!recipe.matches(grid, level) || !result.is(blank.asItem()) || result.getCount() != 8) {
            h.fail("rbmk_display_blank recipe must take boron ingot + concrete_asbestos and give 8: " + result); return;
        }
        grid.setItem(0, new ItemStack(Items.IRON_INGOT));
        if (recipe.matches(grid, level)) { h.fail("rbmk_display_blank recipe accepted iron instead of boron"); return; }
        h.succeed();
    }
}
