package com.hbm.port.machine.radutil;

import com.hbm.port.HbmPort;
import com.hbm.port.material.Components;
import com.hbm.port.material.waste.WasteLongClass;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.material.waste.WasteShortClass;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the radiation/logistics utilities: registration and original block
 * properties, the decon dose/box/effect, the detector one-HE pulse and full-signal rule, the
 * original waste fuel table and 1,000,000 HE cap of the RadGen, the detector recipe and NBT
 * round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RadUtilGameTests {
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void registrationsAndOriginalBlockProperties(GameTestHelper helper) {
        checkBlock(helper, "decon", RadUtilRegistration.DECON.get());
        checkBlock(helper, "machine_detector", RadUtilRegistration.MACHINE_DETECTOR.get());
        checkBlock(helper, "machine_radgen", RadUtilRegistration.MACHINE_RADGEN.get());
        if (BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "decon")) != RadUtilRegistration.DECON_ITEM.get()
                || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "machine_detector")) != RadUtilRegistration.MACHINE_DETECTOR_ITEM.get()
                || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "machine_radgen")) != RadUtilRegistration.MACHINE_RADGEN_ITEM.get()) {
            helper.fail("A radutil block item is not registered under its original id"); return;
        }
        if (BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(RadUtilRegistration.DECON_ENTITY.get()) == null
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(RadUtilRegistration.DETECTOR_ENTITY.get()) == null
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(RadUtilRegistration.RADGEN_ENTITY.get()) == null) {
            helper.fail("A radutil block entity type is not registered"); return;
        }
        if (BuiltInRegistries.MENU.get(new ResourceLocation("hbm", "machine_radgen")) != RadUtilRegistration.RADGEN_MENU.get()) {
            helper.fail("The RadGen menu is not registered under hbm:machine_radgen"); return;
        }
        if (!RadUtilRegistration.DECON.get().getDescriptionId().equals("tile.decon.name")
                || !RadUtilRegistration.MACHINE_DETECTOR.get().getDescriptionId().equals("tile.machine_detector.name")
                || !RadUtilRegistration.MACHINE_RADGEN.get().getDescriptionId().equals("tile.machine_radgen.name")) {
            helper.fail("A radutil block lost its original tile.* name key"); return;
        }
        helper.succeed();
    }

    private static void checkBlock(GameTestHelper helper, String id, Block block) {
        if (BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", id)) != block) {
            helper.fail(id + " is not registered under its original id"); return;
        }
        if (block.defaultDestroyTime() != 5.0F || block.getExplosionResistance() != 10.0F) {
            helper.fail(id + " lost the original hardness 5 / resistance 10"); return;
        }
        if (!block.getLootTable().equals(new ResourceLocation("hbm", "blocks/" + id))) {
            helper.fail(id + " does not use its own loot table"); return;
        }
        TagKey<Block> mineable = TagKey.create(Registries.BLOCK, new ResourceLocation("hbm", "radutil_mineable"));
        if (!block.builtInRegistryHolder().is(mineable)) {
            helper.fail(id + " is missing from hbm:radutil_mineable"); return;
        }
    }

    @GameTest(template = "empty")
    public static void deconRemovesOriginalDoseAndEffectInRange(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, RadUtilRegistration.DECON.get());
        DeconEntity decon = (DeconEntity) helper.getBlockEntity(pos);
        if (decon == null) { helper.fail("Decon block entity was not created"); return; }

        Cow inside = new Cow(EntityType.COW, helper.getLevel());
        BlockPos absolute = helper.absolutePos(pos);
        inside.setPos(absolute.getX() + 0.5D, absolute.getY() + 0.1D, absolute.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(inside);
        EntityRadiation.setRadiation(inside, 1.5F);
        inside.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 200, 0));

        decon.tick();
        if (!close(EntityRadiation.getRadiation(inside), 1.0F)) {
            helper.fail("Decon removed " + (1.5F - EntityRadiation.getRadiation(inside)) + " RAD instead of the original 0.5"); return;
        }
        if (inside.hasEffect(RadiationRegistration.RADIATION_EFFECT.get())) {
            helper.fail("Decon did not remove the radiation effect"); return;
        }

        EntityRadiation.setRadiation(inside, 0.4F);
        decon.tick();
        if (EntityRadiation.getRadiation(inside) != 0F) {
            helper.fail("Decon did not clamp the dose at zero"); return;
        }

        Cow outside = new Cow(EntityType.COW, helper.getLevel());
        outside.setPos(absolute.getX() + 4.5D, absolute.getY() + 0.1D, absolute.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(outside);
        EntityRadiation.setRadiation(outside, 1.0F);
        decon.tick();
        if (!close(EntityRadiation.getRadiation(outside), 1.0F)) {
            helper.fail("Decon affected an entity outside its original 2 x 2 x 2 box"); return;
        }

        inside.discard();
        outside.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void detectorPulsesFullRedstoneAtThreshold(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, RadUtilRegistration.MACHINE_DETECTOR.get());
        DetectorEntity detector = (DetectorEntity) helper.getBlockEntity(pos);
        if (detector == null) { helper.fail("Detector block entity was not created"); return; }
        if (detector.getMaxPower() != 5L || detector.getPriority() != com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority.HIGH) {
            helper.fail("Detector lost its original 5 HE buffer or HIGH priority"); return;
        }

        detector.setPower(1L);
        detector.tick();
        BlockState state = helper.getBlockState(pos);
        if (!state.getValue(PowerDetectorBlock.POWERED)
                || state.getBlock().getSignal(state, helper.getLevel(), helper.absolutePos(pos), Direction.UP) != 15
                || detector.getPower() != 0L) {
            helper.fail("One HE did not give the original full 15-signal one-tick pulse"); return;
        }

        detector.tick();
        state = helper.getBlockState(pos);
        if (state.getValue(PowerDetectorBlock.POWERED)
                || state.getBlock().getSignal(state, helper.getLevel(), helper.absolutePos(pos), Direction.UP) != 0) {
            helper.fail("The detector signal did not fall after the pulse"); return;
        }

        detector.setPower(2L);
        detector.tick();
        if (!helper.getBlockState(pos).getValue(PowerDetectorBlock.POWERED) || detector.getPower() != 1L) {
            helper.fail("Two HE did not keep the detector on for the first tick"); return;
        }
        detector.tick();
        if (!helper.getBlockState(pos).getValue(PowerDetectorBlock.POWERED) || detector.getPower() != 0L) {
            helper.fail("The detector did not consume exactly one HE per tick"); return;
        }
        detector.tick();
        if (helper.getBlockState(pos).getValue(PowerDetectorBlock.POWERED)) {
            helper.fail("The detector stayed on without power"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radGenFuelTableIsOriginal(GameTestHelper helper) {
        Item shortItem = WasteRegistration.shortWaste(WasteShortClass.URANIUM235);
        Item shortTiny = WasteRegistration.shortWasteTiny(WasteShortClass.URANIUM235);
        Item longItem = WasteRegistration.longWaste(WasteLongClass.URANIUM235);
        Item longTiny = WasteRegistration.longWasteTiny(WasteLongClass.URANIUM235);

        checkFuel(helper, new ItemStack(shortItem), 1_500, 30 * 60 * 20, WasteRegistration.shortWasteDepleted(WasteShortClass.URANIUM235));
        checkFuel(helper, new ItemStack(shortTiny), 150, 3 * 60 * 20, WasteRegistration.shortWasteDepletedTiny(WasteShortClass.URANIUM235));
        checkFuel(helper, new ItemStack(longItem), 500, 2 * 60 * 60 * 20, WasteRegistration.longWasteDepleted(WasteLongClass.URANIUM235));
        checkFuel(helper, new ItemStack(longTiny), 50, 12 * 60 * 20, WasteRegistration.longWasteDepletedTiny(WasteLongClass.URANIUM235));
        if (RadGenEntity.fuelFor(new ItemStack(Items.DIAMOND)) != null) {
            helper.fail("The RadGen accepts a non-fuel item"); return;
        }
        helper.succeed();
    }

    private static void checkFuel(GameTestHelper helper, ItemStack fuel, int production, int duration, Item output) {
        RadGenEntity.Fuel checked = RadGenEntity.fuelFor(fuel);
        if (checked == null) { helper.fail("Missing RadGen fuel " + fuel.getDescriptionId()); return; }
        if (checked.production() != production || checked.duration() != duration || !checked.output().is(output)) {
            helper.fail("RadGen fuel values changed for " + fuel.getDescriptionId() + ": "
                    + checked.production() + " HE/t, " + checked.duration() + " ticks"); return;
        }
    }

    @GameTest(template = "empty")
    public static void radGenConvertsKnownFuelAtOriginalRateAndCaps(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, RadUtilRegistration.MACHINE_RADGEN.get());
        RadGenEntity radgen = (RadGenEntity) helper.getBlockEntity(pos);
        if (radgen == null) { helper.fail("RadGen block entity was not created"); return; }
        if (radgen.getContainerSize() != 24 || radgen.getMaxPower() != 1_000_000L) {
            helper.fail("RadGen lost its 24 slots or 1,000,000 HE buffer"); return;
        }

        ItemStack fuel = new ItemStack(WasteRegistration.shortWaste(WasteShortClass.URANIUM235));
        radgen.setItem(0, fuel);
        radgen.tick();
        if (radgen.getPower() != 1_500L || radgen.output != 1_500 || radgen.progress[0] != 1
                || !radgen.isOn || radgen.processing[0].isEmpty()) {
            helper.fail("One short waste did not produce the original 1,500 HE in its first tick"); return;
        }

        for (int i = 0; i < 666; i++) radgen.tick();
        if (radgen.getPower() != 1_000_000L) {
            helper.fail("RadGen buffer did not cap at 1,000,000 HE: " + radgen.getPower()); return;
        }

        for (int i = 667; i < 36_000; i++) radgen.tick();
        if (!radgen.processing[0].isEmpty() || radgen.progress[0] != 0) {
            helper.fail("The short waste did not finish after the original 36,000 ticks"); return;
        }
        if (!radgen.getItem(12).is(WasteRegistration.shortWasteDepleted(WasteShortClass.URANIUM235))
                || radgen.getItem(12).getCount() != 1) {
            helper.fail("The RadGen did not put one depleted short waste into output slot 12"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radGenNbtRoundTripUsesOriginalKeys(GameTestHelper helper) {
        BlockState state = RadUtilRegistration.MACHINE_RADGEN.get().defaultBlockState();
        RadGenEntity radgen = new RadGenEntity(BlockPos.ZERO, state);
        radgen.progress[0] = 5;
        radgen.maxProgress[0] = 36_000;
        radgen.production[0] = 1_500;
        radgen.setPower(12_345L);
        radgen.isOn = true;
        radgen.setItem(0, new ItemStack(WasteRegistration.shortWaste(WasteShortClass.URANIUM235)));
        radgen.processing[1] = new ItemStack(WasteRegistration.shortWasteDepleted(WasteShortClass.URANIUM235));

        CompoundTag saved = radgen.saveWithFullMetadata();
        if (saved.getIntArray("progress").length != 12 || saved.getIntArray("maxProgress")[0] != 36_000
                || saved.getIntArray("production")[0] != 1_500 || saved.getLong("power") != 12_345L
                || !saved.getBoolean("isOn")) {
            helper.fail("RadGen NBT does not use the original progress/maxProgress/production/power/isOn keys"); return;
        }
        if (saved.getList("items", Tag.TAG_COMPOUND).size() != 1
                || saved.getList("progressing", Tag.TAG_COMPOUND).size() != 1) {
            helper.fail("RadGen NBT does not save items/progressing under the original keys"); return;
        }

        RadGenEntity loaded = new RadGenEntity(BlockPos.ZERO, state);
        loaded.load(saved);
        if (loaded.progress[0] != 5 || loaded.maxProgress[0] != 36_000 || loaded.production[0] != 1_500
                || loaded.getPower() != 12_345L || !loaded.isOn
                || !loaded.getItem(0).is(WasteRegistration.shortWaste(WasteShortClass.URANIUM235))
                || !loaded.processing[1].is(WasteRegistration.shortWasteDepleted(WasteShortClass.URANIUM235))) {
            helper.fail("RadGen NBT did not survive a save/load round-trip"); return;
        }

        DetectorEntity detector = new DetectorEntity(BlockPos.ZERO, RadUtilRegistration.MACHINE_DETECTOR.get().defaultBlockState());
        detector.setPower(3L);
        CompoundTag detectorTag = detector.saveWithoutMetadata();
        if (detectorTag.contains("power")) {
            helper.fail("The detector persisted its transient power field, unlike the original"); return;
        }
        DetectorEntity detectorLoaded = new DetectorEntity(BlockPos.ZERO, RadUtilRegistration.MACHINE_DETECTOR.get().defaultBlockState());
        detectorLoaded.setPower(1L);
        detectorLoaded.load(detectorTag);
        if (detectorLoaded.getPower() != 1L) {
            helper.fail("Detector load overwrote its transient power field"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void detectorRecipeUsesOriginalIngredients(GameTestHelper helper) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "machine_detector")).orElse(null);
        if (!(recipe instanceof ShapedRecipe shaped)) {
            helper.fail("The original detector crafting recipe is missing"); return;
        }
        ItemStack result = shaped.getResultItem(helper.getLevel().registryAccess());
        if (!result.is(RadUtilRegistration.MACHINE_DETECTOR_ITEM.get()) || result.getCount() != 1) {
            helper.fail("The detector recipe does not output one machine_detector"); return;
        }

        Item wire = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "wire_fine_red_copper"));
        Item coil = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "coil_tungsten"));
        int polymer = 0;
        int redstone = 0;
        int wires = 0;
        int coils = 0;
        for (Ingredient ingredient : shaped.getIngredients()) {
            if (ingredient.test(new ItemStack(Components.PLATE_POLYMER.get()))) polymer++;
            if (ingredient.test(new ItemStack(Items.REDSTONE))) redstone++;
            if (ingredient.test(new ItemStack(wire))) wires++;
            if (ingredient.test(new ItemStack(coil))) coils++;
        }
        if (shaped.getIngredients().size() != 9 || polymer != 4 || redstone != 2 || wires != 2 || coils != 1) {
            helper.fail("Detector recipe ingredients changed: unique=" + shaped.getIngredients().size()
                    + " polymer=" + polymer + " redstone=" + redstone + " wire=" + wires + " coil=" + coils); return;
        }
        helper.succeed();
    }

    private static boolean close(float actual, float expected) { return Math.abs(actual - expected) <= EPSILON; }
}
