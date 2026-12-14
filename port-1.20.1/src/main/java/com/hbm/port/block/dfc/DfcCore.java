package com.hbm.port.block.dfc;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.block.dfc.DfcRegistration.Role;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.radiation.RadiationData;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class DfcCore extends DfcEntity {
    static final Map<String, Integer> CORES = Map.of("ams_core_sing", 500, "ams_core_wormhole", 650,
            "ams_core_eyeofharmony", 800, "ams_core_thingy", 2500);
    static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("ams_catalyst_aluminium", 0xCCCCCC), Map.entry("ams_catalyst_beryllium", 0x97978B),
            Map.entry("ams_catalyst_caesium", 0x6400FF), Map.entry("ams_catalyst_cerium", 0x1D3FFF),
            Map.entry("ams_catalyst_cobalt", 0x789BBE), Map.entry("ams_catalyst_copper", 0xAADE29),
            Map.entry("ams_catalyst_dineutronium", 0x334077), Map.entry("ams_catalyst_euphemium", 0xFF9CD2),
            Map.entry("ams_catalyst_iron", 0xFF7E22), Map.entry("ams_catalyst_lithium", 0xFF2727),
            Map.entry("ams_catalyst_niobium", 0x3BF1B6), Map.entry("ams_catalyst_schrabidium", 0x32FFFF),
            Map.entry("ams_catalyst_strontium", 0xDD0D35), Map.entry("ams_catalyst_thorium", 0x653B22),
            Map.entry("ams_catalyst_tungsten", 0xF5FF48));
    int heat, field, color, lastHeat, lastField, consumption, prevConsumption;
    boolean valid, meltdownTick;

    DfcCore(BlockPos pos, BlockState state) { super(Role.CORE, pos, state, fuels()); }

    static float efficiency(HbmFluid type) {
        return switch (type.getName()) {
            case "HYDROGEN" -> 1F;
            case "DEUTERIUM", "XENON" -> 1.5F;
            case "TRITIUM" -> 1.7F;
            case "OXYGEN" -> 1.2F;
            case "PEROXIDE" -> 1.4F;
            case "SAS3" -> 2F;
            case "BALEFIRE" -> 2.5F;
            case "AMAT" -> 2.2F;
            case "ASCHRAB" -> 2.7F;
            default -> 0F;
        };
    }

    private static String id(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.getNamespace().equals("hbm") ? key.getPath() : "";
    }

    long burn(long input) {
        int factor = CORES.getOrDefault(id(inventory.getItem(1)), 0);
        float a = efficiency(tanks[0].getTankType()), b = efficiency(tanks[1].getTankType());
        if (!valid || factor == 0 || color == 0 || a <= 0 || b <= 0) return input;
        int demand = (int) Math.ceil(input / 1000D);
        if (tanks[0].getFill() < demand || tanks[1].getFill() < demand) return input;
        consumption += demand;
        heat += (int) Math.ceil(input / 10000D);
        for (var tank : tanks) tank.setFill(tank.getFill() - demand);
        setChanged();
        return (long) (input * factor * a * b);
    }

    @Override void tick() {
        prevConsumption = consumption;
        consumption = 0;
        valid = level.hasChunkAt(worldPosition) && level.hasChunkAt(worldPosition.offset(16, 0, 16))
                && level.hasChunkAt(worldPosition.offset(16, 0, -16)) && level.hasChunkAt(worldPosition.offset(-16, 0, 16))
                && level.hasChunkAt(worldPosition.offset(-16, 0, -16));
        meltdownTick = false;
        if (valid && heat > 0 && heat >= field) meltdown();
        int a = COLORS.getOrDefault(id(inventory.getItem(0)), 0), b = COLORS.getOrDefault(id(inventory.getItem(2)), 0);
        color = a == 0 || b == 0 ? 0 : (a & b) + (((a ^ b) & 0xFEFEFE) >> 1);
        if (heat > 0) irradiate();
        lastHeat = heat;
        lastField = field;
        heat = 0;
        if (valid && field > 0) field--;
        setChanged();
    }

    int radius() {
        int fill = tanks[0].getFill() + tanks[1].getFill();
        int max = tanks[0].getMaxFill() + tanks[1].getMaxFill();
        return Math.max(Math.min(fill * (heat * 10) / max, 1000), 50);
    }

    private void meltdown() {
        Vec3 center = Vec3.atCenterOf(worldPosition);
        if (!level.getEntitiesOfClass(NukeExplosion.class, new AABB(worldPosition).inflate(300),
                e -> e.distanceToSqr(center) < 300 * 300).isEmpty()) {
            meltdownTick = true;
            RadiationData.increment(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 100);
            return;
        }
        level.addFreshEntity(NukeExplosion.statFacNoRad(level, radius(), center.x, center.y, center.z));
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 100000F, 1F);
    }

    private void irradiate() {
        Vec3 center = Vec3.atCenterOf(worldPosition);
        AABB box = new AABB(center, center);
        for (Entity e : level.getEntities(null, box.inflate(meltdownTick ? 50 : 10))) {
            if (!protectedBySuit(e, false) && level.clip(new ClipContext(center.add(0, 6, 0), e.getEyePosition(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS) {
                e.hurt(level.damageSources().magic(), 1000);
                e.setSecondsOnFire(3);
            }
        }
        for (Entity e : level.getEntities(null, box.inflate(meltdownTick ? 5 : 3))) {
            if (!protectedBySuit(e, true)) e.hurt(level.damageSources().magic(), 10000);
        }
    }

    private static boolean protectedBySuit(Entity entity, boolean inner) {
        if (!(entity instanceof Player player)) return false;
        String helmet = id(player.getItemBySlot(EquipmentSlot.HEAD));
        boolean strong = switch (helmet) {
            case "hazmat_paa_helmet", "liquidator_helmet", "euphemium_helmet", "rpa_helmet", "fau_helmet", "dns_helmet" -> true;
            default -> false;
        };
        if (!strong && (inner || !helmet.matches("hazmat_helmet(_red|_grey)?|schrabidium_helmet"))) return false;
        return id(player.getItemBySlot(EquipmentSlot.CHEST)).equals(helmet.replace("helmet", "plate"))
                && id(player.getItemBySlot(EquipmentSlot.LEGS)).equals(helmet.replace("helmet", "legs"))
                && id(player.getItemBySlot(EquipmentSlot.FEET)).equals(helmet.replace("helmet", "boots"));
    }

    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putInt("field", field); }
    @Override public void load(CompoundTag tag) { super.load(tag); field = tag.getInt("field"); }
}
