package com.hbm.port.block.pneumatic;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PneumaticGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static PneumaticEntity place(GameTestHelper h, BlockPos pos, Kind kind) {
        h.setBlock(pos, kind.block());
        return (PneumaticEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    @GameTest(template = "empty") public static void pneumaticRegistration(GameTestHelper h) {
        for (Kind kind : Kind.values()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hbm", kind.id);
            Block block = kind.block();
            h.assertTrue(ForgeRegistries.BLOCKS.getValue(id) == block && ForgeRegistries.ITEMS.getValue(id) == block.asItem(), kind.id);
            var state = block.defaultBlockState();
            h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == (kind == Kind.TUBE ? 2 : 5)
                    && block.getExplosionResistance() == 10 && state.requiresCorrectToolForDrops(), kind.id + " strength");
            h.assertTrue(kind == Kind.PAINT ? state.getSoundType() == SoundType.STONE : state.getSoundType().getVolume() == 0.85F, "sound " + kind.id);
            PneumaticEntity be = place(h, POS, kind);
            h.assertTrue(be.kind == kind && be.getType().isValid(state), "entity " + kind.id);
            List<ItemStack> drops = Block.getDrops(state, h.getLevel(), be.getBlockPos(), be);
            h.assertTrue(kind.storage() ? drops.isEmpty() : drops.size() == 1 && drops.get(0).is(block.asItem()), "drops " + kind.id);
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticTubeShape(GameTestHelper h) {
        var tube = place(h, POS, Kind.TUBE);
        var state = tube.getBlockState();
        var box = state.getCollisionShape(h.getLevel(), tube.getBlockPos()).bounds();
        h.assertTrue(box.minX == 0.3125 && box.maxY == 0.6875 && tube.items.getContainerSize() == 15, "6/16 core and filters");
        place(h, POS.east(), Kind.PAINT);
        h.assertTrue(state.getCollisionShape(h.getLevel(), tube.getBlockPos()).bounds().maxX == 1, "painted connection");
        h.setBlock(POS.above(), Blocks.BARREL);
        tube.rotatePort(false);
        h.assertTrue(tube.input == Direction.UP && tube.canConnect(HbmFluids.AIR, Direction.SOUTH)
                && !tube.canConnect(HbmFluids.AIR, Direction.UP), "compressor input");
        tube.rotatePort(true);
        h.assertTrue(tube.output == null && state.getShape(h.getLevel(), tube.getBlockPos()).bounds().maxY == 1, "exclusive inventory port");
        tube.rotatePort(false);
        h.assertTrue(tube.input == null && !tube.canConnect(HbmFluids.AIR, Direction.DOWN), "disable input");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticPaintAndFilters(GameTestHelper h) {
        var be = place(h, POS, Kind.PAINT);
        be.paint = Blocks.OAK_PLANKS.defaultBlockState();
        be.hidden = true;
        be.input = Direction.WEST;
        be.output = Direction.NORTH;
        be.items.setItem(14, new ItemStack(Items.DIAMOND));
        h.assertTrue(!be.allows(new ItemStack(Items.DIAMOND)) && be.allows(new ItemStack(Items.COAL)), "default blacklist");
        be.whitelist = true;
        var copy = new PneumaticEntity(be.getBlockPos(), be.getBlockState());
        copy.load(be.saveWithoutMetadata());
        h.assertTrue(copy.hidden && copy.paint.is(Blocks.OAK_PLANKS) && copy.input == Direction.WEST && copy.output == Direction.NORTH
                && copy.allows(new ItemStack(Items.DIAMOND)) && !copy.allows(new ItemStack(Items.COAL)), "paint and whitelist persistence");
        h.assertTrue(be.getBlockState().getCollisionShape(h.getLevel(), be.getBlockPos()).bounds().getXsize() == 1, "solid tube");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticAir(GameTestHelper h) {
        var be = place(h, POS, Kind.CLUTTER);
        int[] ranges = {10, 25, 100, 250, 1000};
        h.assertTrue(be.air.getPressure() == 1 && be.air.getMaxFill() == 4000 && be.transferFluid(HbmFluids.AIR, 2, 25) == 25, "AIR bucket");
        h.assertTrue(be.transferFluid(HbmFluids.AIR, 1, 4100) == 100, "tank capacity");
        be.tick();
        h.assertTrue(be.air.getFill() == 3990, "full consumption");
        be.tick();
        h.assertTrue(be.air.getFill() == 3981, "integer division before ceil");
        var player = h.makeMockPlayer();
        player.setPos(Vec3.atCenterOf(be.getBlockPos()));
        var menu = be.createMenu(1, player.getInventory(), player);
        for (int range : ranges) {
            h.assertTrue(be.range() == range && menu.clickMenuButton(player, 0) && be.air.getFill() == 0, "pressure range " + range);
        }
        h.assertTrue(be.air.getPressure() == 1, "pressure wraps");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticClutter(GameTestHelper h) {
        var store = place(h, POS, Kind.CLUTTER);
        var access = place(h, POS.east(), Kind.ACCESS);
        ItemStack key = new ItemStack(Items.SNOWBALL);
        h.assertTrue(new PneumaticNetwork(access).deposit(key, 1) == 0, "offline without air");
        store.air.setFill(100);
        var net = new PneumaticNetwork(access);
        h.assertTrue(store.items.getContainerSize() == 54 && net.deposit(key, 865) == 864 && net.count(key) == 864, "54 stacks of 16");
        h.assertTrue(net.withdraw(key, 17) == 17 && net.deposit(new ItemStack(Items.COAL), 65) == 64, "empty slot changes type");
        var packed = store.pack();
        var copy = new PneumaticEntity(store.getBlockPos(), store.getBlockState());
        copy.unpack(packed);
        h.assertTrue(copy.items.getItem(0).is(Items.COAL) && copy.items.getItem(53).getCount() == 16 && copy.air.getFill() == 0, "slot NBT");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticBulk(GameTestHelper h) {
        var store = place(h, POS, Kind.MONO);
        store.air.setFill(200);
        var net = new PneumaticNetwork(place(h, POS.east(), Kind.ACCESS));
        ItemStack key = new ItemStack(Items.IRON_INGOT);
        h.assertTrue(store.items.getContainerSize() == 3 && net.deposit(key, 1) == 0, "must set type");
        for (int i = 0; i < 3; i++) store.items.setItem(i, key.copy());
        h.assertTrue(net.deposit(key, 300001) == 300000 && store.amounts[2] == 100000, "three independent capacities");
        store.items.setItem(0, ItemStack.EMPTY);
        h.assertTrue(net.count(key) == 300000, "nonempty filter locked");
        var player = h.makeMockPlayer();
        var menu = store.createMenu(1, player.getInventory(), player);
        h.assertTrue(menu.amount(2) == 100000, "full-width menu count");
        var drop = Block.getDrops(store.getBlockState(), h.getLevel(), store.getBlockPos(), store, player, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drop.size() == 1 && drop.get(0).getTag().getInt("amount2") == 100000, "bulk harvest");
        var copy = new PneumaticEntity(store.getBlockPos(), store.getBlockState());
        copy.unpack(drop.get(0));
        h.assertTrue(copy.amounts[0] == 100000 && copy.items.getItem(0).is(Items.IRON_INGOT), "bulk restoration");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticImporter(GameTestHelper h) {
        var importer = place(h, POS, Kind.IMPORTER);
        var store = place(h, POS.east(), Kind.CLUTTER);
        var handler = importer.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).resolve().orElseThrow();
        h.assertTrue(handler.getSlots() == 9 && handler.insertItem(8, new ItemStack(Items.APPLE, 64), false).isEmpty()
                && handler.extractItem(8, 1, false).isEmpty(), "9 insert-only slots");
        importer.tick();
        h.assertTrue(importer.delays[8] == 0 && !importer.items.isEmpty(), "initial delay");
        importer.tick();
        h.assertTrue(importer.delays[8] == 100, "blocked retry delay");
        store.air.setFill(4000);
        for (int i = 0; i < 100; i++) importer.tick();
        h.assertTrue(store.items.isEmpty(), "wait all 100 ticks");
        importer.tick();
        h.assertTrue(store.items.getItem(0).getCount() == 64 && importer.items.isEmpty(), "whole stack import");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticExporter(GameTestHelper h) {
        var exporter = place(h, POS, Kind.EXPORTER);
        var store = place(h, POS.east(), Kind.CLUTTER);
        store.air.setFill(4000);
        store.items.setItem(0, new ItemStack(Items.APPLE, 15));
        exporter.items.setItem(0, new ItemStack(Items.APPLE, 8));
        exporter.tick();
        h.assertTrue(exporter.items.getContainerSize() == 18 && exporter.items.getItem(9).isEmpty(), "default by request");
        h.setBlock(POS.above(), Blocks.REDSTONE_BLOCK);
        exporter.tick();
        exporter.tick();
        h.assertTrue(exporter.items.getItem(9).getCount() == 8 && store.items.getItem(0).getCount() == 7, "only rising edge");
        exporter.continuous = true;
        exporter.requestMode = 1;
        exporter.tick();
        h.assertTrue(exporter.delays[0] == 10 && exporter.items.getItem(9).getCount() == 8, "full stack retry");
        exporter.requestMode = 0;
        for (int i = 0; i < 10; i++) exporter.tick();
        var handler = exporter.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).resolve().orElseThrow();
        h.assertTrue(handler.getSlots() == 9 && handler.extractItem(0, 64, false).getCount() == 15
                && handler.insertItem(0, new ItemStack(Items.COAL), false).getCount() == 1, "output only and partial request");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticFullRequest(GameTestHelper h) {
        var exporter = place(h, POS, Kind.EXPORTER);
        var store = place(h, POS.east(), Kind.CLUTTER);
        store.air.setFill(4000);
        store.items.setItem(0, new ItemStack(Items.APPLE, 8));
        exporter.items.setItem(0, new ItemStack(Items.APPLE, 8));
        exporter.items.setItem(1, new ItemStack(Items.COAL, 4));
        exporter.requestMode = 2;
        exporter.request(true);
        h.assertTrue(exporter.items.getItem(9).isEmpty() && exporter.delays[1] == 10, "all filters required");
        store.items.setItem(1, new ItemStack(Items.COAL, 4));
        exporter.request(true);
        h.assertTrue(store.items.isEmpty() && exporter.items.getItem(10).getCount() == 4, "forced request bypasses delay");
        exporter.items.setItem(2, new ItemStack(Items.APPLE, 8));
        store.items.setItem(0, new ItemStack(Items.APPLE, 15));
        store.items.setItem(1, new ItemStack(Items.COAL, 4));
        exporter.request(true);
        h.assertTrue(store.items.getItem(0).getCount() == 15 && store.items.getItem(1).getCount() == 4, "reserve duplicate demands together");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticTerminal(GameTestHelper h) {
        var access = place(h, POS, Kind.ACCESS);
        var store = place(h, POS.east(), Kind.CLUTTER);
        store.air.setFill(1000);
        var player = h.makeMockPlayer();
        var menu = access.createMenu(1, player.getInventory(), player);
        h.assertTrue(access.getBlockState().getValue(BlockStateProperties.FACING) != null && menu.slots.size() == 84
                && menu.getSlot(47).x == 168 && menu.getSlot(47).y == 107 && menu.getSlot(75).y == 227, "8 by 6 access grid");
        ItemStack named = new ItemStack(Items.APPLE, 32);
        named.setHoverName(Component.literal("PSN"));
        menu.setCarried(named);
        menu.terminalClick(-1, 0);
        var net = new PneumaticNetwork(access);
        h.assertTrue(menu.getCarried().isEmpty() && net.count(named) == 32 && net.count(new ItemStack(Items.APPLE)) == 0, "deposit preserves NBT");
        menu.entries.put(0, new TerminalSync.Entry(0, named.copyWithCount(1), 32));
        menu.terminalClick(0, 1);
        h.assertTrue(menu.getCarried().getCount() == 1 && net.count(named) == 31, "right-click one");
        menu.terminalClick(0, 0);
        h.assertTrue(menu.getCarried().getCount() == 32 && net.count(named) == 0, "left-click fill");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        h.assertTrue(menu.getCarried().getCount() == 32 && menu.getSlot(0).getItem().isEmpty(), "virtual slot never owns items");
        h.succeed();
    }

    @GameTest(template = "empty") public static void pneumaticTransport(GameTestHelper h) {
        var tube = place(h, POS, Kind.TUBE);
        var endpoint = place(h, POS.east(), Kind.PAINT);
        h.setBlock(POS.above(), Blocks.BARREL);
        h.setBlock(POS.east().above(), Blocks.BARREL);
        Container from = (Container) h.getLevel().getBlockEntity(h.absolutePos(POS.above()));
        Container to = (Container) h.getLevel().getBlockEntity(h.absolutePos(POS.east().above()));
        from.setItem(0, new ItemStack(Items.SNOWBALL, 16));
        from.setItem(1, new ItemStack(Items.COAL, 64));
        tube.input = Direction.UP;
        endpoint.output = Direction.UP;
        tube.air.setFill(100);
        h.assertTrue(tube.getReceiverSpeed(HbmFluids.AIR, 1) == 100, "receiver speed clamp");
        h.runAfterDelay(5, () -> {
            h.assertTrue(to.getItem(0).getCount() == 16 && from.getItem(1).getCount() == 64 && tube.air.getFill() == 50, "64 mass per 5 ticks, 50 air");
            h.succeed();
        });
    }

    @GameTest(template = "empty") public static void pneumaticRecipes(GameTestHelper h) {
        for (String suffix : List.of("_from_cast_copper", "_from_welded_copper", "_paintable")) {
            var recipe = (ShapedRecipe) h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm", "pneumatic_tube" + suffix)).orElseThrow();
            var stack = recipe.getResultItem(h.getLevel().registryAccess());
            int count = suffix.equals("_paintable") ? 4 : suffix.contains("welded") ? 24 : 8;
            h.assertTrue(stack.getCount() == count && recipe.getWidth() == 3 && recipe.getHeight() == (count == 4 ? 3 : 1), "craft " + suffix);
            if (count != 4) for (String id : List.of("ingot_rubber", "ingot_biorubber")) {
                h.assertTrue(recipe.getIngredients().get(1).test(new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("hbm", id)))), id);
            }
        }
        h.succeed();
    }
}
