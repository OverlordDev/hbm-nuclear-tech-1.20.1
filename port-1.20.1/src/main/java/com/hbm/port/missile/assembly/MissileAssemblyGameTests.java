package com.hbm.port.missile.assembly;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.FuelType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.Rarity;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.WarheadType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the custom missile assembly slice: the 122-row part table, the original
 * assembly gate, the custom missile NBT schema and description stats, the menu/NBT round trip and
 * the original single-block facing/drop behaviour.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MissileAssemblyGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void machineAndPartsAreRegisteredWithOriginalIds(GameTestHelper helper) {
        ResourceLocation blockId = new ResourceLocation(HbmPort.MOD_ID, "machine_missile_assembly");
        ResourceLocation entityId = new ResourceLocation(HbmPort.MOD_ID, "missile_assembly");
        ResourceLocation missileId = new ResourceLocation(HbmPort.MOD_ID, "missile_custom");
        if (BuiltInRegistries.BLOCK.get(blockId) != MissileAssemblyRegistration.ASSEMBLY.get()) {
            helper.fail("The assembly block is not registered as hbm:machine_missile_assembly"); return;
        }
        if (BuiltInRegistries.ITEM.get(blockId) != MissileAssemblyRegistration.ASSEMBLY_ITEM.get()
                || BuiltInRegistries.ITEM.get(missileId) != MissileAssemblyRegistration.MISSILE_CUSTOM.get()) {
            helper.fail("The assembly block item or missile_custom item is missing"); return;
        }
        if (BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(MissileAssemblyRegistration.ASSEMBLY_ENTITY.get()) == null
                || !entityId.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(MissileAssemblyRegistration.ASSEMBLY_ENTITY.get()))) {
            helper.fail("The block entity type id changed"); return;
        }
        if (MissileAssemblyRegistration.ASSEMBLY_MENU.get() == null) { helper.fail("The menu type is not registered"); return; }

        if (MissileParts.SPECS.size() != 122 || MissileParts.all().size() != 122) {
            helper.fail("Expected 122 part specs, got " + MissileParts.SPECS.size() + "/" + MissileParts.all().size()); return;
        }
        int chips = 0, warheads = 0, fuselages = 0, fins = 0, thrusters = 0;
        for (MissileParts.PartSpec spec : MissileParts.SPECS) {
            Item item = MissileParts.item(spec.id());
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, spec.id());
            if (BuiltInRegistries.ITEM.get(id) != item) { helper.fail("Part is not registered under " + id); return; }
            if (!(item instanceof ItemCustomMissilePart)) { helper.fail(spec.id() + " is not an ItemCustomMissilePart"); return; }
            if (new ItemStack(item).getMaxStackSize() != 1) { helper.fail(spec.id() + " is not stack size 1"); return; }
            switch (spec.type()) {
                case CHIP -> chips++;
                case WARHEAD -> warheads++;
                case FUSELAGE -> fuselages++;
                case FINS -> fins++;
                case THRUSTER -> thrusters++;
            }
        }
        if (chips != 5 || warheads != 16 || fuselages != 74 || fins != 7 || thrusters != 20) {
            helper.fail("Original part counts changed: " + chips + "/" + warheads + "/" + fuselages + "/" + fins + "/" + thrusters); return;
        }
        if (new ItemStack(MissileAssemblyRegistration.MISSILE_CUSTOM.get()).getMaxStackSize() != 1) {
            helper.fail("missile_custom is not stack size 1"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyPartCarriesTheOriginalStats(GameTestHelper helper) {
        float healthSum = 0F;
        float liftSum = 0F;
        float fuelSum = 0F;
        float chipInaccuracySum = 0F;
        float finInaccuracySum = 0F;

        for (MissileParts.PartSpec spec : MissileParts.SPECS) {
            Item item = MissileParts.item(spec.id());
            if (!(item instanceof ItemCustomMissilePart part)) { helper.fail(spec.id() + " is not a part"); return; }
            if (part.type != spec.type() || part.top != spec.top() || part.bottom != spec.bottom()) {
                helper.fail(spec.id() + " type/size changed"); return;
            }
            if (Math.abs(part.health - spec.health()) > EPSILON) { helper.fail(spec.id() + " health changed"); return; }
            if (part.rarity != spec.rarity()) { helper.fail(spec.id() + " rarity changed"); return; }
            if (!equal(part.title, spec.title()) || !equal(part.author, spec.author()) || !equal(part.witty, spec.witty())) {
                helper.fail(spec.id() + " title/author/witty changed"); return;
            }
            if (part.attributes == null || part.attributes.length != spec.attributes().length) {
                helper.fail(spec.id() + " attribute count changed"); return;
            }
            for (int i = 0; i < part.attributes.length; i++) {
                if (!equal(part.attributes[i], spec.attributes()[i])) { helper.fail(spec.id() + " attribute " + i + " changed"); return; }
            }

            healthSum += part.health;
            switch (part.type) {
                case CHIP -> chipInaccuracySum += (Float) part.attributes[0];
                case FINS -> finInaccuracySum += (Float) part.attributes[0];
                case THRUSTER -> liftSum += (Float) part.attributes[2];
                case FUSELAGE -> fuelSum += (Float) part.attributes[1];
                default -> { }
            }
        }

        // Checksums over the whole original table, so a single swapped value cannot pass unnoticed.
        if (Math.abs(healthSum - 4_380F) > EPSILON || Math.abs(liftSum - 664.5F) > EPSILON
                || Math.abs(fuelSum - 680_000F) > EPSILON || Math.abs(chipInaccuracySum - 0.165F) > EPSILON
                || Math.abs(finInaccuracySum - 2.7F) > EPSILON) {
            helper.fail("Part table checksums changed: health=" + healthSum + " lift=" + liftSum + " fuel=" + fuelSum
                    + " chip=" + chipInaccuracySum + " fin=" + finInaccuracySum); return;
        }

        // Explicit pins for distinctive original rows.
        ItemCustomMissilePart thruster = (ItemCustomMissilePart) MissileParts.item("mp_thruster_20_solid");
        if (thruster.type != PartType.THRUSTER || thruster.top != PartSize.SIZE_20 || thruster.health != 35F
                || (Float) thruster.attributes[1] != 1F || (Float) thruster.attributes[2] != 100F
                || !"It's basically just a big hole at the end of the fuel tank.".equals(thruster.witty)) {
            helper.fail("mp_thruster_20_solid changed"); return;
        }
        ItemCustomMissilePart nuclear = (ItemCustomMissilePart) MissileParts.item("mp_warhead_15_nuclear");
        if (nuclear.type != PartType.WARHEAD || nuclear.bottom != PartSize.SIZE_15 || nuclear.health != 15F
                || nuclear.attributes[0] != WarheadType.NUCLEAR || (Float) nuclear.attributes[1] != 125F
                || (Float) nuclear.attributes[2] != 5F || !"Auntie Bertha".equals(nuclear.title)) {
            helper.fail("mp_warhead_15_nuclear changed"); return;
        }
        ItemCustomMissilePart fuselage = (ItemCustomMissilePart) MissileParts.item("mp_fuselage_15_20_kerosene");
        if (fuselage.type != PartType.FUSELAGE || fuselage.top != PartSize.SIZE_15 || fuselage.bottom != PartSize.SIZE_20
                || fuselage.health != 70F || fuselage.attributes[0] != FuelType.KEROSENE
                || (Float) fuselage.attributes[1] != 20_000F || !"Hoboy".equals(fuselage.author)) {
            helper.fail("mp_fuselage_15_20_kerosene changed"); return;
        }
        ItemCustomMissilePart cruise = (ItemCustomMissilePart) MissileParts.item("mp_stability_10_cruise");
        if (cruise.type != PartType.FINS || cruise.top != PartSize.SIZE_10 || cruise.health != 5F
                || (Float) cruise.attributes[0] != 0.25F) {
            helper.fail("mp_stability_10_cruise changed"); return;
        }
        ItemCustomMissilePart chip = (ItemCustomMissilePart) MissileParts.item("mp_c_5");
        if (chip.type != PartType.CHIP || chip.top != PartSize.ANY || chip.bottom != PartSize.ANY
                || (Float) chip.attributes[0] != 0F) {
            helper.fail("mp_c_5 changed"); return;
        }
        ItemCustomMissilePart odd = (ItemCustomMissilePart) MissileParts.item("mp_s_20");
        if (odd.type != PartType.FINS || odd.top != PartSize.SIZE_20 || odd.health != 0F || odd.rarity != null
                || (Float) odd.attributes[0] != 0.5F) {
            helper.fail("mp_s_20 changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void validAssemblyWritesTheOriginalNbtAndStats(GameTestHelper helper) {
        MissileAssemblyEntity entity = place(helper);
        if (entity == null) { helper.fail("The assembly block did not create its block entity"); return; }
        setValidParts(entity);

        if (entity.chipState() != 1 || entity.warheadState() != 1 || entity.fuselageState() != 1
                || entity.stabilityState() != 1 || entity.thrusterState() != 1 || !entity.canBuild()) {
            helper.fail("The valid 10/10 kerosene set is not buildable"); return;
        }

        entity.construct();
        ItemStack missile = entity.getItem(MissileAssemblyEntity.SLOT_OUTPUT);
        if (!(missile.getItem() instanceof ItemCustomMissile) || missile.getCount() != 1) {
            helper.fail("The assembly did not produce one custom missile"); return;
        }
        int chipId = BuiltInRegistries.ITEM.getId(MissileParts.item("mp_c_1"));
        int warheadId = BuiltInRegistries.ITEM.getId(MissileParts.item("mp_warhead_10_he"));
        int fuselageId = BuiltInRegistries.ITEM.getId(MissileParts.item("mp_fuselage_10_kerosene"));
        int finId = BuiltInRegistries.ITEM.getId(MissileParts.item("mp_stability_10_flat"));
        int thrusterId = BuiltInRegistries.ITEM.getId(MissileParts.item("mp_thruster_10_kerosene"));
        CompoundTag tag = missile.getTag();
        if (tag == null) { helper.fail("The assembled missile has no NBT"); return; }
        if (tag.getInt("chip") != chipId || tag.getInt("warhead") != warheadId
                || tag.getInt("fuselage") != fuselageId || tag.getInt("thruster") != thrusterId
                || tag.getInt("stability") != finId) {
            helper.fail("The assembled missile NBT ids changed"); return;
        }
        if (tag.getAllKeys().size() != 5) { helper.fail("Unexpected extra NBT keys: " + tag.getAllKeys()); return; }

        ItemCustomMissile.Stats stats = ItemCustomMissile.stats(missile);
        if (stats == null) { helper.fail("No assembled stats"); return; }
        if (stats.warheadType() != WarheadType.HE || stats.strength() != 15F
                || stats.fuelType() != FuelType.KEROSENE || stats.fuelAmount() != 2_500F
                || stats.chipInaccuracy() != 0.1F || stats.finInaccuracy() != 0.5F
                || stats.topSize() != PartSize.SIZE_10 || stats.bottomSize() != PartSize.SIZE_10
                || stats.health() != 45F) {
            helper.fail("Assembled stats changed: " + stats); return;
        }
        if (!(ItemCustomMissile.getStruct(missile).fins instanceof ItemCustomMissilePart)) {
            helper.fail("getStruct lost the fin part"); return;
        }
        for (int slot = 0; slot <= 4; slot++) {
            if (!entity.getItem(slot).isEmpty()) { helper.fail("Slot " + slot + " was not consumed"); return; }
        }

        // No fin set: stabilityState -1 is allowed and no stability key is written.
        entity.clearContent();
        entity.setItem(0, stack("mp_c_2"));
        entity.setItem(1, stack("mp_warhead_15_nuclear"));
        entity.setItem(2, stack("mp_fuselage_15_solid"));
        entity.setItem(4, stack("mp_thruster_15_solid"));
        if (entity.stabilityState() != -1 || !entity.canBuild()) { helper.fail("A finless valid set is not buildable"); return; }
        entity.construct();
        ItemStack finless = entity.getItem(5);
        if (!(finless.getItem() instanceof ItemCustomMissile) || finless.getTag().contains("stability")) {
            helper.fail("The finless missile wrote a stability key"); return;
        }
        ItemCustomMissile.Stats finlessStats = ItemCustomMissile.stats(finless);
        if (finlessStats == null || finlessStats.finInaccuracy() != 1F || finlessStats.health() != 95F
                || finlessStats.strength() != 125F || finlessStats.fuelAmount() != 15_000F) {
            helper.fail("Finless assembled stats changed: " + finlessStats); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void invalidCombinationsAreRejected(GameTestHelper helper) {
        MissileAssemblyEntity entity = place(helper);
        if (entity == null) { helper.fail("No block entity"); return; }
        setValidParts(entity);

        entity.setItem(MissileAssemblyEntity.SLOT_OUTPUT, new ItemStack(Items.DIRT));
        if (entity.canBuild()) { helper.fail("An occupied output slot was accepted"); return; }
        entity.construct();
        if (!entity.getItem(5).is(Items.DIRT) || entity.getItem(0).isEmpty()) { helper.fail("construct() ran on an occupied output"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_OUTPUT, ItemStack.EMPTY);

        entity.setItem(MissileAssemblyEntity.SLOT_CHIP, stack("mp_warhead_10_he"));
        if (entity.chipState() != 0 || entity.canBuild()) { helper.fail("A warhead in the chip slot was accepted"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_CHIP, stack("mp_c_1"));

        entity.setItem(MissileAssemblyEntity.SLOT_WARHEAD, stack("mp_thruster_10_kerosene"));
        if (entity.warheadState() != 0 || entity.canBuild()) { helper.fail("A thruster in the warhead slot was accepted"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_WARHEAD, stack("mp_warhead_10_he"));

        entity.setItem(MissileAssemblyEntity.SLOT_FUSELAGE, stack("mp_warhead_10_he"));
        if (entity.fuselageState() != 0 || entity.canBuild()) { helper.fail("A warhead in the fuselage slot was accepted"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_FUSELAGE, stack("mp_fuselage_10_kerosene"));

        entity.setItem(MissileAssemblyEntity.SLOT_THRUSTER, stack("mp_thruster_10_solid"));
        if (entity.thrusterState() != 0 || entity.canBuild()) { helper.fail("Mismatched thruster fuel was accepted"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_THRUSTER, stack("mp_thruster_15_kerosene"));
        if (entity.thrusterState() != 0 || entity.canBuild()) { helper.fail("Mismatched thruster size was accepted"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_THRUSTER, stack("mp_thruster_10_kerosene"));

        entity.setItem(MissileAssemblyEntity.SLOT_WARHEAD, stack("mp_warhead_15_he"));
        if (entity.warheadState() != 0 || entity.canBuild()) { helper.fail("Mismatched warhead size was accepted"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_WARHEAD, stack("mp_warhead_10_nuclear_large"));
        if (entity.warheadState() != 0 || entity.canBuild()) { helper.fail("A 2.5 t warhead passed a 1.5 t thruster"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_WARHEAD, stack("mp_warhead_10_he"));

        entity.setItem(MissileAssemblyEntity.SLOT_FINS, stack("mp_stability_15_flat"));
        if (entity.stabilityState() != 0 || entity.canBuild()) { helper.fail("Mismatched fin size was accepted"); return; }
        entity.setItem(MissileAssemblyEntity.SLOT_FINS, ItemStack.EMPTY);
        if (entity.stabilityState() != -1 || !entity.canBuild()) { helper.fail("No-fin set was rejected after repair"); return; }

        entity.setItem(MissileAssemblyEntity.SLOT_FINS, stack("mp_stability_10_flat"));
        entity.setItem(MissileAssemblyEntity.SLOT_CHIP, ItemStack.EMPTY);
        if (entity.canBuild()) { helper.fail("An empty chip slot was accepted"); return; }
        entity.construct();
        if (!entity.getItem(5).isEmpty()) { helper.fail("construct() ignored the invalid gate"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuAndNbtRoundTripKeepTheOriginalLayout(GameTestHelper helper) {
        MissileAssemblyEntity entity = place(helper);
        if (entity == null) { helper.fail("No block entity"); return; }
        setValidParts(entity);
        entity.setCustomName("Assembly Test");

        Player player = helper.makeMockPlayer();
        MissileAssemblyMenu menu = new MissileAssemblyMenu(0, player.getInventory(), entity);
        if (menu.slots.size() != 42) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 42"); return; }
        int[][] expected = {{8, 36}, {26, 36}, {44, 36}, {62, 36}, {80, 36}, {152, 36},
                {8, 140}, {8, 158}, {8, 176}, {8, 198}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 15, 24, 33};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at the wrong position"); return;
            }
        }
        if (menu.getSlot(5).mayPlace(new ItemStack(Items.DIRT))) { helper.fail("The output slot is not take-only"); return; }
        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) { helper.fail("The original GUI part slots stopped accepting plain items"); return; }
        if (!menu.canBuild() || menu.chipState() != 1 || menu.warheadState() != 1 || menu.fuselageState() != 1
                || menu.stabilityState() != 1 || menu.thrusterState() != 1) {
            helper.fail("The menu does not see the server-side states"); return;
        }
        if (new MissileAssemblyMenu(0, player.getInventory()).slots.size() != 42) {
            helper.fail("The client menu constructor has the wrong slot count"); return;
        }

        CompoundTag tag = entity.saveWithoutMetadata();
        if (!tag.contains("items", Tag.TAG_LIST) || !"Assembly Test".equals(tag.getString("name"))) {
            helper.fail("The original items/name NBT envelope is missing"); return;
        }
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        if (list.size() != 5) { helper.fail("Expected five stored stacks, got " + list.size()); return; }
        for (int i = 0; i < list.size(); i++) {
            if (!list.getCompound(i).contains("slot", Tag.TAG_BYTE)) { helper.fail("A stored stack has no byte slot tag"); return; }
        }

        MissileAssemblyEntity loaded = new MissileAssemblyEntity(entity.getBlockPos(), entity.getBlockState());
        loaded.load(tag);
        if (!"Assembly Test".equals(loaded.getCustomName().getString())) { helper.fail("The custom name did not round-trip"); return; }
        if (!loaded.canBuild()) { helper.fail("The loaded entity is no longer buildable"); return; }
        for (int slot = 0; slot < MissileAssemblyEntity.SLOT_COUNT; slot++) {
            if (!ItemStack.matches(entity.getItem(slot), loaded.getItem(slot))) {
                helper.fail("Slot " + slot + " did not round-trip through NBT"); return;
            }
        }

        entity.construct();
        ItemStack output = entity.getItem(5);
        if (output.isEmpty()) { helper.fail("The assembled output vanished"); return; }
        MissileAssemblyMenu outputMenu = new MissileAssemblyMenu(0, player.getInventory(), entity);
        ItemStack moved = outputMenu.quickMoveStack(player, 5);
        if (moved.isEmpty() || !entity.getItem(5).isEmpty()) { helper.fail("Shift-click did not move the assembled missile"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockKeepsOriginalFacingAndDropsContents(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(POS);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            if (!placeBlock(player, pos).consumesAction()) { helper.fail("Placement failed for " + facing); return; }
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(MissileAssemblyRegistration.ASSEMBLY.get()) || state.getValue(MissileAssemblyBlock.FACING) != facing) {
                helper.fail("Facing is wrong for " + facing); return;
            }
        }

        MissileAssemblyEntity entity = (MissileAssemblyEntity) helper.getLevel().getBlockEntity(pos);
        if (entity == null) { helper.fail("No block entity after placement"); return; }
        entity.setItem(0, stack("mp_c_1"));
        helper.getLevel().destroyBlock(pos, true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4));
        int parts = drops.stream().filter(drop -> drop.getItem().is(MissileParts.item("mp_c_1"))).mapToInt(drop -> drop.getItem().getCount()).sum();
        if (parts != 1) { helper.fail("Breaking the block did not drop its stored part, found " + parts); return; }
        drops.forEach(ItemEntity::discard);
        helper.succeed();
    }

    private static MissileAssemblyEntity place(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(POS);
        helper.getLevel().setBlockAndUpdate(pos, MissileAssemblyRegistration.ASSEMBLY.get().defaultBlockState());
        return helper.getLevel().getBlockEntity(pos) instanceof MissileAssemblyEntity entity ? entity : null;
    }

    private static void setValidParts(MissileAssemblyEntity entity) {
        entity.clearContent();
        entity.setItem(MissileAssemblyEntity.SLOT_CHIP, stack("mp_c_1"));
        entity.setItem(MissileAssemblyEntity.SLOT_WARHEAD, stack("mp_warhead_10_he"));
        entity.setItem(MissileAssemblyEntity.SLOT_FUSELAGE, stack("mp_fuselage_10_kerosene"));
        entity.setItem(MissileAssemblyEntity.SLOT_FINS, stack("mp_stability_10_flat"));
        entity.setItem(MissileAssemblyEntity.SLOT_THRUSTER, stack("mp_thruster_10_kerosene"));
    }

    private static ItemStack stack(String id) {
        return new ItemStack(MissileParts.item(id));
    }

    private static boolean equal(Object left, Object right) {
        if (left instanceof Float a && right instanceof Float b) return Math.abs(a - b) <= EPSILON;
        return left == null ? right == null : left.equals(right);
    }

    private static InteractionResult placeBlock(Player player, BlockPos pos) {
        BlockItem item = (BlockItem) MissileAssemblyRegistration.ASSEMBLY_ITEM.get();
        return item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static float yawFor(Direction facing) {
        return switch (facing) {
            case NORTH -> 0F;
            case EAST -> 90F;
            case SOUTH -> 180F;
            case WEST -> 270F;
            default -> 0F;
        };
    }
}
