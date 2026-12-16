package com.hbm.port.block.deco2;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilCrafting;
import com.hbm.port.machine.anvil.AnvilRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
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
public final class Deco2PropsGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("hbm", name); }
    private static BlockPos pos(GameTestHelper h) { return h.absolutePos(POS); }
    private static BlockHitResult hit(GameTestHelper h) { return new BlockHitResult(Vec3.atCenterOf(pos(h)), Direction.UP, pos(h), false); }

    private static BlockState check(GameTestHelper h, String name, int hardness, int resistance) {
        Block block = ForgeRegistries.BLOCKS.getValue(id(name));
        h.assertTrue(block != null && block != Blocks.AIR && block.asItem() == ForgeRegistries.ITEMS.getValue(id(name)), name);
        BlockState s = block.defaultBlockState();
        h.assertTrue(s.getDestroySpeed(h.getLevel(), pos(h)) == hardness && block.getExplosionResistance() == resistance, name + " strength");
        h.assertTrue(!s.canOcclude() && s.getSoundType() == SoundType.STONE, name + " legacy defaults");
        var drops = Block.getDrops(s, h.getLevel(), pos(h), null);
        h.assertTrue(name.startsWith("snowglobe") ? drops.isEmpty() : drops.size() == 1 && drops.get(0).is(block.asItem()), name + " loot");
        return s;
    }

    private static void shape(GameTestHelper h, BlockState state, AABB expected) {
        h.assertTrue(expected.equals(state.getShape(h.getLevel(), pos(h)).bounds())
                && expected.equals(state.getCollisionShape(h.getLevel(), pos(h)).bounds()), state + " bounds");
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void toasterVariants(GameTestHelper h) {
        for (String suffix : new String[]{"", "_steel", "_wood"}) {
            BlockState s = check(h, "deco_toaster" + suffix, 5, 10);
            shape(h, s, new AABB(.25, 0, .375, .75, .325F, .625));
            shape(h, s.rotate(Rotation.CLOCKWISE_90), new AABB(.375, 0, .25, .625, .325F, .75));
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void crtScreens(GameTestHelper h) {
        for (String suffix : new String[]{"", "_broken", "_blinking", "_bsod"}) {
            BlockState s = check(h, "deco_crt" + suffix, 5, 10);
            shape(h, s, new AABB(BlockPos.ZERO));
            h.assertTrue(s.use(h.getLevel(), h.makeMockPlayer(), InteractionHand.MAIN_HAND, hit(h)) == InteractionResult.PASS, "Static CRT");
            h.setBlock(POS, s.rotate(Rotation.CLOCKWISE_90));
            Deco2PropsRegistration.breakScreen(h.getLevel(), pos(h));
            BlockState broken = h.getLevel().getBlockState(pos(h));
            h.assertTrue(broken.is(ForgeRegistries.BLOCKS.getValue(id("deco_crt_broken")))
                    && broken.getValue(PropBlock.FACING) == Direction.EAST, "Broken screen preserves facing");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void computerPlacement(GameTestHelper h) {
        BlockState s = check(h, "deco_computer", 5, 10);
        shape(h, s, new AABB(.125, 0, .375, .875, .875, 1));
        shape(h, s.rotate(Rotation.CLOCKWISE_90), new AABB(0, 0, .125, .625, .875, .875));
        h.assertTrue(!s.hasBlockEntity(), "IBM is a prop");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void snowglobeTypesAndAngles(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        for (var type : SnowglobeBlock.Type.values()) {
            BlockState s = check(h, "snowglobe" + type.suffix, 0, 0);
            shape(h, s, new AABB(.25, 0, .25, .75, .3125, .75));
            h.assertTrue(((SnowglobeBlock) s.getBlock()).type == type, "Inscription");
            for (int i = 0; i < 16; i++) {
                player.setYRot(i * 22.5F - 180);
                var ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(s.getBlock()), hit(h));
                h.assertTrue(s.getBlock().getStateForPlacement(ctx).getValue(SnowglobeBlock.ROTATION) == i, "angle " + i);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void cabinetSlotsAndDrops(GameTestHelper h) {
        BlockState s = check(h, "filing_cabinet", 10, 15);
        check(h, "filing_cabinet_steel", 10, 15);
        shape(h, s, new AABB(.1875, 0, .25, .8125, 1, 1));
        h.setBlock(POS, s);
        CabinetEntity cabinet = (CabinetEntity) h.getLevel().getBlockEntity(pos(h));
        Player player = h.makeMockPlayer();
        CabinetMenu menu = new CabinetMenu(1, player.getInventory(), cabinet);
        h.assertTrue(cabinet.getContainerSize() == 8 && menu.slots.size() == 44 && menu.getSlot(7).x == 107 && menu.getSlot(7).y == 54, "Drawer layout");
        ItemStack stack = new ItemStack(Items.DIAMOND, 41);
        h.assertTrue(!menu.getSlot(0).mayPlace(stack) && !cabinet.canTakeItemThroughFace(0, stack, Direction.UP), "Access restrictions");
        cabinet.setItem(7, stack);
        cabinet.setItem(0, new ItemStack(Items.PAPER));
        h.assertTrue(menu.quickMoveStack(player, 0).is(Items.PAPER) && cabinet.getItem(0).isEmpty(), "Shift click");
        menu.removed(player);
        var saved = cabinet.saveWithoutMetadata();
        saved.putBoolean("isLocked", true);
        saved.putInt("lock", 1234);
        cabinet.load(saved);
        h.assertTrue(!cabinet.accessible(player), "Locked cabinet");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForgeRegistries.ITEMS.getValue(id("key_red"))));
        h.assertTrue(cabinet.accessible(player), "Master key");
        h.setBlock(POS, Blocks.AIR);
        dropped(h, 41);
        h.succeed();
    }

    private static void dropped(GameTestHelper h, int count) {
        int total = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos(h))).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(total == count, "Expected " + count + " diamonds, got " + total);
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void skeletonRotationAndContents(GameTestHelper h) {
        BlockState s = check(h, "skeleton_holder", 2, 10);
        shape(h, s, new AABB(BlockPos.ZERO));
        Player player = h.makeMockPlayer();
        player.setYRot(0);
        var ctx = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(s.getBlock()), hit(h));
        h.assertTrue(s.getBlock().getStateForPlacement(ctx).getValue(DisplayBlock.Skeleton.FACING) == Direction.EAST, "Legacy meta 5");
        exchange(h, s, player);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void pedestalStackExchange(GameTestHelper h) {
        BlockState s = check(h, "pedestal", 2, 10);
        shape(h, s, new AABB(BlockPos.ZERO));
        exchange(h, s, h.makeMockPlayer());
        h.succeed();
    }

    private static void exchange(GameTestHelper h, BlockState s, Player player) {
        h.setBlock(POS, s);
        var level = h.getLevel();
        var display = (DisplayEntity) level.getBlockEntity(pos(h));
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, new ItemStack(Items.DIAMOND, 17));
        player.setShiftKeyDown(true);
        h.assertTrue(s.use(level, player, hand, hit(h)) == InteractionResult.PASS, "Sneak bypass");
        player.setShiftKeyDown(false);
        s.use(level, player, hand, hit(h));
        h.assertTrue(player.getItemInHand(hand).isEmpty() && display.item().getCount() == 17, "Whole stack");
        display.load(display.getUpdateTag());
        s.use(level, player, hand, hit(h));
        h.assertTrue(player.getItemInHand(hand).getCount() == 17 && display.item().isEmpty(), "Retrieve after sync");
        s.use(level, player, hand, hit(h));
        h.setBlock(POS, Blocks.AIR);
        dropped(h, 17);
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void propRecycling(GameTestHelper h) {
        var recipes = AnvilRecipes.availableRecipes();
        int first = AnvilRecipes.getConstruction().size();
        h.assertTrue(recipes.size() == first + 8, "Computer, four CRTs, dusty cabinet, radio and tape recorder");
        for (int i = first; i < recipes.size(); i++) {
            var recipe = recipes.get(i);
            h.assertTrue(AnvilRecipes.indexOf(recipe) == i && recipe.output.stream().noneMatch(out -> out.stack.isEmpty()), "Valid recycling outputs");
        }
        Player player = h.makeMockPlayer();
        player.getInventory().add(new ItemStack(Deco2PropsRegistration.DUSTY.get()));
        h.assertTrue(AnvilCrafting.craft(player, 1, first + 5, 0), "Dusty cabinet recycling");
        h.assertTrue(player.getInventory().countItem(ForgeRegistries.ITEMS.getValue(id("plate_steel"))) >= 2, "Guaranteed plates");
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout", batch = "deco2Props")
    public static void poweredPedestalRing(GameTestHelper h) {
        BlockPos center = new BlockPos(4, 2, 4);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos p = center.relative(side, 3);
            h.setBlock(p, Deco2PropsRegistration.PEDESTAL.get());
            var display = (DisplayEntity) h.getLevel().getBlockEntity(h.absolutePos(p));
            display.display(new ItemStack(ForgeRegistries.ITEMS.getValue(id(side.getAxis() == Direction.Axis.X ? "plate_gold" : "plate_lead"))));
        }
        h.setBlock(center, Deco2PropsRegistration.PEDESTAL.get());
        var display = (DisplayEntity) h.getLevel().getBlockEntity(h.absolutePos(center));
        display.display(new ItemStack(ForgeRegistries.ITEMS.getValue(id("gun_light_revolver"))));
        h.setBlock(center.below(), Blocks.REDSTONE_BLOCK);
        h.assertTrue(display.item().is(ForgeRegistries.ITEMS.getValue(id("gun_light_revolver_dani"))), "Redstone result");
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var outside = (DisplayEntity) h.getLevel().getBlockEntity(h.absolutePos(center.relative(side, 3)));
            h.assertTrue(outside.item().isEmpty(), "Ring input consumed");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "deco2Props")
    public static void steelCabinetRecipe(GameTestHelper h) {
        var recipe = h.getLevel().getRecipeManager().byKey(id("filing_cabinet_steel")).orElseThrow();
        h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).is(Deco2PropsRegistration.STEEL.get().asItem()), "Steel output");
        for (int i = 0; i < 9; i++) {
            var ingredient = recipe.getIngredients().get(i);
            if (i % 2 == 0 && i != 4) h.assertTrue(ingredient.isEmpty(), "Corners");
            else h.assertTrue(ingredient.test(new ItemStack(ForgeRegistries.ITEMS.getValue(id(i == 4 ? "plate_polymer" : "plate_steel")))), "Plate " + i);
        }
        h.succeed();
    }
}
