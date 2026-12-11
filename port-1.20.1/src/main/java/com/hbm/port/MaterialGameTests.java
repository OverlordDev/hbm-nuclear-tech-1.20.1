package com.hbm.port;

import com.hbm.port.fluid.HbmFluids;
import com.hbm.port.fluid.BlastFurnaceFluidHandler;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.item.ItemStamp.StampType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import com.hbm.port.machine.BrickFurnaceEntity;
import net.minecraftforge.fluids.FluidStack;
import com.hbm.port.machine.BlastFurnaceProcess;
import com.hbm.port.machine.BlastFurnaceLayout;
import com.hbm.port.machine.BlastFurnaceEntity;
import com.hbm.port.machine.BlastFurnacePartBlock;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import com.hbm.port.recipe.BlastFurnaceRecipe;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaterialGameTests {
    @GameTest(template = "empty")
    public static void metalRecipesAndBlocks(GameTestHelper helper) {
        String[] metals = {"copper", "red_copper", "steel", "lead", "aluminium", "titanium", "tungsten", "beryllium"};
        TagKey<Block> beaconBase = TagKey.create(Registries.BLOCK, new ResourceLocation("minecraft", "beacon_base_blocks"));
        for (String metal : metals) {
            var ingot = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "ingot_" + metal));
            var powder = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "powder_" + metal));
            var block = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "block_" + metal));
            checkRecipe(helper, "ingot_" + metal + (metal.equals("beryllium") ? "_from_powder_beryllium" : "_from_smelting"), new ItemStack(powder), new ItemStack(ingot));
            checkRecipe(helper, "block_" + metal + (metal.equals("beryllium") ? "_from_ingot_beryllium" : ""), new ItemStack(ingot), new ItemStack(block));
            checkRecipe(helper, "ingot_" + metal + (metal.equals("beryllium") ? "_from_block_beryllium" : "_from_block"), new ItemStack(block), new ItemStack(ingot, 9));
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE) || !block.defaultBlockState().is(beaconBase)) {
                helper.fail("Missing mining or beacon tag for " + metal);
            }
        }
        for (String metal : new String[] {"copper", "titanium", "tungsten", "lead", "beryllium"}) {
            var ore = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "ore_" + metal));
            var ingot = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "ingot_" + metal));
            checkRecipe(helper, "ingot_" + metal + (metal.equals("beryllium") ? "_from_ore_beryllium" : "_from_ore"), new ItemStack(ore), new ItemStack(ingot));
            var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                    .getOptional(new ResourceLocation("hbm", "ore_" + metal))
                    .orElseThrow(() -> new IllegalStateException("Missing ore world generation for " + metal));
            var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
            boolean present = plains.getGenerationSettings().features().stream()
                    .flatMap(set -> set.stream()).anyMatch(feature -> feature.value() == placed);
            if (!present) {
                helper.fail("Ore generation missing from plains biome: " + metal);
            }
            if (!ore.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Missing mining tag for ore " + metal);
            }
        }
        checkRecipe(helper, "chunk_cryolite_from_ore", new ItemStack(HbmPort.ORE_ALUMINIUM.get()), new ItemStack(HbmPort.CHUNK_CRYOLITE.get()));
        var aluminiumFeature = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getOptional(new ResourceLocation("hbm", "ore_aluminium"))
                .orElseThrow(() -> new IllegalStateException("Missing aluminium ore generation"));
        var plainsBiome = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        if (plainsBiome.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .noneMatch(feature -> feature.value() == aluminiumFeature)) {
            helper.fail("Aluminium ore generation missing from plains biome");
        }
        String[][] materialTags = {{"copper", "copper"}, {"red_copper", "mingrade"}, {"steel", "steel"},
                {"lead", "lead"}, {"aluminium", "aluminum"}, {"titanium", "titanium"}, {"tungsten", "tungsten"}, {"beryllium", "beryllium"}};
        for (String[] entry : materialTags) {
            TagKey<Item> ingotTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ingots/" + entry[1]));
            TagKey<Item> dustTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "dusts/" + entry[1]));
            var ingot = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "ingot_" + entry[0]));
            var powder = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "powder_" + entry[0]));
            if (!new ItemStack(ingot).is(ingotTag) || !new ItemStack(powder).is(dustTag)) {
                helper.fail("Missing Forge tags for " + entry[0]);
            }
        }
        var silkPick = new ItemStack(Items.IRON_PICKAXE);
        silkPick.enchant(Enchantments.SILK_TOUCH, 1);
        for (String mineral : new String[] {"sulfur", "niter", "fluorite"}) {
            var ore = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "ore_" + mineral));
            var block = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "block_" + mineral));
            var item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", mineral));
            checkRecipe(helper, "block_" + mineral, new ItemStack(item), new ItemStack(block));
            checkRecipe(helper, mineral + "_from_block", new ItemStack(block), new ItemStack(item, 9));
            var normal = Block.getDrops(ore.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null, new ItemStack(Items.IRON_PICKAXE));
            var silk = Block.getDrops(ore.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null, silkPick);
            if (normal.size() != 1 || !normal.get(0).is(item) || normal.get(0).getCount() < 2 || normal.get(0).getCount() > 4) {
                helper.fail("Incorrect normal ore drops: " + mineral);
            }
            if (silk.size() != 1 || !silk.get(0).is(ore.asItem()) || silk.get(0).getCount() != 1) {
                helper.fail("Incorrect silk touch ore drops: " + mineral);
            }
        }
        if (HbmPort.LIGNITE.get().getBurnTime(new ItemStack(HbmPort.LIGNITE.get()), null) != 1200
                || HbmPort.POWDER_LIGNITE.get().getBurnTime(new ItemStack(HbmPort.POWDER_LIGNITE.get()), null) != 1200) {
            helper.fail("Lignite fuel burn time must be 1200 ticks");
        }
        var ligniteDrops = Block.getDrops(HbmPort.ORE_LIGNITE.get().defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null, new ItemStack(Items.IRON_PICKAXE));
        var ligniteSilk = Block.getDrops(HbmPort.ORE_LIGNITE.get().defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null, silkPick);
        if (ligniteDrops.size() != 1 || !ligniteDrops.get(0).is(HbmPort.LIGNITE.get()) || ligniteDrops.get(0).getCount() != 1
                || ligniteSilk.size() != 1 || !ligniteSilk.get(0).is(HbmPort.ORE_LIGNITE.get().asItem())) {
            helper.fail("Incorrect lignite ore drops");
        }
        checkRecipe(helper, "ingot_lead_from_nuggets", new ItemStack(HbmPort.NUGGET_LEAD.get()), new ItemStack(HbmPort.INGOT_LEAD.get()));
        checkRecipe(helper, "nugget_lead_from_ingot", new ItemStack(HbmPort.INGOT_LEAD.get()), new ItemStack(HbmPort.NUGGET_LEAD.get(), 9));
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void brickFurnaceSmeltsAndSaves(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, HbmPort.BRICK_FURNACE.get());
        BrickFurnaceEntity furnace = (BrickFurnaceEntity) helper.getBlockEntity(pos);
        if (furnace == null) {
            helper.fail("Missing brick furnace block entity");
            return;
        }
        furnace.setItem(0, new ItemStack(Items.CLAY_BALL));
        furnace.setItem(1, new ItemStack(Items.LAVA_BUCKET));
        helper.runAfterDelay(55, () -> {
            if (!furnace.getItem(2).is(Items.BRICK) || furnace.getItem(2).getCount() != 1
                    || !furnace.getItem(1).is(Items.BUCKET) || !furnace.getItem(3).is(HbmPort.ASH_MISC.get())) {
                helper.fail("Brick furnace output, fuel container or ash is incorrect");
                return;
            }
            var saved = furnace.saveWithFullMetadata();
            if (saved.getFloat("StoredExperience") <= 0) {
                helper.fail("Brick furnace did not retain smelting experience");
                return;
            }
            var restored = new BrickFurnaceEntity(helper.absolutePos(pos), HbmPort.BRICK_FURNACE.get().defaultBlockState());
            restored.load(saved);
            if (!restored.getItem(2).is(Items.BRICK) || !restored.getItem(3).is(HbmPort.ASH_MISC.get())) {
                helper.fail("Brick furnace inventory did not survive save and reload");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void brickFurnaceSpeedsFireclay(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, HbmPort.BRICK_FURNACE.get());
        BrickFurnaceEntity furnace = (BrickFurnaceEntity) helper.getBlockEntity(pos);
        if (furnace == null) { helper.fail("Missing furnace"); return; }
        furnace.setItem(0, new ItemStack(HbmPort.BALL_FIRECLAY.get()));
        furnace.setItem(1, new ItemStack(HbmPort.LIGNITE.get()));
        helper.runAfterDelay(55, () -> {
            if (!furnace.getItem(2).is(HbmPort.INGOT_FIREBRICK.get())) helper.fail("Fireclay did not smelt in 50 ticks");
            else helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void brickFurnaceCoalBlockAsh(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, HbmPort.BRICK_FURNACE.get());
        BrickFurnaceEntity furnace = (BrickFurnaceEntity) helper.getBlockEntity(pos);
        if (furnace == null) { helper.fail("Missing furnace"); return; }
        furnace.setItem(0, new ItemStack(Items.CLAY_BALL));
        furnace.setItem(1, new ItemStack(Items.COAL_BLOCK));
        helper.runAfterDelay(3, () -> {
            if (!furnace.getItem(3).is(HbmPort.ASH_COAL.get())) helper.fail("Coal block produced wrong ash");
            else helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void powderMixingRecipes(GameTestHelper helper) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        grid.setItem(0, new ItemStack(HbmPort.SULFUR.get()));
        grid.setItem(1, new ItemStack(HbmPort.NITER.get()));
        grid.setItem(2, new ItemStack(Items.COAL));
        var recipe = (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "gunpowder_from_coal")).orElseThrow();
        if (!recipe.matches(grid, helper.getLevel()) || recipe.assemble(grid, helper.getLevel().registryAccess()).getCount() != 3) {
            helper.fail("Gunpowder mixing recipe is incorrect"); return;
        }
        grid.setItem(0, new ItemStack(HbmPort.FLUORITE.get()));
        grid.setItem(1, new ItemStack(Items.RED_SAND));
        grid.setItem(2, ItemStack.EMPTY);
        recipe = (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "flux_from_fluorite")).orElseThrow();
        if (!recipe.matches(grid, helper.getLevel()) || recipe.assemble(grid, helper.getLevel().registryAccess()).getCount() != 4) {
            helper.fail("Flux mixing recipe is incorrect"); return;
        }
        grid.setItem(1, new ItemStack(Items.DIRT));
        if (recipe.matches(grid, helper.getLevel())) { helper.fail("Flux recipe accepted an invalid ingredient"); return; }
        if (HbmPort.POWDER_COAL.get().getBurnTime(new ItemStack(HbmPort.POWDER_COAL.get()), null) != 1600) {
            helper.fail("Coal powder fuel time is incorrect"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blastRecipeCountsAndNetwork(GameTestHelper helper) {
        var id = new ResourceLocation("hbm", "blast_steel_from_ingot");
        var recipe = (BlastFurnaceRecipe) helper.getLevel().getRecipeManager().byKey(id).orElseThrow();
        var inputs = new SimpleContainer(2);
        inputs.setItem(0, new ItemStack(Items.IRON_INGOT, 2));
        inputs.setItem(1, new ItemStack(Items.SAND));
        if (!recipe.matches(inputs, helper.getLevel()) || recipe.duration() != 800
                || recipe.getResultItem(helper.getLevel().registryAccess()).getCount() != 2
                || !recipe.byproduct().is(HbmPort.INGOT_SLAG.get())) {
            helper.fail("Blast furnace recipe has incorrect input, output or duration"); return;
        }
        inputs.setItem(0, new ItemStack(Items.SAND));
        inputs.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        if (!recipe.matches(inputs, helper.getLevel())) { helper.fail("Blast furnace inputs should be interchangeable"); return; }
        inputs.setItem(1, new ItemStack(Items.IRON_INGOT));
        if (recipe.matches(inputs, helper.getLevel())) { helper.fail("Blast furnace accepted too few ingredients"); return; }
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            HbmPort.BLAST_RECIPE_SERIALIZER.get().toNetwork(buffer, recipe);
            var copy = HbmPort.BLAST_RECIPE_SERIALIZER.get().fromNetwork(id, buffer);
            inputs.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
            if (copy == null || !copy.matches(inputs, helper.getLevel()) || copy.duration() != 800
                    || copy.byproduct().getCount() != 1) {
                helper.fail("Blast furnace recipe did not survive network serialization"); return;
            }
        } finally { buffer.release(); }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blastProcessingAndSave(GameTestHelper helper) {
        var inventory = new SimpleContainer(5);
        inventory.setItem(0, new ItemStack(Items.COAL));
        inventory.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        inventory.setItem(2, new ItemStack(Items.SAND));
        var process = new BlastFurnaceProcess();
        int overflow = 0;
        for (int tick = 0; tick < 900 && inventory.getItem(3).isEmpty(); tick++) overflow += process.tick(helper.getLevel(), inventory, false);
        if (overflow <= 0 || !inventory.getItem(1).isEmpty() || !inventory.getItem(2).isEmpty()
                || !inventory.getItem(3).is(HbmPort.INGOT_STEEL.get()) || inventory.getItem(3).getCount() != 2
                || !inventory.getItem(4).is(HbmPort.INGOT_SLAG.get()) || process.fuel() != 800 || process.flue() != 1000) {
            helper.fail("Blast furnace processing did not consume or produce the expected amounts"); return;
        }
        var handler = new BlastFurnaceFluidHandler(process, () -> {});
        int simulated = handler.fill(new FluidStack(HbmFluids.AIRBLAST.get(), 5000), IFluidHandler.FluidAction.SIMULATE);
        if (simulated != 4000 || process.air() != 0
                || !handler.isFluidValid(1, new FluidStack(HbmFluids.FLUE.get(), 1))
                || handler.fill(new FluidStack(HbmFluids.FLUE.get(), 1), IFluidHandler.FluidAction.EXECUTE) != 0
                || handler.fill(new FluidStack(HbmFluids.AIRBLAST.get(), 5000), IFluidHandler.FluidAction.EXECUTE) != 4000
                || handler.drain(400, IFluidHandler.FluidAction.SIMULATE).getAmount() != 400 || process.flue() != 1000) {
            helper.fail("Blast furnace fluid simulation or capacity is incorrect"); return;
        }
        if (handler.drain(400, IFluidHandler.FluidAction.EXECUTE).getAmount() != 400 || process.flue() != 600) {
            helper.fail("Blast furnace fluid drain is incorrect"); return;
        }
        var copy = new BlastFurnaceProcess();
        copy.load(process.save());
        if (copy.fuel() != process.fuel() || copy.flue() != process.flue()) {
            helper.fail("Blast furnace state did not survive save and reload"); return;
        }
        inventory.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        inventory.setItem(2, new ItemStack(Items.SAND));
        inventory.setItem(3, new ItemStack(Items.DIRT));
        process.tick(helper.getLevel(), inventory, false);
        if (process.working() || inventory.getItem(1).getCount() != 2) {
            helper.fail("Blast furnace processed while the output was blocked"); return;
        }
        var accelerated = new BlastFurnaceProcess();
        var other = new SimpleContainer(5);
        other.setItem(0, new ItemStack(Items.COAL));
        other.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        other.setItem(2, new ItemStack(Items.SAND));
        accelerated.fillAir(4000);
        accelerated.tick(helper.getLevel(), other, false);
        if (accelerated.speed() != 5F || accelerated.air() != 3800 || accelerated.progress() <= 0) {
            helper.fail("Blast air acceleration or decay is incorrect"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blastGasesAreRegistered(GameTestHelper helper) {
        var air = new FluidStack(HbmFluids.AIRBLAST.get(), 1000);
        var flue = new FluidStack(HbmFluids.FLUE.get(), 1000);
        if (air.isEmpty() || flue.isEmpty() || air.isFluidEqual(flue)
                || air.getFluid().getFluidType().getTemperature() != 1473
                || flue.getFluid().getFluidType().getTemperature() != 293
                || !air.getFluid().isSame(HbmFluids.FLOWING_AIRBLAST.get())
                || !flue.getFluid().isSame(HbmFluids.FLOWING_FLUE.get())) {
            helper.fail("Blast furnace gases are not registered correctly"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void blastMultiblockPlacement(GameTestHelper helper) {
        BlockPos anchor = helper.absolutePos(new BlockPos(2, 1, 1));
        BlockPos core = BlastFurnaceLayout.coreFromAnchor(anchor, Direction.NORTH);
        var occupied = BlastFurnaceLayout.occupiedPositions(core);
        if (occupied.size() != 63 || !occupied.contains(anchor) || BlastFurnaceLayout.ports(core, Direction.NORTH).size() != 7
                || !BlastFurnaceLayout.canPlace(helper.getLevel(), core, anchor)) {
            helper.fail("Blast furnace placement volume or ports are incorrect"); return;
        }
        BlockPos obstruction = core.above(4);
        helper.getLevel().setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
        if (BlastFurnaceLayout.canPlace(helper.getLevel(), core, anchor)) {
            helper.fail("Blast furnace placement ignored an obstruction"); return;
        }
        helper.getLevel().setBlockAndUpdate(obstruction, Blocks.AIR.defaultBlockState());
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            if (BlastFurnaceLayout.ports(core, facing).stream().anyMatch(pos -> !occupied.contains(pos))) {
                helper.fail("Blast furnace port extends outside the multiblock"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void blastMultiblockRunsAndBreaks(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer();
        var stack = new ItemStack(HbmPort.BLAST_FURNACE_ITEM.get());
        var anchor = helper.absolutePos(new BlockPos(2, 1, 1));
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false));
        Direction facing = context.getHorizontalDirection().getOpposite();
        var core = BlastFurnaceLayout.coreFromAnchor(anchor, facing);
        if (!((net.minecraft.world.item.BlockItem) HbmPort.BLAST_FURNACE_ITEM.get()).place(context).consumesAction()
                || !(level.getBlockEntity(core) instanceof BlastFurnaceEntity furnace)) {
            helper.fail("Blast furnace item failed to assemble a core"); return;
        }
        int parts = 0, ports = 0;
        for (BlockPos pos : BlastFurnaceLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            var state = level.getBlockState(pos);
            if (!state.is(HbmPort.BLAST_FURNACE_PART.get()) || !BlastFurnacePartBlock.core(pos, state).equals(core)) {
                helper.fail("Blast furnace part is missing or points to another core"); return;
            }
            parts++;
            if (state.getValue(BlastFurnacePartBlock.PORT)) ports++;
        }
        if (parts != 62 || ports != 7) { helper.fail("Blast furnace assembled an incorrect number of parts or ports"); return; }
        var port = level.getBlockEntity(core.east());
        if (port == null || !port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).isPresent()
                || !port.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.EAST).isPresent()) {
            helper.fail("Blast furnace port did not expose its core capabilities"); return;
        }
        var fluid = port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(IllegalStateException::new);
        if (fluid.fill(new FluidStack(HbmFluids.AIRBLAST.get(), 500), IFluidHandler.FluidAction.EXECUTE) != 500) {
            helper.fail("Blast furnace port did not accept blast air"); return;
        }
        furnace.setItem(0, new ItemStack(Items.COAL));
        furnace.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        furnace.setItem(2, new ItemStack(Items.SAND));
        for (int tick = 0; tick < 900 && furnace.getItem(3).isEmpty(); tick++) {
            BlastFurnaceEntity.serverTick(level, core, level.getBlockState(core), furnace);
        }
        if (!furnace.getItem(3).is(HbmPort.INGOT_STEEL.get()) || furnace.getItem(3).getCount() != 2) {
            helper.fail("Blast furnace core failed to produce steel"); return;
        }
        var saved = furnace.saveWithFullMetadata();
        var restored = new BlastFurnaceEntity(core, level.getBlockState(core));
        restored.load(saved);
        if (!restored.getItem(3).is(HbmPort.INGOT_STEEL.get()) || saved.getCompound("Process").getInt("fuel") != 800) {
            helper.fail("Blast furnace core did not persist inventory and processing state"); return;
        }
        level.destroyBlock(core.above(6), false);
        for (BlockPos pos : BlastFurnaceLayout.occupiedPositions(core)) {
            if (level.getBlockState(pos).is(HbmPort.BLAST_FURNACE.get()) || level.getBlockState(pos).is(HbmPort.BLAST_FURNACE_PART.get())) {
                helper.fail("Breaking a blast furnace part left the structure behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blastFuelValues(GameTestHelper helper) {
        if (BlastFurnaceProcess.fuelValue(new ItemStack(Items.COAL)) != 1600
                || BlastFurnaceProcess.fuelValue(new ItemStack(Items.CHARCOAL)) != 1600
                || BlastFurnaceProcess.fuelValue(new ItemStack(Items.OAK_PLANKS)) != 300
                || BlastFurnaceProcess.fuelValue(new ItemStack(Items.LAVA_BUCKET)) != 20000
                || BlastFurnaceProcess.fuelValue(new ItemStack(HbmPort.LIGNITE.get())) != 1200
                || BlastFurnaceProcess.fuelValue(new ItemStack(Items.DIRT)) != 0) {
            helper.fail("Blast furnace fuel values do not match the original");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stampItemsAndRecipes(GameTestHelper helper) {
        Object[][] stamps = {
                {HbmStamps.STAMP_STONE_FLAT.get(), 32, StampType.FLAT},
                {HbmStamps.STAMP_STONE_PLATE.get(), 32, StampType.PLATE},
                {HbmStamps.STAMP_IRON_FLAT.get(), 64, StampType.FLAT},
                {HbmStamps.STAMP_IRON_PLATE.get(), 64, StampType.PLATE},
                {HbmStamps.STAMP_STEEL_FLAT.get(), 192, StampType.FLAT},
                {HbmStamps.STAMP_STEEL_PLATE.get(), 192, StampType.PLATE},
                {HbmStamps.STAMP_TITANIUM_FLAT.get(), 256, StampType.FLAT},
                {HbmStamps.STAMP_TITANIUM_PLATE.get(), 256, StampType.PLATE},
                {HbmStamps.STAMP_OBSIDIAN_FLAT.get(), 512, StampType.FLAT},
                {HbmStamps.STAMP_OBSIDIAN_PLATE.get(), 512, StampType.PLATE},
        };
        for (Object[] entry : stamps) {
            Item item = (Item) entry[0];
            if (item.getMaxDamage() != (int) entry[1] || ((ItemStamp) item).stampType() != entry[2]) {
                helper.fail("Stamp durability or type is incorrect for " + entry[0]);
                return;
            }
        }
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < 3; i++) grid.setItem(i, new ItemStack(Items.BRICK));
        for (int i = 3; i < 6; i++) grid.setItem(i, new ItemStack(Items.STONE));
        var recipe = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "stamp_stone_flat_from_brick")).orElseThrow();
        if (!recipe.matches(grid, helper.getLevel())
                || !recipe.assemble(grid, helper.getLevel().registryAccess()).is(HbmStamps.STAMP_STONE_FLAT.get())) {
            helper.fail("Stone flat stamp crafting recipe is incorrect");
            return;
        }
        helper.succeed();
    }

    private static void checkRecipe(GameTestHelper helper, String name, ItemStack ingredient, ItemStack expected) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name))
                .orElseThrow(() -> new IllegalStateException("Missing recipe " + name));
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!ItemStack.isSameItemSameTags(result, expected) || result.getCount() != expected.getCount()
                || recipe.getIngredients().stream().anyMatch(input -> !input.test(ingredient))) {
            helper.fail("Incorrect recipe " + name);
        }
    }
}
