package com.hbm.port.block.deco4;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.shredder.ShredderRecipe;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Deco4GameTests {
    private static final BlockPos P = new BlockPos(2, 2, 2);
    private static final AABB FULL = new AABB(0, 0, 0, 1, 1, 1);
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, name); }
    private static Block block(String name) { return ForgeRegistries.BLOCKS.getValue(id(name)); }

    private static BlockState check(GameTestHelper h, String name, int hardness, int resistance, SoundType sound, AABB box) {
        Block b = block(name);
        h.assertTrue(b != null && b.asItem() instanceof BlockItem item && item.getBlock() == b
                && ForgeRegistries.ITEMS.getValue(id(name)) == item, name + " block and item");
        var state = b.defaultBlockState();
        var pos = h.absolutePos(P);
        boolean wood = sound == SoundType.WOOD;
        h.assertTrue(state.getDestroySpeed(h.getLevel(), pos) == hardness && b.getExplosionResistance() == resistance
                && state.getSoundType() == sound && state.getLightEmission() == 0, name + " properties");
        h.assertTrue(state.requiresCorrectToolForDrops() != wood && state.is(wood ? BlockTags.MINEABLE_WITH_AXE
                : BlockTags.MINEABLE_WITH_PICKAXE), name + " tool");
        h.assertTrue(state.getCollisionShape(h.getLevel(), pos).bounds().equals(box), name + " collision");
        var drops = Block.getDrops(state, h.getLevel(), pos, null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(block(name.replace("double_", "")).asItem())
                && drops.get(0).getCount() == (name.contains("double_") ? 2 : 1), name + " drops");
        return state;
    }

    private static BlockPlaceContext placement(GameTestHelper h, Block b, int yaw) {
        var player = h.makeMockPlayer();
        player.setYRot(yaw);
        var pos = h.absolutePos(P);
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(b),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void vehicle(GameTestHelper h, String name) {
        var state = check(h, name, 10, 10, SoundType.METAL, FULL);
        h.assertTrue(!state.canOcclude(), name + " opacity");
        for (int i = 0; i < 4; i++) {
            var placed = state.getBlock().getStateForPlacement(placement(h, state.getBlock(), i * 90));
            h.assertTrue(placed.getValue(DecoBlock.FACING) == Direction.fromYRot(i * 90), name + " yaw " + i);
        }
    }

    @GameTest(template = "empty")
    public static void boatFacing(GameTestHelper h) {
        vehicle(h, "boat");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void boxcarFacingAndRecycling(GameTestHelper h) {
        vehicle(h, "boxcar");
        var recipe = (ShredderRecipe) h.getLevel().getRecipeManager().byKey(id("shredder_boxcar")).orElseThrow();
        var out = recipe.copyOutputs()[0];
        h.assertTrue(recipe.input().test(new ItemStack(block("boxcar"))) && out.getCount() == 32
                && out.is(HbmPort.POWDER_STEEL.get()), "boxcar recycling");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lightstoneVariants(GameTestHelper h) {
        for (String suffix : List.of("", "_tile", "_bricks", "_bricks_chiseled", "_chiseled")) {
            check(h, "lightstone" + suffix, 2, 15, SoundType.STONE, FULL);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void slabHalvesAndMerging(GameTestHelper h) {
        for (String suffix : List.of("", "_bricks")) {
            var state = check(h, "stones_slab" + suffix, 2, 15, SoundType.STONE, new AABB(0, 0, 0, 1, 0.5, 1));
            var top = state.setValue(SlabBlock.TYPE, SlabType.TOP);
            h.assertTrue(top.getCollisionShape(h.getLevel(), h.absolutePos(P)).bounds().equals(new AABB(0, 0.5, 0, 1, 1, 1)), "top half");
            h.setBlock(P, state);
            var merged = state.getBlock().getStateForPlacement(placement(h, state.getBlock(), 0));
            h.assertTrue(merged.is(block("stones_double_slab" + suffix)), "merged " + suffix);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void doubleSlabPickAndDrops(GameTestHelper h) {
        for (String suffix : List.of("", "_bricks")) {
            var state = check(h, "stones_double_slab" + suffix, 2, 15, SoundType.STONE, FULL);
            var pick = state.getBlock().getCloneItemStack(h.getLevel(), h.absolutePos(P), state);
            h.assertTrue(pick.is(block("stones_slab" + suffix).asItem()), "double slab pick");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void plateColorsAndSound(GameTestHelper h) {
        var sound = Deco4Registration.PLATE;
        h.assertTrue(sound.getPlaceSound() == HbmSounds.get("block.platemetalPlace") && sound.getBreakSound() == sound.getPlaceSound()
                && sound.getStepSound() == HbmSounds.get("step.platemetal") && sound.getPitch() == 1 && sound.getVolume() == 1, "plate sound");
        for (String suffix : List.of("", "_black", "_white", "_red", "_green", "_light_gray", "_blue", "_purple", "_cyan",
                "_pink", "_lime", "_yellow", "_light_blue", "_magenta", "_orange")) {
            check(h, "platemetal" + suffix, 5, 10, sound, FULL);
            if (!suffix.isEmpty()) recipe(h, "platemetal" + suffix, 8);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vinylVariants(GameTestHelper h) {
        check(h, "vinyl_tile", 10, 60, SoundType.GLASS, FULL);
        check(h, "vinyl_tile_small", 10, 60, SoundType.GLASS, FULL);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void woodBoundsAndSupport(GameTestHelper h) {
        var roof = check(h, "wood_structure", 5, 15, SoundType.WOOD, new AABB(0, 0, 0, 1, 3/16D, 1));
        var ceiling = check(h, "wood_structure_ceiling", 5, 15, SoundType.WOOD, new AABB(0, 14/16D, 0, 1, 1, 1));
        var frame = check(h, "wood_structure_scaffold", 5, 15, SoundType.WOOD, new AABB(1/16D, 0, 1/16D, 15/16D, 1, 15/16D));
        var pos = h.absolutePos(P);
        h.assertTrue(frame.getShape(h.getLevel(), pos).bounds().equals(FULL), "scaffold selection");
        var player = h.makeMockPlayer();
        for (var state : List.of(roof, ceiling, frame)) {
            h.assertTrue(new ItemStack(state.getBlock()).getBurnTime(null) == 300, "wood fuel");
            h.assertTrue(!state.canOcclude() && state.isLadder(h.getLevel(), pos, player) == (state == frame), "wood climbing");
            for (Direction face : Direction.values()) {
                h.assertTrue(state.isFaceSturdy(h.getLevel(), pos, face) == (state == frame && face == Direction.UP), "wood support " + face);
            }
        }
        player.fallDistance = 5;
        player.setDeltaMovement(1, -1, -1);
        frame.entityInside(h.getLevel(), pos, player);
        h.assertTrue(player.fallDistance == 0 && player.getDeltaMovement().equals(new Vec3(0.15, -0.15, -0.15)), "scaffold braking");
        player.setShiftKeyDown(true);
        frame.entityInside(h.getLevel(), pos, player);
        h.assertTrue(player.getDeltaMovement().y == 0, "scaffold sneak");
        player.horizontalCollision = true;
        frame.entityInside(h.getLevel(), pos, player);
        h.assertTrue(player.getDeltaMovement().y == 0.2, "scaffold ascent");
        h.succeed();
    }

    private static void recipe(GameTestHelper h, String name, int count) {
        var recipe = h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        var result = recipe.getResultItem(h.getLevel().registryAccess());
        h.assertTrue(result.is(block(name.replace("_from_small", "")).asItem()) && result.getCount() == count && !recipe.isIncomplete(), name);
    }

    @GameTest(template = "empty")
    public static void decoCrafting(GameTestHelper h) {
        for (String name : List.of("lightstone_tile_stairs", "lightstone_bricks_stairs")) recipe(h, name, 4);
        for (String name : List.of("lightstone", "lightstone_tile", "lightstone_bricks", "vinyl_tile", "vinyl_tile_small", "wood_structure_scaffold")) recipe(h, name, 4);
        for (String name : List.of("lightstone_chiseled", "lightstone_bricks_chiseled", "vinyl_tile_from_small", "platemetal")) recipe(h, name, 1);
        for (String name : List.of("stones_slab", "stones_slab_bricks")) recipe(h, name, 6);
        for (String name : List.of("wood_structure", "wood_structure_ceiling")) recipe(h, name, 16);
        for (boolean forward : List.of(true, false)) {
            var iron = ForgeRegistries.ITEMS.getValue(id("plate_iron"));
            var plate = block("platemetal").asItem();
            h.assertTrue(AnvilRecipes.getConstruction().stream().anyMatch(r -> r.tierLower == 1 && r.input.size() == 1
                    && r.input.get(0).stacksize == (forward ? 1 : 4) && r.input.get(0).matches(new ItemStack(forward ? iron : plate, 4))
                    && r.output.size() == 1 && r.output.get(0).stack.is(forward ? plate : iron)
                    && r.output.get(0).stack.getCount() == (forward ? 4 : 1)), "plate conversion " + forward);
        }
        h.succeed();
    }
}
