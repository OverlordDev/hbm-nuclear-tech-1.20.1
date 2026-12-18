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

    /** Dungeons with their own structure set (a 1-in-N chance per chunk in the original). */
    private static final List<String> DUNGEONS = List.of("antenna", "desert_atom", "library", "spaceship", "barrel", "arctic_vault");

    @GameTest(template = "empty")
    public static void everyTemplateLoadsWithBlocks(GameTestHelper helper) {
        var manager = helper.getLevel().getStructureManager();
        for (String id : java.util.stream.Stream.concat(IDS.stream(), DUNGEONS.stream()).toList()) {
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
        for (String id : DUNGEONS) {
            helper.assertTrue(structures.get(new ResourceLocation("hbm", id)) instanceof NtmTemplateStructure,
                    id + ": structure missing");
            StructureSet own = sets.get(new ResourceLocation("hbm", id));
            helper.assertTrue(own != null && own.structures().size() == 1, id + ": own structure set missing");
        }
        helper.assertTrue(structures.get(new ResourceLocation("hbm", "ancient_tomb")) instanceof AncientTombStructure,
                "ancient_tomb structure missing");
        helper.assertTrue(sets.get(new ResourceLocation("hbm", "ancient_tomb")) != null, "ancient_tomb set missing");
        helper.succeed();
    }

    private static void place(GameTestHelper helper, String id, net.minecraft.core.BlockPos at) {
        var level = helper.getLevel();
        StructureTemplate template = level.getStructureManager().get(new ResourceLocation("hbm", "ntm/" + id)).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                .setIgnoreEntities(true).addProcessor(NtmVariants.INSTANCE);
        NtmTemplatePiece.placeTemplate(level, template, at, at, settings, level.getRandom());
    }

    @GameTest(template = "empty", batch = "ntmstruct")
    public static void dungeonChestsRollTheirOriginalPoolsAndMarkersResolve(GameTestHelper helper) {
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        place(helper, "antenna", origin);
        var libraryAt = origin.offset(10, 0, 0);
        place(helper, "library", libraryAt);
        helper.runAfterDelay(10, () -> {
            var level = helper.getLevel();
            boolean loot = false;
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(origin, origin.offset(3, 21, 3))) {
                if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container c) {
                    for (int i = 0; i < c.getContainerSize(); i++) loot |= !c.getItem(i).isEmpty();
                }
            }
            helper.assertTrue(loot, "the antenna chest must be filled from POOL_ANTENNA");
            int spawners = 0;
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(libraryAt, libraryAt.offset(9, 9, 11))) {
                var state = level.getBlockState(pos);
                helper.assertTrue(!state.is(net.minecraft.world.level.block.Blocks.BARRIER)
                        && !state.is(net.minecraft.world.level.block.Blocks.LIGHT)
                        && !state.is(net.minecraft.world.level.block.Blocks.BEDROCK), "an unresolved marker block at " + pos);
                if (state.is(net.minecraft.world.level.block.Blocks.SPAWNER)) {
                    spawners++;
                    helper.assertTrue(level.getBlockEntity(pos) != null, "spawner without block entity");
                }
            }
            helper.assertTrue(spawners == 4, "library spawners " + spawners);
            helper.succeed();
        });
    }

    private static int count(GameTestHelper helper, String id, net.minecraft.core.BlockPos at, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> match) {
        var level = helper.getLevel();
        StructureTemplate template = level.getStructureManager().get(new ResourceLocation("hbm", "ntm/" + id)).orElseThrow();
        var size = template.getSize();
        int n = 0;
        for (var pos : net.minecraft.core.BlockPos.betweenClosed(at, at.offset(size.getX(), size.getY(), size.getZ()))) {
            if (match.test(level.getBlockState(pos))) n++;
        }
        return n;
    }

    /** The vanilla shape update used to delete chains, spotlights and vines whose support came later in the pass. */
    // Big structures overwrite the neighbouring test areas: each of these gets a batch of its own.
    @GameTest(template = "empty", batch = "ntmhang", timeoutTicks = 400)
    public static void hangingBlocksSurviveThePlacement(GameTestHelper helper) {
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        var level = helper.getLevel();
        StructureTemplate crane = level.getStructureManager().get(new ResourceLocation("hbm", "ntm/crane")).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setIgnoreEntities(true);
        var chain = com.hbm.port.block.barbwire.BarbwireRegistration.DUNGEON_CHAIN.get();
        var chains = crane.filterBlocks(origin, settings, chain);
        helper.assertTrue(chains.size() > 100, "the crane template holds " + chains.size() + " chains");
        place(helper, "crane", origin);
        for (var info : chains) {
            helper.assertTrue(level.getBlockState(info.pos()).is(chain), "chain lost at " + info.pos());
        }
        var dishOrigin = origin.offset(80, 0, 0);
        StructureTemplate dish = level.getStructureManager().get(new ResourceLocation("hbm", "ntm/dish")).orElseThrow();
        var vines = dish.filterBlocks(dishOrigin, settings, net.minecraft.world.level.block.Blocks.VINE);
        helper.assertTrue(vines.size() > 20, "the dish template holds " + vines.size() + " vines");
        place(helper, "dish", dishOrigin);
        for (var info : vines) {
            helper.assertTrue(level.getBlockState(info.pos()).is(net.minecraft.world.level.block.Blocks.VINE), "vine lost at " + info.pos());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ntmbobble")
    public static void bobbleheadsAndMicrowavesAreNoLongerDropped(GameTestHelper helper) {
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        place(helper, "radio_house", origin);
        int bobbles = count(helper, "radio_house", origin, st -> st.getBlock().getDescriptionId().contains("bobblehead"));
        int microwaves = count(helper, "radio_house", origin, st -> st.is(
                net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "machine_microwave"))));
        helper.assertTrue(bobbles == 1, "bobbleheads " + bobbles);
        helper.assertTrue(microwaves == 1, "microwaves " + microwaves);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ntmfound")
    public static void aDipUnderTheFootprintIsFilledUpToTheFloor(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 12, 1));
        var piece = new NtmTemplatePiece(level.getStructureManager(), new ResourceLocation("hbm", "ntm/ruins_a"), origin,
                net.minecraft.world.level.block.Rotation.NONE, origin.getY(), 20);
        var box = piece.getBoundingBox();
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int y = origin.getY() - 9; y < origin.getY() + 2; y++) level.setBlock(new net.minecraft.core.BlockPos(x, y, z), air, 2);
                level.setBlock(new net.minecraft.core.BlockPos(x, origin.getY() - 8, z), stone, 2);
            }
        }
        piece.fillFoundation(level, box);
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int y = origin.getY() - 8; y < origin.getY(); y++) {
                    helper.assertTrue(level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.STONE),
                            "no foundation at " + x + " " + y + " " + z);
                }
                helper.assertTrue(level.getBlockState(new net.minecraft.core.BlockPos(x, origin.getY(), z)).isAir(), "filled above the floor");
            }
        }
        helper.succeed();
    }

    private static int blocks(GameTestHelper helper, String id, net.minecraft.core.BlockPos at, String... names) {
        var wanted = java.util.Arrays.stream(names)
                .map(n -> net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", n))).toList();
        return count(helper, id, at, st -> wanted.contains(st.getBlock()));
    }

    private static void placeRotated(GameTestHelper helper, String id, net.minecraft.core.BlockPos at,
                                     net.minecraft.world.level.block.Rotation rotation) {
        var level = helper.getLevel();
        StructureTemplate template = level.getStructureManager().get(new ResourceLocation("hbm", "ntm/" + id)).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                .setRotation(rotation).setIgnoreEntities(true).addProcessor(NtmVariants.INSTANCE);
        NtmTemplatePiece.placeTemplate(level, template, at, at, settings, level.getRandom());
    }

    /** The multiblock machines of the templates are built around their core, whichever way the structure turns. */
    @GameTest(template = "empty", batch = "ntmmulti1", timeoutTicks = 400)
    public static void oilRigTankIsWholeInEveryRotation(GameTestHelper helper) {
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        int x = 0;
        for (var rotation : net.minecraft.world.level.block.Rotation.values()) {
            var at = origin.offset(x, 0, 0);
            placeRotated(helper, "oil_rig", at, rotation);
            int size = Math.max(helper.getLevel().getStructureManager().get(new ResourceLocation("hbm", "ntm/oil_rig")).orElseThrow().getSize().getX(),
                    helper.getLevel().getStructureManager().get(new ResourceLocation("hbm", "ntm/oil_rig")).orElseThrow().getSize().getZ());
            int cores = 0;
            int parts = 0;
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(at.offset(-size, 0, -size), at.offset(size, 90, size))) {
                var st = helper.getLevel().getBlockState(pos);
                if (st.is(com.hbm.port.machine.storage.TankRegistration.MACHINE_FLUIDTANK.get())) cores++;
                if (st.is(com.hbm.port.machine.storage.TankRegistration.MACHINE_FLUIDTANK_PART.get())) parts++;
            }
            helper.assertTrue(cores == 1 && parts == 44, rotation + ": tank core " + cores + " parts " + parts);
            x += 3 * size + 10;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ntmmulti2", timeoutTicks = 400)
    public static void submarineHatchAndPadAreBuilt(GameTestHelper helper) {
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        place(helper, "submarine", origin);
        helper.assertTrue(blocks(helper, "submarine", origin, "silo_hatch") == 25, "silo hatch cells " + blocks(helper, "submarine", origin, "silo_hatch"));
        helper.assertTrue(blocks(helper, "submarine", origin, "launch_pad_rusted", "launch_pad_rusted_part") == 9,
                "launch pad cells " + blocks(helper, "submarine", origin, "launch_pad_rusted", "launch_pad_rusted_part"));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ntmmulti3", timeoutTicks = 400)
    public static void militaryBaseDoorsAndVendingAreBuilt(GameTestHelper helper) {
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        place(helper, "military_base", origin);
        helper.assertTrue(blocks(helper, "military_base", origin, "cargo_door") == 18, "cargo door cells " + blocks(helper, "military_base", origin, "cargo_door"));
        helper.assertTrue(blocks(helper, "military_base", origin, "vending_machine") == 4, "vending cells " + blocks(helper, "military_base", origin, "vending_machine"));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ntmmulti4", timeoutTicks = 400)
    public static void beachedPatrolTurretsAreBuilt(GameTestHelper helper) {
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        place(helper, "beached_patrol", origin);
        int n = blocks(helper, "beached_patrol", origin, "turret_howard_damaged", "turret_part");
        helper.assertTrue(n == 8, "damaged howard cells " + n);
        helper.succeed();
    }
}
