package com.hbm.port.machine.foundry;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FoundryGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);

    @GameTest(template = "empty")
    public static void registrationsAndOriginalValues(GameTestHelper helper) {
        if (FoundryRegistration.MACHINE_CRUCIBLE == null || FoundryRegistration.MACHINE_CRUCIBLE_PART == null
                || FoundryRegistration.FOUNDRY_MOLD == null || FoundryRegistration.FOUNDRY_BASIN == null
                || FoundryRegistration.FOUNDRY_CHANNEL == null || FoundryRegistration.FOUNDRY_TANK == null
                || FoundryRegistration.FOUNDRY_OUTLET == null || FoundryRegistration.FOUNDRY_SLAGTAP == null
                || FoundryRegistration.SLAG == null || FoundryRegistration.MOLD == null
                || FoundryRegistration.SCRAPS == null || FoundryRegistration.CRUCIBLE_MENU == null) {
            helper.fail("A foundry block/item/menu was not registered");
            return;
        }
        if (FoundryRegistration.CRUCIBLE_ENTITY == null || FoundryRegistration.FOUNDRY_MOLD_ENTITY == null
                || FoundryRegistration.FOUNDRY_BASIN_ENTITY == null || FoundryRegistration.FOUNDRY_CHANNEL_ENTITY == null
                || FoundryRegistration.FOUNDRY_TANK_ENTITY == null || FoundryRegistration.FOUNDRY_OUTLET_ENTITY == null
                || FoundryRegistration.FOUNDRY_SLAGTAP_ENTITY == null || FoundryRegistration.SLAG_ENTITY == null) {
            helper.fail("A foundry block entity type was not registered");
            return;
        }
        if (CrucibleLayout.occupiedPositions(BlockPos.ZERO).size() != 18) {
            helper.fail("Crucible footprint is not the original 3 x 3 x 2");
            return;
        }
        if (MoltenShapes.NUGGET.q(1) != 8 || MoltenShapes.INGOT.q(1) != 72 || MoltenShapes.BLOCK.q(1) != 648) {
            helper.fail("Material quanta do not match the original shapes");
            return;
        }
        if (FoundryChannelEntity.CAPACITY != 144 || FoundryTankEntity.CAPACITY != 2592
                || CrucibleEntity.recipeZCapacity != 10_368 || CrucibleEntity.wasteZCapacity != 10_368) {
            helper.fail("Foundry capacities do not match the original");
            return;
        }
        if (CrucibleEntity.processTime != 20_000 || CrucibleEntity.maxHeat != 100_000
                || CrucibleEntity.diffusion != 0.25D) {
            helper.fail("Crucible process values do not match the original");
            return;
        }
        if (ItemMold.moldById(2).getCost() != 72 || ItemMold.moldById(10).getCost() != 648
                || ItemMold.moldById(12).getCost() != 648 || ItemMold.moldById(4).getCost() != 72) {
            helper.fail("Mold costs do not match the original");
            return;
        }
        ItemStack duraIngot = ItemMold.moldById(2).getOutput(MoltenMaterials.DURA);
        if (!duraIngot.is(FoundryRegistration.INGOT_DURA_STEEL)) {
            helper.fail("Ingot mold does not resolve the ported dura steel ingot through its tag");
            return;
        }
        boolean redstone = MoltenMaterials.getSmeltingMaterials(new ItemStack(Items.REDSTONE)).stream()
                .anyMatch(stack -> stack.material == MoltenMaterials.REDSTONE && stack.amount == 72);
        if (!redstone) {
            helper.fail("Redstone does not smelt into the original 72 quanta of redstone");
            return;
        }
        if (CrucibleRecipes.ALL.size() != 13 || CrucibleRecipes.SKIPPED.length != 0 || CrucibleRecipes.GT6_ONLY.length != 3) {
            helper.fail("Crucible recipe accounting is wrong");
            return;
        }
        for (String name : new String[]{"foundry_mold", "foundry_basin", "foundry_channel", "foundry_tank",
                "foundry_outlet", "foundry_slagtap"}) {
            if (helper.getLevel().getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation("hbm", name)).isEmpty()) {
                helper.fail("Missing crafting recipe hbm:" + name);
                return;
            }
        }
        String[][] alloyTags = {{"durasteel", "dura_steel"}, {"ferrouranium", "ferrouranium"},
                {"tcalloy", "tcalloy"}, {"bismuthbronze", "bismuth_bronze"}};
        for (String[] entry : alloyTags) {
            net.minecraft.tags.TagKey<net.minecraft.world.item.Item> key = net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM, new net.minecraft.resources.ResourceLocation("forge", "ingots/" + entry[0]));
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                    new net.minecraft.resources.ResourceLocation("hbm", "ingot_" + entry[1]));
            if (!new ItemStack(item).is(key)) {
                helper.fail("Missing forge:ingots/" + entry[0] + " tag entry for the new alloy ingot");
                return;
            }
        }
        CrucibleRecipe steel = CrucibleRecipes.STEEL;
        if (steel.frequency != 20 || steel.inputAmount() != 48 || steel.output[0].amount != 16
                || steel.input[0].amount != 16 || steel.input[1].amount != 24 || steel.input[2].amount != 8) {
            helper.fail("crucible.steel does not carry the original values");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void crucibleMeltsSteelExactly(GameTestHelper helper) {
        int oldMaxHeat = CrucibleEntity.maxHeat;
        helper.startSequence()
                .thenExecute(() -> {
                    CrucibleEntity.maxHeat = 1_000_000;
                    CrucibleBlock.place(helper.getLevel(), helper.absolutePos(CORE), Direction.SOUTH);
                    CrucibleEntity crucible = (CrucibleEntity) helper.getBlockEntity(CORE);
                    if (crucible == null) { helper.fail("No crucible block entity"); return; }
                    crucible.setRecipe("crucible.steel");
                    crucible.setItem(1, new ItemStack(Items.IRON_INGOT));
                    crucible.setItem(2, new ItemStack(Items.COAL));
                    crucible.setItem(3, new ItemStack(HbmPort.POWDER_FLUX.get()));
                    crucible.heat = CrucibleEntity.maxHeat;
                })
                .thenIdle(140)
                .thenExecute(() -> {
                    CrucibleEntity crucible = (CrucibleEntity) helper.getBlockEntity(CORE);
                    if (crucible == null) { helper.fail("Crucible disappeared"); return; }
                    int steel = crucible.getQuantaFromType(crucible.recipeStack, MoltenMaterials.STEEL);
                    int iron = crucible.getQuantaFromType(crucible.recipeStack, MoltenMaterials.IRON);
                    int carbon = crucible.getQuantaFromType(crucible.recipeStack, MoltenMaterials.CARBON);
                    int flux = crucible.getQuantaFromType(crucible.recipeStack, MoltenMaterials.FLUX);
                    CrucibleEntity.maxHeat = oldMaxHeat;
                    if (steel != 16) { helper.fail("Steel output is " + steel + " instead of 16 quanta"); return; }
                    if (iron != 56 || carbon != 12 || flux != 64) {
                        helper.fail("Leftover inputs are " + iron + "/" + carbon + "/" + flux + " instead of 56/12/64");
                        return;
                    }
                    if (!crucible.getItem(1).isEmpty() || !crucible.getItem(2).isEmpty() || !crucible.getItem(3).isEmpty()) {
                        helper.fail("Input slots were not consumed");
                        return;
                    }
                    helper.succeed();
                });
    }

    @GameTest(template = "empty")
    public static void crucibleNbtRoundTrip(GameTestHelper helper) {
        helper.setBlock(CORE, FoundryRegistration.MACHINE_CRUCIBLE);
        CrucibleEntity crucible = (CrucibleEntity) helper.getBlockEntity(CORE);
        if (crucible == null) { helper.fail("No crucible block entity"); return; }
        crucible.setRecipe("crucible.ferro");
        crucible.progress = 12_345;
        crucible.heat = 54_321;
        crucible.recipeStack.add(new MoltenStack(MoltenMaterials.STEEL, 40));
        crucible.wasteStack.add(new MoltenStack(MoltenMaterials.SLAG, 24));
        crucible.setItem(1, new ItemStack(Items.IRON_INGOT));

        CompoundTag tag = crucible.saveWithoutMetadata();
        CrucibleEntity restored = new CrucibleEntity(CORE, crucible.getBlockState());
        restored.load(tag);
        if (!"crucible.ferro".equals(restored.recipe) || restored.progress != 12_345 || restored.heat != 54_321) {
            helper.fail("Crucible scalar NBT did not round-trip");
            return;
        }
        if (restored.recipeStack.size() != 1 || restored.recipeStack.get(0).material != MoltenMaterials.STEEL
                || restored.recipeStack.get(0).amount != 40 || restored.wasteStack.size() != 1
                || restored.wasteStack.get(0).material != MoltenMaterials.SLAG || restored.wasteStack.get(0).amount != 24) {
            helper.fail("Crucible material stacks did not round-trip");
            return;
        }
        if (!restored.getItem(1).is(Items.IRON_INGOT)) {
            helper.fail("Crucible inventory did not round-trip");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void castingNbtRoundTrip(GameTestHelper helper) {
        helper.setBlock(CORE, FoundryRegistration.FOUNDRY_BASIN);
        FoundryBasinEntity basin = (FoundryBasinEntity) helper.getBlockEntity(CORE);
        if (basin == null) { helper.fail("No basin block entity"); return; }
        basin.setItem(0, ItemMold.stackFor(ItemMold.moldById(12)));
        basin.setItem(1, new ItemStack(HbmPort.BLOCK_STEEL.get()));
        basin.setMolten(MoltenMaterials.DURA, 216);

        CompoundTag tag = basin.saveWithoutMetadata();
        FoundryBasinEntity restored = new FoundryBasinEntity(CORE, basin.getBlockState());
        restored.load(tag);
        if (restored.type != MoltenMaterials.DURA || restored.amount != 216
                || ItemMold.getMold(restored.getItem(0)).id != 12
                || !restored.getItem(1).is(HbmPort.BLOCK_STEEL.get().asItem())) {
            helper.fail("Casting block NBT did not round-trip");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void moldCastsOneIngot(GameTestHelper helper) {
        helper.setBlock(CORE, FoundryRegistration.FOUNDRY_MOLD);
        FoundryMoldEntity mold = (FoundryMoldEntity) helper.getBlockEntity(CORE);
        if (mold == null) { helper.fail("No mold block entity"); return; }
        mold.setItem(0, ItemMold.stackFor(ItemMold.moldById(2)));
        mold.setMolten(MoltenMaterials.STEEL, 72);
        if (mold.getCapacity() != 72 || mold.getInstalledMold() == null) {
            helper.fail("Mold installation failed (capacity=" + mold.getCapacity() + ", item=" + mold.getItem(0)
                    + ", damage=" + mold.getItem(0).getDamageValue() + ")");
            return;
        }
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(CORE));
        for (int i = 0; i < 99; i++) FoundryMoldEntity.serverTick(helper.getLevel(), helper.absolutePos(CORE), state, mold);
        if (!mold.getItem(1).isEmpty()) {
            helper.fail("Mold cast before the original 100 ticks");
            return;
        }
        FoundryMoldEntity.serverTick(helper.getLevel(), helper.absolutePos(CORE), state, mold);
        if (mold.getItem(1).isEmpty()) {
            helper.fail("Mold did not cast on the 100th tick");
            return;
        }
        if (mold.amount != 0) {
            helper.fail("Mold did not consume the 72 quanta (amount=" + mold.amount + ", capacity=" + mold.getCapacity() + ")");
            return;
        }
        FoundryMoldEntity.serverTick(helper.getLevel(), helper.absolutePos(CORE), state, mold);
        if (mold.type != null) {
            helper.fail("Mold did not clear its material on the follow-up tick");
            return;
        }
        ItemStack output = mold.getItem(1);
        if (!output.is(HbmPort.INGOT_STEEL.get()) || output.getCount() != 1) {
            helper.fail("Mold did not cast one steel ingot");
            return;
        }
        if (mold.cooloff != 200) {
            helper.fail("Mold did not reset its cooloff to 200");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void basinCastsOneBlock(GameTestHelper helper) {
        helper.setBlock(CORE, FoundryRegistration.FOUNDRY_BASIN);
        FoundryBasinEntity basin = (FoundryBasinEntity) helper.getBlockEntity(CORE);
        if (basin == null) { helper.fail("No basin block entity"); return; }
        basin.setItem(0, ItemMold.stackFor(ItemMold.moldById(12)));
        basin.setMolten(MoltenMaterials.STEEL, 648);
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(CORE));
        for (int i = 0; i < 99; i++) FoundryBasinEntity.serverTick(helper.getLevel(), helper.absolutePos(CORE), state, basin);
        if (!basin.getItem(1).isEmpty()) {
            helper.fail("Basin cast before the original 100 ticks");
            return;
        }
        FoundryBasinEntity.serverTick(helper.getLevel(), helper.absolutePos(CORE), state, basin);
        if (basin.amount != 0) { helper.fail("Basin did not consume the 648 quanta"); return; }
        ItemStack output = basin.getItem(1);
        if (!output.is(HbmPort.BLOCK_STEEL.get().asItem()) || output.getCount() != 1) {
            helper.fail("Basin did not cast one steel block");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void channelFeedsMoldAtOriginalRate(GameTestHelper helper) {
        BlockPos moldPos = new BlockPos(2, 1, 1);
        helper.setBlock(CORE, FoundryRegistration.FOUNDRY_CHANNEL);
        helper.setBlock(moldPos, FoundryRegistration.FOUNDRY_MOLD);
        FoundryChannelEntity channel = (FoundryChannelEntity) helper.getBlockEntity(CORE);
        FoundryMoldEntity mold = (FoundryMoldEntity) helper.getBlockEntity(moldPos);
        if (channel == null || mold == null) { helper.fail("Missing channel or mold block entity"); return; }
        mold.setItem(0, ItemMold.stackFor(ItemMold.moldById(2)));
        channel.type = MoltenMaterials.STEEL;
        channel.amount = 144;
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(CORE));
        for (int i = 0; i < 5; i++) FoundryChannelEntity.serverTick(helper.getLevel(), helper.absolutePos(CORE), state, channel);
        if (mold.amount != 72 || channel.amount != 72) {
            helper.fail("Channel transfer is " + channel.amount + " left / " + mold.amount + " in the mold instead of 72/72");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tankStoresAndPushesDown(GameTestHelper helper) {
        BlockPos lowerPos = new BlockPos(1, 1, 1);
        BlockPos upperPos = new BlockPos(1, 2, 1);
        helper.setBlock(lowerPos, FoundryRegistration.FOUNDRY_TANK);
        helper.setBlock(upperPos, FoundryRegistration.FOUNDRY_TANK);
        FoundryTankEntity lower = (FoundryTankEntity) helper.getBlockEntity(lowerPos);
        FoundryTankEntity upper = (FoundryTankEntity) helper.getBlockEntity(upperPos);
        if (lower == null || upper == null) { helper.fail("Missing tank block entity"); return; }
        upper.type = MoltenMaterials.STEEL;
        upper.amount = 2592;
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(upperPos));
        for (int i = 0; i < 5; i++) FoundryTankEntity.serverTick(helper.getLevel(), helper.absolutePos(upperPos), state, upper);
        if (upper.amount != 0 || lower.amount != 2592) {
            helper.fail("Tank transfer is " + upper.amount + " / " + lower.amount + " instead of 0/2592");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outletPoursThroughToMold(GameTestHelper helper) {
        BlockPos outletPos = new BlockPos(1, 2, 1);
        BlockPos moldPos = new BlockPos(1, 1, 1);
        helper.setBlock(moldPos, FoundryRegistration.FOUNDRY_MOLD);
        helper.setBlock(outletPos, FoundryRegistration.FOUNDRY_OUTLET.defaultBlockState()
                .setValue(FoundryOutletBlock.FACING, Direction.NORTH));
        FoundryOutletEntity outlet = (FoundryOutletEntity) helper.getBlockEntity(outletPos);
        FoundryMoldEntity mold = (FoundryMoldEntity) helper.getBlockEntity(moldPos);
        if (outlet == null || mold == null) { helper.fail("Missing outlet or mold block entity"); return; }
        mold.setItem(0, ItemMold.stackFor(ItemMold.moldById(2)));
        MoltenStack left = outlet.flow(helper.getLevel(), helper.absolutePos(outletPos), Direction.SOUTH,
                new MoltenStack(MoltenMaterials.STEEL, 144));
        if (mold.amount != 72 || left == null || left.amount != 72) {
            helper.fail("Outlet did not pass 72 quanta into the mold (mold=" + mold.amount + ", left="
                    + (left == null ? "null" : left.amount) + ")");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void slagtapCreatesSlag(GameTestHelper helper) {
        BlockPos tapPos = new BlockPos(1, 3, 1);
        BlockPos floorPos = new BlockPos(1, 1, 1);
        helper.setBlock(floorPos, Blocks.STONE);
        helper.setBlock(tapPos, FoundryRegistration.FOUNDRY_SLAGTAP.defaultBlockState()
                .setValue(FoundryOutletBlock.FACING, Direction.NORTH));
        FoundrySlagtapEntity tap = (FoundrySlagtapEntity) helper.getBlockEntity(tapPos);
        if (tap == null) { helper.fail("No slagtap block entity"); return; }
        MoltenStack left = tap.flow(helper.getLevel(), helper.absolutePos(tapPos), Direction.SOUTH,
                new MoltenStack(MoltenMaterials.SLAG, 100));
        if (left != null) { helper.fail("Slagtap did not consume the slag"); return; }
        BlockPos slagPos = new BlockPos(1, 2, 1);
        if (!helper.getBlockState(slagPos).is(FoundryRegistration.SLAG)) {
            helper.fail("Slagtap did not create a slag block");
            return;
        }
        SlagEntity slag = (SlagEntity) helper.getBlockEntity(slagPos);
        if (slag == null || slag.material != MoltenMaterials.SLAG || slag.amount != 100) {
            helper.fail("Slag block does not hold 100 quanta of slag");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scrapsCarryAndReturnMaterial(GameTestHelper helper) {
        ItemStack scraps = ItemScraps.create(new MoltenStack(MoltenMaterials.STEEL, 48));
        MoltenStack contents = ItemScraps.getMats(scraps);
        if (contents == null || contents.material != MoltenMaterials.STEEL || contents.amount != 48) {
            helper.fail("Scrap item did not store the material amount (damage=" + scraps.getDamageValue()
                    + ", tag=" + scraps.getTag() + ", contents=" + (contents == null ? "null" : contents.material.name() + "/" + contents.amount) + ")");
            return;
        }
        var smelting = MoltenMaterials.getSmeltingMaterials(scraps);
        if (smelting.size() != 1 || smelting.get(0).material != MoltenMaterials.STEEL || smelting.get(0).amount != 48) {
            helper.fail("Scraps cannot be re-melted into their material");
            return;
        }
        helper.succeed();
    }
}
