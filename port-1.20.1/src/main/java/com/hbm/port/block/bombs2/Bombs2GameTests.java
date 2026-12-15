package com.hbm.port.block.bombs2;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.PrimedExplosiveEntity;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.centrifuge.CentrifugeEntity;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Bombs2GameTests {
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm", path); }

    private static BlockPos site(ServerLevel level, int index) {
        BlockPos pos = new BlockPos(8704 + 128 * index, 208, 8704);
        level.getChunkAt(pos);
        return pos;
    }

    private static boolean isDrainedOrScrapped(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof CentrifugeEntity centrifuge) return centrifuge.getPower() == 0;
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        return key != null && key.getNamespace().equals("hbm") && key.getPath().equals("block_electrical_scrap");
    }

    private static <T extends Entity> List<T> near(ServerLevel level, BlockPos pos, Class<T> type) {
        return level.getEntitiesOfClass(type, new AABB(pos).inflate(4), Entity::isAlive);
    }

    @GameTest(template = "empty")
    public static void bombs2RegistrationAndLoot(GameTestHelper h) {
        String[] names = {"emp_bomb", "float_bomb", "flame_war", "crashed_bomb", "det_miner", "det_nuke", "fireworks", "fissure_bomb"};
        float[] hardness = {5, 5, 5, -1, 0.1F, 0.1F, 0, 0};
        int[] resistance = {200, 200, 200, 6000, 0, 0, 5, 0};
        for (int i = 0; i < names.length; i++) {
            Block block = BuiltInRegistries.BLOCK.getOptional(id(names[i])).orElseThrow();
            BlockState state = block.defaultBlockState();
            h.assertTrue(block.asItem() == BuiltInRegistries.ITEM.getOptional(id(names[i])).orElseThrow(), names[i] + " item");
            h.assertTrue(state.getDestroySpeed(h.getLevel(), BlockPos.ZERO) == hardness[i]
                    && block.getExplosionResistance() == resistance[i] && state.getLightEmission() == 0, names[i] + " values");
            h.assertTrue(state.getSoundType() == (i == 7 ? SoundType.GRASS : SoundType.STONE)
                    && state.isCollisionShapeFullBlock(h.getLevel(), BlockPos.ZERO), names[i] + " sound or shape");
            var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(BlockPos.ZERO), null);
            h.assertTrue(i == 4 ? drops.isEmpty() : drops.size() == 1 && drops.get(0).is(block.asItem()), names[i] + " loot");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bombs2Recipes(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        for (String key : List.of("fireworks", "det_miner", "fissure_bomb", "emp_bomb")) {
            var result = manager.byKey(id(key)).orElseThrow().getResultItem(h.getLevel().registryAccess());
            h.assertTrue(result.is(BuiltInRegistries.ITEM.get(id(key))) && result.getCount() == (key.equals("det_miner") ? 4 : 1), key);
        }
        var recipe = (AssemblyRecipe) manager.byKey(id("assembly/float_bomb")).orElseThrow();
        h.assertTrue(recipe.duration() == 200 && recipe.power() == 100 && recipe.inputCount() == 4 && recipe.count(0) == 12
                && recipe.count(1) == 3 && recipe.count(2) == 4 && recipe.count(3) == 8, "ass.levibomb inputs");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void empDrainsStrictSphere(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = site(level, 0);
        BlockPos a = p.offset(35, 4, 0), b = p.offset(35, 5, 0);
        for (BlockPos pos : List.of(a, b)) {
            level.setBlockAndUpdate(pos, CentrifugeRegistration.CENTRIFUGE.get().defaultBlockState());
            ((CentrifugeEntity) level.getBlockEntity(pos)).setPower(750);
        }
        level.setBlockAndUpdate(p, Bombs2Registration.EMP_BOMB.get().defaultBlockState());
        level.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        // The original drain has a 1/5 scrap roll that replaces the drained machine with electrical scrap.
        boolean drained = isDrainedOrScrapped(level, a);
        h.assertTrue(level.isEmptyBlock(p) && drained
                && level.getBlockEntity(b) instanceof CentrifugeEntity second && second.getPower() == 750,
                "EMP cutoff must be d^2 < 1250");
        BombEffect wave = near(level, p, BombEffect.class).get(0);
        for (int i = 0; i < 49; i++) wave.tick();
        h.assertTrue(wave.isAlive(), "Wave ended early");
        wave.tick();
        h.assertTrue(!wave.isAlive(), "Wave did not end at 50");
        for (BlockPos pos : List.of(a, b, p.below())) level.removeBlock(pos, false);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void levitationMovesBlocksAndSheep(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = site(level, 1);
        BlockPos a = p.offset(10, 3, 0), b = p.offset(10, 4, 0);
        level.setBlockAndUpdate(a, Blocks.GOLD_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(b, Blocks.IRON_BLOCK.defaultBlockState());
        Sheep sheep = new Sheep(EntityType.SHEEP, level);
        sheep.setPos(p.getCenter());
        level.addFreshEntity(sheep);
        Block block = Bombs2Registration.FLOAT_BOMB.get();
        level.setBlockAndUpdate(p, block.defaultBlockState());
        ((BombBlock) block).explode(level, p);
        h.assertTrue(level.isEmptyBlock(a) && level.getBlockState(a.above(50)).is(Blocks.GOLD_BLOCK)
                && level.getBlockState(b).is(Blocks.IRON_BLOCK), "Levitation cutoff or displacement");
        h.assertTrue(sheep.getY() == p.getY() + 50.5 && sheep.getName().getString().equals("jeb_"), "Sheep effect");
        sheep.discard();
        level.removeBlock(a.above(50), false);
        level.removeBlock(b, false);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void flameWarCenterAndNoDrops(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = site(level, 2);
        level.setBlockAndUpdate(p, Bombs2Registration.FLAME_WAR.get().defaultBlockState());
        level.setBlockAndUpdate(p.above(), Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(level.isEmptyBlock(p) && level.isEmptyBlock(p.above()) && near(level, p, ItemEntity.class).isEmpty(), "Flame War center");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void minerDropsAndSpareEntities(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = site(level, 3);
        Sheep sheep = new Sheep(EntityType.SHEEP, level);
        sheep.setPos(p.east().getCenter());
        level.addFreshEntity(sheep);
        level.setBlockAndUpdate(p.above(), Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(p, Bombs2Registration.DET_MINER.get().defaultBlockState());
        level.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(sheep.getHealth() == sheep.getMaxHealth() && level.isEmptyBlock(p.above()), "NOHURT or block blast");
        var drops = near(level, p, ItemEntity.class);
        h.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(Items.DIRT)), "ALLDROP missing dirt");
        drops.forEach(Entity::discard);
        sheep.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nuclearChargeAndChainFuses(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // Use the ticking test chunk. Both zero-fuse entities must be inspected before the next tick.
        BlockPos p = h.absolutePos(new BlockPos(1, 180, 1));
        for (Block charge : List.of(Bombs2Registration.DET_MINER.get(), Bombs2Registration.DET_NUKE.get())) {
            charge.wasExploded(level, p, null);
            var primed = near(level, p, PrimedExplosiveEntity.class).stream().findFirst()
                    .orElseThrow(() -> new IllegalStateException("Missing primed entity for " + charge));
            h.assertTrue(primed.fuse == 0 && !primed.detonateOnCollision && primed.getBomb() == charge, "Zero pop fuse");
            primed.discard();
        }
        level.setBlockAndUpdate(p, Bombs2Registration.DET_NUKE.get().defaultBlockState());
        level.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var nuke = near(level, p, NukeExplosion.class).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing nuclear charge explosion"));
        var cloud = near(level, p, NukeTorex.class).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing nuclear charge cloud"));
        nuke.discard();
        cloud.discard();
        h.assertTrue(nuke.strength == NukeExplosion.blastStrength(100) && cloud.getTorexType() == NukeTorex.TYPE_STANDARD, "Missile radius");
        level.removeBlock(p.below(), false);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fissureFuseAndMediumBlast(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = site(level, 5);
        var bomb = (BlockFissureBomb) Bombs2Registration.FISSURE_BOMB.get();
        level.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(p, bomb.defaultBlockState());
        var primed = near(level, p, PrimedExplosiveEntity.class).get(0);
        h.assertTrue(!bomb.detonatorTriggerable() && primed.fuse == 80 && bomb.blastRadius() == 20 && bomb.causesFire(), "TNT settings");
        primed.discard();
        bomb.wasExploded(level, p, null);
        var pop = near(level, p, PrimedExplosiveEntity.class).get(0);
        h.assertTrue(pop.fuse >= 10 && pop.fuse <= 29, "Fissure pop fuse");
        pop.discard();
        bomb.explodeEntity(level, p.getX(), p.getY(), p.getZ(), pop);
        var shards = near(level, p, Shrapnel.class);
        shards.forEach(Entity::discard);
        h.assertTrue(shards.size() == 25 && RadiationData.get(level, p.getX(), p.getY(), p.getZ()) == 50
                && RadiationData.get(level, p.getX() + 32, p.getY(), p.getZ()) == 16, "Medium shrapnel or radiation");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void dudSalvageAndSaltedFallout(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = h.absolutePos(new BlockPos(1, 180, 1));
        var bomb = (BlockCrashedBomb) Bombs2Registration.CRASHED_BOMB.get();
        int[] totals = {1, 16, 12, 22};
        for (int i = 0; i < 4; i++) {
            level.setBlockAndUpdate(p, bomb.defaultBlockState().setValue(BlockCrashedBomb.TYPE, i));
            bomb.onToolUse(level, h.makeMockPlayer(), p, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
            var drops = near(level, p, ItemEntity.class);
            h.assertTrue(level.isEmptyBlock(p) && drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == totals[i], "Salvage " + i);
            drops.forEach(Entity::discard);
        }
        level.setBlockAndUpdate(p, bomb.defaultBlockState().setValue(BlockCrashedBomb.TYPE, 3));
        bomb.explode(level, p);
        var nuke = near(level, p, NukeExplosion.class).get(0);
        nuke.discard();
        h.assertTrue(nuke.strength == NukeExplosion.blastStrength(25) && nuke.falloutAdd == 25, "Salted radius/fallout");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fireworksFuelColorMessageAndTiming(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = h.absolutePos(new BlockPos(1, 180, 1));
        BlockState state = Bombs2Registration.FIREWORKS.get().defaultBlockState();
        level.setBlockAndUpdate(p, state);
        var battery = (FireworksBattery) level.getBlockEntity(p);
        h.assertTrue(battery.color == 0xff0000 && battery.message.equals("NUCLEAR TECH"), "Battery defaults");
        Player player = h.makeMockPlayer();
        for (ItemStack stack : List.of(new ItemStack(Items.GUNPOWDER, 2), new ItemStack(HbmPort.SULFUR.get(), 2),
                new ItemStack(Items.BLUE_DYE), new ItemStack(Items.NAME_TAG).setHoverName(Component.literal("AB")))) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            state.use(level, player, InteractionHand.MAIN_HAND, new BlockHitResult(p.getCenter(), Direction.UP, p, false));
            h.assertTrue(stack.isEmpty(), "Battery did not consume input");
        }
        var copy = new FireworksBattery(p, state);
        copy.load(battery.saveWithoutMetadata());
        h.assertTrue(copy.charges == 8 && copy.color == 0x253192 && copy.message.equals("AB"), "Battery persistence");
        level.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        FireworksBattery.tick(level, p, state, battery);
        var first = near(level, p, BombEffect.class).get(0);
        h.assertTrue(first.getEntityData().get(BombEffect.LETTER) == 'A' && first.getX() == p.getX() + 0.1875
                && first.getY() == p.getY() + 1.5 && battery.delay == 30, "First tube");
        for (int i = 0; i < 30; i++) FireworksBattery.tick(level, p, state, battery);
        h.assertTrue(battery.delay == 100 && battery.index == 0 && battery.charges == 6, "Message repeat delay");
        near(level, p, BombEffect.class).forEach(Entity::discard);
        level.removeBlock(p, false);
        level.removeBlock(p.below(), false);
        h.succeed();
    }
}
