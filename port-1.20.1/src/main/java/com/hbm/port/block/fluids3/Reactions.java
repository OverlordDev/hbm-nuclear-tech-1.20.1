package com.hbm.port.block.fluids3;

import com.hbm.port.block.fluids3.Fluids3Registration.Kind;
import com.hbm.port.missile.SellafieldBlock;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

final class Reactions {
    private static final Direction[] XYZ = {Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN, Direction.SOUTH, Direction.NORTH};
    private static final Direction[] FACES = Direction.values();

    static Block hbm(String id) {
        return Objects.requireNonNull(ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id)), id);
    }

    static void neighbors(ServerLevel level, BlockPos pos, Kind kind) {
        for (Direction face : kind.lava() ? FACES : XYZ) {
            BlockPos target = pos.relative(face);
            BlockState state = level.getBlockState(target);
            if (state.is(kind.block.get()) || state.isAir()) continue;
            if (kind == Kind.ACID || (kind == Kind.MUD && state.liquid())) {
                level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            } else if ((kind == Kind.TOXIC || kind == Kind.SCHRABIDIC) && state.liquid()) {
                level.setBlockAndUpdate(pos, hbm("sellafield_slaked").defaultBlockState());
                return;
            } else if (kind.lava()) {
                Block product = lavaReaction(state, kind == Kind.RAD_LAVA, level.random);
                if (product != null) level.setBlockAndUpdate(target, product.defaultBlockState());
            }
        }
    }

    private static Block lavaReaction(BlockState state, boolean rad, RandomSource random) {
        if (state.is(Blocks.WATER) || state.is(Kind.SULFURIC_ACID.block.get())) return Blocks.STONE;
        if (state.is(BlockTags.LOGS)) return hbm("waste_log");
        if (state.is(BlockTags.PLANKS)) return hbm("waste_planks");
        if (state.is(BlockTags.LEAVES)) return Blocks.FIRE;
        if (state.is(Blocks.DIAMOND_ORE)) return hbm(rad ? "ore_sellafield_radgem" : "ore_basalt_gem");
        if (rad && (state.is(hbm("ore_uranium")) || state.is(hbm("ore_gneiss_uranium")))) {
            return hbm(random.nextInt(5) == 0 ? "ore_sellafield_schrabidium" : "ore_sellafield_uranium_scorched");
        }
        return null;
    }

    static void afterFlow(ServerLevel level, BlockPos pos, Kind kind, RandomSource random) {
        if (kind == Kind.ACID) neighbors(level, pos, kind);
        if (kind == Kind.MUD) {
            for (Direction face : XYZ) {
                BlockPos target = pos.relative(face);
                BlockState state = level.getBlockState(target);
                if (state.isAir() || state.is(kind.block.get())) continue;
                Block product = mud(state, random);
                if (product != null) level.setBlockAndUpdate(target, product.defaultBlockState());
            }
        }
        if (kind == Kind.CORIUM && random.nextInt(10) == 0 && !level.getBlockState(pos.below()).is(kind.block.get())) {
            level.setBlockAndUpdate(pos, hbm(random.nextInt(3) == 0 ? "block_corium" : "block_corium_cobble").defaultBlockState());
        }
        if (kind.lava()) coolLava(level, pos, kind, random);
    }

    static Block mud(BlockState state, RandomSource random) {
        if (state.is(Blocks.STONE) || state.is(Blocks.STONE_BRICK_STAIRS) || state.is(BlockTags.STONE_BRICKS)
                || state.is(Blocks.STONE_SLAB) || state.is(Blocks.SMOOTH_STONE_SLAB) || state.is(Blocks.SANDSTONE_SLAB)
                || state.is(Blocks.COBBLESTONE_SLAB) || state.is(Blocks.BRICK_SLAB) || state.is(Blocks.STONE_BRICK_SLAB)
                || state.is(Blocks.NETHER_BRICK_SLAB) || state.is(Blocks.QUARTZ_SLAB) || state.is(Blocks.PETRIFIED_OAK_SLAB)) {
            return random.nextInt(20) == 0 ? Blocks.COBBLESTONE : null;
        }
        if (state.is(Blocks.COBBLESTONE)) return random.nextInt(15) == 0 ? Blocks.GRAVEL : null;
        if (state.is(Blocks.SANDSTONE) || state.is(Blocks.CHISELED_SANDSTONE) || state.is(Blocks.CUT_SANDSTONE)) {
            return random.nextInt(5) == 0 ? Blocks.SAND : null;
        }
        if (state.is(BlockTags.TERRACOTTA)) return random.nextInt(10) == 0 ? Blocks.CLAY : null;
        if (state.getSoundType() == SoundType.WOOD || state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)
                || state.is(Blocks.CACTUS) || state.is(Blocks.CAKE) || state.is(BlockTags.WOOL) || state.is(BlockTags.CORALS)
                || state.is(BlockTags.CORAL_BLOCKS) || state.is(Blocks.SNOW_BLOCK) || state.is(Tags.Blocks.GLASS)
                || state.is(Tags.Blocks.GLASS_PANES) || state.is(Blocks.PUMPKIN) || state.is(Blocks.CARVED_PUMPKIN)
                || state.is(Blocks.JACK_O_LANTERN) || state.is(Blocks.MELON) || state.is(BlockTags.ICE) || state.is(BlockTags.LEAVES)
                || state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON) || state.is(Blocks.PISTON_HEAD)
                || state.getBlock() instanceof BushBlock || state.is(BlockTags.PORTALS) || state.is(Blocks.REDSTONE_LAMP)
                || state.is(Blocks.SNOW) || state.is(Blocks.SPONGE) || state.is(Blocks.WET_SPONGE) || state.is(Blocks.VINE)
                || state.is(Blocks.COBWEB) || state.is(BlockTags.RAILS) || state.is(BlockTags.BUTTONS)
                || state.getBlock().getExplosionResistance() < 1.2F) return Blocks.AIR;
        return null;
    }

    private static void coolLava(ServerLevel level, BlockPos pos, Kind kind, RandomSource random) {
        boolean rad = kind == Kind.RAD_LAVA;
        Block rock = hbm(rad ? "sellafield_slaked" : "basalt");
        HazardBlock lava = kind.block.get();
        int liquids = 0, solids = 0;
        for (Direction face : FACES) {
            BlockState neighbor = level.getBlockState(pos.relative(face));
            if (neighbor.is(lava)) liquids++;
            if (neighbor.is(rock)) solids++;
        }
        boolean source = lava.quanta(level.getBlockState(pos)) == kind.capacity;
        if (((!source && liquids < 2) || (random.nextInt(5) == 0 && liquids < 5)) && !level.getBlockState(pos.below()).is(lava)) {
            int roll = random.nextInt(rad ? 400 : 200);
            BlockState above = level.getBlockState(pos.above(10));
            boolean gem = liquids + solids == 6 && liquids < 3 && (above.is(rock) || above.is(lava));
            BlockState product = solid(rad, roll, gem).defaultBlockState();
            if (rad) product = product.setValue(SellafieldBlock.CHAR, 5 + random.nextInt(3));
            level.setBlockAndUpdate(pos, product);
        }
    }

    static Block solid(boolean rad, int roll, boolean gem) {
        if (rad) {
            if (roll < 2) return hbm("ore_sellafield_diamond");
            if (roll == 2) return hbm("ore_sellafield_emerald");
            return hbm(roll < 20 && gem ? "ore_sellafield_radgem" : "sellafield_slaked");
        }
        if (roll < 2) return hbm("ore_basalt_sulfur");
        if (roll == 2) return hbm("ore_basalt_fluorite");
        if (roll == 3) return hbm("ore_basalt_asbestos");
        if (roll == 4) return hbm("ore_basalt_molysite");
        return hbm(roll < 15 && gem ? "ore_basalt_gem" : "basalt");
    }

    private Reactions() { }
}
