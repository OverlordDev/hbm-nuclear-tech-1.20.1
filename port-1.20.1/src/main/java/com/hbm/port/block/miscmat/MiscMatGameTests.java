package com.hbm.port.block.miscmat;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.fluids3.Fluids3Registration;
import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.block.rad2.Rad2Registration;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.centrifuge.CentrifugeRecipe;
import com.hbm.port.material.Components;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MiscMatGameTests {
    private static final List<String> IDS = List.of("ancient_scrap", "block_scrap", "block_electrical_scrap",
            "block_slag", "block_slag_broken", "block_meteor_molten", "block_cap", "block_cap_quantum",
            "block_cap_sparkle", "block_cap_rad", "block_cap_korl", "block_cap_fritz", "safe", "lox_barrel",
            "taint_barrel", "vitrified_barrel");
    private static final List<String> PICKAXE = List.of("ancient_scrap", "block_electrical_scrap", "block_slag",
            "block_slag_broken", "block_meteor_molten", "block_cap", "block_cap_quantum", "block_cap_sparkle",
            "block_cap_rad", "block_cap_korl", "block_cap_fritz", "safe", "lox_barrel", "taint_barrel",
            "vitrified_barrel");
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final BlockPos TOP = new BlockPos(1, 2, 1);
    private static final BlockPos CENTER = new BlockPos(12, 5, 12);
    private static final AABB BARREL_BOUNDS = new AABB(0.125D, 0D, 0.125D, 0.875D, 1D, 0.875D);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(id(name));
        if (block == null || block == Blocks.AIR) throw new IllegalStateException("missing block " + name);
        return block;
    }

    private static Item item(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(id(name));
        if (item == null || item == Items.AIR) throw new IllegalStateException("missing item " + name);
        return item;
    }

    private static void check(Block block, float hardness, float resistance, SoundType sound, int light) {
        BlockState state = block.defaultBlockState();
        String name = String.valueOf(ForgeRegistries.BLOCKS.getKey(block));
        if (block.defaultDestroyTime() != hardness || block.getExplosionResistance() != resistance
                || state.getSoundType() != sound || state.getLightEmission() != light) {
            throw new IllegalStateException(name + " values: " + block.defaultDestroyTime() + "/"
                    + block.getExplosionResistance() + " " + state.getSoundType() + " light " + state.getLightEmission());
        }
    }

    private static ItemStack tool(Enchantment enchantment) {
        ItemStack stack = new ItemStack(Items.DIAMOND_PICKAXE);
        stack.enchant(enchantment, 3);
        return stack;
    }

    private static ItemStack tool() {
        return new ItemStack(Items.DIAMOND_PICKAXE);
    }

    private static int capCount(List<ItemStack> stacks, Item item) {
        int total = 0;
        for (ItemStack stack : stacks) {
            if (!stack.is(item) || stack.getCount() > stack.getMaxStackSize()) return -1;
            total += stack.getCount();
        }
        return total;
    }

    private static void fill(ServerLevel level, BlockPos center, int dx1, int dy1, int dz1, int dx2, int dy2, int dz2, Block block) {
        for (int x = dx1; x <= dx2; x++) for (int y = dy1; y <= dy2; y++) for (int z = dz1; z <= dz2; z++) {
            level.setBlockAndUpdate(center.offset(x, y, z), block.defaultBlockState());
        }
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatRegistration(GameTestHelper h) {
        for (String name : IDS) {
            Block block = block(name);
            Item item = item(name);
            if (!(item instanceof BlockItem blockItem) || blockItem.getBlock() != block || block.asItem() != item) {
                h.fail(name + " item registration");
            }
            BlockState state = block.defaultBlockState();
            boolean pickaxe = PICKAXE.contains(name);
            if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) != pickaxe
                    || state.requiresCorrectToolForDrops() != pickaxe
                    || state.is(BlockTags.MINEABLE_WITH_SHOVEL) != name.equals("block_scrap")) {
                h.fail(name + " tool tags");
            }
            LootTable table = h.getLevel().getServer().getLootData().getLootTable(block.getLootTable());
            if (!block.getLootTable().equals(id("blocks/" + name)) || table == LootTable.EMPTY) {
                h.fail(name + " loot table");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatExactValues(GameTestHelper h) {
        check(block("ancient_scrap"), 100F, 6000F, SoundType.STONE, 0);
        check(block("block_scrap"), 2.5F, 5F, SoundType.GRAVEL, 0);
        check(block("block_electrical_scrap"), 2.5F, 5F, SoundType.METAL, 0);
        check(block("block_slag"), 2F, 0F, SoundType.STONE, 0);
        check(block("block_slag_broken"), 2F, 0F, SoundType.STONE, 0);
        check(block("block_meteor_molten"), 15F, 360F, SoundType.STONE, 11);
        for (String cap : List.of("block_cap", "block_cap_quantum", "block_cap_sparkle", "block_cap_rad",
                "block_cap_korl", "block_cap_fritz")) check(block(cap), 5F, 10F, SoundType.STONE, 0);
        check(block("safe"), 7.5F, 10000F, SoundType.METAL, 0);
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        for (String barrel : List.of("lox_barrel", "taint_barrel", "vitrified_barrel")) {
            Block block = block(barrel);
            check(block, 0.5F, 2.5F, SoundType.STONE, 0);
            BlockState state = block.defaultBlockState();
            if (!state.getCollisionShape(level, pos).bounds().equals(BARREL_BOUNDS)
                    || !state.getShape(level, pos).bounds().equals(BARREL_BOUNDS) || state.canOcclude()) {
                h.fail(barrel + " shape");
            }
        }
        BlockState safe = block("safe").defaultBlockState();
        if (safe.getValue(BlockStateProperties.HORIZONTAL_FACING) != net.minecraft.core.Direction.SOUTH
                || block("safe").getStateDefinition().getPossibleStates().size() != 4) h.fail("safe facing");
        if (block("block_slag").defaultBlockState().isCollisionShapeFullBlock(level, pos) != true
                || block("lox_barrel").defaultBlockState().isCollisionShapeFullBlock(level, pos)) h.fail("full cube flags");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatSlagAndBeacon(GameTestHelper h) {
        for (String slag : List.of("block_slag", "block_slag_broken")) {
            BlockState state = block(slag).defaultBlockState();
            if (!state.is(BlockTags.BEACON_BASE_BLOCKS)) h.fail(slag + " beacon base");
        }
        for (String name : IDS) {
            if (name.startsWith("block_slag")) continue;
            if (block(name).defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS)) h.fail(name + " wrongly beaconable");
        }
        h.setBlock(POS, block("block_slag_broken"));
        List<ItemStack> drops = Block.getDrops(h.getLevel().getBlockState(h.absolutePos(POS)), h.getLevel(), h.absolutePos(POS), null);
        if (drops.size() != 1 || !drops.get(0).is(block("block_slag_broken").asItem())) h.fail("broken slag loot");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatCapVariantsAndLoot(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        String[] caps = {"cap_nuka", "cap_quantum", "cap_sparkle", "cap_rad", "cap_korl", "cap_fritz"};
        Player player = h.makeMockPlayer();
        for (int i = 0; i < MiscMatRegistration.CAP_IDS.length; i++) {
            Block block = block(MiscMatRegistration.CAP_IDS[i]);
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            List<ItemStack> plain = Block.getDrops(block.defaultBlockState(), level, pos, null, player, tool());
            if (capCount(plain, item(caps[i])) != 128) {
                h.fail(MiscMatRegistration.CAP_IDS[i] + " normal drop " + plain);
            }
            List<ItemStack> silk = Block.getDrops(block.defaultBlockState(), level, pos, null, player, tool(Enchantments.SILK_TOUCH));
            if (silk.size() != 1 || !silk.get(0).is(block.asItem()) || silk.get(0).getCount() != 1) {
                h.fail(MiscMatRegistration.CAP_IDS[i] + " silk drop " + silk);
            }
            boolean bonus = false;
            ItemStack fortune = tool(Enchantments.BLOCK_FORTUNE);
            for (int roll = 0; roll < 24 && !bonus; roll++) {
                List<ItemStack> lucky = Block.getDrops(block.defaultBlockState(), level, pos, null, player, fortune);
                int count = capCount(lucky, item(caps[i]));
                if (count < 128 || count > 512 || count % 128 != 0) h.fail("fortune count " + count + " " + lucky);
                bonus = count > 128;
            }
            if (!bonus) h.fail(MiscMatRegistration.CAP_IDS[i] + " fortune never increased the 128 drop");
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "miscmat1")
    public static void miscMatAncientScrapOutgas(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(CENTER);
        Block scrap = block("ancient_scrap");
        Block gas = GasesRegistration.GAS_RADON_TOMB.get();
        fill(level, c, -3, -3, -3, 3, 3, 3, Blocks.AIR);
        level.setBlockAndUpdate(c, scrap.defaultBlockState());
        BlockState state = level.getBlockState(c);
        state.randomTick(level, c, RandomSource.create(12345L));
        int adjacent = 0;
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            if (level.getBlockState(c.relative(direction)).is(gas)) adjacent++;
        }
        if (adjacent < 1) h.fail("random tick emitted no gas");
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            level.setBlock(c.relative(direction), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        boolean neighbour = false;
        for (int attempt = 0; attempt < 100 && !neighbour; attempt++) {
            scrap.neighborChanged(state, level, c, Blocks.STONE, c.east(), false);
            int gasCount = 0;
            for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
                if (level.getBlockState(c.relative(direction)).is(gas)) gasCount++;
            }
            if (gasCount == 6) neighbour = true;
            else if (gasCount != 0) h.fail("neighbour change emitted " + gasCount + " gas");
            for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
                level.setBlock(c.relative(direction), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        if (!neighbour) h.fail("neighbour change never emitted the 1/3 gas burst");
        level.setBlockAndUpdate(c, scrap.defaultBlockState());
        level.setBlockAndUpdate(c, Blocks.AIR.defaultBlockState());
        int expected = 0;
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            boolean match = Math.abs(x + y + z) > 0 && Math.abs(x + y + z) < 5;
            boolean isGas = level.getBlockState(c.offset(x, y, z)).is(gas);
            if (match) expected++;
            if (isGas != match) h.fail("halo mismatch at " + x + "," + y + "," + z + " expected " + match);
        }
        if (expected == 0) h.fail("empty halo expectation");
        fill(level, c, -3, -3, -3, 3, 3, 3, Blocks.AIR);
        level.setBlockAndUpdate(c, scrap.defaultBlockState());
        BlockState placed = level.getBlockState(c);
        level.removeBlock(c, false);
        if (level.getBlockState(c).is(gas)) h.fail("center should be air after removal");
        placed.spawnAfterBreak(level, c, tool(), false);
        if (!level.getBlockState(c).is(gas)) h.fail("spawnAfterBreak did not place gas at the block position");
        if (HazardRegistry.getRadiation(new ItemStack(scrap)) != 150F) h.fail("ancient_scrap radiation");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatScrapFallingAndFuel(GameTestHelper h) {
        h.setBlock(new BlockPos(0, 2, 1), block("block_scrap"));
        h.setBlock(new BlockPos(2, 2, 1), block("block_electrical_scrap"));
        h.runAfterDelay(6, () -> {
            h.assertBlockPresent(Blocks.AIR, new BlockPos(0, 2, 1));
            h.assertBlockPresent(Blocks.AIR, new BlockPos(2, 2, 1));
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatScrapBurnTime(GameTestHelper h) {
        if (new ItemStack(block("block_scrap")).getBurnTime(null) != 400) h.fail("block_scrap burn time");
        if (new ItemStack(block("block_electrical_scrap")).getBurnTime(null) > 0) h.fail("electrical scrap burns");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatMoltenMeteor(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        Block molten = block("block_meteor_molten");
        Player player = h.makeMockPlayer();
        level.setBlockAndUpdate(pos, molten.defaultBlockState());
        BlockState state = level.getBlockState(pos);
        molten.stepOn(level, pos, state, player);
        if (player.getRemainingFireTicks() != 100) h.fail("stepOn fire ticks " + player.getRemainingFireTicks());
        if (!Block.getDrops(state, level, pos, null, player, tool()).isEmpty()) h.fail("molten meteor dropped items");
        state.randomTick(level, pos, RandomSource.create(3L));
        if (!level.getBlockState(pos).is(DecoRegistration.BLOCK_METEOR_COBBLE.get())) h.fail("cooling conversion");
        level.setBlockAndUpdate(pos, molten.defaultBlockState());
        state = level.getBlockState(pos);
        boolean removed = state.onDestroyedByPlayer(level, pos, player, true, level.getFluidState(pos));
        if (!removed || !level.getBlockState(pos).is(Blocks.LAVA)) h.fail("destroyed molten meteor did not leave lava");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatSafeContainer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        Block safe = block("safe");
        Player player = h.makeMockPlayer();
        level.setBlockAndUpdate(pos, safe.defaultBlockState());
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof net.minecraft.world.Container container) || container.getContainerSize() != 15) {
            h.fail("safe inventory size"); return;
        }
        container.setItem(14, new ItemStack(Items.DIAMOND, 7));
        BlockState state = level.getBlockState(pos);
        if (state.getAnalogOutputSignal(level, pos) != 1) h.fail("safe comparator");
        safe.onDestroyedByPlayer(state, level, pos, player, true, level.getFluidState(pos));
        safe.playerDestroy(level, player, pos, state, be, tool());
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5D));
        if (drops.size() != 1 || !drops.get(0).getItem().is(safe.asItem())) { h.fail("safe drop " + drops); return; }
        ItemStack packed = drops.get(0).getItem();
        if (packed.getTag() == null || !packed.getTag().contains("slot14")
                || ItemStack.of(packed.getTag().getCompound("slot14")).getCount() != 7) h.fail("safe packed contents");
        drops.forEach(ItemEntity::discard);
        level.setBlockAndUpdate(pos, safe.defaultBlockState());
        ItemStack placed = new ItemStack(safe);
        CompoundTag tag = placed.getOrCreateTag();
        tag.put("slot0", new ItemStack(Items.APPLE, 5).save(new CompoundTag()));
        safe.setPlacedBy(level, pos, level.getBlockState(pos), player, placed);
        if (!(level.getBlockEntity(pos) instanceof net.minecraft.world.Container placedContainer)
                || !placedContainer.getItem(0).is(Items.APPLE) || placedContainer.getItem(0).getCount() != 5) h.fail("safe unpack");
        if (MiscMatGameTests.class.getResourceAsStream("/assets/hbm/textures/gui/storage/gui_safe.png") == null
                || MiscMatGameTests.class.getResourceAsStream("/assets/hbm/models/block/safe.json") == null
                || MiscMatGameTests.class.getResourceAsStream("/assets/hbm/blockstates/safe.json") == null) h.fail("safe assets");
        h.succeed();
    }

    private static AbstractContainerMenu dummyMenu() {
        return new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
    }

    private static void addItem(ListTag list, int slot, ItemStack stack) {
        CompoundTag entry = stack.save(new CompoundTag());
        entry.putByte("Slot", (byte) slot);
        list.add(entry);
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatSafeUpgradeRecipe(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TransientCraftingContainer grid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        String[] pattern = {"LAL", "ACA", "LAL"};
        ItemStack crate = new ItemStack(item("crate_steel"));
        crate.setHoverName(Component.literal("Toolbox"));
        CompoundTag be = new CompoundTag();
        ListTag items = new ListTag();
        addItem(items, 0, new ItemStack(Items.APPLE, 5));
        addItem(items, 14, new ItemStack(Items.DIAMOND, 3));
        addItem(items, 20, new ItemStack(Items.COAL, 9));
        be.put("Items", items);
        be.putBoolean("spiders", true);
        crate.addTagElement("BlockEntityTag", be);
        for (int i = 0; i < 9; i++) {
            char key = pattern[i / 3].charAt(i % 3);
            grid.setItem(i, switch (key) {
                case 'L' -> new ItemStack(HbmPort.PLATE_LEAD.get());
                case 'A' -> new ItemStack(HbmPort.PLATE_TITANIUM.get());
                default -> crate.copy();
            });
        }
        CraftingRecipe recipe = (CraftingRecipe) level.getRecipeManager().byKey(id("safe_upgrade")).orElseThrow();
        if (!recipe.matches(grid, level)) h.fail("safe recipe does not match");
        ItemStack result = recipe.assemble(grid, level.registryAccess());
        if (!result.is(block("safe").asItem()) || result.getCount() != 1) h.fail("safe recipe result");
        if (!result.hasCustomHoverName() || !result.getHoverName().getString().equals("Toolbox")) h.fail("safe recipe name");
        CompoundTag tag = result.getTag();
        if (tag == null || !tag.contains("slot0") || !tag.contains("slot14") || tag.contains("slot15")
                || tag.contains("slot20") || !tag.getBoolean("spiders") || !tag.contains("stacklock")) {
            h.fail("safe recipe contents " + tag);
        } else if (ItemStack.of(tag.getCompound("slot0")).getCount() != 5
                || ItemStack.of(tag.getCompound("slot14")).getCount() != 3) h.fail("safe recipe item counts");
        if (level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).isEmpty()) h.fail("safe recipe lookup");
        grid.setItem(4, new ItemStack(Items.DIRT));
        if (recipe.matches(grid, level)) h.fail("safe recipe accepted dirt centre");
        grid.setItem(4, new ItemStack(item("crate_steel")));
        if (!recipe.matches(grid, level)) h.fail("safe recipe rejected a bare steel crate");
        ItemStack plain = recipe.assemble(grid, level.registryAccess());
        if (!plain.is(block("safe").asItem()) || plain.hasTag()) h.fail("empty crate upgrade should give a plain safe");
        grid.setItem(0, new ItemStack(Items.DIRT));
        if (recipe.matches(grid, level)) h.fail("safe recipe accepted dirt corner");
        grid.setItem(0, new ItemStack(HbmPort.PLATE_LEAD.get()));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "miscmat1")
    public static void miscMatRecipes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TransientCraftingContainer grid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        for (int i = 0; i < 4; i++) grid.setItem((i % 2) + (i / 2) * 3, new ItemStack(item("scrap")));
        CraftingRecipe scrap = (CraftingRecipe) level.getRecipeManager().byKey(id("miscmat1/block_scrap_from_scrap")).orElseThrow();
        ItemStack scrapResult = scrap.assemble(grid, level.registryAccess());
        if (!scrap.matches(grid, level) || !scrapResult.is(block("block_scrap").asItem()) || scrapResult.getCount() != 1) {
            h.fail("block_scrap 2x2 recipe");
        }
        TransientCraftingContainer dustGrid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        for (int i = 0; i < 9; i++) dustGrid.setItem(i, new ItemStack(item("dust")));
        CraftingRecipe dust = (CraftingRecipe) level.getRecipeManager().byKey(id("miscmat1/block_scrap_from_dust")).orElseThrow();
        if (!dust.matches(dustGrid, level) || !dust.assemble(dustGrid, level.registryAccess()).is(block("block_scrap").asItem())) {
            h.fail("block_scrap 3x3 dust recipe");
        }
        TransientCraftingContainer slagGrid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        for (int i = 0; i < 9; i++) slagGrid.setItem(i, new ItemStack(ForgeRegistries.ITEMS.getValue(id("ingot_slag"))));
        CraftingRecipe slagPack = (CraftingRecipe) level.getRecipeManager().byKey(id("miscmat1/block_slag_from_ingot_slag")).orElseThrow();
        if (!slagPack.matches(slagGrid, level) || !slagPack.assemble(slagGrid, level.registryAccess()).is(block("block_slag").asItem())) {
            h.fail("block_slag packing recipe");
        }
        TransientCraftingContainer slagSingle = new TransientCraftingContainer(dummyMenu(), 3, 3);
        slagSingle.setItem(0, new ItemStack(block("block_slag")));
        CraftingRecipe slagUnpack = (CraftingRecipe) level.getRecipeManager().byKey(id("miscmat1/ingot_slag_from_block_slag")).orElseThrow();
        ItemStack nineSlag = slagUnpack.assemble(slagSingle, level.registryAccess());
        if (!slagUnpack.matches(slagSingle, level) || !nineSlag.is(item("ingot_slag")) || nineSlag.getCount() != 9) {
            h.fail("block_slag unpacking recipe");
        }
        CentrifugeRecipe centrifuge = (CentrifugeRecipe) level.getRecipeManager().byKey(id("centrifuge_block_slag")).orElseThrow();
        ItemStack[] outputs = centrifuge.copyOutputs();
        if (!centrifuge.input().test(new ItemStack(block("block_slag")))
                || !outputs[0].is(Items.GRAVEL) || outputs[0].getCount() != 1
                || !outputs[1].is(item("powder_fire")) || outputs[1].getCount() != 1
                || !outputs[2].is(item("powder_calcium")) || outputs[2].getCount() != 1
                || !outputs[3].is(item("dust")) || outputs[3].getCount() != 1) h.fail("slag centrifuge recipe");
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "miscmat1")
    public static void miscMatBarrelsAndPriming(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(CENTER);
        Player player = h.makeMockPlayer();
        for (String barrel : List.of("lox_barrel", "taint_barrel", "vitrified_barrel")) {
            ItemStack stack = new ItemStack(block(barrel));
            List<Component> lines = new ArrayList<>();
            stack.getItem().appendHoverText(stack, level, lines, TooltipFlag.Default.NORMAL);
            boolean lore = lines.stream().anyMatch(line -> line.getString().equals("Static fluid barrel"));
            if (lore != !barrel.equals("vitrified_barrel")) h.fail(barrel + " lore");
            if (block(barrel).dropFromExplosion(null)) h.fail(barrel + " drops from explosion");
        }
        Block lox = block("lox_barrel");
        ItemStack loxStack = new ItemStack(lox);
        if (FluidContainerRegistry.getFluid(loxStack) != HbmFluids.OXYGEN
                || FluidContainerRegistry.getAmount(loxStack) != 10000
                || !FluidContainerRegistry.getEmptyContainer(loxStack).is(Components.TANK_STEEL.get())
                || !FluidContainerRegistry.getFullContainer(new ItemStack(Components.TANK_STEEL.get()), HbmFluids.OXYGEN).is(lox.asItem())) {
            h.fail("lox barrel fluid container entry");
        }
        fill(level, c, -2, -1, -2, 2, 2, 2, Blocks.AIR);
        level.setBlockAndUpdate(c, lox.defaultBlockState());
        lox.wasExploded(level, c, null);
        List<PrimedBarrel> primed = level.getEntitiesOfClass(PrimedBarrel.class, new AABB(c).inflate(2D));
        if (primed.size() != 1) { h.fail("primed count " + primed.size()); return; }
        PrimedBarrel entity = primed.get(0);
        if (entity.fuse < 50 || entity.fuse >= 150 || !entity.detonateOnCollision || entity.getBomb() != lox) {
            h.fail("primed state " + entity.fuse + " " + entity.detonateOnCollision);
        }
        int fuse = entity.fuse;
        CompoundTag saved = new CompoundTag();
        entity.save(saved);
        entity.discard();
        PrimedBarrel loaded = new PrimedBarrel(MiscMatRegistration.PRIMED.get(), level);
        loaded.load(saved);
        if (loaded.fuse != fuse || loaded.getBomb() != lox) h.fail("primed NBT roundtrip");
        Block vitrified = block("vitrified_barrel");
        level.setBlockAndUpdate(c, vitrified.defaultBlockState());
        vitrified.wasExploded(level, c, null);
        if (!level.getEntitiesOfClass(PrimedBarrel.class, new AABB(c).inflate(2D)).isEmpty()) h.fail("vitrified primed on explosion");
        BlockState state = level.getBlockState(c);
        float before = RadiationData.get(level, c.getX(), c.getY(), c.getZ());
        try {
            vitrified.tick(state, level, c, RandomSource.create(1L));
            float after = RadiationData.get(level, c.getX(), c.getY(), c.getZ());
            if (Math.abs(after - before - 0.5F) > 1.0E-4F) h.fail("vitrified radiation " + before + " -> " + after);
        } finally {
            RadiationData.set(level, c.getX(), c.getY(), c.getZ(), before);
        }
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "miscmat1")
    public static void miscMatTaintBarrel(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(CENTER);
        fill(level, c, -6, -4, -6, 6, 6, 6, Blocks.AIR);
        fill(level, c, -6, -4, -6, 6, -1, 6, Blocks.STONE);
        level.setBlockAndUpdate(c, block("taint_barrel").defaultBlockState());
        BarrelEffects.explode(MiscBarrel.Kind.TAINT, level, c.getX() + 0.5D, c.getY() + 0.5D, c.getZ() + 0.5D,
                null, RandomSource.create(7L));
        Block taint = Rad2Registration.TAINT.get();
        int converted = 0;
        for (int x = -4; x <= 4; x++) for (int y = -3; y <= 4; y++) for (int z = -4; z <= 4; z++) {
            BlockState state = level.getBlockState(c.offset(x, y, z));
            if (!state.is(taint)) continue;
            converted++;
            int age = state.getValue(BlockStateProperties.AGE_15);
            if (age < 4 || age > 6) h.fail("taint age " + age);
        }
        if (converted == 0) h.fail("taint barrel converted no blocks");
        if (!level.getBlockState(c).is(block("taint_barrel"))) h.fail("taint barrel block itself should survive NONE explosion");
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "miscmat1")
    public static void miscMatLoxBarrelFreezer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(CENTER);
        fill(level, c, -6, -4, -6, 6, 6, 6, Blocks.AIR);
        fill(level, c, -6, -4, -6, 6, -1, 6, Blocks.STONE);
        level.setBlockAndUpdate(c, block("lox_barrel").defaultBlockState());
        Cow cow = new Cow(net.minecraft.world.entity.EntityType.COW, level);
        cow.moveTo(c.getX() + 2.5D, c.getY(), c.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(cow);
        BarrelEffects.explode(MiscBarrel.Kind.LOX, level, c.getX() + 0.5D, c.getY() + 0.5D, c.getZ() + 0.5D,
                null, RandomSource.create(1L));
        for (int x = 0; x <= 2; x++) for (int y = 0; y <= 2; y++) for (int z = -1; z <= 1; z++) {
            if (!level.getBlockState(c.offset(x, y, z)).is(Blocks.ICE)) h.fail("missing ice at " + x + "," + y + "," + z);
        }
        if (!level.getBlockState(c.offset(0, -1, 0)).is(Blocks.STONE)) h.fail("freezer touched the floor");
        MobEffectInstance weakness = cow.getEffect(MobEffects.WEAKNESS);
        MobEffectInstance slow = cow.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        MobEffectInstance fatigue = cow.getEffect(MobEffects.DIG_SLOWDOWN);
        if (weakness == null || weakness.getDuration() != 2400 || weakness.getAmplifier() != 4
                || slow == null || slow.getDuration() != 1800 || slow.getAmplifier() != 2
                || fatigue == null || fatigue.getDuration() != 3600 || fatigue.getAmplifier() != 2) {
            h.fail("freezer effects");
        }
        cow.discard();
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "miscmat1")
    public static void miscMatVitrifiedBarrel(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(CENTER);
        long toxicSeed = 0;
        while (RandomSource.create(toxicSeed).nextInt(3) != 0) toxicSeed++;
        long blastSeed = 0;
        while (RandomSource.create(blastSeed).nextInt(3) == 0) blastSeed++;
        fill(level, c, -6, -4, -6, 6, 6, 6, Blocks.AIR);
        fill(level, c, -6, -4, -6, 6, -2, 6, Blocks.STONE);
        fill(level, c, -5, -1, -5, 5, -1, 5, Blocks.GRASS_BLOCK);
        level.setBlockAndUpdate(c, block("vitrified_barrel").defaultBlockState());
        float old = RadiationData.get(level, c.getX(), c.getY(), c.getZ());
        try {
            BarrelEffects.explode(MiscBarrel.Kind.VITRIFIED, level, c.getX() + 0.5D, c.getY() + 0.5D, c.getZ() + 0.5D,
                    null, RandomSource.create(toxicSeed));
            if (!level.getBlockState(c).is(Fluids3Registration.Kind.TOXIC.block.get())) h.fail("toxic barrel branch");
            int waste = 0, dense = 0;
            for (int x = -5; x <= 5; x++) for (int y = -1; y <= 5; y++) for (int z = -5; z <= 5; z++) {
                Block block = level.getBlockState(c.offset(x, y, z)).getBlock();
                if (block == ForgeRegistries.BLOCKS.getValue(id("waste_earth"))) waste++;
                if (block == GasesRegistration.GAS_RADON_DENSE.get()) dense++;
            }
            if (waste == 0) h.fail("vitrified waste pass converted no grass");
            if (dense == 0) h.fail("vitrified gas pass placed no dense radon");
            float now = RadiationData.get(level, c.getX(), c.getY(), c.getZ());
            if (Math.abs(now - old - 35F) > 1.0E-4F) h.fail("vitrified radiation " + old + " -> " + now);
            RadiationData.set(level, c.getX(), c.getY(), c.getZ(), old);

            fill(level, c, -6, -1, -6, 6, 6, 6, Blocks.AIR);
            level.setBlockAndUpdate(c, block("vitrified_barrel").defaultBlockState());
            int[] explosions = {0};
            Object observer = new Object() {
                @SubscribeEvent
                public void onExplosion(ExplosionEvent.Start event) {
                    if (event.getLevel() == level
                            && event.getExplosion().getPosition().equals(new net.minecraft.world.phys.Vec3(c.getX() + 0.5D, c.getY() + 0.5D, c.getZ() + 0.5D))) {
                        explosions[0]++;
                        event.setCanceled(true);
                    }
                }
            };
            MinecraftForge.EVENT_BUS.register(observer);
            try {
                BarrelEffects.explode(MiscBarrel.Kind.VITRIFIED, level, c.getX() + 0.5D, c.getY() + 0.5D, c.getZ() + 0.5D,
                        null, RandomSource.create(blastSeed));
            } finally {
                MinecraftForge.EVENT_BUS.unregister(observer);
            }
            if (explosions[0] != 1) h.fail("vitrified blast branch exploded " + explosions[0] + " times");
            int blastDense = 0;
            for (int x = -5; x <= 5; x++) for (int y = 0; y <= 5; y++) for (int z = -5; z <= 5; z++) {
                if (level.getBlockState(c.offset(x, y, z)).is(GasesRegistration.GAS_RADON_DENSE.get())) blastDense++;
            }
            if (blastDense == 0) h.fail("blast branch gas pass placed nothing");
            float blastNow = RadiationData.get(level, c.getX(), c.getY(), c.getZ());
            if (Math.abs(blastNow - old - 35F) > 1.0E-4F) h.fail("blast branch radiation " + blastNow);
        } finally {
            RadiationData.set(level, c.getX(), c.getY(), c.getZ(), old);
        }
        h.succeed();
    }
}
