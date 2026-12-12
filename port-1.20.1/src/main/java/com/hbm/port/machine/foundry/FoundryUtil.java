package com.hbm.port.machine.foundry;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Port of {@code com.hbm.util.CrucibleUtil}, without the particle impact bookkeeping. */
public final class FoundryUtil {
    private FoundryUtil() { }

    @Nullable
    public static FoundryAcceptor acceptorAt(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return null;
        if (level.getBlockState(pos).getBlock() instanceof FoundryAcceptor acceptor) return acceptor;
        BlockEntity entity = level.getBlockEntity(pos);
        return entity instanceof FoundryAcceptor acceptor ? acceptor : null;
    }

    @Nullable
    public static BlockHitResult clipDown(Level level, double x, double y, double z, double range) {
        Vec3 start = new Vec3(x, y, z);
        Vec3 end = new Vec3(x, y - range, z);
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : hit;
    }

    /**
     * {@code CrucibleUtil.pourFullStack}: one quantum-limited pour per material from the list. The
     * list amounts are modified in place; the returned stack is the amount that was removed (the
     * original return value is kept for compatibility with the caller's particle code).
     */
    @Nullable
    public static MoltenStack pourFullStack(Level level, double x, double y, double z, double range,
            boolean safe, List<MoltenStack> stacks, int quanta) {
        if (stacks.isEmpty()) return null;
        BlockHitResult hit = clipDown(level, x, y, z, range);
        FoundryAcceptor acceptor = hit == null ? null : acceptorAt(level, hit.getBlockPos());
        if (acceptor == null) return safe ? null : spill(stacks, quanta);

        for (MoltenStack stack : stacks) {
            if (stack.material == null) continue;
            int amountToPour = Math.min(stack.amount, quanta);
            MoltenStack toPour = new MoltenStack(stack.material, amountToPour);
            MoltenStack left = tryPour(level, acceptor, hit, toPour);
            if (left != null) {
                stack.amount -= (amountToPour - left.amount);
                return new MoltenStack(stack.material, stack.amount - left.amount);
            }
        }
        return safe ? null : spill(stacks, quanta);
    }

    /** {@code CrucibleUtil.tryPourStack}. Returns null when the acceptor refuses the pour. */
    @Nullable
    public static MoltenStack tryPour(Level level, FoundryAcceptor acceptor, BlockHitResult hit, MoltenStack stack) {
        if (stack.material.behavior() != MoltenMaterial.SmeltingBehavior.SMELTABLE) return null;
        BlockPos pos = hit.getBlockPos();
        Vec3 location = hit.getLocation();
        if (!acceptor.canAcceptPartialPour(level, pos, location.x, location.y, location.z, hit.getDirection(), stack)) return null;
        MoltenStack left = acceptor.pour(level, pos, location.x, location.y, location.z, hit.getDirection(), stack);
        return left == null ? new MoltenStack(stack.material, 0) : left;
    }

    /** {@code CrucibleUtil.spill}; safe mode makes the pour a no-op. */
    @Nullable
    public static MoltenStack spill(List<MoltenStack> stacks, int quanta) {
        if (stacks.isEmpty()) return null;
        MoltenStack top = stacks.get(0);
        MoltenStack toWaste = new MoltenStack(top.material, Math.min(top.amount, quanta));
        top.amount -= toWaste.amount;
        stacks.removeIf(stack -> stack.amount <= 0);
        return toWaste;
    }
}
