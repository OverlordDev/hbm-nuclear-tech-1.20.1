package com.hbm.port.block.crate;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.machine.keyforgemisc.KeyForgeMiscRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrateGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static Block check(GameTestHelper h, String id, SoundType sound, boolean light) {
        ResourceLocation key = new ResourceLocation("hbm", id);
        Block block = ForgeRegistries.BLOCKS.getValue(key);
        h.assertTrue(block != null && block.asItem() == ForgeRegistries.ITEMS.getValue(key), id + " registration");
        var state = block.defaultBlockState();
        h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == (light ? 1 : 5)
                && block.getExplosionResistance() == (light ? 2.5F : 10) && state.getSoundType() == sound, id + " properties");
        h.setBlock(POS, block);
        return block;
    }

    private static void pry(GameTestHelper h, String id, SoundType sound, CrateLoot loot, int min, int max) {
        boolean light = loot == CrateLoot.AMMO || loot == CrateLoot.CAN;
        Block block = check(h, id, sound, light);
        var level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        var state = level.getBlockState(pos);
        h.assertTrue(!state.hasBlockEntity() && (block instanceof FallingBlock) != light, id + " gravity/inventory");
        var drops = Block.getDrops(state, level, pos, null);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()), id + " self-drop");
        Player player = h.makeMockPlayer();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        h.assertTrue(!state.use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction(), "empty hand opened " + id);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CrateRegistration.CROWBAR.get()));
        h.assertTrue(state.use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction() && level.isEmptyBlock(pos), id + " opening");
        var spawned = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos));
        h.assertTrue(spawned.size() >= min && spawned.size() <= max && spawned.stream().noneMatch(e -> e.getItem().is(block.asItem())), id + " ejection");
        RandomSource random = RandomSource.create(777);
        for (int i = 0; i < 100; i++) {
            List<ItemStack> result = loot.contents(random);
            h.assertTrue(result.size() >= min && result.size() <= max, id + " roll count");
            for (ItemStack stack : result) {
                int count = stack.getCount();
                String path = ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath();
                if (loot == CrateLoot.AMMO) {
                    boolean valid = switch (path) {
                        case "cap_nuka" -> count >= 12 && count <= 32;
                        case "syringe_metal_stimpak" -> count >= 1 && count <= 3;
                        case "syringe_metal_super" -> count == 2;
                        case "ammo_g40_he", "ammo_rocket_he" -> count >= 2 && count <= 4;
                        default -> path.startsWith("ammo_") && count >= 16 && count <= 32;
                    };
                    h.assertTrue(valid, path + " x" + count);
                } else h.assertTrue(count == 1, id + " single drops");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void supply(GameTestHelper h) { pry(h, "crate", SoundType.WOOD, CrateLoot.SUPPLY, 3, 5); }
    @GameTest(template = "empty") public static void hazmat(GameTestHelper h) { pry(h, "crate_lead", SoundType.METAL, CrateLoot.LEAD, 3, 5); }
    @GameTest(template = "empty") public static void machine(GameTestHelper h) { pry(h, "crate_metal", SoundType.METAL, CrateLoot.METAL, 3, 5); }
    @GameTest(template = "empty") public static void conserve(GameTestHelper h) { pry(h, "crate_can", SoundType.WOOD, CrateLoot.CAN, 5, 8); }
    @GameTest(template = "empty") public static void starmetal(GameTestHelper h) { pry(h, "crate_ammo", SoundType.METAL, CrateLoot.AMMO, 2, 17); }

    @GameTest(template = "empty") public static void red(GameTestHelper h) {
        int size = CrateLoot.RED.pool().size();
        h.assertTrue(size >= 4 && size <= 14, "Red collection size " + size);
        pry(h, "crate_red", SoundType.METAL, CrateLoot.RED, size, size);
    }

    @GameTest(template = "empty") public static void enargite(GameTestHelper h) {
        Block block = check(h, "crate_jungle", SoundType.STONE, true);
        h.assertTrue(!block.defaultBlockState().hasBlockEntity(), "Enargite should have no slots");
        int[] min = {4, 8, 2, 4, 1, 1, 1};
        int[] max = {7, 17, 4, 8, 2, 2, 1};
        var ids = List.of("gold_ingot", "gold_nugget", "powder_gold", "wire_fine_gold", "wire_dense_gold", "plate_gold", "crystal_gold");
        int seen = 0;
        for (int i = 0; i < 100; i++) {
            int mask = 0;
            for (ItemStack stack : Block.getDrops(block.defaultBlockState(), h.getLevel(), h.absolutePos(POS), null)) {
                int j = ids.indexOf(ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath());
                h.assertTrue(j >= 0 && stack.getCount() >= min[j] && stack.getCount() <= max[j], "gold drop " + stack);
                mask |= 1 << j;
            }
            h.assertTrue((mask & 31) == 31, "missing guaranteed gold drops");
            seen |= mask;
        }
        h.assertTrue(seen == 127, "missing optional gold drops");
        h.succeed();
    }

    @GameTest(template = "empty") public static void iron(GameTestHelper h) { storage(h, "crate_iron", 36, 152, 72, 8, 104, 162); }
    @GameTest(template = "empty") public static void desh(GameTestHelper h) { storage(h, "crate_desh", 104, 224, 144, 44, 174, 232); }

    private static void storage(GameTestHelper h, String id, int size, int x, int y, int px, int py, int hotbar) {
        Block block = check(h, id, SoundType.METAL, false);
        var level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        Player player = h.makeMockPlayer();
        ItemStack item = new ItemStack(block).setHoverName(Component.literal("sample"));
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var held = ((StorageCrateItem) item.getItem()).held(player, InteractionHand.MAIN_HAND);
        CrateMenu menu = new CrateMenu(1, player.getInventory(), held, 0);
        h.assertTrue(menu.size == size && menu.slots.size() == size + 36 && menu.getSlot(size - 1).x == x && menu.getSlot(size - 1).y == y
                && menu.getSlot(size).x == px && menu.getSlot(size).y == py && menu.getSlot(size + 27).y == hotbar, id + " screen layout");
        held.setItem(size - 1, new ItemStack(Items.APPLE, 42));
        menu.clicked(size - 1, 0, ClickType.SWAP, player);
        h.assertTrue(!menu.getSlot(size + 27).mayPickup(player) && menu.stillValid(player), "held slot moved");
        menu.removed(player);
        h.assertTrue(item.getTag().contains("stacklock") && item.getTag().contains("slot" + (size - 1)), "held NBT");
        var state = level.getBlockState(pos);
        block.setPlacedBy(level, pos, state, player, item);
        CrateEntity crate = (CrateEntity) level.getBlockEntity(pos);
        CompoundTag save = crate.saveWithoutMetadata();
        crate.clearContent();
        crate.load(save);
        h.assertTrue(crate.getContainerSize() == size && crate.getItem(size - 1).getCount() == 42 && state.getAnalogOutputSignal(level, pos) == 1, "placed NBT and comparator");
        block.onDestroyedByPlayer(state, level, pos, player, true, level.getFluidState(pos));
        block.playerDestroy(level, player, pos, state, crate, new ItemStack(Items.IRON_PICKAXE));
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos));
        h.assertTrue(drops.size() == 1 && drops.get(0).getItem().is(block.asItem()), "packed harvest " + drops);
        ItemStack packed = drops.get(0).getItem();
        h.assertTrue(packed.getHoverName().getString().equals("sample") && ItemStack.of(packed.getTag().getCompound("slot" + (size - 1))).getCount() == 42, "lost name or packed contents");
        h.succeed();
    }

    @GameTest(template = "empty") public static void lockAndSpill(GameTestHelper h) {
        Block block = check(h, "crate_iron", SoundType.METAL, false);
        BlockPos pos = h.absolutePos(POS);
        CrateEntity crate = (CrateEntity) h.getLevel().getBlockEntity(pos);
        ItemStack item = new ItemStack(block);
        CompoundTag tag = item.getOrCreateTag();
        tag.putInt("lock", 321);
        tag.putDouble("lockMod", 1.5);
        tag.putBoolean("spiders", true);
        ItemStack key = new ItemStack(KeyForgeMiscRegistration.KEY.get());
        ItemKeyPin.setPins(key, 320);
        h.assertTrue(!StorageCrateItem.matchesKey(key, tag, true), "wrong key opened crate");
        ItemKeyPin.setPins(key, 321);
        h.assertTrue(StorageCrateItem.matchesKey(key, tag, false), "matching key rejected");
        crate.unpack(item);
        crate.setItem(0, new ItemStack(Items.APPLE, 64));
        CompoundTag packed = crate.pack().getTag();
        h.assertTrue(!crate.canTakeItemThroughFace(0, crate.getItem(0), Direction.DOWN) && packed.getInt("lock") == 321
                && packed.getDouble("lockMod") == 1.5 && packed.getBoolean("spiders"), "lock and spider metadata");
        h.getLevel().destroyBlock(pos, true);
        int total = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.2)).stream().mapToInt(e -> e.getItem().getCount()).sum();
        h.assertTrue(total == 64, "non-player removal should spill exactly 64 apples, found " + total);
        h.succeed();
    }

    @GameTest(template = "empty") public static void oversizedHeldInventory(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        player.setPos(Vec3.atCenterOf(h.absolutePos(POS)));
        ItemStack stack = new ItemStack(CrateRegistration.IRON.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var held = ((StorageCrateItem) stack.getItem()).held(player, InteractionHand.MAIN_HAND);
        ItemStack book = new ItemStack(Items.BOOK);
        byte[] data = new byte[7000];
        new java.util.Random(512).nextBytes(data);
        book.getOrCreateTag().putByteArray("payload", data);
        held.setItem(0, book);
        held.stopOpen(player);
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(POS)));
        h.assertTrue(!stack.hasTag() && drops.size() == 1 && drops.get(0).getItem().getTag().getByteArray("payload").length == data.length,
                "oversize crate must eject its intact contents once");
        h.succeed();
    }
}
