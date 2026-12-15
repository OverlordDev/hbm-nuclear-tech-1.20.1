package com.hbm.port.block.machines4;

import com.hbm.port.block.bomb.nuke.NukeMK3Explosion;
import com.hbm.port.sound.HbmSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "hbm")
public final class MachineFieldDisturber extends Block {
    private static final Map<ServerLevel, Map<BlockPos, Long>> FIELDS = new WeakHashMap<>();

    MachineFieldDisturber() { super(Machines4Registration.properties(200)); }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 10);
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, 10);
        var fields = FIELDS.computeIfAbsent(level, key -> new HashMap<>());
        fields.put(pos.immutable(), level.getGameTime() + 100);
    }

    static BlockPos covering(ServerLevel level, Vec3 center, long time) {
        var fields = FIELDS.get(level);
        if (fields == null) return null;
        fields.values().removeIf(expiry -> expiry < time);
        for (BlockPos pos : fields.keySet()) {
            if (center.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < 300 * 300) return pos;
        }
        return null;
    }

    @SubscribeEvent public static void intercept(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.loadedFromDisk()
                || !(event.getEntity() instanceof NukeMK3Explosion effect)) return;
        BlockPos field = covering(level, effect.position(), level.getGameTime());
        if (field == null) return;
        event.setCanceled(true);
        effect.discard();
        blast(level, effect.position());
        blast(level, Vec3.atCenterOf(field));
    }

    private static void blast(ServerLevel level, Vec3 pos) {
        HbmSounds.play(level, pos.x, pos.y, pos.z, "entity.ufoblast", 15, 0.7F + level.random.nextFloat() * 0.2F);
    }
}
