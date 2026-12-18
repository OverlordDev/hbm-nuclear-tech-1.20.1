package com.hbm.port.worldgen.ntm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.block.Rotation;

/**
 * One NTM structure: a converted 1.7.10 template placed like the original {@code NBTStructure}
 * single-piece spawn: random rotation, base Y = average surface height under the footprint plus the
 * piece's height offset, clamped to the spawn condition's min/max height window.
 *
 * <p>The vanilla {@code biomes} set is the required biome; {@code exclude_biomes} removes the water
 * biomes the original rejected with {@code isWaterBiome}; {@code max_slope} approximates the
 * original {@code heightVariation} limits by capping the surface height spread across the footprint.</p>
 */
public final class NtmTemplateStructure extends Structure {
    public static final Codec<NtmTemplateStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            Codec.INT.optionalFieldOf("y_offset", 0).forGetter(s -> s.yOffset),
            Codec.INT.optionalFieldOf("min_y", -64).forGetter(s -> s.minY),
            Codec.INT.optionalFieldOf("max_y", 320).forGetter(s -> s.maxY),
            Codec.INT.optionalFieldOf("max_slope", -1).forGetter(s -> s.maxSlope),
            Codec.INT.optionalFieldOf("random_y_min", 0).forGetter(s -> s.randomYMin),
            Codec.INT.optionalFieldOf("random_y_max", 0).forGetter(s -> s.randomYMax),
            RegistryCodecs.homogeneousList(Registries.BIOME).optionalFieldOf("exclude_biomes")
                    .forGetter(s -> s.excludeBiomes)
    ).apply(instance, NtmTemplateStructure::new));

    private final ResourceLocation template;
    private final int yOffset;
    private final int minY;
    private final int maxY;
    private final int maxSlope;
    private final int randomYMin;
    private final int randomYMax;
    private final Optional<HolderSet<Biome>> excludeBiomes;

    public NtmTemplateStructure(StructureSettings settings, ResourceLocation template, int yOffset, int minY,
                                int maxY, int maxSlope, int randomYMin, int randomYMax,
                                Optional<HolderSet<Biome>> excludeBiomes) {
        super(settings);
        this.template = template;
        this.yOffset = yOffset;
        this.minY = minY;
        this.maxY = maxY;
        this.maxSlope = maxSlope;
        this.randomYMin = randomYMin;
        this.randomYMax = randomYMax;
        this.excludeBiomes = excludeBiomes;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        StructureTemplate template = context.structureTemplateManager().getOrCreate(this.template);
        Rotation rotation = Rotation.getRandom(context.random());
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true);
        ChunkPos chunk = context.chunkPos();
        var size = template.getSize(rotation);
        int minX = chunk.getMiddleBlockX() - size.getX() / 2;
        int minZ = chunk.getMiddleBlockZ() - size.getZ() / 2;

        int total = 0;
        int count = 0;
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int ix = 0; ix <= 2; ix++) {
            for (int iz = 0; iz <= 2; iz++) {
                int x = minX + (size.getX() - 1) * ix / 2;
                int z = minZ + (size.getZ() - 1) * iz / 2;
                int h = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                        context.heightAccessor(), context.randomState());
                total += h;
                count++;
                lowest = Math.min(lowest, h);
                highest = Math.max(highest, h);
            }
        }
        if (maxSlope >= 0 && highest - lowest > maxSlope) return Optional.empty();
        int y = Mth.clamp(total / count + yOffset, minY, maxY);
        // Underground dungeons pick an absolute height instead of following the surface.
        if (randomYMax > randomYMin) y = randomYMin + context.random().nextInt(randomYMax - randomYMin + 1) + yOffset;

        int centerX = minX + size.getX() / 2;
        int centerZ = minZ + size.getZ() / 2;
        if (excludeBiomes.isPresent()) {
            Holder<Biome> biome = context.biomeSource().getNoiseBiome(QuartPos.fromBlock(centerX),
                    QuartPos.fromBlock(y), QuartPos.fromBlock(centerZ), context.randomState().sampler());
            if (excludeBiomes.get().contains(biome)) return Optional.empty();
        }
        // The rotated template does not start at its origin; shift it so the footprint is centred.
        BlockPos origin = new BlockPos(minX, y, minZ);
        BoundingBox box = template.getBoundingBox(settings, origin);
        BlockPos pos = origin.offset(minX - box.minX(), 0, minZ - box.minZ());
        return Optional.of(new GenerationStub(new BlockPos(centerX, y, centerZ), builder ->
                builder.addPiece(new NtmTemplatePiece(context.structureTemplateManager(), this.template, pos, rotation))));
    }

    @Override
    public StructureType<?> type() {
        return NtmStructures.TEMPLATE_TYPE.get();
    }
}
