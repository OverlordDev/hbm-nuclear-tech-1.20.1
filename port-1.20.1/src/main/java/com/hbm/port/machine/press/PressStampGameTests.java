package com.hbm.port.machine.press;

import com.hbm.port.HbmPort;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.item.ItemStamp.StampType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the completed stamp family and every press recipe whose input and output exist in
 * the port: the seven FLAT recipes, the thirteen PLATE recipes, the four C9/C50 casing recipes,
 * the eleven WIRE recipes, the silicon CIRCUIT recipe, the three briquette FLAT rows and the
 * meteorite sword FLAT row (40 total in miscitems1).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PressStampGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, (byte) 0x50, (byte) 0x4E, (byte) 0x47, (byte) 0x0D, (byte) 0x0A, (byte) 0x1A, (byte) 0x0A};

    /** The full original registration table for the burner-press material tiers. */
    private static final Object[][] STAMP_TABLE = {
            {"stamp_stone_flat", 32, StampType.FLAT},
            {"stamp_stone_plate", 32, StampType.PLATE},
            {"stamp_stone_wire", 32, StampType.WIRE},
            {"stamp_stone_circuit", 32, StampType.CIRCUIT},
            {"stamp_iron_flat", 64, StampType.FLAT},
            {"stamp_iron_plate", 64, StampType.PLATE},
            {"stamp_iron_wire", 64, StampType.WIRE},
            {"stamp_iron_circuit", 64, StampType.CIRCUIT},
            {"stamp_steel_flat", 192, StampType.FLAT},
            {"stamp_steel_plate", 192, StampType.PLATE},
            {"stamp_steel_wire", 192, StampType.WIRE},
            {"stamp_steel_circuit", 192, StampType.CIRCUIT},
            {"stamp_titanium_flat", 256, StampType.FLAT},
            {"stamp_titanium_plate", 256, StampType.PLATE},
            {"stamp_titanium_wire", 256, StampType.WIRE},
            {"stamp_titanium_circuit", 256, StampType.CIRCUIT},
            {"stamp_obsidian_flat", 512, StampType.FLAT},
            {"stamp_obsidian_plate", 512, StampType.PLATE},
            {"stamp_obsidian_wire", 512, StampType.WIRE},
            {"stamp_obsidian_circuit", 512, StampType.CIRCUIT},
            {"stamp_desh_flat", 0, StampType.FLAT},
            {"stamp_desh_plate", 0, StampType.PLATE},
            {"stamp_desh_wire", 0, StampType.WIRE},
            {"stamp_desh_circuit", 0, StampType.CIRCUIT}};

    private static final Object[][] FLAT_RECIPES = {
            {"powder_quartz", "minecraft:quartz"},
            {"powder_lapis", "minecraft:lapis_lazuli"},
            {"powder_diamond", "minecraft:diamond"},
            {"powder_emerald", "minecraft:emerald"}};

    private static final Object[][] WIRE_RECIPES = {
            {"hbm:ingot_copper", "hbm:wire_fine_copper"},
            {"hbm:ingot_red_copper", "hbm:wire_fine_red_copper"},
            {"hbm:ingot_steel", "hbm:wire_fine_steel"},
            {"hbm:ingot_lead", "hbm:wire_fine_lead"},
            {"hbm:ingot_aluminium", "hbm:wire_fine_aluminium"},
            {"hbm:ingot_tungsten", "hbm:wire_fine_tungsten"},
            {"minecraft:gold_ingot", "hbm:wire_fine_gold"}};

    @GameTest(template = "empty")
    public static void stampsMatchOriginalRegistrationTable(GameTestHelper helper) {
        if (HbmStamps.specs().size() != STAMP_TABLE.length) {
            helper.fail("Stamp registration has " + HbmStamps.specs().size()
                    + " entries instead of the expected " + STAMP_TABLE.length);
            return;
        }
        for (Object[] row : STAMP_TABLE) {
            String name = (String) row[0];
            int durability = (int) row[1];
            StampType type = (StampType) row[2];
            Item item = BuiltInRegistries.ITEM.get(id(name));
            if (item == Items.AIR || item != HbmStamps.item(name)) {
                helper.fail("Missing stamp item hbm:" + name);
                return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + name)) {
                helper.fail("hbm:" + name + " uses translation key " + item.getDescriptionId());
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 1) {
                helper.fail("hbm:" + name + " does not stack to 1");
                return;
            }
            if (new ItemStack(item).getMaxDamage() != durability) {
                helper.fail("hbm:" + name + " has durability " + new ItemStack(item).getMaxDamage()
                        + " instead of " + durability);
                return;
            }
            if (((com.hbm.port.item.ItemStamp) item).stampType() != type) {
                helper.fail("hbm:" + name + " has the wrong stamp type");
                return;
            }
            String model = readResource("/assets/hbm/models/item/" + name + ".json");
            if (model == null || !model.contains("\"hbm:item/" + name + "\"")) {
                helper.fail("Stamp model for hbm:" + name + " does not use hbm:item/" + name);
                return;
            }
            byte[] header = readHeader("/assets/hbm/textures/item/" + name + ".png");
            if (header == null || !Arrays.equals(header, PNG_SIGNATURE)) {
                helper.fail("Missing or invalid stamp texture for hbm:" + name);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flatRecipesProduceOriginalDustOutputs(GameTestHelper helper) {
        ItemStack stamp = new ItemStack(HbmStamps.STAMP_STONE_FLAT.get());
        for (Object[] row : FLAT_RECIPES) {
            Item input = item("hbm:" + row[0]);
            Item expected = item((String) row[1]);
            ItemStack output = PressRecipes.getOutput(new ItemStack(input), stamp);
            if (!output.is(expected) || output.getCount() != 1) {
                helper.fail("Flat stamp did not turn hbm:" + row[0] + " into " + row[1]);
                return;
            }
        }
        if (!PressRecipes.getOutput(new ItemStack(hbm("powder_quartz")), new ItemStack(HbmStamps.STAMP_STONE_WIRE.get())).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(Items.COBBLESTONE), stamp).isEmpty()) {
            helper.fail("Flat recipe matcher accepted an invalid input");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wireRecipesProduceEightFineWires(GameTestHelper helper) {
        ItemStack stamp = new ItemStack(HbmStamps.STAMP_IRON_WIRE.get());
        for (Object[] row : WIRE_RECIPES) {
            ItemStack output = PressRecipes.getOutput(new ItemStack(item((String) row[0])), stamp);
            if (!output.is(item((String) row[1])) || output.getCount() != 8) {
                helper.fail("Wire stamp did not produce eight " + row[1] + " from " + row[0]);
                return;
            }
        }
        if (!PressRecipes.getOutput(new ItemStack(hbm("ingot_copper")), new ItemStack(HbmStamps.STAMP_IRON_FLAT.get())).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(hbm("billet_silicon")), stamp).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(Items.IRON_INGOT), stamp).isEmpty()) {
            helper.fail("Wire recipe matcher accepted an invalid input");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void circuitRecipeAndPressCountTable(GameTestHelper helper) {
        ItemStack output = PressRecipes.getOutput(new ItemStack(hbm("billet_silicon")),
                new ItemStack(HbmStamps.STAMP_STONE_CIRCUIT.get()));
        if (!output.is(hbm("circuit_silicon")) || output.getCount() != 1) {
            helper.fail("Circuit stamp did not turn a silicon billet into one printed silicon wafer");
            return;
        }
        if (!PressRecipes.getOutput(new ItemStack(hbm("ingot_silicon")),
                new ItemStack(HbmStamps.STAMP_STONE_CIRCUIT.get())).isEmpty()) {
            helper.fail("Circuit recipe accepted an ingot instead of a billet");
            return;
        }
        if (PressRecipes.recipeCount() != 40
                || PressRecipes.recipeCount(StampType.FLAT) != 11
                || PressRecipes.recipeCount(StampType.PLATE) != 13
                || PressRecipes.recipeCount(StampType.WIRE) != 11
                || PressRecipes.recipeCount(StampType.CIRCUIT) != 1
                || PressRecipes.recipeCount(StampType.C9) != 2
                || PressRecipes.recipeCount(StampType.C50) != 2
                || PressRecipes.recipeCount(StampType.PRINTING1) != 0) {
            helper.fail("Press recipe count table is wrong: total=" + PressRecipes.recipeCount());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void wireOperationProducesWiresAndWearsStamp(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, PressRegistration.PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof PressEntity press)) {
            helper.fail("Missing press block entity");
            return;
        }
        press.setItem(0, new ItemStack(Items.COAL));
        press.setItem(1, new ItemStack(HbmStamps.STAMP_IRON_WIRE.get()));
        press.setItem(2, new ItemStack(hbm("ingot_copper")));
        int ticks = 0;
        while (press.getItem(3).isEmpty() && ticks++ < 500) PressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (!press.getItem(3).is(hbm("wire_fine_copper")) || press.getItem(3).getCount() != 8) {
            helper.fail("Press did not produce eight copper wires");
            return;
        }
        if (!press.getItem(2).isEmpty() || press.getItem(1).getDamageValue() != 1 || press.burnTime != 1400) {
            helper.fail("Wire operation consumed the wrong input, stamp damage or fuel");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void circuitOperationWearsStampUntilItBreaks(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, PressRegistration.PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof PressEntity press)) {
            helper.fail("Missing press block entity");
            return;
        }
        ItemStack stamp = new ItemStack(HbmStamps.STAMP_STONE_CIRCUIT.get());
        stamp.setDamageValue(stamp.getMaxDamage() - 1);
        press.setItem(0, new ItemStack(Items.COAL));
        press.setItem(1, stamp);
        press.setItem(2, new ItemStack(hbm("billet_silicon")));
        int ticks = 0;
        while (press.getItem(3).isEmpty() && ticks++ < 500) PressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (!press.getItem(3).is(hbm("circuit_silicon")) || press.getItem(3).getCount() != 1) {
            helper.fail("Press did not produce a printed silicon wafer");
            return;
        }
        if (!press.getItem(1).isEmpty() || !press.getItem(2).isEmpty()) {
            helper.fail("Circuit operation did not consume the billet or break the stamp");
            return;
        }
        helper.succeed();
    }

    private static Item hbm(String path) {
        return item("hbm:" + path);
    }

    private static Item item(String registryName) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(registryName));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static byte[] readHeader(String path) {
        try (InputStream stream = PressStampGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readNBytes(8);
        } catch (IOException exception) {
            return null;
        }
    }

    private static String readResource(String path) {
        try (InputStream stream = PressStampGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return null;
        }
    }
}
