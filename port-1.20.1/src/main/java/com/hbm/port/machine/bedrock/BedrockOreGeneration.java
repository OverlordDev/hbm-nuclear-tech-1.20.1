package com.hbm.port.machine.bedrock;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.depth.DepthRegistration;
import com.hbm.port.machine.slopperradiolysis.BedrockOreBaseItem;
import com.hbm.port.machine.slopperradiolysis.BedrockOreType;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Port of {@code com.hbm.world.feature.BedrockOre} plus its two {@code HbmWorldGen} call sites:
 * the surface 1-in-10 {@code generateAuto} (ore amount averaged over the six types, tier and bore
 * fluid from the shared thresholds, resource {@code bedrock_ore_base}, colour {@code 0xD78A16},
 * {@code stone_depth} filler) and the nether weighted pick (glowstone dust / powder fire / quartz,
 * weights 100/50/100, tier 1, no acid, {@code stone_depth_nether} filler).
 *
 * <p>The loops are the original ones: a 3 x 3 at the bedrock layer where the centre is always
 * taken and every other cell needs a true coin flip, then a 7 x 7 x 6 shell of depth rock above
 * it. {@code layerY} is 0 in world generation; the parameter only exists so GameTests can run at
 * their structure height. The original {@code isReplaceableOreGen(..., bedrock/stone)} checks are
 * the vanilla block identities in 1.20.1. The method returns the number of ore cells placed (the
 * original returns void); the feature uses it as its success flag.</p>
 */
public final class BedrockOreGeneration {

    /** One nether definition. */
    public record WeightedDef(ItemStack stack, int color, int tier, int weight) { }

    /** The three original {@code BedrockOre.init} nether definitions, in registration order. */
    public static java.util.List<WeightedDef> netherDefs() {
        return java.util.List.of(
                new WeightedDef(new ItemStack(Items.GLOWSTONE_DUST, 4), 0xF9FF4D, 1, 100),
                new WeightedDef(new ItemStack(powderFire(), 4), 0xD7341F, 1, 50),
                new WeightedDef(new ItemStack(Items.QUARTZ, 4), 0xF0EFDD, 1, 100));
    }

    private BedrockOreGeneration() { }

    private static net.minecraft.world.item.Item powderFire() {
        return MissingItems2Registration.item("powder_fire");
    }

    /** {@code BORE_TIER_2..4}: the bore fluid of a tier, {@code null} for tier 1. */
    @Nullable
    public static HbmFluid boreFluid(int tier) {
        return switch (tier) {
            case 4 -> HbmFluids.SOLVENT;
            case 3 -> HbmFluids.SULFURIC_ACID;
            case 2 -> HbmFluids.WATER;
            default -> null;
        };
    }

    /** {@code BORE_TIER_2..4} amounts: 1,000 / 1,000 / 2,000 mB. */
    public static int boreAmount(int tier) {
        return switch (tier) {
            case 4 -> 2_000;
            case 3, 2 -> 1_000;
            default -> 0;
        };
    }

    /** {@code BedrockOre.getBoreFluid}: density above 1.5 / 1 / 0.75. */
    @Nullable
    public static HbmFluid getBoreFluid(double density) {
        return boreFluid(getTier(density));
    }

    /** {@code BedrockOre.getTier}: density above 1.5 / 1 / 0.75 gives tier 4 / 3 / 2, else 1. */
    public static int getTier(double density) {
        if (density > 1.5) return 4;
        if (density > 1) return 3;
        if (density > 0.75) return 2;
        return 1;
    }

    /** {@code generateAuto}: the mean ore level over all six types. */
    public static double totalLevel(int x, int z) {
        double total = 0D;
        for (BedrockOreType type : BedrockOreType.values()) {
            total += BedrockOreBaseItem.getOreLevel(x, z, type);
        }
        return total / BedrockOreType.values().length;
    }

    /** {@code BedrockOre.generateAuto} at the given bedrock layer. */
    public static int generateAuto(WorldGenLevel level, int x, int z, int layerY, RandomSource random) {
        return generateAuto(level, x, z, layerY, DepthRegistration.STONE_DEPTH.get(), random);
    }

    /** {@code generateAuto} with an explicit depth-rock filler (the configured feature). */
    public static int generateAuto(WorldGenLevel level, int x, int z, int layerY, Block depthRock, RandomSource random) {
        double levelAvg = totalLevel(x, z);
        int tier = getTier(levelAvg);
        ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get());
        return generate(level, x, z, layerY, stack, boreFluid(tier), boreAmount(tier), 0xD78A16, tier,
                depthRock, random);
    }

    /** The nether {@code HbmWorldGen} pick: one weighted definition, then {@code generate}. */
    public static int generateNether(WorldGenLevel level, int x, int z, int layerY, RandomSource random) {
        return generateNether(level, x, z, layerY, DepthRegistration.STONE_DEPTH_NETHER.get(), random);
    }

    /** The nether pick with an explicit depth-rock filler (the configured feature). */
    public static int generateNether(WorldGenLevel level, int x, int z, int layerY, Block depthRock, RandomSource random) {
        java.util.List<WeightedDef> defs = netherDefs();
        int totalWeight = defs.stream().mapToInt(WeightedDef::weight).sum();
        int roll = random.nextInt(totalWeight);
        WeightedDef picked = defs.get(defs.size() - 1);
        for (WeightedDef def : defs) {
            if (roll < def.weight()) { picked = def; break; }
            roll -= def.weight();
        }
        return generate(level, x, z, layerY, picked.stack(), null, 0, picked.color(), picked.tier(),
                depthRock, random);
    }

    /** {@code BedrockOre.generate}: the 3 x 3 ore cells plus the depth-rock shell. */
    public static int generate(WorldGenLevel level, int x, int z, int layerY, ItemStack stack,
            @Nullable HbmFluid acidFluid, int acidAmount, int color, int tier, Block depthRock,
            RandomSource random) {
        Block oreBlock = BedrockRegistration.ORE_BEDROCK.get();
        int placed = 0;
        for (int ix = x - 1; ix <= x + 1; ix++) {
            for (int iz = z - 1; iz <= z + 1; iz++) {
                BlockPos pos = new BlockPos(ix, layerY, iz);
                Block current = level.getBlockState(pos).getBlock();
                if (current != Blocks.BEDROCK) continue;
                if ((ix == x && iz == z) || random.nextBoolean()) {
                    level.setBlock(pos, oreBlock.defaultBlockState(), 2);
                    if (level.getBlockEntity(pos) instanceof BedrockOreEntity ore) {
                        ore.resource = stack.copy();
                        ore.acidFluid = acidFluid;
                        ore.acidAmount = acidAmount;
                        ore.tier = tier;
                        ore.setStyle(color, random.nextInt(10));
                        ore.setChanged();
                    }
                    placed++;
                }
            }
        }
        for (int ix = x - 3; ix <= x + 3; ix++) {
            for (int iz = z - 3; iz <= z + 3; iz++) {
                for (int iy = 1; iy < 7; iy++) {
                    BlockPos pos = new BlockPos(ix, layerY + iy, iz);
                    Block current = level.getBlockState(pos).getBlock();
                    if (iy < 3 || current == Blocks.BEDROCK) {
                        if (current == Blocks.STONE || current == Blocks.BEDROCK) {
                            level.setBlock(pos, depthRock.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
        return placed;
    }
}
