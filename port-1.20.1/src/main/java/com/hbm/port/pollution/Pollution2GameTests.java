package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.diesel.DieselEntity;
import com.hbm.port.machine.diesel.DieselRegistration;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.oil.RefineryEntity;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.utilmachines.ChimneyBrickEntity;
import com.hbm.port.machine.utilmachines.ChimneyIndustrialEntity;
import com.hbm.port.machine.utilmachines.UtilMachineBlock;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import com.hbm.port.machine.workshop.RotaryFurnaceEntity;
import com.hbm.port.machine.workshop.WorkshopRegistration;
import com.hbm.port.material.armor.mask.GasMask;
import com.hbm.port.material.hazmat.HazmatRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the pollution2 slice: smoke consumption by ducted smokestacks (diesel and
 * firebox senders), the rotary furnace smoke buffer, lead poisoning and its hazmat gates, the
 * block-break lead path, the soot mob-spawn buff, the soot fog math, the refinery on-fire
 * branch, the config toggles and the still-blocked overpressure trigger.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Pollution2GameTests {
    private static final float EPS = 1.0E-4F;
    private static final BlockPos BRICK_CORE = new BlockPos(6, 2, 2);
    private static final BlockPos INDUSTRIAL_CORE = new BlockPos(13, 2, 2);

    @GameTest(template = "utilmachines_layout", batch = "pollution2")
    public static void dieselSmokeReachesBrickChimneyThroughDuct(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PollutionHandler.clear(level);
        FluidNodespace.clearAll();
        ChimneyBrickEntity chimney = buildChimney(helper, BRICK_CORE, UtilMachinesRegistration.CHIMNEY_BRICK.get(), ChimneyBrickEntity.class);
        if (chimney == null) { helper.fail("The brick smokestack core was not created"); return; }

        BlockPos ductPos = new BlockPos(8, 2, 2);
        BlockPos dieselPos = new BlockPos(9, 2, 2);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(dieselPos, DieselRegistration.MACHINE_DIESEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        DieselEntity diesel = (DieselEntity) helper.getBlockEntity(dieselPos);
        if (duct == null || diesel == null) { helper.fail("Missing the smoke duct or the diesel"); return; }
        if (diesel.getSendingTanks().length != 3 || diesel.getSendingTanks()[0] != diesel.smoke
                || diesel.getSendingTanks()[1] != diesel.smoke_leaded || diesel.getSendingTanks()[2] != diesel.smoke_poison) {
            helper.fail("The diesel does not send its three smoke tanks like the original"); return;
        }
        if (!diesel.canConnect(HbmFluids.SMOKE, Direction.WEST) || !diesel.canConnect(HbmFluids.DIESEL, Direction.WEST)
                || diesel.canConnect(HbmFluids.WATER, Direction.WEST)) {
            helper.fail("The diesel port filtering changed (fuel and smoke accepted, water rejected)"); return;
        }
        duct.setFluidType(HbmFluids.SMOKE);
        diesel.smoke.setFill(50);

        diesel.tick();
        duct.tick(level);
        FluidNodespace.tick(level);
        diesel.tick();
        FluidNodespace.tick(level);
        if (diesel.smoke.getFill() != 0) {
            helper.fail("The brick stack did not consume the diesel smoke: " + diesel.smoke.getFill()); return;
        }
        // 50 mB at the brick modifier 0.25 truncates to 12 mB, i.e. 0.12 SOOT at the stack cell.
        expect(helper, "diesel smoke soot", PollutionHandler.getPollution(level, helper.absolutePos(BRICK_CORE).getX(),
                helper.absolutePos(BRICK_CORE).getY(), helper.absolutePos(BRICK_CORE).getZ(), PollutionType.SOOT), 0.12F);
        FluidNodespace.clearAll();
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "utilmachines_layout", batch = "pollution2")
    public static void fireboxSmokeReachesIndustrialStackAndCapturesSoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PollutionHandler.clear(level);
        FluidNodespace.clearAll();
        ChimneyIndustrialEntity chimney = buildChimney(helper, INDUSTRIAL_CORE,
                UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get(), ChimneyIndustrialEntity.class);
        if (chimney == null) { helper.fail("The industrial smokestack core was not created"); return; }

        BlockPos ductPos = new BlockPos(11, 2, 2);
        BlockPos fireboxPos = new BlockPos(10, 2, 2);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(fireboxPos, FireboxRegistration.FIREBOX.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(fireboxPos);
        if (duct == null || firebox == null) { helper.fail("Missing the smoke duct or the firebox"); return; }
        if (firebox.getSendingTanks().length != 3 || firebox.getSendingTanks()[0] != firebox.smoke
                || firebox.getAllTanks().length != 0) {
            helper.fail("The firebox does not send its three smoke tanks (all-tanks stays empty)"); return;
        }
        if (!firebox.canConnect(HbmFluids.SMOKE, Direction.EAST) || firebox.canConnect(HbmFluids.SMOKE, Direction.UP)
                || firebox.canConnect(HbmFluids.WATER, Direction.EAST)) {
            helper.fail("The firebox smoke port is not horizontal-only smoke"); return;
        }
        duct.setFluidType(HbmFluids.SMOKE);
        firebox.smoke.setFill(50);
        BlockPos absFirebox = helper.absolutePos(fireboxPos);

        firebox.tick(level, absFirebox, level.getBlockState(absFirebox));
        duct.tick(level);
        FluidNodespace.tick(level);
        firebox.tick(level, absFirebox, level.getBlockState(absFirebox));
        FluidNodespace.tick(level);
        if (firebox.smoke.getFill() != 0) {
            helper.fail("The industrial stack did not consume the firebox smoke: " + firebox.smoke.getFill()); return;
        }
        // 50 mB at the industrial modifier 0.1 is 5 mB, i.e. 0.05 SOOT, with ash and soot captured.
        BlockPos absCore = helper.absolutePos(INDUSTRIAL_CORE);
        expect(helper, "firebox smoke soot", PollutionHandler.getPollution(level, absCore.getX(), absCore.getY(),
                absCore.getZ(), PollutionType.SOOT), 0.05F);
        if (chimney.ashTick != 50 || chimney.sootTick != 50) {
            helper.fail("The industrial stack counters are ash=" + chimney.ashTick + " soot=" + chimney.sootTick); return;
        }
        FluidNodespace.clearAll();
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void rotaryFurnaceSmokeBufferMatchesOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, WorkshopRegistration.ROTARY_FURNACE.get().defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof RotaryFurnaceEntity furnace)) {
            helper.fail("The rotary furnace block entity was not created"); return;
        }
        PollutionHandler.clear(level);
        if (furnace.smoke.getMaxFill() != 50 || furnace.smoke.getTankType() != HbmFluids.SMOKE) {
            helper.fail("The rotary smoke tank is not the original 50 mB SMOKE buffer"); return;
        }
        if (furnace.getAllTanks().length != 4 || furnace.getAllTanks()[3] != furnace.smoke
                || furnace.getSendingTanks().length != 2 || furnace.getSendingTanks()[1] != furnace.smoke) {
            helper.fail("The rotary tanks do not end with the sending smoke tank like the original"); return;
        }
        // SOOT_PER_SECOND / 10 = 0.004 becomes ceil(0.4) = 1 mB per progressing tick.
        furnace.pollute(PollutionType.SOOT, PollutionSources.ROTARY_FURNACE_SOOT);
        furnace.pollute(PollutionType.SOOT, PollutionSources.ROTARY_FURNACE_SOOT);
        furnace.pollute(PollutionType.SOOT, PollutionSources.ROTARY_FURNACE_SOOT);
        if (furnace.smoke.getFill() != 3) {
            helper.fail("Three rotary pollute calls did not buffer 3 mB: " + furnace.smoke.getFill()); return;
        }
        furnace.smoke.setFill(50);
        furnace.pollute(PollutionType.SOOT, 1F);
        // Full 50 mB tank plus 100 mB of new smoke overflows by 100 mB, i.e. 1.0 world SOOT.
        expect(helper, "rotary smoke overflow", PollutionHandler.getPollution(level, pos.getX(), pos.getY(), pos.getZ(),
                PollutionType.SOOT), 1.0F);
        CompoundTag tag = furnace.saveWithFullMetadata();
        if (!tag.contains("smoke0")) {
            helper.fail("The rotary smoke tank does not use the original smoke0 key"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void leadPoisoningThresholdsMatchOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var player = helper.makeMockPlayer();
        BlockPos spawn = helper.absolutePos(new BlockPos(3, 3, 3));
        player.setPos(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        PollutionHandler.clear(level);
        MobEffect lead = Pollution2Registration.leadEffect();
        if (lead == null) { helper.fail("The lead effect is not registered"); return; }
        if (!BuiltInRegistries.MOB_EFFECT.getKey(lead).equals(new ResourceLocation(HbmPort.MOD_ID, "lead"))
                || !lead.getCategory().name().equals("HARMFUL") || lead.getColor() != 0x767682) {
            helper.fail("The lead effect id, category or color changed"); return;
        }
        if (!lead.isDurationEffectTick(60, 0) || !lead.isDurationEffectTick(0, 2) || lead.isDurationEffectTick(59, 0)) {
            helper.fail("The lead effect does not tick every 60 ticks of duration like the original"); return;
        }

        int x = player.getBlockX();
        int y = player.getBlockY();
        int z = player.getBlockZ();
        PollutionHandler.setPollution(level, x, y, z, PollutionType.HEAVYMETAL, 25F);
        PollutionHandler.applyEntityEffects(player);
        if (player.hasEffect(lead)) { helper.fail("Heavy metal 25 (not above 25) applied lead"); return; }

        PollutionHandler.setPollution(level, x, y, z, PollutionType.HEAVYMETAL, 26F);
        PollutionHandler.applyEntityEffects(player);
        if (!player.hasEffect(lead) || player.getEffect(lead).getAmplifier() != 0 || player.getEffect(lead).getDuration() != 100) {
            helper.fail("Heavy metal 26 did not apply lead I for 100 ticks"); return;
        }
        player.removeEffect(lead);

        PollutionHandler.setPollution(level, x, y, z, PollutionType.HEAVYMETAL, 60F);
        PollutionHandler.applyEntityEffects(player);
        if (!player.hasEffect(lead) || player.getEffect(lead).getAmplifier() != 2) {
            helper.fail("Heavy metal 60 did not apply lead III"); return;
        }
        player.removeEffect(lead);

        // The effect itself deals amplifier + 1 lead damage (absolute, armor-bypassing type).
        float before = player.getHealth();
        lead.applyEffectTick(player, 0);
        if (Math.abs(player.getHealth() - (before - 1F)) > EPS) {
            helper.fail("Lead I did not deal 1 damage: health " + before + " -> " + player.getHealth()); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void hazmatProtectionGatesPoisonAndLead(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var player = helper.makeMockPlayer();
        BlockPos spawn = helper.absolutePos(new BlockPos(3, 3, 3));
        player.setPos(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        PollutionHandler.clear(level);
        MobEffect lead = Pollution2Registration.leadEffect();
        if (lead == null) { helper.fail("The lead effect is not registered"); return; }
        int x = player.getBlockX();
        int y = player.getBlockY();
        int z = player.getBlockZ();
        PollutionHandler.setPollution(level, x, y, z, PollutionType.POISON, 30F);
        PollutionHandler.setPollution(level, x, y, z, PollutionType.HEAVYMETAL, 60F);

        PollutionHandler.applyEntityEffects(player);
        if (!player.hasEffect(net.minecraft.world.effect.MobEffects.POISON) || !player.hasEffect(lead)) {
            helper.fail("A bare player took neither poison nor lead"); return;
        }
        player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        player.removeEffect(lead);

        ItemStack gasMask = new ItemStack(HazmatRegistration.item("gas_mask"));
        ItemStack filter = new ItemStack(HazmatRegistration.item("gas_mask_filter"));
        ((GasMask) gasMask.getItem()).installFilter(gasMask, filter);
        player.setItemSlot(EquipmentSlot.HEAD, gasMask);
        PollutionHandler.applyEntityEffects(player);
        if (player.hasEffect(lead)) {
            helper.fail("A filtered gas mask did not block lead (PARTICLE_FINE)"); return;
        }
        if (!player.hasEffect(net.minecraft.world.effect.MobEffects.POISON)) {
            helper.fail("A gas mask blocked blistering poison, which its blacklist should never cover"); return;
        }
        player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);

        ItemStack hazmat = new ItemStack(HazmatRegistration.item("hazmat_helmet"));
        player.setItemSlot(EquipmentSlot.HEAD, hazmat);
        PollutionHandler.applyEntityEffects(player);
        if (!player.hasEffect(net.minecraft.world.effect.MobEffects.POISON) || !player.hasEffect(lead)) {
            helper.fail("A bare hazmat helmet (SAND only) blocked poison or lead by itself"); return;
        }
        player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        player.removeEffect(lead);

        ((GasMask) hazmat.getItem()).installFilter(hazmat, filter.copy());
        PollutionHandler.applyEntityEffects(player);
        if (player.hasEffect(net.minecraft.world.effect.MobEffects.POISON) || player.hasEffect(lead)) {
            helper.fail("A hazmat hood with a filter did not block poison and lead"); return;
        }
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void leadFromBlocksThresholdsMatchOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var player = helper.makeMockPlayer();
        BlockPos spawn = helper.absolutePos(new BlockPos(3, 3, 3));
        player.setPos(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        PollutionHandler.clear(level);
        MobEffect lead = Pollution2Registration.leadEffect();
        if (lead == null) { helper.fail("The lead effect is not registered"); return; }
        int x = spawn.getX();
        int y = spawn.getY();
        int z = spawn.getZ();
        boolean oldPollution = HbmConfig.enablePollution();
        boolean oldBlockLead = HbmConfig.enableLeadFromBlocks();
        try {
            HbmConfig.ENABLE_POLLUTION.set(true);
            HbmConfig.ENABLE_LEAD_FROM_BLOCKS.set(true);
            PollutionHandler.setPollution(level, x, y, z, PollutionType.HEAVYMETAL, 4F);
            PollutionHandler.applyLeadFromBlock(player, x, y, z);
            if (player.hasEffect(lead)) { helper.fail("Heavy metal 4 (below 5) applied block lead"); return; }

            checkBlockLead(helper, player, lead, level, x, y, z, 5F, 0);
            checkBlockLead(helper, player, lead, level, x, y, z, 10F, 1);
            checkBlockLead(helper, player, lead, level, x, y, z, 25F, 2);

            ItemStack hazmat = new ItemStack(HazmatRegistration.item("hazmat_helmet"));
            ((GasMask) hazmat.getItem()).installFilter(hazmat, new ItemStack(HazmatRegistration.item("gas_mask_filter")));
            player.setItemSlot(EquipmentSlot.HEAD, hazmat);
            PollutionHandler.applyLeadFromBlock(player, x, y, z);
            if (player.hasEffect(lead)) { helper.fail("A filtered hazmat hood did not block block lead"); return; }
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        } finally {
            HbmConfig.ENABLE_POLLUTION.set(oldPollution);
            HbmConfig.ENABLE_LEAD_FROM_BLOCKS.set(oldBlockLead);
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    private static void checkBlockLead(GameTestHelper helper, Player player, MobEffect lead, ServerLevel level,
            int x, int y, int z, float metal, int amplifier) {
        PollutionHandler.setPollution(level, x, y, z, PollutionType.HEAVYMETAL, metal);
        float readback = PollutionHandler.getPollution(level, x, y, z, PollutionType.HEAVYMETAL);
        PollutionHandler.applyLeadFromBlock(player, x, y, z);
        if (!player.hasEffect(lead) || player.getEffect(lead).getAmplifier() != amplifier
                || player.getEffect(lead).getDuration() != 100) {
            helper.fail("Heavy metal " + metal + " (read back " + readback + ") did not apply block lead amplifier "
                    + amplifier + ": has=" + player.hasEffect(lead)
                    + (player.hasEffect(lead) ? " amp=" + player.getEffect(lead).getAmplifier()
                            + " dur=" + player.getEffect(lead).getDuration() : "")); return;
        }
        player.removeEffect(lead);
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void mobSpawnBuffMatchesOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PollutionHandler.clear(level);
        int x = 600_000;
        int z = 600_000;

        LivingEntity zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) { helper.fail("No zombie could be created"); return; }
        zombie.setPos(x + 0.5D, 64D, z + 0.5D);
        double baseHealth = zombie.getAttribute(Attributes.MAX_HEALTH).getValue();
        double baseAttack = zombie.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
        zombie.setHealth(5F);
        PollutionHandler.setPollution(level, x, 64, z, PollutionType.SOOT, (float) HbmConfig.buffMobThreshold());
        PollutionHandler.decorateMob(zombie);
        if (zombie.getAttributeValue(Attributes.MAX_HEALTH) != baseHealth) {
            helper.fail("Soot exactly at the buff threshold buffed the zombie"); return;
        }

        PollutionHandler.setPollution(level, x, 64, z, PollutionType.SOOT, (float) (HbmConfig.buffMobThreshold() + 1D));
        PollutionHandler.decorateMob(zombie);
        if (Math.abs(zombie.getAttributeValue(Attributes.MAX_HEALTH) - baseHealth * 2D) > EPS
                || Math.abs(zombie.getAttributeValue(Attributes.ATTACK_DAMAGE) - baseAttack * 2.5D) > EPS) {
            helper.fail("The soot buff did not double health and multiply attack by 2.5: health "
                    + zombie.getAttributeValue(Attributes.MAX_HEALTH) + ", attack "
                    + zombie.getAttributeValue(Attributes.ATTACK_DAMAGE)); return;
        }
        if (Math.abs(zombie.getHealth() - zombie.getMaxHealth()) > EPS) {
            helper.fail("The buffed zombie was not healed to full"); return;
        }

        LivingEntity pig = EntityType.PIG.create(level);
        if (pig != null) {
            pig.setPos(x + 0.5D, 64D, z + 0.5D);
            double pigHealth = pig.getAttribute(Attributes.MAX_HEALTH).getValue();
            PollutionHandler.decorateMob(pig);
            if (pig.getAttributeValue(Attributes.MAX_HEALTH) != pigHealth) {
                helper.fail("A passive mob was buffed by soot"); return;
            }
        }
        LivingEntity glyphid = GlyphidRegistration.GLYPHID.get().create(level);
        if (glyphid instanceof EntityGlyphid typed) {
            typed.setPos(x + 0.5D, 64D, z + 0.5D);
            double glyphidHealth = typed.getAttribute(Attributes.MAX_HEALTH).getValue();
            PollutionHandler.decorateMob(typed);
            if (typed.getAttributeValue(Attributes.MAX_HEALTH) != glyphidHealth) {
                helper.fail("A glyphid was buffed by soot (glyphids are excluded)"); return;
            }
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void sootFogMathMatchesOriginal(GameTestHelper helper) {
        PollutionFog.setSynced(new float[]{65F, 0F, 0F, 0F});
        PollutionFog.setRenderSoot(10F);
        float first = PollutionFog.stepToward(20F);
        if (Math.abs(first - 10.05F) > 1.0E-5F) {
            helper.fail("The fog easing step is not 0.05: " + first); return;
        }
        float snapped = PollutionFog.stepToward(10.02F);
        if (Math.abs(snapped - 10.02F) > 1.0E-5F) {
            helper.fail("The fog easing did not snap within one step: " + snapped); return;
        }
        PollutionFog.setRenderSoot(65F);
        float excess = PollutionFog.excess();
        double threshold = HbmConfig.sootFogThreshold();
        if (Math.abs(excess - (65F - threshold)) > EPS) {
            helper.fail("The fog excess is not renderSoot minus the threshold: " + excess); return;
        }
        if (PollutionFog.active() != (excess > 0F && HbmConfig.enableSootFog())) {
            helper.fail("The fog activity gate changed"); return;
        }
        float expectedFar = (float) (192D / (1D + excess * 5D / HbmConfig.sootFogDivisor()));
        if (Math.abs(PollutionFog.fogDistance(192F, excess) - expectedFar) > EPS) {
            helper.fail("The fog distance formula changed"); return;
        }
        float interp = (float) Math.min(excess / HbmConfig.sootFogDivisor(), 1D);
        float expectedTint = 0.8F * (1F - interp) + 0.15F * interp;
        if (Math.abs(PollutionFog.tinted(0.8F, excess) - expectedTint) > EPS) {
            helper.fail("The fog tint formula changed"); return;
        }
        if (Math.abs(PollutionFog.tinted(0.8F, (float) HbmConfig.sootFogDivisor() * 10F) - 0.15F) > EPS) {
            helper.fail("The fog tint does not saturate at the 0.15 grey"); return;
        }
        PollutionFog.setSynced(new float[4]);
        PollutionFog.setRenderSoot(0F);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void refineryOnFireBurnsFuelAndPollutes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof RefineryEntity refinery)) {
            helper.fail("The refinery block entity was not created"); return;
        }
        player.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        PollutionHandler.clear(level);
        LivingEntity zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) { helper.fail("No zombie could be created"); return; }
        zombie.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        level.addFreshEntity(zombie);
        refinery.tanks[0].setFill(1000);
        refinery.tanks[1].setFill(500);
        if (refinery.getProviderSpeed(HbmFluids.HOTOIL, 0) != 1_000_000_000L) {
            helper.fail("A healthy refinery provider speed is not the original"); return;
        }
        refinery.explode();
        if (!refinery.hasExploded || !refinery.onFire || !refinery.isDamaged()
                || refinery.getProviderSpeed(HbmFluids.HOTOIL, 0) != 0L
                || refinery.getReceiverSpeed(HbmFluids.HOTOIL, 0) != 0L) {
            helper.fail("Explode did not set both flags and zero the fluid speeds"); return;
        }
        refinery.tickOnFire(true);
        refinery.tickOnFire(true);
        if (refinery.tanks[0].getFill() != 980 || refinery.tanks[1].getFill() != 480) {
            helper.fail("The burning refinery does not burn 10 mB per tank per tick: "
                    + refinery.tanks[0].getFill() + "/" + refinery.tanks[1].getFill()); return;
        }
        expect(helper, "refinery on-fire soot", PollutionHandler.getPollution(level, pos.getX(), pos.getY(),
                pos.getZ(), PollutionType.SOOT), PollutionSources.REFINERY_ON_FIRE_SOOT * 2F);
        if (!zombie.isOnFire()) {
            helper.fail("The burning refinery did not ignite the nearby zombie"); return;
        }
        refinery.tickOnFire(false);
        if (refinery.tanks[0].getFill() != 970) {
            helper.fail("The burning refinery stopped burning fuel off the 20-tick gate"); return;
        }
        expect(helper, "refinery off-gate soot", PollutionHandler.getPollution(level, pos.getX(), pos.getY(),
                pos.getZ(), PollutionType.SOOT), PollutionSources.REFINERY_ON_FIRE_SOOT * 2F);

        refinery.tryExtinguish(RefineryEntity.ExtinguishType.FOAM);
        if (refinery.onFire || !refinery.hasExploded) {
            helper.fail("Foam did not extinguish the refinery fire (exploded stays)"); return;
        }
        refinery.tickOnFire(true);
        if (refinery.tanks[0].getFill() != 970) {
            helper.fail("The extinguished refinery kept burning fuel"); return;
        }
        refinery.tanks[0].setFill(0);
        refinery.tanks[1].setFill(0);
        refinery.onFire = true;
        refinery.tryExtinguish(RefineryEntity.ExtinguishType.WATER);
        if (!refinery.onFire) {
            helper.fail("Water on empty tanks changed the refinery fire state"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void pollutionConfigTogglesGateTheEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var player = helper.makeMockPlayer();
        BlockPos spawn = helper.absolutePos(new BlockPos(3, 3, 3));
        player.setPos(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        PollutionHandler.clear(level);
        MobEffect lead = Pollution2Registration.leadEffect();
        if (lead == null) { helper.fail("The lead effect is not registered"); return; }
        int x = player.getBlockX();
        int y = player.getBlockY();
        int z = player.getBlockZ();
        boolean oldPollution = HbmConfig.enablePollution();
        boolean oldPoison = HbmConfig.enablePoison();
        boolean oldLead = HbmConfig.enableLeadPoisoning();
        boolean oldBlockLead = HbmConfig.enableLeadFromBlocks();
        boolean ok = true;
        String why = "";
        try {
            HbmConfig.ENABLE_POLLUTION.set(false);
            if (HbmConfig.enablePollution()) { ok = false; why = "enablePollution did not read false"; }
            PollutionHandler.incrementPollution(level, x, y, z, PollutionType.SOOT, 5F);
            HbmConfig.ENABLE_POLLUTION.set(true);
            if (ok && PollutionHandler.getPollution(level, x, y, z, PollutionType.SOOT) != 0F) {
                ok = false; why = "a disabled pollution grid accepted an increment";
            }

            PollutionHandler.setPollution(level, x, y, z, PollutionType.POISON, 30F);
            HbmConfig.ENABLE_POISON.set(false);
            PollutionHandler.applyEntityEffects(player);
            if (ok && player.hasEffect(net.minecraft.world.effect.MobEffects.POISON)) {
                ok = false; why = "disabled poison still applied";
            }
            HbmConfig.ENABLE_POISON.set(true);

            PollutionHandler.setPollution(level, x, y, z, PollutionType.HEAVYMETAL, 60F);
            HbmConfig.ENABLE_LEAD_POISONING.set(false);
            PollutionHandler.applyEntityEffects(player);
            if (ok && player.hasEffect(lead)) { ok = false; why = "disabled lead poisoning still applied"; }
            HbmConfig.ENABLE_LEAD_POISONING.set(true);

            HbmConfig.ENABLE_LEAD_FROM_BLOCKS.set(false);
            player.removeEffect(lead);
            PollutionHandler.applyLeadFromBlock(player, x, y, z);
            if (ok && player.hasEffect(lead)) { ok = false; why = "disabled block lead still applied"; }
        } finally {
            HbmConfig.ENABLE_POLLUTION.set(oldPollution);
            HbmConfig.ENABLE_POISON.set(oldPoison);
            HbmConfig.ENABLE_LEAD_POISONING.set(oldLead);
            HbmConfig.ENABLE_LEAD_FROM_BLOCKS.set(oldBlockLead);
        }
        if (!ok) { helper.fail(why); return; }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution2")
    public static void overpressureTriggerStillBlocked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FluidNodespace.clearAll();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos, RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof RefineryEntity refinery)) {
            helper.fail("The refinery block entity was not created"); return;
        }
        refinery.power = RefineryEntity.MAX_POWER;
        refinery.tanks[0].setTankType(HbmFluids.HOTOIL);
        refinery.tanks[0].setFill(1000);
        refinery.tanks[1].setFill(refinery.tanks[1].getMaxFill());
        refinery.tick();
        if (refinery.hasExploded || refinery.onFire) {
            helper.fail("A full output tank exploded the refinery (overpressure system is not ported)"); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    private static <T> T buildChimney(GameTestHelper helper, BlockPos core, Block block, Class<T> type) {
        BlockPos anchor = core.relative(Direction.NORTH, ((UtilMachineBlock) block).shape().offset());
        BlockState state = block.defaultBlockState().setValue(UtilMachineBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((UtilMachineBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(core));
        return type.isInstance(entity) ? type.cast(entity) : null;
    }

    private static void expect(GameTestHelper helper, String what, float actual, float expected) {
        if (Math.abs(actual - expected) > 1.0E-4F) {
            helper.fail(what + " is " + actual + ", expected " + expected);
            throw new IllegalStateException("pollution2 expectation failed");
        }
    }
}
