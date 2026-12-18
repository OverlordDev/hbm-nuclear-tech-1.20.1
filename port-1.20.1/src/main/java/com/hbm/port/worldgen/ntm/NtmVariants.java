package com.hbm.port.worldgen.ntm;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The random picks of the original dungeon classes. The converter leaves a marker block where the
 * 1.7.10 code asked for a random block; this processor rolls the real block per position:
 * barrier = Library.getRandomConcrete, light = LibraryDungeon.getBrick, bedrock = LibraryDungeon.getShelf.
 * reinforced_deepslate = ArcticVault brick, budding_amethyst = ArcticVault web, command_block = ArcticVault crate.
 * Mob spawners without an entity get DungeonHooks.getRandomDungeonMob (zombie 200, skeleton 100, spider 100).
 */
public final class NtmVariants extends StructureProcessor {
    public static final NtmVariants INSTANCE = new NtmVariants();
    private static final StructureProcessorType<NtmVariants> TYPE = () -> Codec.unit(INSTANCE);

    private NtmVariants() { }

    private static Block hbm(String id) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id));
        return block == null || block == Blocks.AIR ? Blocks.STONE_BRICKS : block;
    }

    /** Library.getRandomConcrete: 2/20 broken, 3/20 cracked, 6/20 mossy, otherwise plain. */
    static BlockState concrete(RandomSource random) {
        int i = random.nextInt(20);
        if (i <= 1) return hbm("brick_concrete_broken").defaultBlockState();
        if (i <= 4) return hbm("brick_concrete_cracked").defaultBlockState();
        if (i <= 10) return hbm("brick_concrete_mossy").defaultBlockState();
        return hbm("brick_concrete").defaultBlockState();
    }

    static BlockState brick(RandomSource random) {
        return switch (random.nextInt(3)) {
            case 0 -> Blocks.STONE_BRICKS.defaultBlockState();
            case 1 -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            default -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        };
    }

    static BlockState shelf(RandomSource random) {
        return (random.nextBoolean() ? Blocks.OAK_PLANKS : Blocks.BOOKSHELF).defaultBlockState();
    }

    static String dungeonMob(RandomSource random) {
        int i = random.nextInt(400);
        return i < 200 ? "minecraft:zombie" : i < 300 ? "minecraft:skeleton" : "minecraft:spider";
    }

    @Override
    public StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, StructureBlockInfo raw,
                                           StructureBlockInfo placed, StructurePlaceSettings settings) {
        BlockState state = placed.state();
        RandomSource random = settings.getRandom(placed.pos());
        if (state.is(Blocks.BARRIER)) return new StructureBlockInfo(placed.pos(), concrete(random), null);
        if (state.is(Blocks.LIGHT)) return new StructureBlockInfo(placed.pos(), brick(random), null);
        if (state.is(Blocks.BEDROCK)) return new StructureBlockInfo(placed.pos(), shelf(random), null);
        if (state.is(Blocks.REINFORCED_DEEPSLATE)) {
            return new StructureBlockInfo(placed.pos(), (random.nextBoolean() ? Blocks.STONE_BRICKS
                    : Blocks.CRACKED_STONE_BRICKS).defaultBlockState(), null);
        }
        if (state.is(Blocks.BUDDING_AMETHYST)) {
            return new StructureBlockInfo(placed.pos(),
                    (random.nextInt(3) == 2 ? Blocks.COBWEB : Blocks.AIR).defaultBlockState(), null);
        }
        if (state.is(Blocks.COMMAND_BLOCK)) {
            String[] crates = {"crate", "crate_metal", "crate_ammo", "crate_can", "crate_jungle"};
            return new StructureBlockInfo(placed.pos(), hbm(crates[random.nextInt(crates.length)]).defaultBlockState(), null);
        }
        if (state.is(Blocks.SPAWNER)) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:mob_spawner");
            CompoundTag entity = new CompoundTag();
            entity.putString("id", dungeonMob(random));
            CompoundTag data = new CompoundTag();
            data.put("entity", entity);
            tag.put("SpawnData", data);
            return new StructureBlockInfo(placed.pos(), state, tag);
        }
        return placed;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
