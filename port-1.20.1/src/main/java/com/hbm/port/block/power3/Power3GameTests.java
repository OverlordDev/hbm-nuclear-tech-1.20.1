package com.hbm.port.block.power3;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.machine.battery.BatteryRegistration;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Power3GameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", batch = "power3")
    public static void power3RegistrationAndDrops(GameTestHelper h) {
        var mineable = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("hbm", "power3_mineable"));
        h.assertTrue(Power3Registration.BLOCKS.getEntries().size() == 9, "nine blocks");
        for (var entry : Power3Registration.BLOCKS.getEntries()) {
            Block block = entry.get();
            var state = block.defaultBlockState();
            boolean meteor = entry == Power3Registration.METEOR;
            h.assertTrue(ForgeRegistries.ITEMS.getValue(entry.getId()) == block.asItem() && state.is(mineable), entry + " item/tag");
            h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == (meteor ? 15 : 5)
                    && block.getExplosionResistance() == (meteor ? 360 : 10), entry + " strength");
            h.assertTrue(state.getSoundType() == SoundType.STONE && state.getLightEmission() == 0, entry + " sound/light");
            h.assertTrue(state.isCollisionShapeFullBlock(h.getLevel(), h.absolutePos(POS)) == (entry != Power3Registration.CHARGER), entry + " bounds");
            var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(POS), null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1, entry + " drop");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3LegacyCapacitorTiers(GameTestHelper h) {
        var tiers = Map.of("copper", 1_000_000L, "gold", 5_000_000L, "niobium", 25_000_000L,
                "tantalium", 150_000_000L, "schrabidate", 50_000_000_000L);
        tiers.forEach((name, value) -> {
            var cap = (Capacitor) ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("hbm", "capacitor_" + name));
            h.assertTrue(cap.nominal == value && !cap.defaultBlockState().hasBlockEntity(), name + " nominal only");
            h.assertTrue(!cap.defaultBlockState().canOcclude() && cap.getStateDefinition().getPossibleStates().size() == 6, name + " model");
        });
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3BusOnlyConnectsOnOutput(GameTestHelper h) {
        for (Direction facing : Direction.values()) {
            h.setBlock(POS, Power3Registration.BUS.get().defaultBlockState().setValue(Capacitor.FACING, facing));
            var bus = h.getBlockEntity(POS);
            h.assertTrue(!(bus instanceof IEnergyHandler), "no bus storage");
            for (Direction side : Direction.values()) {
                h.assertTrue(((Capacitor.Connector) bus).canConnect(side) == (side == facing), facing + " to " + side);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3StationBoundsAndPort(GameTestHelper h) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            var state = Power3Registration.CHARGER.get().defaultBlockState().setValue(Charger.FACING, dir);
            h.setBlock(POS, state);
            var station = (Charger.Station) h.getBlockEntity(POS);
            var box = state.getCollisionShape(h.getLevel(), h.absolutePos(POS)).bounds();
            h.assertTrue(box.getYsize() == 0.5 && box.minY == 0.25 && box.getXsize() * box.getZsize() == 0.09375, "6x8x4");
            h.assertTrue(box.getCenter().x == 0.5 - dir.getStepX() * 0.375 && box.getCenter().z == 0.5 - dir.getStepZ() * 0.375, "mount");
            for (Direction side : Direction.values()) h.assertTrue(station.canConnect(side) == (side == dir.getOpposite()), "rear input");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3StationWarmupAndEquipment(GameTestHelper h) {
        h.setBlock(POS, Power3Registration.CHARGER.get());
        var station = (Charger.Station) h.getBlockEntity(POS);
        var player = h.makeMockPlayer();
        var item = BatteryRegistration.CUBE_POWER.get();
        var battery = (IBatteryItem) item;
        for (EquipmentSlot slot : EquipmentSlot.values()) player.setItemSlot(slot, IBatteryItem.emptyBattery(item));
        for (int i = 0; i < 19; i++) station.scan(h.getLevel(), List.of(player));
        h.assertTrue(station.getMaxPower() == 5 * battery.getChargeRate(player.getMainHandItem()) && station.transferPower(100) == 100, "delay and demand");
        station.scan(h.getLevel(), List.of(player));
        h.assertTrue(station.transferPower(100) == 34 && station.getPower() == 0, "20+16+12+10+8");
        h.assertTrue(battery.getCharge(player.getMainHandItem()) == 20 && battery.getCharge(player.getOffhandItem()) == 0
                && battery.getCharge(player.getItemBySlot(EquipmentSlot.HEAD)) == 8, "slot order");
        station.tick(h.getLevel());
        h.assertTrue(station.getMaxPower() == 0 && station.transferPower(100) == 100, "empty area");
        h.succeed();
    }

    private static Tesla.Coil coil(GameTestHelper h) {
        h.setBlock(POS, Power3Registration.TESLA.get());
        return (Tesla.Coil) h.getBlockEntity(POS);
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3CoilPowerAndPersistence(GameTestHelper h) {
        var coil = coil(h);
        for (Direction side : Direction.values()) h.assertTrue(coil.canConnect(side), "six ports");
        h.assertTrue(coil.getReceiverSpeed() == 100_000 && coil.transferPower(100_001) == 1, "HE limit");
        coil.setPower(4999);
        coil.tick(h.getLevel());
        h.assertTrue(coil.getPower() == 4999, "insufficient HE");
        coil.transferPower(1);
        var copy = new Tesla.Coil(coil.getBlockPos(), coil.getBlockState());
        var saved = coil.saveWithoutMetadata();
        saved.putString("name", "Coil");
        saved.putBoolean("muffled", true);
        saved.putBoolean("tilted", true);
        copy.load(saved);
        var roundTrip = copy.saveWithoutMetadata();
        h.assertTrue(roundTrip.getString("name").equals("Coil") && roundTrip.getBoolean("muffled")
                && roundTrip.getBoolean("tilted") && roundTrip.contains("items", 9), "inherited machine data");
        h.assertTrue(copy.getPower() == 0, "transient HE");
        coil.tick(h.getLevel());
        h.assertTrue(coil.getPower() == 0, "threshold");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3MeteorDirectlyBelow(GameTestHelper h) {
        var coil = coil(h);
        h.setBlock(POS.below(), Power3Registration.METEOR.get());
        h.assertTrue(!h.getBlockState(POS.below()).hasBlockEntity(), "passive pillar");
        for (int i = 0; i < 2; i++) {
            coil.tick(h.getLevel());
            h.assertTrue(coil.getPower() == 95_000, "refill before drain");
        }
        h.setBlock(POS.below(), Blocks.STONE);
        coil.tick(h.getLevel());
        h.assertTrue(coil.getPower() == 90_000, "refill ended");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3FaradayAndDamage(GameTestHelper h) {
        var player = h.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
        h.assertTrue(!Tesla.faraday(player), "missing boots");
        var boots = new ItemStack(Items.LEATHER_BOOTS);
        boots.getOrCreateTag().putFloat("hfr_cladding", 1);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        h.assertTrue(Tesla.faraday(player), "mixed armor and cladding");
        h.assertTrue(Tesla.damage(2, 2) == 1.5F && Tesla.damage(20, 2) == 5 && Tesla.damage(100, 2) == 10, "clamp before division");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3zap")
    public static void power3ShockTargets(GameTestHelper h) {
        var coil = coil(h);
        var pig = h.spawn(EntityType.PIG, POS.above());
        var creeper = h.spawn(EntityType.CREEPER, POS.above());
        var cat = h.spawn(EntityType.OCELOT, POS.above());
        var area = new AABB(coil.getBlockPos()).inflate(10);
        h.assertTrue(area.contains(pig.position()), "test target in range");
        coil.setPower(5000);
        coil.tick(h.getLevel());
        h.assertTrue(creeper.isPowered() && creeper.getHealth() == creeper.getMaxHealth(), "charged creeper");
        h.assertTrue(cat.getHealth() == cat.getMaxHealth() && coil.targets.size() == 2, "ocelot exemption");
        h.assertTrue(Math.abs(pig.getHealth() - (10 - 5F / 3)) < 0.001, "all candidates divide damage");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "power3")
    public static void power3Crafting(GameTestHelper h) {
        for (String name : List.of("charger", "charger_bulk", "tesla")) {
            var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm", name)).orElseThrow();
            var result = recipe.getResultItem(h.getLevel().registryAccess());
            h.assertTrue(result.is((name.equals("tesla") ? Power3Registration.TESLA : Power3Registration.CHARGER).get().asItem())
                    && result.getCount() == (name.equals("charger_bulk") ? 16 : 1) && !recipe.isIncomplete(), name);
        }
        h.succeed();
    }
}
