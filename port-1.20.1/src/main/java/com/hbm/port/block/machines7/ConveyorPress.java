package com.hbm.port.block.machines7;

import com.hbm.port.block.conveyor.EntityMovingItem;
import com.hbm.port.block.conveyor.IConveyorBelt;
import com.hbm.port.block.machines7.Machines7Registration.Kind;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class ConveyorPress extends MachineBlock implements IConveyorBelt, ISpecialToolable {
    ConveyorPress() { super(Kind.PRESS); }
    @Override public boolean canItemStay(BlockGetter l, BlockPos p, Vec3 v) {
        BlockState below = l.getBlockState(p.below());
        return below.is(this) && !below.getValue(PART);
    }
    @Override public Vec3 getClosestSnappingPosition(BlockGetter l, BlockPos p, Vec3 v) {
        boolean x = l.getBlockState(p).getValue(FACE).getAxis() == Direction.Axis.Z;
        return new Vec3(p.getX() + (x ? Mth.clamp(v.x - p.getX(), 0, 1) : .5), p.getY() + .25,
                p.getZ() + (x ? .5 : Mth.clamp(v.z - p.getZ(), 0, 1)));
    }
    @Override public Vec3 getTravelLocation(BlockGetter l, BlockPos p, Vec3 v, double speed) {
        Direction d = l.getBlockState(p).getValue(FACE).getClockWise();
        Vec3 dest = getClosestSnappingPosition(l, p, v).relative(d, speed);
        return v.add(dest.subtract(v).normalize().scale(speed));
    }
    @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ItemStamp)) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        MachineEntity m = root(l, p);
        if (m == null || !m.isEmpty()) return InteractionResult.PASS;
        m.setItem(0, held.split(1));
        HbmSounds.play(l, p.getX() + .5, p.getY() + .5, p.getZ() + .5, "item.upgradePlug", 1, 1);
        return InteractionResult.CONSUME;
    }
    @Override public boolean onToolUse(Level l, Player player, BlockPos p, Direction side, float x, float y, float z, SpecialToolType tool) {
        MachineEntity m = root(l, p);
        if (tool != SpecialToolType.SCREWDRIVER || m == null || m.isEmpty()) return false;
        if (!l.isClientSide) {
            ItemStack stamp = m.removeItem(0, 1);
            if (!player.addItem(stamp)) popResource(l, p.above(), stamp);
        }
        return true;
    }

    static void run(MachineEntity m, Level level, BlockPos p) {
        if (m.delay > 0) { m.delay--; return; }
        if (m.power < 100) return;
        if (m.retract) {
            m.press -= .125;
            if (m.press <= 0) { m.press = 0; m.retract = false; }
        } else {
            if (m.isEmpty()) return;
            ItemStack stamp = m.getItem(0);
            var items = level.getEntitiesOfClass(EntityMovingItem.class, new AABB(p.above(), p.above().offset(1, 0, 1)).expandTowards(0, .5, 0));
            boolean found = false;
            for (EntityMovingItem item : items) {
                if (item.getItemStack().getCount() != 1 || !PressRecipes.hasRecipe(item.getItemStack(), stamp)) continue;
                if (Math.abs(item.getX() - p.getX() - .5) < .15 && Math.abs(item.getZ() - p.getZ() - .5) < .15)
                    item.setPos(p.getX() + .5, item.getY(), p.getZ() + .5);
                found = true;
                break;
            }
            if (!found) return;
            m.press += .125;
            if (m.press >= 1) {
                m.press = 1;
                m.retract = true;
                m.delay = 5;
                for (EntityMovingItem item : items) {
                    if (item.getItemStack().getCount() != 1) continue;
                    ItemStack result = PressRecipes.getOutput(item.getItemStack(), stamp);
                    if (result.isEmpty()) continue;
                    EntityMovingItem out = new EntityMovingItem(level);
                    out.setPos(item.position());
                    out.setItemStack(result.copy());
                    item.discard();
                    level.addFreshEntity(out);
                }
                HbmSounds.play(level, p.getX(), p.getY(), p.getZ(), "block.pressOperate", 1.5F, 1);
                if (stamp.getMaxDamage() > 0) {
                    stamp.setDamageValue(stamp.getDamageValue() + 1);
                    if (stamp.getDamageValue() >= stamp.getMaxDamage()) m.setItem(0, ItemStack.EMPTY);
                }
            }
        }
        m.setPower(m.power - 100);
    }
}
