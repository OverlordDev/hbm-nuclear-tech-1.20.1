package com.hbm.port.worldgen.ntm;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Every converted 1.7.10 structure template must load, hold blocks, and be wired into the structure set. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NtmStructuresGameTests {
    private static final List<String> IDS = List.of(
            "spire", "altar", "vertibird", "crashed_vertibird", "beached_patrol", "aircraft_carrier", "oil_rig",
            "lighthouse", "dish", "water_pump", "forest_chem", "laboratory", "forest_post", "radio_house",
            "factory", "crane", "broadcasting_tower", "crashed_plane_1", "crashed_plane_2", "desert_shack_1",
            "desert_shack_2", "desert_shack_3", "dead_dish_small", "ruins_a", "ruins_b", "ruins_c", "ruins_d",
            "ruins_e", "ruins_f", "ruins_g", "ruins_h", "ruins_i", "ruins_j", "tower_base",
            "falloutshelter_house", "abandoned_arcticstation", "military_base", "submarine");

    @GameTest(template = "empty")
    public static void everyTemplateLoadsWithBlocks(GameTestHelper helper) {
        var manager = helper.getLevel().getStructureManager();
        for (String id : IDS) {
            StructureTemplate template = manager.get(new ResourceLocation("hbm", "ntm/" + id)).orElse(null);
            helper.assertTrue(template != null, id + ": template missing");
            var size = template.getSize();
            helper.assertTrue(size.getX() > 0 && size.getY() > 0 && size.getZ() > 0, id + ": empty size");
            var saved = template.save(new net.minecraft.nbt.CompoundTag());
            var palette = saved.getList("palette", 10);
            var blocks = saved.getList("blocks", 10);
            int solid = 0;
            for (int i = 0; i < blocks.size(); i++) {
                String name = palette.getCompound(blocks.getCompound(i).getInt("state")).getString("Name");
                if (!name.equals("minecraft:air") && !name.equals("minecraft:structure_void")) solid++;
            }
            helper.assertTrue(solid > 20, id + ": only " + solid + " solid blocks");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyStructureIsRegisteredAndInSet(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        Registry<Structure> structures = access.registryOrThrow(Registries.STRUCTURE);
        Registry<StructureSet> sets = access.registryOrThrow(Registries.STRUCTURE_SET);
        StructureSet set = sets.get(new ResourceLocation("hbm", "ntm"));
        helper.assertTrue(set != null, "structure set hbm:ntm missing");
        for (String id : IDS) {
            Structure s = structures.get(new ResourceLocation("hbm", id));
            helper.assertTrue(s instanceof NtmTemplateStructure, id + ": structure missing");
            boolean listed = set.structures().stream().anyMatch(e -> e.structure().value() == s);
            helper.assertTrue(listed, id + ": not in the structure set");
        }
        helper.assertTrue(set.structures().size() == IDS.size(), "set size " + set.structures().size());
        helper.succeed();
    }
}
