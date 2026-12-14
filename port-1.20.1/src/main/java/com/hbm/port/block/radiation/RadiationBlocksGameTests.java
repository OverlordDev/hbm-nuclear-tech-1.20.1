package com.hbm.port.block.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.MissileRegistration;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.RadiationRegistration;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RadiationBlocksGameTests {
    private static final String[] IDS = {"block_corium", "block_corium_cobble", "block_trinitite", "block_waste",
            "block_waste_painted", "block_waste_vitrified", "crystal_hardened", "sellafield", "waste_leaves",
            "waste_trinitite", "waste_trinitite_red"};

    private static ResourceLocation id(String name) { return new ResourceLocation(HbmPort.MOD_ID, name); }
    private static Block block(int index) { return BuiltInRegistries.BLOCK.get(id(IDS[index])); }
    private static BlockPos pos(GameTestHelper h) { return h.absolutePos(new BlockPos(1, 1, 1)); }

    @GameTest(template = "empty")
    public static void radiationBlockProperties(GameTestHelper h) {
        float[] hardness = {100, 100, 5, 5, 5, 5, 15, 5, 0.1F, 0.5F, 0.5F};
        float[] resistance = {6000, 6000, 10, 10, 10, 10, Float.POSITIVE_INFINITY, 0, 0, 2.5F, 2.5F};
        for (int i = 0; i < IDS.length; i++) {
            Block b = block(i);
            BlockState state = b.defaultBlockState();
            SoundType sound = i < 8 ? SoundType.STONE : i == 8 ? SoundType.GRASS : SoundType.SAND;
            if (b == Blocks.AIR || !(BuiltInRegistries.ITEM.get(id(IDS[i])) instanceof BlockItem item)
                    || item.getBlock() != b || state.getDestroySpeed(h.getLevel(), pos(h)) != hardness[i]
                    || b.getExplosionResistance() != resistance[i] || state.getSoundType() != sound
                    || state.getLightEmission() != 0 || state.isRandomlyTicking() != (i == 1 || i == 7 || i == 8)
                    || state.is(BlockTags.MINEABLE_WITH_PICKAXE) != (i < 8)
                    || state.is(BlockTags.BEACON_BASE_BLOCKS) != (i >= 2 && i <= 5)) h.fail(IDS[i] + " properties");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationBlockHazards(GameTestHelper h) {
        float[] expected = {150, 150, 1, 150, 150, 75, 0, 0.5F, 0, 0, 0};
        for (int i = 0; i < IDS.length; i++) {
            if (HazardRegistry.getBlockRadiation(block(i)) != expected[i]
                    || HazardRegistry.getRadiation(new ItemStack(block(i))) != expected[i]) h.fail(IDS[i] + " hazard");
        }
        if (HazardRegistry.getRadiation(new ItemStack(RadiationBlocksRegistration.TRINITITE.get())) != 0.1F) h.fail("trinitite");
        h.succeed();
    }

    private static float radiation(ServerLevel level, BlockPos p) {
        return RadiationData.get(level, p.getX(), p.getY(), p.getZ());
    }

    @GameTest(template = "empty")
    public static void storageEmissionsAndOutgas(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = pos(h);
        float initial = radiation(level, p);
        RadiationData.set(level, p.getX(), p.getY(), p.getZ(), 0);
        float[] increments = {15, 0, 0.1F, 15, 15, 7.5F};
        for (int i = 0; i < increments.length; i++) {
            Block b = block(i);
            level.setBlockAndUpdate(p, b.defaultBlockState());
            if (level.getBlockTicks().hasScheduledTick(p, b) != (i != 1)) h.fail(IDS[i] + " schedule");
            float before = radiation(level, p);
            RandomSource actual = RandomSource.create(123);
            RandomSource reference = RandomSource.create(123);
            if (i == 1 || i >= 3) reference.nextInt(6);
            if (i >= 3) reference.nextInt(2);
            b.tick(b.defaultBlockState(), level, p, actual);
            if (actual.nextLong() != reference.nextLong()) h.fail(IDS[i] + " outgas roll");
            if (Math.abs(radiation(level, p) - before - increments[i]) > 0.0001F) h.fail(IDS[i] + " emission");
        }
        Outgas.emit(level, p, id("block_corium"));
        if (!level.getBlockState(p).is(block(5))) h.fail("Gas replaced a solid block");
        level.removeBlock(p, false);
        Outgas.emit(level, p, id("block_corium"));
        if (!level.getBlockState(p).is(block(0))) h.fail("Emission into air failed");
        level.removeBlock(p, false);
        RadiationData.set(level, p.getX(), p.getY(), p.getZ(), initial);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sellafiteStagesAndDecay(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = pos(h);
        float initial = radiation(level, p);
        RadiationData.set(level, p.getX(), p.getY(), p.getZ(), 0);
        float[] hazards = {0.5F, 1, 2.5F, 4, 5, 10};
        for (int stage = 5; stage >= 0; stage--) {
            BlockState state = block(7).defaultBlockState().setValue(SellafiteBlock.STAGE, stage);
            level.setBlockAndUpdate(p, state);
            ItemStack drop = Block.getDrops(state, level, p, null).get(0);
            if (!drop.is(block(7).asItem()) || SellafiteBlock.stage(drop) != stage
                    || HazardRegistry.getRadiation(drop) != hazards[stage]) h.fail("Sellafite drop " + stage);
            RandomSource roll = RandomSource.create(42);
            RandomSource reference = RandomSource.create(42);
            boolean decay;
            do {
                float before = radiation(level, p);
                decay = reference.nextInt(stage == 0 ? 25 : 15) == 0;
                block(7).randomTick(state, level, p, roll);
                if (radiation(level, p) - before != (stage + 1) * 0.5F) h.fail("Sellafite radiation " + stage);
                if (!decay && level.getBlockState(p) != state) h.fail("Early decay " + stage);
            } while (!decay);
            BlockState expected = stage == 0 ? MissileRegistration.SELLAFIELD.get().defaultBlockState()
                    : state.setValue(SellafiteBlock.STAGE, stage - 1);
            if (level.getBlockState(p) != expected) h.fail("Sellafite decay " + stage);
        }
        RadiationData.set(level, p.getX(), p.getY(), p.getZ(), initial);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationOnWalking(GameTestHelper h) {
        for (int i = 0; i < 8; i++) {
            BlockState state = i < 6 ? block(7).defaultBlockState().setValue(SellafiteBlock.STAGE, i)
                    : block(i + 3).defaultBlockState();
            Player player = h.makeMockPlayer();
            state.getBlock().stepOn(h.getLevel(), pos(h), state, player);
            MobEffectInstance effect = player.getEffect(RadiationRegistration.RADIATION_EFFECT.get());
            if (effect == null || effect.getDuration() != (i < 6 ? 600 : 100)
                    || effect.getAmplifier() != (i < 5 ? i : i == 5 ? 10 : 2)) h.fail("Walking on " + state);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationDropsAndSilk(GameTestHelper h) {
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        ItemStack fortune = new ItemStack(Items.DIAMOND_PICKAXE);
        fortune.enchant(Enchantments.BLOCK_FORTUNE, 3);
        for (int i = 0; i < IDS.length; i++) {
            for (ItemStack tool : List.of(ItemStack.EMPTY, silk, fortune)) {
                List<ItemStack> drops = Block.getDrops(block(i).defaultBlockState(), h.getLevel(), pos(h), null, null, tool);
                if (i == 8) {
                    if (!drops.isEmpty()) h.fail("Leaves dropped with " + tool);
                    continue;
                }
                if (drops.size() != 1 || drops.get(0).getCount() != 1 || !drops.get(0).is(i >= 9 && tool != silk
                        ? RadiationBlocksRegistration.TRINITITE.get() : block(i).asItem())) h.fail(IDS[i] + " drops " + drops);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void leavesDecayWithOneInThirtyRoll(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = pos(h);
        BlockState state = block(8).defaultBlockState();
        level.setBlockAndUpdate(p, state);
        RandomSource reference = RandomSource.create(1);
        RandomSource roll = RandomSource.create(1);
        while (reference.nextInt(30) != 0) {
            block(8).randomTick(state, level, p, roll);
            if (level.getBlockState(p) != state) h.fail("Premature decay");
        }
        block(8).randomTick(state, level, p, roll);
        if (!level.isEmptyBlock(p)) h.fail("Dead leaves did not decay");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationCrafting(GameTestHelper h) {
        for (String[] pair : new String[][]{{"block_waste", "nuclear_waste"}, {"block_trinitite", "trinitite"}}) {
            craft(h, pair[0] + "_from_" + pair[1], pair[0], 1, pair[1], 9, null);
            craft(h, pair[1] + "_from_" + pair[0], pair[1], 9, pair[0], 1, null);
        }
        craft(h, "nuclear_waste_from_block_waste_painted", "nuclear_waste", 9, "block_waste_painted", 1, null);
        craft(h, IDS[4], IDS[4], 1, IDS[3], 1, Items.YELLOW_DYE);
        craft(h, IDS[9], IDS[9], 1, "trinitite", 1, Items.SAND);
        craft(h, IDS[10], IDS[10], 1, "trinitite", 1, Items.RED_SAND);
        h.succeed();
    }

    private static void craft(GameTestHelper h, String name, String output, int count, String input, int amount,
                              net.minecraft.world.item.Item extra) {
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
        }, 3, 3);
        for (int i = 0; i < amount; i++) grid.setItem(i, new ItemStack(BuiltInRegistries.ITEM.get(id(input))));
        if (extra != null) grid.setItem(8, new ItemStack(extra));
        CraftingRecipe recipe = (CraftingRecipe) h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        ItemStack result = recipe.assemble(grid, h.getLevel().registryAccess());
        if (!recipe.matches(grid, h.getLevel()) || !result.is(BuiltInRegistries.ITEM.get(id(output)))
                || result.getCount() != count) h.fail("Crafting " + name);
    }
}
