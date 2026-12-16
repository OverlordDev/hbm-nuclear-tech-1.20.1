package com.hbm.port.entity.fx;

import com.hbm.port.HbmPort;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import com.hbm.port.item.exp.SingularityItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Forge-bus hook replacing {@code ItemSingularity.onEntityItemUpdate} (1.7.10 {@code Item.onUpdate}
 * on ground items): every server tick grounded singularity item entities trigger their drop
 * effect and are consumed. PROTO runs the 5F smooth 250 damage / 15-0.5 piercing weapon VNT
 * (no block allocator, as in the original); STANDARD/BHOLE/SPARK spawn Vortex 1.5, BlackHole 1.5
 * or RagingVortex 3.5. The original {@code WeaponConfig.dropSing} switch defaults to true; the
 * port keeps that default.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FxEvents {
    private FxEvents() { }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel server)) return;
        processSingularities(server);
    }

    /** Processes all grounded singularity item entities in a level; returns how many fired. */
    public static int processSingularities(ServerLevel level) {
        List<Entity> snapshot = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) snapshot.add(entity);
        int processed = 0;
        for (Entity entity : snapshot) {
            if (!(entity instanceof ItemEntity item) || item.isRemoved() || !item.onGround()) continue;
            ItemStack stack = item.getItem();
            if (!(stack.getItem() instanceof SingularityItem)) continue;
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (key == null) continue;
            applySingularity(level, item, key.getPath());
            item.discard();
            processed++;
        }
        return processed;
    }

    /** Applies one singularity variant at the entity position (also used by the GameTests). */
    public static void applySingularity(ServerLevel level, ItemEntity item, String variant) {
        double x = item.getX(), y = item.getY(), z = item.getZ();
        switch (variant) {
            case "singularity_proto" -> {
                ExplosionVNT vnt = new ExplosionVNT(level, x, y, z, 5F);
                vnt.setEntityProcessor(new EntityProcessorCrossSmooth(0.5D, 250F).setupPiercing(15F, 0.5F));
                vnt.setPlayerProcessor(new PlayerProcessorStandard());
                vnt.setSFX(new ExplosionEffectWeapon(5, 1F, 0.5F));
                vnt.explode();
            }
            case "singularity_standard" -> {
                VortexEntity vortex = new VortexEntity(FxEntityRegistration.VORTEX.get(), level, 1.5F);
                vortex.setPos(x, y, z);
                level.addFreshEntity(vortex);
            }
            case "singularity_bhole" -> {
                BlackHoleEntity hole = new BlackHoleEntity(FxEntityRegistration.BLACKHOLE.get(), level, 1.5F);
                hole.setPos(x, y, z);
                level.addFreshEntity(hole);
            }
            case "singularity_spark" -> {
                RagingVortexEntity vortex = new RagingVortexEntity(FxEntityRegistration.RAGING_VORTEX.get(), level, 3.5F);
                vortex.setPos(x, y, z);
                level.addFreshEntity(vortex);
            }
            default -> { }
        }
    }
}
