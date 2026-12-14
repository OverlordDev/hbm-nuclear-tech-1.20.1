package com.hbm.port.block.crate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Crate2GameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final String[] WEAPON_IDS = {"gun_light_revolver", "gun_maresleg", "gun_heavy_revolver",
            "gun_greasegun", "gun_liberator", "gun_flaregun", "gun_panzerschreck", "gun_fliegerfaust"};
    private static final int[] WEAPON_WEIGHTS = {10, 7, 5, 5, 2, 8, 1, 2};

    private static Block check(GameTestHelper h, String id, float hardness, float resistance, SoundType sound, boolean requiresTool) {
        ResourceLocation key = new ResourceLocation("hbm", id);
        Block block = ForgeRegistries.BLOCKS.getValue(key);
        h.assertTrue(block != null && block.asItem() == ForgeRegistries.ITEMS.getValue(key), id + " registration");
        BlockState state = block.defaultBlockState();
        h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == hardness, id + " hardness");
        h.assertTrue(block.getExplosionResistance() == resistance, id + " resistance");
        h.assertTrue(state.getSoundType() == sound && state.requiresCorrectToolForDrops() == requiresTool, id + " sound/tool");
        return block;
    }

    private static String path(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key == null ? "" : key.getPath();
    }

    private static ItemStack hbm(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static List<ItemEntity> drops(GameTestHelper h, BlockPos abs, double radius) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(radius));
    }

    private static int playerCount(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) count += stack.getCount();
        return count;
    }

    private static int crateCount(DroneCrateEntity crate, Item item) {
        int count = 0;
        for (int i = 0; i < crate.getContainerSize(); i++) if (crate.getItem(i).is(item)) count += crate.getItem(i).getCount();
        return count;
    }

    @GameTest(template = "empty")
    public static void weaponCrateMatchesOriginal(GameTestHelper h) {
        Block block = check(h, "crate_weapon", 5.0F, 10.0F, SoundType.WOOD, false);
        h.assertTrue(block instanceof FallingBlock && !block.defaultBlockState().hasBlockEntity(), "weapon crate gravity");
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        var selfDrop = Block.getDrops(level.getBlockState(abs), level, abs, null);
        h.assertTrue(selfDrop.size() == 1 && selfDrop.get(0).is(block.asItem()), "weapon crate self-drop");

        Map<String, Integer> counts = new HashMap<>();
        for (ItemStack stack : CrateLoot.WEAPON.pool()) counts.merge(path(stack), 1, Integer::sum);
        int expectedTotal = 0;
        for (int i = 0; i < WEAPON_IDS.length; i++) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", WEAPON_IDS[i]));
            int expected = item == null || item == Items.AIR ? 0 : WEAPON_WEIGHTS[i];
            expectedTotal += expected;
            h.assertTrue(counts.getOrDefault(WEAPON_IDS[i], 0) == expected, WEAPON_IDS[i] + " weight");
        }
        h.assertTrue(counts.values().stream().mapToInt(Integer::intValue).sum() == expectedTotal, "unexpected weapon pool entries " + counts);

        RandomSource random = RandomSource.create(4242);
        boolean sawOne = false, sawTwo = false, sawJackpot = false;
        for (int i = 0; i < 1500; i++) {
            List<ItemStack> roll = CrateLoot.WEAPON.contents(random);
            int size = roll.size();
            if (size == 25) sawJackpot = true;
            else if (size == 1) sawOne = true;
            else if (size == 2) sawTwo = true;
            h.assertTrue(size == 25 || size == 1 || size == 2, "weapon roll count " + size);
            for (ItemStack stack : roll) {
                h.assertTrue(stack.getCount() == 1 && List.of(WEAPON_IDS).contains(path(stack)), "weapon roll item " + stack);
            }
        }
        h.assertTrue(sawOne && sawTwo && sawJackpot, "weapon draw sizes not all observed");

        Player player = h.makeMockPlayer();
        BlockState state = level.getBlockState(abs);
        var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        h.assertTrue(!state.use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction(), "empty hand opened weapon crate");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CrateRegistration.CROWBAR.get()));
        h.assertTrue(state.use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction() && level.isEmptyBlock(abs), "crowbar did not open weapon crate");
        List<ItemEntity> opened = drops(h, abs, 2);
        h.assertTrue(opened.size() >= 1 && opened.size() <= 25, "weapon crate opened drops " + opened.size());
        for (ItemEntity entity : opened) {
            h.assertTrue(List.of(WEAPON_IDS).contains(path(entity.getItem())) && entity.getItem().getCount() == 1, "weapon crate dropped " + entity.getItem());
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void supplyCratePacksOriginalNbt(GameTestHelper h) {
        Block block = check(h, "crate_supply", 1.0F, 2.5F, SoundType.WOOD, false);
        h.assertTrue(!(block instanceof FallingBlock), "supply crate gravity");
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        BlockState state = level.getBlockState(abs);
        h.assertTrue(level.getBlockEntity(abs) instanceof SupplyCrateEntity, "supply crate block entity");
        SupplyCrateEntity crate = (SupplyCrateEntity) level.getBlockEntity(abs);
        Player player = h.makeMockPlayer();
        player.getAbilities().instabuild = false;

        ItemStack packed = new ItemStack(block);
        CompoundTag tag = packed.getOrCreateTag();
        tag.put("slot0", new ItemStack(Items.APPLE, 12).save(new CompoundTag()));
        tag.put("slot2", new ItemStack(Items.DIAMOND, 5).save(new CompoundTag()));
        tag.putInt("amount", 3);
        block.setPlacedBy(level, abs, state, player, packed);
        h.assertTrue(crate.items.size() == 3 && crate.items.get(0).is(Items.APPLE) && crate.items.get(0).getCount() == 12
                && crate.items.get(1).isEmpty() && crate.items.get(2).is(Items.DIAMOND) && crate.items.get(2).getCount() == 5, "supply crate unpack");
        CompoundTag saved = crate.saveWithoutMetadata();
        crate.items.clear();
        crate.load(saved);
        h.assertTrue(crate.items.size() == 3 && crate.items.get(0).getCount() == 12 && crate.items.get(1).isEmpty() && crate.items.get(2).getCount() == 5, "supply crate world save");
        h.assertTrue(Block.getDrops(state, level, abs, crate).isEmpty(), "non-player supply crate drop");
        SupplyCrateEntity empty = new SupplyCrateEntity(abs, block.defaultBlockState());
        ItemStack emptyPack = empty.pack();
        h.assertTrue(emptyPack.is(block.asItem()) && emptyPack.hasTag() && emptyPack.getTag().getInt("amount") == 0, "empty supply crate pack amount");

        block.onDestroyedByPlayer(state, level, abs, player, true, level.getFluidState(abs));
        block.playerDestroy(level, player, abs, state, crate, new ItemStack(Items.IRON_PICKAXE));
        List<ItemEntity> harvested = drops(h, abs, 1.5);
        h.assertTrue(harvested.size() == 1 && harvested.get(0).getItem().is(block.asItem()), "supply crate harvest drops " + harvested);
        CompoundTag dropTag = harvested.get(0).getItem().getTag();
        h.assertTrue(dropTag != null && dropTag.getInt("amount") == 3 && !dropTag.contains("slot1")
                && ItemStack.of(dropTag.getCompound("slot0")).getCount() == 12 && ItemStack.of(dropTag.getCompound("slot2")).is(Items.DIAMOND), "supply crate packed slotN");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void supplyCrateCrowbarDropsContents(GameTestHelper h) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "crate_supply"));
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        SupplyCrateEntity crate = (SupplyCrateEntity) level.getBlockEntity(abs);
        crate.items.add(new ItemStack(Items.APPLE, 3));
        crate.items.add(ItemStack.EMPTY);
        crate.items.add(new ItemStack(Items.DIAMOND));
        Player player = h.makeMockPlayer();
        BlockState state = level.getBlockState(abs);
        var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        h.assertTrue(!state.use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction() && !level.isEmptyBlock(abs), "empty hand removed supply crate");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CrateRegistration.CROWBAR.get()));
        h.assertTrue(state.use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction() && level.isEmptyBlock(abs), "crowbar did not remove supply crate");
        List<ItemEntity> opened = drops(h, abs, 2);
        h.assertTrue(opened.size() == 2, "supply crate crowbar drops " + opened.size());
        int apples = 0;
        boolean diamond = false;
        for (ItemEntity entity : opened) {
            if (entity.getItem().is(Items.APPLE)) apples += entity.getItem().getCount();
            if (entity.getItem().is(Items.DIAMOND)) diamond = true;
        }
        h.assertTrue(apples == 3 && diamond, "supply crate crowbar item amounts");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void tungstenCrateValuesLayoutAndMenu(GameTestHelper h) {
        Block block = check(h, "crate_tungsten", 7.5F, 300.0F, SoundType.METAL, true);
        h.assertTrue(block instanceof BlockStorageCrate storage && storage.size == 27, "tungsten slot count");
        h.assertTrue(block.asItem() instanceof StorageCrateItem, "tungsten storage item");
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        BlockState state = level.getBlockState(abs);
        h.assertTrue(level.getBlockEntity(abs) instanceof TungstenCrateEntity && state.getValue(TungstenCrateBlock.HOT) == false, "tungsten block entity or initial heat");
        TungstenCrateEntity entity = (TungstenCrateEntity) level.getBlockEntity(abs);
        h.assertTrue(entity.defaultTitle().getContents() instanceof TranslatableContents title && title.getKey().equals("container.hbm.crateTungsten"), "tungsten default title");

        Player player = h.makeMockPlayer();
        ItemStack item = new ItemStack(block);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var held = ((StorageCrateItem) item.getItem()).held(player, InteractionHand.MAIN_HAND);
        var menu = new CrateMenu(1, player.getInventory(), held, 0);
        h.assertTrue(menu.size == 27 && menu.slots.size() == 63, "tungsten menu sizes");
        h.assertTrue(menu.getSlot(0).x == 8 && menu.getSlot(0).y == 18 && menu.getSlot(8).x == 152 && menu.getSlot(9).y == 36
                && menu.getSlot(26).x == 152 && menu.getSlot(26).y == 54, "tungsten crate slots");
        h.assertTrue(menu.getSlot(27).x == 8 && menu.getSlot(27).y == 86 && menu.getSlot(53).y == 122
                && menu.getSlot(54).x == 8 && menu.getSlot(54).y == 144 && menu.getSlot(62).x == 152 && menu.getSlot(62).y == 144, "tungsten player slots");
        h.assertTrue(!menu.isHot(), "held tungsten crate reported hot");
        held.setItem(26, new ItemStack(Items.APPLE, 42));
        menu.clicked(26, 0, ClickType.SWAP, player);
        h.assertTrue(held.getItem(26).is(Items.APPLE) && !menu.getSlot(54).mayPickup(player) && !menu.getSlot(54).mayPlace(new ItemStack(Items.APPLE)) && menu.stillValid(player), "held tungsten slot moved or menu invalid");
        menu.removed(player);
        h.assertTrue(item.getTag().contains("stacklock") && item.getTag().contains("slot26"), "held tungsten NBT");
        block.setPlacedBy(level, abs, state, player, item);
        TungstenCrateEntity placed = (TungstenCrateEntity) level.getBlockEntity(abs);
        h.assertTrue(placed.getContainerSize() == 27 && placed.getItem(26).is(Items.APPLE) && placed.getItem(26).getCount() == 42
                && state.getAnalogOutputSignal(level, abs) == 1, "placed tungsten contents or comparator");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void tungstenCrateHeatingSmeltingAndExtraction(GameTestHelper h) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "crate_tungsten"));
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        TungstenCrateEntity crate = (TungstenCrateEntity) level.getBlockEntity(abs);
        crate.setItem(0, new ItemStack(Items.RAW_IRON, 5));
        crate.setItem(1, new ItemStack(Items.RAW_IRON, 64));
        crate.setItem(2, new ItemStack(Items.DIAMOND, 4));
        crate.setItem(3, hbm("billet_polonium").copyWithCount(2));
        h.assertTrue(!crate.isHot(), "tungsten started hot");
        crate.addEnergy(1_000L);
        h.assertTrue(!crate.isHot() && !level.getBlockState(abs).getValue(TungstenCrateBlock.HOT), "tungsten became hot before tick");
        crate.serverTick();
        h.assertTrue(crate.isHot() && level.getBlockState(abs).getValue(TungstenCrateBlock.HOT), "tungsten did not heat on tick");
        h.assertTrue(crate.getItem(0).is(Items.IRON_INGOT) && crate.getItem(0).getCount() == 5, "5 raw iron did not smelt");
        h.assertTrue(crate.getItem(1).is(Items.IRON_INGOT) && crate.getItem(1).getCount() == 64, "64 raw iron did not keep stack size");
        h.assertTrue(crate.getItem(2).is(Items.DIAMOND) && crate.getItem(2).getCount() == 4, "diamond changed");
        h.assertTrue(crate.getItem(3).is(hbm("billet_polonium").getItem()) && crate.getItem(3).getCount() == 2, "polonium changed below threshold");
        Player player = h.makeMockPlayer();
        var menu = new CrateMenu(3, player.getInventory(), crate, -1);
        h.assertTrue(menu.isHot(), "server menu did not report hot tungsten");
        crate.serverTick();
        crate.serverTick();
        crate.serverTick();
        h.assertTrue(crate.isHot(), "tungsten cooled one tick early");
        crate.serverTick();
        h.assertTrue(!crate.isHot() && !level.getBlockState(abs).getValue(TungstenCrateBlock.HOT) && !menu.isHot(), "tungsten did not cool after 5 ticks");

        crate.addEnergy(10_000_000L);
        h.assertTrue(crate.getItem(3).is(hbm("billet_polonium").getItem()) && crate.getItem(3).getCount() == 2, "polonium changed at threshold");
        crate.addEnergy(10_000_001L);
        h.assertTrue(crate.getItem(3).is(hbm("billet_yharonite").getItem()) && crate.getItem(3).getCount() == 2, "polonium did not become yharonite");
        h.assertTrue(crate.canTakeItemThroughFace(0, new ItemStack(Items.IRON_INGOT), Direction.UP), "unsmeltable iron ingot blocked");
        h.assertTrue(!crate.canTakeItemThroughFace(0, new ItemStack(Items.RAW_IRON), Direction.UP), "smeltable raw iron extractable");
        h.assertTrue(!crate.canTakeItemThroughFace(3, hbm("billet_polonium"), Direction.UP), "polonium extractable");
        h.assertTrue(crate.canPlaceItemThroughFace(0, new ItemStack(Items.RAW_IRON), Direction.UP), "raw iron insertion blocked");
        ItemStack locked = new ItemStack(block);
        locked.getOrCreateTag().putInt("lock", 123);
        crate.unpack(locked);
        h.assertTrue(crate.locked() && !crate.canTakeItemThroughFace(0, new ItemStack(Items.IRON_INGOT), Direction.UP)
                && !crate.canPlaceItemThroughFace(0, new ItemStack(Items.RAW_IRON), Direction.UP), "locked tungsten automation");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void tungstenCratePacksOnHarvest(GameTestHelper h) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "crate_tungsten"));
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        BlockState state = level.getBlockState(abs);
        TungstenCrateEntity crate = (TungstenCrateEntity) level.getBlockEntity(abs);
        Player player = h.makeMockPlayer();
        player.getAbilities().instabuild = false;
        ItemStack item = new ItemStack(block).setHoverName(Component.literal("Tungsten Sample"));
        CompoundTag tag = item.getOrCreateTag();
        tag.put("slot24", new ItemStack(Items.APPLE, 7).save(new CompoundTag()));
        tag.putInt("lock", 4321);
        tag.putDouble("lockMod", 2.5);
        tag.putBoolean("spiders", true);
        crate.unpack(item);
        h.assertTrue(crate.locked() && crate.getItem(24).is(Items.APPLE) && crate.getItem(24).getCount() == 7
                && !crate.canTakeItemThroughFace(24, new ItemStack(Items.APPLE), Direction.DOWN), "tungsten lock unpack");
        block.onDestroyedByPlayer(state, level, abs, player, true, level.getFluidState(abs));
        block.playerDestroy(level, player, abs, state, crate, new ItemStack(Items.IRON_PICKAXE));
        List<ItemEntity> harvested = drops(h, abs, 1.5);
        h.assertTrue(harvested.size() == 1 && harvested.get(0).getItem().is(block.asItem()), "packed tungsten harvest " + harvested);
        ItemStack packed = harvested.get(0).getItem();
        CompoundTag packedTag = packed.getTag();
        h.assertTrue(packed.getHoverName().getString().equals("Tungsten Sample") && packedTag != null && packedTag.getInt("lock") == 4321
                && packedTag.getDouble("lockMod") == 2.5 && packedTag.getBoolean("spiders") && packedTag.contains("stacklock")
                && ItemStack.of(packedTag.getCompound("slot24")).getCount() == 7, "tungsten packed NBT");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneCrateValuesSlotsAndMenu(GameTestHelper h) {
        Block block = check(h, "drone_crate", 0.1F, 10.0F, SoundType.STONE, true);
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        h.assertTrue(level.getBlockEntity(abs) instanceof DroneCrateEntity, "drone crate block entity");
        DroneCrateEntity crate = (DroneCrateEntity) level.getBlockEntity(abs);
        h.assertTrue(crate.getContainerSize() == 19 && crate.tank.getMaxFill() == 64_000 && crate.tank.getFill() == 0 && crate.tank.getTankType() == HbmFluids.NONE, "drone crate slots or tank");
        h.assertTrue(crate.nextX == -1 && crate.nextY == -1 && crate.nextZ == -1 && !crate.sendingMode && crate.itemType, "drone crate defaults");
        h.assertTrue(crate.getPoint().equals(abs.above()), "drone crate link point");
        h.assertTrue(crate.getDisplayName().getContents() instanceof TranslatableContents title && title.getKey().equals("container.hbm.droneCrate"), "drone crate default title");

        Player player = h.makeMockPlayer();
        DroneCrateMenu menu = new DroneCrateMenu(1, player.getInventory(), crate, crate.data());
        h.assertTrue(menu.slots.size() == 55, "drone crate menu slot count");
        int[][] spots = {{0, 8, 17}, {5, 98, 17}, {6, 8, 35}, {17, 98, 53}, {18, 125, 53}, {19, 8, 103}, {45, 152, 139}, {46, 8, 161}, {54, 152, 161}};
        for (int[] spot : spots) {
            h.assertTrue(menu.getSlot(spot[0]).x == spot[1] && menu.getSlot(spot[0]).y == spot[2], "drone crate slot " + spot[0]);
        }
        crate.setItem(0, new ItemStack(Items.APPLE, 3));
        ItemStack movedOut = menu.quickMoveStack(player, 0);
        h.assertTrue(movedOut.is(Items.APPLE) && movedOut.getCount() == 3 && crate.getItem(0).isEmpty() && playerCount(player, Items.APPLE) == 3, "drone crate shift-click out");
        player.getInventory().setItem(9, ItemFluidIdentifier.create(HbmFluids.OIL, HbmFluids.NONE));
        h.assertTrue(menu.quickMoveStack(player, 19).getItem() instanceof ItemFluidIdentifier && crate.getItem(18).getItem() instanceof ItemFluidIdentifier
                && player.getInventory().getItem(9).isEmpty(), "drone crate shift-click identifier into slot 18");
        player.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 4));
        ItemStack movedIn = menu.quickMoveStack(player, 20);
        h.assertTrue(movedIn.is(Items.DIAMOND) && player.getInventory().getItem(10).isEmpty() && crateCount(crate, Items.DIAMOND) == 4, "drone crate shift-click item into 0..17");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneCrateTankIdentifierNbtAndControls(GameTestHelper h) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "drone_crate"));
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        DroneCrateEntity crate = (DroneCrateEntity) level.getBlockEntity(abs);
        crate.setItem(0, new ItemStack(Items.APPLE, 5));
        crate.setItem(17, new ItemStack(Items.DIAMOND, 2));
        crate.setItem(18, ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.NONE));
        crate.tick();
        h.assertTrue(crate.tank.getTankType() == HbmFluids.FLUE && crate.getItem(18).getItem() instanceof ItemFluidIdentifier, "identifier type or slot retention");
        crate.tank.setFill(12_345);
        crate.tick();
        h.assertTrue(crate.tank.getFill() == 12_345, "same identifier voided tank");
        crate.setItem(18, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        crate.tick();
        h.assertTrue(crate.tank.getTankType() == HbmFluids.WATER && crate.tank.getFill() == 0, "new identifier did not retype and void tank");
        crate.setItem(18, ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.NONE));
        crate.tick();
        crate.tank.setFill(12_345);

        Player player = h.makeMockPlayer();
        DroneCrateMenu menu = new DroneCrateMenu(2, player.getInventory(), crate, crate.data());
        h.assertTrue(menu.itemType() == 1 && menu.sendingMode() == 0 && menu.fill() == 12_345 && menu.capacity() == 64_000
                && menu.fluidId() == HbmFluids.FLUE.getId() && menu.color() == HbmFluids.FLUE.getColor(), "drone crate synced data");
        h.assertTrue(menu.clickMenuButton(player, DroneCrateMenu.BUTTON_MODE) && crate.sendingMode && menu.sendingMode() == 1, "mode toggle");
        h.assertTrue(crate.getDemand(HbmFluids.FLUE, 0) == 0 && crate.getFluidAvailable(HbmFluids.FLUE, 0) == 12_345
                && crate.getProviderSpeed(HbmFluids.FLUE, 0) == 1_000_000_000L && crate.getReceiverSpeed(HbmFluids.FLUE, 0) == 0, "sending mode network gates");
        h.assertTrue(menu.clickMenuButton(player, DroneCrateMenu.BUTTON_MODE) && !crate.sendingMode && menu.sendingMode() == 0, "mode toggle back");
        h.assertTrue(crate.getDemand(HbmFluids.FLUE, 0) == 64_000 - 12_345 && crate.getFluidAvailable(HbmFluids.FLUE, 0) == 0
                && crate.getProviderSpeed(HbmFluids.FLUE, 0) == 0 && crate.getReceiverSpeed(HbmFluids.FLUE, 0) == 1_000_000_000L
                && crate.getDemand(HbmFluids.OIL, 0) == 0 && crate.canConnect(HbmFluids.FLUE, Direction.UP)
                && !crate.canConnect(HbmFluids.OIL, Direction.UP), "receiving mode network gates");
        h.assertTrue(menu.clickMenuButton(player, DroneCrateMenu.BUTTON_TYPE) && !crate.itemType && menu.itemType() == 0, "type toggle");
        h.assertTrue(!menu.clickMenuButton(player, 99), "invalid button accepted");

        crate.setNextTarget(10, 65, -4);
        CompoundTag saved = crate.saveWithoutMetadata();
        int[] pos = saved.getIntArray("pos");
        h.assertTrue(pos.length == 3 && pos[0] == 10 && pos[1] == 65 && pos[2] == -4 && !saved.getBoolean("mode") && !saved.getBoolean("type"), "drone crate link/mode/type NBT");
        h.assertTrue(saved.getInt("t") == 12_345 && saved.getInt("t_max") == 64_000 && saved.getInt("t_type") == HbmFluids.FLUE.getId()
                && saved.getShort("t_p") == 0, "drone crate tank NBT keys");
        h.assertTrue(saved.getList("items", Tag.TAG_COMPOUND).size() == 3, "drone crate items NBT size");
        DroneCrateEntity loaded = new DroneCrateEntity(abs, block.defaultBlockState());
        h.assertTrue(loaded.itemType && loaded.nextX == -1, "fresh drone crate defaults");
        loaded.load(saved);
        h.assertTrue(loaded.nextX == 10 && loaded.nextY == 65 && loaded.nextZ == -4 && !loaded.sendingMode && !loaded.itemType
                && loaded.tank.getTankType() == HbmFluids.FLUE && loaded.tank.getFill() == 12_345 && loaded.tank.getMaxFill() == 64_000
                && loaded.getItem(0).is(Items.APPLE) && loaded.getItem(0).getCount() == 5 && loaded.getItem(17).is(Items.DIAMOND)
                && loaded.getItem(18).getItem() instanceof ItemFluidIdentifier, "drone crate NBT reload");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneCrateUseAndBreakSpill(GameTestHelper h) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "drone_crate"));
        h.setBlock(POS, block);
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        DroneCrateEntity crate = (DroneCrateEntity) level.getBlockEntity(abs);
        crate.setItem(0, new ItemStack(Items.APPLE, 5));
        crate.setItem(17, new ItemStack(Items.DIAMOND, 2));
        crate.setItem(18, ItemFluidIdentifier.create(HbmFluids.OIL, HbmFluids.NONE));
        Player player = h.makeMockPlayer();
        BlockState state = level.getBlockState(abs);
        var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        player.setShiftKeyDown(true);
        h.assertTrue(state.use(level, player, InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS, "sneak use should pass");
        player.setShiftKeyDown(false);
        h.assertTrue(state.use(level, player, InteractionHand.MAIN_HAND, hit) == InteractionResult.CONSUME, "use should open drone crate");
        h.assertTrue(level.destroyBlock(abs, true), "drone crate break failed");
        int apples = 0, diamonds = 0, identifiers = 0, crates = 0;
        for (ItemEntity entity : drops(h, abs, 2)) {
            ItemStack stack = entity.getItem();
            if (stack.is(Items.APPLE)) apples += stack.getCount();
            if (stack.is(Items.DIAMOND)) diamonds += stack.getCount();
            if (stack.getItem() instanceof ItemFluidIdentifier) identifiers += stack.getCount();
            if (stack.is(block.asItem())) crates += stack.getCount();
        }
        h.assertTrue(apples == 5 && diamonds == 2 && identifiers == 1 && crates == 1,
                "drone crate break drops apples=" + apples + " diamonds=" + diamonds + " ids=" + identifiers + " crates=" + crates);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void crate2AssetsAndTagArePackaged(GameTestHelper h) {
        String[] resources = {
                "/assets/hbm/blockstates/crate_supply.json", "/assets/hbm/blockstates/crate_tungsten.json",
                "/assets/hbm/blockstates/crate_weapon.json", "/assets/hbm/blockstates/drone_crate.json",
                "/assets/hbm/models/block/crate_supply.json", "/assets/hbm/models/block/crate_tungsten.json",
                "/assets/hbm/models/block/crate_weapon.json", "/assets/hbm/models/block/drone_crate.json",
                "/assets/hbm/models/item/crate_supply.json", "/assets/hbm/models/item/crate_tungsten.json",
                "/assets/hbm/models/item/crate_weapon.json", "/assets/hbm/models/item/drone_crate.json",
                "/assets/hbm/textures/block/crate_weapon.png", "/assets/hbm/textures/block/crate_tungsten_side.png",
                "/assets/hbm/textures/block/crate_tungsten_top.png", "/assets/hbm/textures/block/drone_crate_side.png",
                "/assets/hbm/textures/block/drone_crate_top.png", "/assets/hbm/textures/block/drone_crate_bottom.png",
                "/assets/hbm/textures/gui/storage/gui_crate_tungsten.png", "/assets/hbm/textures/gui/storage/gui_crate_tungsten_hot.png",
                "/assets/hbm/textures/gui/storage/gui_crate_drone.png",
                "/data/hbm/loot_tables/blocks/crate_supply.json", "/data/hbm/loot_tables/blocks/crate_tungsten.json",
                "/data/hbm/loot_tables/blocks/crate_weapon.json", "/data/hbm/loot_tables/blocks/drone_crate.json",
                "/data/hbm/tags/blocks/crate2_mineable.json"
        };
        for (String resource : resources) {
            try (var stream = Crate2GameTests.class.getResourceAsStream(resource)) {
                h.assertTrue(stream != null, "missing resource " + resource);
            } catch (java.io.IOException e) {
                h.fail("resource read failed " + resource);
            }
        }
        try (var stream = Crate2GameTests.class.getResourceAsStream("/data/hbm/tags/blocks/crate2_mineable.json")) {
            JsonObject tag = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            String values = tag.getAsJsonArray("values").toString();
            h.assertTrue(values.contains("hbm:crate_tungsten") && values.contains("hbm:drone_crate")
                    && !values.contains("hbm:crate_weapon") && !values.contains("hbm:crate_supply"), "crate2_mineable tag " + values);
        } catch (Exception e) {
            h.fail("tag parse failed: " + e);
        }
        h.succeed();
    }
}
