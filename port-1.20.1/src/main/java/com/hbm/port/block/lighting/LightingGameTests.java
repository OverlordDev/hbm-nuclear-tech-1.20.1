package com.hbm.port.block.lighting;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.radiation.source.HazardRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class LightingGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(String path) {
        return ForgeRegistries.BLOCKS.getValue(id(path));
    }

    private static void values(GameTestHelper h, String path, float strength, SoundType sound, int light) {
        Block b = block(path);
        h.assertTrue(b != null && b != Blocks.AIR && b.asItem() == ForgeRegistries.ITEMS.getValue(id(path)), path);
        BlockState s = b.defaultBlockState();
        h.assertTrue(s.getDestroySpeed(h.getLevel(), POS) == strength && b.getExplosionResistance() == strength, path + " strength");
        h.assertTrue(s.getSoundType() == sound && s.getLightEmission() == light, path + " sound/light");
        h.assertTrue(s.hasBlockEntity() == path.equals("lantern_behemoth") && s.getFluidState().isEmpty() && !s.isSignalSource(), path + " passive fixture");
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void lightingValues(GameTestHelper h) {
        for (String color : new String[]{"blue", "green"}) {
            values(h, "lamp_tritium_" + color + "_on", 3, SoundType.GLASS, 15);
            values(h, "lamp_tritium_" + color + "_off", 3, SoundType.GLASS, 0);
        }
        for (String type : new String[]{"incandescent", "halogen", "fluoro"}) {
            values(h, "spotlight_" + type, .5F, SoundType.STONE, 15);
            values(h, "spotlight_" + type + "_off", .5F, SoundType.STONE, 0);
        }
        values(h, "lamp_demon", 3, SoundType.METAL, 15);
        values(h, "lantern", 3, SoundType.METAL, 15);
        values(h, "lantern_behemoth", 3, SoundType.METAL, 0);
        h.succeed();
    }

    /**
     * The lantern OBJs used to reference `vt 189` while defining no `vt` at all, which made
     * {@code TesrObjMesh} throw and left the lantern block and item models unbaked. Face indices
     * are global in OBJ, so the counts are collected first and the faces validated afterwards.
     */
    @GameTest(template = "empty", batch = "lighting")
    public static void lanternObjFacesOnlyReferenceExistingVertices(GameTestHelper h) {
        for (String name : new String[]{"lantern", "lantern_broken", "lantern_item"}) {
            String path = "/assets/hbm/models/lighting/" + name + ".obj";
            List<String> lines;
            try (InputStream in = LightingGameTests.class.getResourceAsStream(path)) {
                if (in == null) { h.fail("Missing " + path); return; }
                lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            } catch (IOException e) {
                h.fail("Could not read " + path + ": " + e.getMessage()); return;
            }
            int v = 0, vt = 0, vn = 0;
            for (String line : lines) {
                String[] fields = line.trim().split("\\s+");
                switch (fields[0]) {
                    case "v" -> v++;
                    case "vt" -> vt++;
                    case "vn" -> vn++;
                    default -> { }
                }
            }
            int lineNo = 0;
            for (String line : lines) {
                lineNo++;
                String[] fields = line.trim().split("\\s+");
                if (!fields[0].equals("f")) continue;
                for (int i = 1; i < fields.length; i++) {
                    String[] index = fields[i].split("/");
                    if (Integer.parseInt(index[0]) > v
                            || (index.length > 1 && !index[1].isEmpty() && Integer.parseInt(index[1]) > vt)
                            || (index.length > 2 && Integer.parseInt(index[2]) > vn)) {
                        h.fail(path + ":" + lineNo + " references a missing vertex component"); return;
                    }
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void tritiumPowerDelay(GameTestHelper h) {
        h.setBlock(POS, block("lamp_tritium_blue_off"));
        h.setBlock(POS.east(2), block("lamp_tritium_green_off"));
        h.setBlock(POS.east(), Blocks.REDSTONE_BLOCK);
        h.assertBlockPresent(block("lamp_tritium_blue_on"), POS);
        h.assertBlockPresent(block("lamp_tritium_green_on"), POS.east(2));
        h.setBlock(POS.east(), Blocks.AIR);
        h.runAfterDelay(3, () -> h.assertBlockPresent(block("lamp_tritium_blue_on"), POS));
        h.runAfterDelay(4, () -> {
            h.assertBlockPresent(block("lamp_tritium_blue_off"), POS);
            h.assertBlockPresent(block("lamp_tritium_green_off"), POS.east(2));
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void spotlightInvertedPower(GameTestHelper h) {
        String[] types = {"incandescent", "fluoro", "halogen"};
        for (int i = 0; i < types.length; i++) {
            BlockPos pos = POS.south(i);
            h.setBlock(pos.west(), Blocks.STONE);
            h.setBlock(pos, block("spotlight_" + types[i]).defaultBlockState().setValue(Spotlight.FACING, Direction.EAST));
            h.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
        }
        h.runAfterDelay(3, () -> h.assertBlockPresent(block("spotlight_halogen"), POS.south(2)));
        h.runAfterDelay(4, () -> {
            for (int i = 0; i < types.length; i++) {
                BlockPos pos = POS.south(i);
                h.assertBlockPresent(block("spotlight_" + types[i] + "_off"), pos);
                h.setBlock(pos.above(), Blocks.AIR);
                h.assertBlockPresent(block("spotlight_" + types[i]), pos);
                h.assertTrue(h.getBlockState(pos).getValue(Spotlight.FACING) == Direction.EAST, "facing changed");
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void spotlightRepair(GameTestHelper h) {
        BlockState broken = block("spotlight_fluoro_off").defaultBlockState().setValue(Spotlight.BROKEN, true);
        for (int i = 0; i < 3; i++) {
            h.setBlock(POS.east(i).below(), Blocks.STONE);
            h.setBlock(POS.east(i), broken);
        }
        BlockPos pos = h.absolutePos(POS);
        h.getBlockState(POS).use(h.getLevel(), h.makeMockPlayer(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        for (int i = 0; i < 3; i++) h.assertBlockPresent(block("spotlight_fluoro"), POS.east(i));
        h.assertTrue(h.getBlockState(POS.east()).getValue(Spotlight.JOIN) == 5, "missing middle segment");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void spotlightMount(GameTestHelper h) {
        BlockState lamp = block("spotlight_halogen").defaultBlockState().setValue(Spotlight.FACING, Direction.NORTH);
        h.assertTrue(lamp.rotate(Rotation.CLOCKWISE_90).getValue(Spotlight.FACING) == Direction.EAST, "rotation");
        h.setBlock(POS.south(), Blocks.STONE);
        h.setBlock(POS, lamp);
        h.assertTrue(lamp.getCollisionShape(h.getLevel(), h.absolutePos(POS)).isEmpty(), "collision");
        h.setBlock(POS.south(), Blocks.AIR);
        h.assertBlockPresent(Blocks.AIR, POS);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void lanternPartsAndBlindness(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(POS);
        Block lantern = block("lantern");
        h.setBlock(POS, lantern);
        lantern.setPlacedBy(level, base, lantern.defaultBlockState(), null, new ItemStack(lantern));
        h.assertBlockPresent(lantern, POS.above(4));
        EntityGlyphid glyphid = h.spawn(GlyphidRegistration.GLYPHID.get(), POS.east(2));
        lantern.tick(lantern.defaultBlockState(), level, base, level.random);
        h.assertTrue(glyphid.hasEffect(MobEffects.BLINDNESS) && glyphid.getEffect(MobEffects.BLINDNESS).getDuration() == 100, "blindness");
        h.setBlock(POS.above(2), Blocks.AIR);
        for (int i = 0; i < 5; i++) h.assertBlockPresent(Blocks.AIR, POS.above(i));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void oldLanternRepair(GameTestHelper h) {
        BlockLanternBehemoth old = (BlockLanternBehemoth) block("lantern_behemoth");
        BlockState broken = old.defaultBlockState().setValue(BlockLanternBehemoth.BROKEN, true);
        h.setBlock(POS, broken);
        BlockPos pos = h.absolutePos(POS);
        var required = old.getRepairMaterials(h.getLevel(), pos, broken);
        h.assertTrue(required.get(0).is(ForgeRegistries.ITEMS.getValue(id("plate_steel"))) && required.get(0).getCount() == 2
                && required.get(1).is(ForgeRegistries.ITEMS.getValue(id("circuit_basic"))) && required.get(1).getCount() == 1, "materials");
        old.repair(h.getLevel(), pos, broken, h.makeMockPlayer());
        var signal = (BlockLanternBehemoth.Communication) h.getLevel().getBlockEntity(pos);
        h.assertTrue(signal.timer == 400 && signal.reputation == 0, "repair snapshot");
        h.assertTrue(!signal.getCapability(ForgeCapabilities.ENERGY).isPresent()
                && !signal.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "unexpected consumption");
        h.assertTrue(!old.isDamaged(h.getLevel(), pos, broken) && h.getLevel().getBlockTicks().hasScheduledTick(pos, old), "repair");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void demonLampHazard(GameTestHelper h) {
        Block lamp = block("lamp_demon");
        h.assertTrue(HazardRegistry.getRadiation(new ItemStack(lamp)) == 100000F, "demon lamp inventory hazard");
        h.setBlock(POS, lamp);
        h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(POS), lamp), "missing radiation tick");
        h.setBlock(POS, Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "lighting")
    public static void lightingRecipes(GameTestHelper h) {
        recipe(h, "lamp_tritium_blue_off", 1, "minecraft:glass", "powder_fire", "cell_tritium", "powder_aluminium");
        recipe(h, "lamp_tritium_green_off", 1, "minecraft:glass", "powder_fire", "cell_tritium", "sulfur");
        recipe(h, "lamp_demon", 1, "", "demon_core_closed", "", "ingot_steel", "", "ingot_steel");
        recipe(h, "lantern", 1, "minecraft:glass_pane", "minecraft:glowstone_dust", "minecraft:glass_pane", "", "steel_beam", "", "", "steel_beam", "");
        recipe(h, "spotlight_incandescent", 8, "minecraft:glass_pane", "wire_fine_tungsten", "minecraft:iron_ingot");
        recipe(h, "spotlight_fluoro", 8, "minecraft:glass_pane", "ingot_mercury", "plate_aluminium");
        recipe(h, "spotlight_halogen", 8, "minecraft:glass_pane", "powder_bromine", "plate_steel");
        h.succeed();
    }

    private static void recipe(GameTestHelper h, String name, int count, String... inputs) {
        Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        ItemStack result = recipe.getResultItem(h.getLevel().registryAccess());
        h.assertTrue(result.is(block(name).asItem()) && result.getCount() == count && recipe.getIngredients().size() == inputs.length, name);
        for (int i = 0; i < inputs.length; i++) {
            String input = inputs[i];
            ItemStack stack = input.isEmpty() ? ItemStack.EMPTY : new ItemStack(ForgeRegistries.ITEMS.getValue(
                    input.contains(":") ? new ResourceLocation(input) : id(input)));
            h.assertTrue(recipe.getIngredients().get(i).test(stack), name + " slot " + i + " " + input);
        }
    }
}
