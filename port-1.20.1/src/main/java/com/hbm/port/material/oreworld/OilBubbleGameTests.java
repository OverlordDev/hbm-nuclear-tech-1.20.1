package com.hbm.port.material.oreworld;

import com.hbm.port.HbmPort;
import com.hbm.port.material.oreworld.OilBubbleFeature.Climate;
import com.hbm.port.material.oreworld.OilBubbleFeature.ClimateLookup;
import com.hbm.port.material.oreworld.OilBubbleFeature.Kind;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OilBubbleGameTests {
    private static final ClimateLookup PLAINS = (x, z) -> new Climate(0.8F, 0.4F, true);

    @GameTest(template = "empty", batch = "oilbubble")
    public static void oilBubbleIsWholeAcrossChunkBorder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Kind kind = Kind.STONE;
        int sourceX = 6000, sourceZ = 6000;

        // a seed where only this source chunk hits and its bubble straddles x = sourceX * 16
        long seed = -1;
        int centerX = 0, centerZ = 0, centerY = 0;
        double radiusSqr = 0;
        search:
        for (long s = 0; s < 2_000_000L; s++) {
            Random random = new Random(BedrockOilFeature.sourceSeed(s, sourceX, sourceZ));
            if (random.nextInt(kind.frequency) != kind.frequency - 1) continue;
            int rx = random.nextInt(16), rz = random.nextInt(16);
            int y = random.nextInt(kind.rangeY) + kind.minY;
            double radius = random.nextInt(kind.maxSize - kind.minSize) + kind.minSize;
            if (rx < 1 || rx > 4 || rz < 7 || rz > 9 || radius < 12) continue;
            for (int x = sourceX - 1 - kind.range; x <= sourceX + kind.range; x++) {
                for (int z = sourceZ - 1 - kind.range; z <= sourceZ - 1 + kind.range; z++) {
                    if (x == sourceX && z == sourceZ) continue;
                    Random other = new Random(BedrockOilFeature.sourceSeed(s, x, z));
                    if (other.nextInt(kind.frequency) == kind.frequency - 1) continue search;
                }
            }
            seed = s;
            centerX = sourceX * 16 - rx;
            centerZ = sourceZ * 16 - rz;
            centerY = y;
            radiusSqr = radius * radius / 2;
            break;
        }
        if (seed < 0) { helper.fail("no usable oil bubble seed found"); return; }

        int targetZ = sourceZ - 1;
        BlockPos untouched = new BlockPos(centerX, centerY, centerZ);
        for (int x = (sourceX - 1) * 16; x < (sourceX + 1) * 16; x++) {
            for (int z = targetZ * 16; z < (targetZ + 1) * 16; z++) {
                for (int y = 1; y <= 60; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
        level.setBlock(untouched, Blocks.GLASS.defaultBlockState(), 2);

        // generated in the "wrong" order on purpose
        OilBubbleFeature.generate(level, sourceX, targetZ, seed, kind, PLAINS);
        OilBubbleFeature.generate(level, sourceX - 1, targetZ, seed, kind, PLAINS);

        int west = 0, east = 0;
        for (int x = (sourceX - 1) * 16; x < (sourceX + 1) * 16; x++) {
            for (int z = targetZ * 16; z < (targetZ + 1) * 16; z++) {
                for (int y = 1; y <= 50; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (pos.equals(untouched)) continue;
                    int dx = x - centerX, dz = z - centerZ, dy = centerY - y;
                    boolean expected = dx * dx + dz * dz + dy * dy * 3 < radiusSqr;
                    boolean oil = level.getBlockState(pos).is(kind.deposit());
                    if (oil != expected) {
                        helper.fail("oil bubble mismatch at " + pos + ": expected " + expected + ", seed " + seed);
                        return;
                    }
                    if (oil && x < sourceX * 16) west++;
                    if (oil && x >= sourceX * 16) east++;
                }
            }
        }
        if (west == 0 || east == 0) { helper.fail("bubble does not cross the border: " + west + "/" + east); return; }
        if (!level.getBlockState(untouched).is(Blocks.GLASS)) { helper.fail("bubble replaced a non-stone block"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oilbubble")
    public static void sandBubbleOnlyInHotDryBiomes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Kind kind = Kind.SAND;
        int chunkX = 6200, chunkZ = 6200;
        long seed = -1;
        for (long s = 0; s < 2_000_000L; s++) {
            Random random = new Random(BedrockOilFeature.sourceSeed(s, chunkX, chunkZ));
            int frequency = kind.frequency / 3;
            if (random.nextInt(frequency) != frequency - 1) continue;
            int rx = random.nextInt(16), rz = random.nextInt(16);
            random.nextInt(kind.rangeY);
            int radius = random.nextInt(kind.maxSize - kind.minSize) + kind.minSize;
            if (rx > 3 || rz > 3 || radius < 30) continue;
            seed = s;
            break;
        }
        if (seed < 0) { helper.fail("no usable sand bubble seed found"); return; }

        ClimateLookup desert = (x, z) -> new Climate(2.0F, 0.0F, false);
        int inPlains = fillAndGenerate(level, chunkX, chunkZ, seed, PLAINS);
        if (inPlains != 0) { helper.fail("oil sand generated in a rainy biome: " + inPlains); return; }
        int inDesert = fillAndGenerate(level, chunkX, chunkZ, seed, desert);
        if (inDesert == 0) { helper.fail("no oil sand generated in a desert, seed " + seed); return; }
        helper.succeed();
    }

    private static int fillAndGenerate(ServerLevel level, int chunkX, int chunkZ, long seed, ClimateLookup climate) {
        BlockState sand = Blocks.SAND.defaultBlockState();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 40; y <= 100; y++) {
            level.setBlock(new BlockPos(chunkX * 16 + x, y, chunkZ * 16 + z), sand, 2 | 16);
        }
        OilBubbleFeature.generate(level, chunkX, chunkZ, seed, Kind.SAND, climate);
        Block oilSand = Kind.SAND.deposit();
        int count = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 40; y <= 100; y++) {
            if (level.getBlockState(new BlockPos(chunkX * 16 + x, y, chunkZ * 16 + z)).is(oilSand)) count++;
        }
        return count;
    }

    @GameTest(template = "empty", batch = "oilbubble")
    public static void oilBubblesAreInOverworldGeneration(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var placed = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        int step = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        for (var key : new ResourceKey[]{Biomes.PLAINS, Biomes.DESERT, Biomes.BADLANDS}) {
            @SuppressWarnings("unchecked")
            var biome = biomes.getOrThrow((ResourceKey<net.minecraft.world.level.biome.Biome>) key);
            var steps = biome.getGenerationSettings().features();
            for (String name : new String[]{"oil_bubble", "oil_bubble_sand"}) {
                var feature = placed.get(new ResourceLocation(HbmPort.MOD_ID, name));
                if (feature == null || steps.size() <= step
                        || steps.get(step).stream().noneMatch(holder -> holder.value() == feature)) {
                    helper.fail(name + " is missing from " + key.location() + " underground_ores");
                    return;
                }
            }
        }
        helper.succeed();
    }
}
