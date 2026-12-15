package com.hbm.port.block.bombs2;

import com.hbm.port.HbmPort;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class BlockFireworks extends BaseEntityBlock {
    BlockFireworks() { super(Bombs2Registration.iron(0, 5)); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FireworksBattery(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Bombs2Registration.BATTERY.get(), FireworksBattery::tick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FireworksBattery battery)) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.GUNPOWDER) || stack.is(HbmPort.SULFUR.get())) {
            battery.charges += stack.getCount() * (stack.is(Items.GUNPOWDER) ? 3 : 1);
            stack.setCount(0);
        } else if (stack.getItem() instanceof DyeItem dye) {
            battery.color = dye.getDyeColor().getFireworkColor();
            stack.shrink(1);
        } else if (stack.is(Items.NAME_TAG)) {
            battery.message = stack.getHoverName().getString();
            stack.shrink(1);
        } else {
            player.sendSystemMessage(Component.translatable(getDescriptionId()).withStyle(ChatFormatting.GOLD));
            info(player, "charges", battery.charges);
            info(player, "color", Integer.toHexString(battery.color));
            info(player, "message", battery.message);
            return InteractionResult.CONSUME;
        }
        battery.setChanged();
        return InteractionResult.CONSUME;
    }

    private void info(Player player, String suffix, Object value) {
        player.sendSystemMessage(Component.translatable(getDescriptionId() + "." + suffix, value).withStyle(ChatFormatting.YELLOW));
    }
}

final class FireworksBattery extends BlockEntity {
    int charges, index, delay;
    int color = 0xff0000;
    String message = "NUCLEAR TECH";

    FireworksBattery(BlockPos pos, BlockState state) { super(Bombs2Registration.BATTERY.get(), pos, state); }

    static void tick(Level level, BlockPos pos, BlockState state, FireworksBattery battery) {
        if (!level.hasNeighborSignal(pos) || battery.message.isEmpty() || battery.charges <= 0) {
            battery.index = battery.delay = 0;
            return;
        }
        if (--battery.delay > 0) return;
        if (battery.index >= battery.message.length()) battery.index = 0;
        int mod = battery.index % 9;
        Vec3 at = pos.getCenter().add((mod / 3 - 1) * 0.3125, 1, (mod % 3 - 1) * 0.3125);
        BombEffect rocket = new BombEffect(Bombs2Registration.ROCKET.get(), level);
        rocket.setPos(at);
        rocket.letter(battery.color, battery.message.charAt(battery.index++));
        level.addFreshEntity(rocket);
        PoweredBomb.sound(level, at, "rocketflame", 3, 1);
        ((ServerLevel) level).sendParticles(ParticleTypes.FLAME, at.x, pos.getY() + 1.125, at.z, 1, 0, 0, 0, 0);
        battery.charges--;
        battery.setChanged();
        battery.delay = 30;
        if (battery.index >= battery.message.length()) {
            battery.index = 0;
            battery.delay = 100;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("charges", charges);
        tag.putInt("color", color);
        tag.putString("message", message);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        charges = tag.getInt("charges");
        color = tag.getInt("color");
        message = tag.getString("message");
    }
}
