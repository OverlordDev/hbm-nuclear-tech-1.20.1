package com.hbm.port.armor;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.multi.BombMultiRegistration;
import com.hbm.port.block.bomb.multi.ChlorineMistEntity;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.entity.glyphid.GlyphidDamage;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.entity.mob.MobRegistration;
import com.hbm.port.explosion.BlockAllocatorGlyphidDig;
import com.hbm.port.explosion.BlockAllocatorStandard;
import com.hbm.port.explosion.BlockProcessorStandard;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.EntityProcessorStandard;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.item.med.MedRegistration;
import com.hbm.port.machine.keyforgemisc.KeyForgeMiscRegistration;
import com.hbm.port.machine.keyforgemisc.MicrowaveEntity;
import com.hbm.port.machine.rbmk.RbmkPanelRegistration;
import com.hbm.port.machine.rbmk.RbmkTerminalEntity;
import com.hbm.port.machine.satellite.SatellitePrecisionLaser;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.ArmorRegistration;
import com.hbm.port.material.armor.ArmorSetRegistration;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.material.armor.mask.MaskProtection;
import com.hbm.port.material.armor.mask.MaskRegistration;
import com.hbm.port.material.hazmat.HazmatRegistration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Game tests for the combat1 slice: ExplosionVNT, DamageResistanceHandler, ArmorUtil, ArmorModHandler. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CombatGameTests {

    @GameTest(template = "empty", batch = "combat1")
    public static void vntDamageCurvesMatchOriginal(GameTestHelper helper) {
        EntityProcessorStandard standard = new EntityProcessorStandard();
        // (int)((kb^2 + kb) / 2 * 8 * size + 1) with the doubled size, kb=1,size=10 -> 81.
        if (standard.calculateDamage(0D, 1D, 1D, 10F) != 81F
                || standard.calculateDamage(0.5D, 1D, 0.5D, 10F) != 31F
                || standard.calculateDamage(1D, 0D, 0D, 10F) != 1F) {
            helper.fail("Standard VNT entity damage formula changed");
            return;
        }
        EntityProcessorCrossSmooth smooth = new EntityProcessorCrossSmooth(1, 1000F);
        if (smooth.calculateDamage(0.25D, 1D, 0.75D, 10F) != 750F
                || smooth.calculateDamage(0.25D, 0.125D, 0.75D, 10F) != 750F
                || smooth.calculateDamage(0.25D, 0.12D, 0.75D, 10F) != 0F
                || smooth.calculateDamage(1D, 1D, 0D, 10F) != 0F) {
            helper.fail("Cross-smooth VNT damage formula or 0.125 density cut-off changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void vntBlockDamageResistanceAndDrops(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos obsidian = helper.absolutePos(new BlockPos(4, 2, 2));
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.COBBLESTONE);
        helper.setBlock(new BlockPos(4, 2, 2), Blocks.OBSIDIAN);
        ExplosionVNT vnt = new ExplosionVNT(level, center.getX() + 0.5D, center.getY() + 0.5D,
                center.getZ() + 0.5D, 3F);
        vnt.setBlockAllocator(new BlockAllocatorStandard());
        vnt.setBlockProcessor(new BlockProcessorStandard().setAllDrop());
        vnt.explode();

        if (!level.getBlockState(center).isAir()) {
            helper.fail("VNT standard allocator did not destroy the center cobblestone");
            return;
        }
        if (!level.getBlockState(obsidian).is(Blocks.OBSIDIAN)) {
            helper.fail("VNT destroyed obsidian two blocks from a size-3 blast");
            return;
        }
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(center).inflate(3D));
        boolean cobbleDropped = drops.stream().anyMatch(drop -> drop.getItem().is(Items.COBBLESTONE));
        drops.forEach(Entity::discard);
        if (!cobbleDropped) {
            helper.fail("setAllDrop did not drop the destroyed cobblestone");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void glyphidDigAllocatorStopsAtSpawnerAndToughBlocks(GameTestHelper helper) {
        Level level = helper.getLevel();
        EntityGlyphid grunt = helper.spawn(GlyphidRegistration.GLYPHID.get(), new BlockPos(0, 2, 0));
        BlockPos center = helper.absolutePos(new BlockPos(2, 2, 2));
        Block spawner = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "glyphid_spawner"));
        if (spawner == null || spawner == Blocks.AIR) {
            helper.fail("glyphid_spawner block missing for the dig test");
            return;
        }
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.DIRT);
        helper.setBlock(new BlockPos(3, 2, 2), spawner);
        helper.setBlock(new BlockPos(2, 2, 3), Blocks.OBSIDIAN);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        // The exact digExplosion wiring: allocator capped at the grunt's blastResToDig (100).
        ExplosionVNT vnt = new ExplosionVNT(level, center.getX() + 0.5D, center.getY() + 0.5D,
                center.getZ() + 0.5D, 2, grunt);
        vnt.setBlockAllocator(new BlockAllocatorGlyphidDig(100D));
        vnt.setBlockProcessor(new BlockProcessorStandard().setNoDrop());
        vnt.setEntityProcessor(null);
        vnt.setPlayerProcessor(null);
        vnt.explode();

        if (!level.getBlockState(center).isAir()) {
            helper.fail("Glyphid dig allocator did not remove the dirt at the center");
            return;
        }
        if (!level.getBlockState(helper.absolutePos(new BlockPos(3, 2, 2))).is(spawner)) {
            helper.fail("Glyphid dig allocator destroyed the spawner block it must stop at");
            return;
        }
        if (!level.getBlockState(helper.absolutePos(new BlockPos(2, 2, 3))).is(Blocks.OBSIDIAN)) {
            helper.fail("Glyphid dig allocator removed obsidian above its resistance cap");
            return;
        }
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(3D));
        drops.forEach(Entity::discard);
        if (!drops.isEmpty()) {
            helper.fail("Glyphid dig explosion dropped items despite setNoDrop");
            return;
        }
        grunt.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void microwaveExplosionCallSite(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos machinePos = helper.absolutePos(new BlockPos(2, 2, 2));
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        helper.setBlock(new BlockPos(2, 2, 2), KeyForgeMiscRegistration.MACHINE_MICROWAVE.get());
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(4, 2, 2));
        if (!(level.getBlockEntity(machinePos) instanceof MicrowaveEntity microwave)) {
            helper.fail("Microwave block entity missing at the test position");
            return;
        }
        microwave.setItem(0, new ItemStack(Items.BEEF));
        microwave.setPower(MicrowaveEntity.MAX_POWER);
        microwave.speed = MicrowaveEntity.MAX_SPEED;
        microwave.tick();

        if (!level.getBlockState(machinePos).isAir()) {
            helper.fail("Speed-5 microwave did not destroy itself");
            return;
        }
        if (cow.getHealth() >= cow.getMaxHealth()) {
            helper.fail("Microwave VNT cross-smooth blast did not damage the cow");
            return;
        }
        if (!level.getBlockState(helper.absolutePos(new BlockPos(2, 1, 2))).is(Blocks.STONE)) {
            helper.fail("Microwave explosion destroyed blocks; the original has no block allocator");
            return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void precisionLaserCallSite(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(3, 2, 3));
        SatellitePrecisionLaser laser = new SatellitePrecisionLaser();
        laser.lastShot = level.getGameTime() - SatellitePrecisionLaser.CHARGE_TIME - 1L;
        laser.deathBlast(level, cow.getX(), cow.getY(), cow.getZ());
        if (laser.lastShot != level.getGameTime()) {
            helper.fail("Precision laser did not record its shot time");
            return;
        }
        if (!cow.isDeadOrDying()) {
            helper.fail("Precision laser 1000-damage VNT blast did not kill the cow (health "
                    + cow.getHealth() + ")");
            return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void signalsSelfDestructCallSite(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos terminalPos = helper.absolutePos(new BlockPos(2, 2, 2));
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        helper.setBlock(new BlockPos(2, 2, 2), RbmkPanelRegistration.RBMK_TERMINAL.get());
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(3, 2, 3));
        if (!(level.getBlockEntity(terminalPos) instanceof RbmkTerminalEntity terminal)) {
            helper.fail("RBMK terminal block entity missing at the test position");
            return;
        }
        terminal.eval("selfdestruct");
        if (!level.getBlockState(terminalPos).isAir()) {
            helper.fail("selfdestruct did not remove the terminal block");
            return;
        }
        if (cow.getHealth() >= cow.getMaxHealth()) {
            helper.fail("selfdestruct VNT blast did not damage the cow");
            return;
        }
        if (!level.getBlockState(helper.absolutePos(new BlockPos(2, 1, 2))).is(Blocks.STONE)) {
            helper.fail("selfdestruct destroyed the floor; the original has no block allocator");
            return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void damageResistanceEstradiolAndAsbestos(GameTestHelper helper) {
        Level level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(0, 2, 0));
        // Estradiol bonus: diesel chest alone has no set stats; reinforced chest + estradiol
        // gives DT 5 / DR 0.05 on physical damage: (20 - 5) * 0.95 = 14.25.
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ArmorSetRegistration.item("dieselsuit_plate")));
        float without = DamageResistanceHandler.calculateDamage(player,
                level.damageSources().mobAttack(zombie), 20F, 0F, 0F);
        player.addEffect(new MobEffectInstance(MedRegistration.ESTRADIOL_EFFECT.get(), 10000, 0));
        float with = DamageResistanceHandler.calculateDamage(player,
                level.damageSources().mobAttack(zombie), 20F, 0F, 0F);
        if (Math.abs(without - 20F) > 1.0E-4F || Math.abs(with - 14.25F) > 1.0E-4F) {
            helper.fail("Estradiol bonus wrong: without=" + without + " with=" + with);
            return;
        }
        // Pierce DT 3 / DR 0.5 on the estradiol numbers: dt 5-3=2, dr 0.05*0.5=0.025 -> 18*0.975.
        float pierced = DamageResistanceHandler.calculateDamage(player,
                level.damageSources().mobAttack(zombie), 20F, 3F, 0.5F);
        if (Math.abs(pierced - 17.55F) > 1.0E-4F) {
            helper.fail("DT/DR piercing arithmetic wrong: " + pierced);
            return;
        }
        player.removeEffect(MedRegistration.ESTRADIOL_EFFECT.get());
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);

        // Asbestos set: FIRE DT 10 / DR 0.9 -> (20 - 10) * 0.1 = 1.0; physical stays 20.
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MaskRegistration.item("asbestos_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(CombatRegistration.item("asbestos_plate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(CombatRegistration.item("asbestos_legs")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(CombatRegistration.item("asbestos_boots")));
        float fire = DamageResistanceHandler.calculateDamage(player,
                level.damageSources().inFire(), 20F, 0F, 0F);
        float phys = DamageResistanceHandler.calculateDamage(player,
                level.damageSources().mobAttack(zombie), 20F, 0F, 0F);
        if (Math.abs(fire - 1.0F) > 1.0E-4F || Math.abs(phys - 20F) > 1.0E-4F) {
            helper.fail("Asbestos FIRE resistance wrong: fire=" + fire + " phys=" + phys);
            return;
        }
        if (!ArmorUtil.checkForAsbestos(player)) {
            helper.fail("Full asbestos set not detected");
            return;
        }
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        if (ArmorUtil.checkForAsbestos(player)) {
            helper.fail("Partial asbestos set still detected as full set");
            return;
        }
        float firePartial = DamageResistanceHandler.calculateDamage(player,
                level.damageSources().inFire(), 20F, 0F, 0F);
        if (Math.abs(firePartial - 20F) > 1.0E-4F) {
            helper.fail("Partial asbestos set still applied FIRE resistance: " + firePartial);
            return;
        }
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void glyphidAcidModifierUsesProviderDTDR(GameTestHelper helper) {
        Level level = helper.getLevel();
        EntityGlyphid grunt = helper.spawn(GlyphidRegistration.GLYPHID.get(), new BlockPos(1, 2, 1));
        // Grunt provider defaults (threshold 1, resistance 0.1): acid takes (10 - 1) * 0.9 = 8.1,
        // applied once through the handler's provider branch.
        float acidDamage = DamageResistanceHandler.calculateDamage(grunt,
                GlyphidDamage.acid(level), 10F, 0F, 0F);
        float[] dtdr = grunt.getCurrentDTDR(GlyphidDamage.acid(level), 10F, 0F, 0F);
        if (Math.abs(acidDamage - 8.1F) > 1.0E-4F || Math.abs(dtdr[0] - 1F) > 1.0E-4F
                || Math.abs(dtdr[1] - 0.1F) > 1.0E-4F) {
            helper.fail("Glyphid acid DT/DR wrong: damage=" + acidDamage
                    + " dt=" + dtdr[0] + " dr=" + dtdr[1]);
            return;
        }
        grunt.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void armorUtilCrabFaradayAndBombmultiToxin(GameTestHelper helper) {
        Level level = helper.getLevel();
        var taintCrab = helper.spawn(MobRegistration.TAINT_CRAB.get(), new BlockPos(0, 2, 0));
        var teslaCrab = helper.spawn(MobRegistration.TESLA_CRAB.get(), new BlockPos(1, 2, 0));
        var cyberCrab = helper.spawn(MobRegistration.CYBER_CRAB.get(), new BlockPos(2, 2, 0));
        if (ArmorUtil.crabAction(taintCrab) != ArmorUtil.CrabAction.TAINT
                || ArmorUtil.crabAction(taintCrab).heal() != 15F
                || ArmorUtil.crabAction(taintCrab).targetOffsetY() != 1.25D
                || ArmorUtil.crabAction(teslaCrab) != ArmorUtil.CrabAction.TESLA
                || ArmorUtil.crabAction(teslaCrab).heal() != 10F
                || ArmorUtil.crabAction(cyberCrab) != ArmorUtil.CrabAction.CYBER
                || ArmorUtil.crabAction(cyberCrab).heal() != 0F) {
            helper.fail("Crab actions do not match the original Tesla coil table");
            return;
        }
        taintCrab.discard();
        teslaCrab.discard();
        cyberCrab.discard();

        Player player = helper.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        if (ArmorUtil.checkForFaraday(player)) {
            helper.fail("Leather boots should break the Faraday set");
            return;
        }
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        boots.getOrCreateTag().putFloat("hfr_cladding", 1F);
        if (!ArmorUtil.checkForFaraday(player)) {
            helper.fail("Positive hfr_cladding should complete the Faraday set");
            return;
        }
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        if (!ArmorUtil.checkForFaraday(player)) {
            helper.fail("Full iron armor should be a Faraday set");
            return;
        }

        // Bomb-multi chlorine scan: protected wearer spends a filter point instead of toxin damage.
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(3, 2, 3));
        ItemStack mask = new ItemStack(HazmatRegistration.item("gas_mask"));
        GasMaskFilters.install(mask, new ItemStack(MaskRegistration.item("gas_mask_filter_combo")));
        villager.setItemSlot(EquipmentSlot.HEAD, mask);
        if (!ArmorUtil.isProtectedFromToxin(villager, HazardClass.GAS_LUNG)) {
            helper.fail("Gas mask + combo filter should protect from chlorine toxin");
            return;
        }
        ItemStack worn = villager.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack filter = GasMaskFilters.get(worn);
        if (filter == null || filter.getDamageValue() != 1) {
            helper.fail("Toxin protection did not spend exactly one filter point");
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(4, 2, 4));
        if (ArmorUtil.isProtectedFromToxin(cow, HazardClass.GAS_LUNG)) {
            helper.fail("Unmasked cow must not be toxin-protected");
            return;
        }
        ChlorineMistEntity mist = new ChlorineMistEntity(BombMultiRegistration.CHLORINE_MIST.get(), level);
        BlockPos mistPos = helper.absolutePos(new BlockPos(2, 3, 2));
        mist.moveTo(mistPos.getX() + 0.5D, mistPos.getY(), mistPos.getZ() + 0.5D, 0F, 0F);
        mist.setArea(15F, 7.5F);
        AABB area = mist.affectedArea();
        if (Math.abs(area.minX - (mist.getX() - 15D)) > 1.0E-4D
                || Math.abs(area.maxX - mist.getX()) > 1.0E-4D
                || Math.abs(area.maxY - (mist.getY() + 7.5D)) > 1.0E-4D) {
            helper.fail("Chlorine mist scan box changed: " + area);
            return;
        }
        villager.discard();
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void armorModHandlerAttachmentRecursion(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(ArmorRegistration.item("steel_helmet"));
        ItemStack plate = new ItemStack(ArmorRegistration.item("steel_plate"));
        ItemStack attachment = new ItemStack(CombatRegistration.item("attachment_mask"));
        GasMaskFilters.install(attachment, new ItemStack(MaskRegistration.item("gas_mask_filter_combo")));
        if (!ArmorModHandler.isApplicable(helmet, attachment)) {
            helper.fail("Attachment mask should apply to a helmet");
            return;
        }
        if (ArmorModHandler.isApplicable(plate, attachment)) {
            helper.fail("Attachment mask must not apply to a chestplate");
            return;
        }
        ArmorModHandler.applyMod(helmet, attachment);
        if (!ArmorModHandler.hasMods(helmet)) {
            helper.fail("Applied helmet attachment was not stored");
            return;
        }
        ItemStack[] mods = ArmorModHandler.pryMods(helmet);
        ItemStack pried = mods[ArmorModHandler.helmet_only];
        if (pried == null || !pried.is(CombatRegistration.item("attachment_mask"))
                || GasMaskFilters.get(pried) == null) {
            helper.fail("Pried attachment lost its fitted filter");
            return;
        }
        var protection = MaskProtection.getProtection(helmet);
        if (!protection.contains(HazardClass.GAS_LUNG) || !protection.contains(HazardClass.SAND)
                || protection.contains(HazardClass.GAS_BLISTERING)) {
            helper.fail("Attachment recursion protection wrong: " + protection);
            return;
        }
        // Mono attachment: lung protection is blacklisted even with the combo filter.
        ItemStack monoHelmet = new ItemStack(ArmorRegistration.item("steel_helmet"));
        ItemStack mono = new ItemStack(CombatRegistration.item("attachment_mask_mono"));
        GasMaskFilters.install(mono, new ItemStack(MaskRegistration.item("gas_mask_filter_combo")));
        ArmorModHandler.applyMod(monoHelmet, mono);
        var monoProtection = MaskProtection.getProtection(monoHelmet);
        if (monoProtection.contains(HazardClass.GAS_LUNG)
                || !monoProtection.contains(HazardClass.GAS_MONOXIDE)) {
            helper.fail("Mono attachment blacklist wrong: " + monoProtection);
            return;
        }
        // Iron cladding on the plate, then removal of both mods.
        ItemStack cladding = new ItemStack(CombatRegistration.item("cladding_iron"));
        if (!ArmorModHandler.isApplicable(plate, cladding)) {
            helper.fail("Iron cladding should apply to every piece");
            return;
        }
        ArmorModHandler.applyMod(plate, cladding);
        if (ArmorModHandler.pryMod(plate, ArmorModHandler.cladding) == null) {
            helper.fail("Iron cladding was not stored on the plate");
            return;
        }
        if (ArmorModHandler.pryMods(plate)[ArmorModHandler.cladding].getItem() != CombatRegistration.item("cladding_iron")) {
            helper.fail("Cladding slot mismatch");
            return;
        }
        ArmorModHandler.removeMod(plate, ArmorModHandler.cladding);
        if (ArmorModHandler.hasMods(plate)) {
            helper.fail("Removing the last mod should clear the mod compound");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void asbestosItemsStatsAssetsAndDigammaCladding(GameTestHelper helper) {
        if (!checkAsbestosPiece(helper, "asbestos_plate", 320, 4, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE)) return;
        if (!checkAsbestosPiece(helper, "asbestos_legs", 300, 3, net.minecraft.world.item.ArmorItem.Type.LEGGINGS)) return;
        if (!checkAsbestosPiece(helper, "asbestos_boots", 260, 1, net.minecraft.world.item.ArmorItem.Type.BOOTS)) return;

        Path root = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
        for (String name : new String[] {"asbestos_plate", "asbestos_legs", "asbestos_boots",
                "attachment_mask", "attachment_mask_mono", "cladding_iron"}) {
            Path original = root.resolve("../src/main/resources/assets/hbm/textures/items/" + name + ".png");
            try (var in = CombatGameTests.class.getResourceAsStream("/assets/hbm/textures/item/" + name + ".png")) {
                if (in == null || !Files.exists(original)
                        || !java.util.Arrays.equals(Files.readAllBytes(original), in.readAllBytes())) {
                    helper.fail("Texture for " + name + " is missing or not byte-identical to the original");
                    return;
                }
            } catch (java.io.IOException ignored) {
                helper.fail("Texture check failed for " + name);
                return;
            }
            if (BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name)) == null
                    || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name)) == Items.AIR) {
                helper.fail("Item " + name + " not registered");
                return;
            }
        }
        Path armorOriginal = root.resolve("../src/main/resources/assets/hbm/textures/armor/asbestos_2.png");
        try (var in = CombatGameTests.class.getResourceAsStream("/assets/hbm/textures/armor/asbestos_2.png")) {
            if (in == null || !java.util.Arrays.equals(Files.readAllBytes(armorOriginal), in.readAllBytes())) {
                helper.fail("asbestos_2 armor layer is not byte-identical to the original");
                return;
            }
        } catch (java.io.IOException ignored) {
            helper.fail("asbestos_2 armor layer check failed");
            return;
        }
        for (String code : new String[] {"de_de", "en_us", "fr_fr", "it_it", "ja_jp",
                "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"}) {
            Path fragment = root.resolve("merge/combat1/lang_" + code + ".json");
            if (!Files.isRegularFile(fragment)) {
                helper.fail("Missing combat1 lang fragment " + fragment);
                return;
            }
        }

        // checkForDigamma2 through ArmorUtil: robe piece with a non-cladding mod is rejected.
        // The original also requires max health below 3 (digamma-reduced), set up here.
        Player player = helper.makeMockPlayer();
        player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .setBaseValue(2D);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ArmorSetRegistration.item("robes_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ArmorSetRegistration.item("robes_plate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ArmorSetRegistration.item("robes_legs")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ArmorSetRegistration.item("robes_boots")));
        var stability = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("hbm", "stability"));
        if (stability != null) player.addEffect(new MobEffectInstance(stability, 10000, 0));
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ArmorModHandler.applyMod(chest, new ItemStack(CombatRegistration.item("attachment_mask")));
        if (ArmorUtil.checkForDigamma2(player)) {
            helper.fail("Robe piece with a non-cladding mod should fail checkForDigamma2");
            return;
        }
        ArmorModHandler.removeMod(chest, ArmorModHandler.helmet_only);
        ArmorModHandler.applyMod(chest, new ItemStack(CombatRegistration.item("cladding_iron")));
        if (!ArmorUtil.checkForDigamma2(player)) {
            helper.fail("Robes + stability + iron cladding should pass checkForDigamma2");
            return;
        }
        helper.succeed();
    }

    private static boolean checkAsbestosPiece(GameTestHelper helper, String name, int durability, int defense,
            net.minecraft.world.item.ArmorItem.Type type) {
        var item = CombatRegistration.item(name);
        if (!(item instanceof HbmArmorItem armor) || armor.getType() != type
                || armor.getMaxDamage() != durability || armor.getDefense() != defense
                || !armor.getMaterial().getName().equals("hbm_asbestos")
                || armor.getMaterial() != MaskRegistration.ASBESTOS) {
            helper.fail(name + " has wrong original asbestos stats");
            return false;
        }
        return true;
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void damageResistanceDefaultsAndTooltip(GameTestHelper helper) {
        DamageResistanceHandler.initDefaults();
        // Laser exact entry of the fau set relies on the new hbm:laser type resolving.
        if (!helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .containsKey(new ResourceLocation("hbm", "laser"))) {
            helper.fail("hbm:laser damage type missing");
            return;
        }
        List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
        DamageResistanceHandler.addInfo(new ItemStack(CombatRegistration.item("asbestos_plate")), lines);
        boolean sawFire = lines.stream().anyMatch(line -> {
            String shown = line.getString();
            String raw = line.toString();
            return (shown.toUpperCase(java.util.Locale.ROOT).contains("FIRE")
                    || raw.contains("damage.category.FIRE")) && shown.contains("10.0/90%");
        });
        if (!sawFire) {
            helper.fail("Asbestos plate tooltip lacks the set FIRE resistance: " + lines);
            return;
        }
        if (DamageResistanceHandler.typeToCategory(helper.getLevel().damageSources().explosion(null, null))
                .equals(DamageResistanceHandler.CATEGORY_EXPLOSION) == false) {
            helper.fail("Explosion category mapping wrong");
            return;
        }
        if (DamageResistanceHandler.typeToCategory(helper.getLevel().damageSources().inFire())
                .equals(DamageResistanceHandler.CATEGORY_FIRE) == false) {
            helper.fail("Fire category mapping wrong");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat1")
    public static void stillBlockedPiecesStayAbsent(GameTestHelper helper) {
        // combat2 update: jackt/jackt2 are now registered (CombatRegistration); the shimmer
        // fiend weapons remain absent, so checkForFiend still fails closed (see combat2 tests).
        if (ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "jackt")) == Items.AIR
                || ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "jackt")) == null
                || ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "jackt2")) == Items.AIR
                || ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "jackt2")) == null) {
            helper.fail("jackt/jackt2 should be registered since combat2");
            return;
        }
        if (BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "volcanic_lava_block")) == null
                || BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "volcanic_lava_block")) == Blocks.AIR) {
            helper.fail("volcanic_lava_block should be registered (nuclear debris mutator uses it)");
            return;
        }
        if (BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "balefire")) == null
                || BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "balefire")) == Blocks.AIR) {
            helper.fail("balefire block should be registered (BlockMutatorBalefire uses it)");
            return;
        }
        helper.succeed();
    }
}
