package com.hbm.port.item.miscitems;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.fx.QuasarEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** {@code ItemDigamma}: a grounded dropped particle becomes a 5F quasar black hole. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DigammaParticleGameTests {
    @GameTest(template = "empty")
    public static void groundedDigammaParticleSpawnsAQuasar(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        Item item = MiscItemsRegistration.existing("particle_digamma");
        h.assertTrue(item instanceof DigammaParticleItem, "particle_digamma must be the digamma item");

        ItemStack stack = new ItemStack(item);
        ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack);
        entity.setOnGround(true);
        level.addFreshEntity(entity);

        h.assertTrue(item.onEntityItemUpdate(stack, entity), "a grounded particle must be consumed");
        h.assertTrue(entity.isRemoved(), "the dropped particle must disappear");

        List<QuasarEntity> quasars = level.getEntitiesOfClass(QuasarEntity.class, new AABB(pos).inflate(3D));
        h.assertTrue(quasars.size() == 1, "exactly one quasar must spawn, got " + quasars.size());
        h.assertTrue(quasars.get(0).getHoleSize() == 5F, "the original quasar size is 5F");
        h.succeed();
    }
}
