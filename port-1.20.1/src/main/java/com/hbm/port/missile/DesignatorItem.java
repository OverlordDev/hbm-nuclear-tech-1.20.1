package com.hbm.port.missile;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.items.tool.ItemDesingator} (short range) and
 * {@code ItemDesingatorRange} (300 block ray trace). One class with a range argument keeps the two
 * originals' shared behaviour together; they only differ in how the target is picked.
 *
 * <p>Both originals store the target in {@code xCoord}/{@code zCoord} NBT integers, refuse to
 * target a launch pad block, announce the target in chat and play the tech beep. They have no
 * cooldown and no durability, so neither is added here. The port writes the tag on the server (the
 * original wrote it whenever {@code onItemUse} ran, i.e. on both sides) and pushes the changed held
 * stack back through a {@code ClientboundContainerSetSlotPacket} so the client immediately sees
 * the new tooltip; the write itself is server-authoritative.</p>
 */
public class DesignatorItem extends Item implements Designator {
    /** {@code Library.rayTrace(player, 300, 1)} of the long range designator. */
    public static final int RANGE = 300;

    private final int range;

    public DesignatorItem(Properties properties, int range) {
        super(properties);
        this.range = range;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockState(pos).getBlock() instanceof MissilePad) return InteractionResult.PASS;
        if (!level.isClientSide) {
            this.setTarget(context.getItemInHand(), context.getPlayer(), pos.getX(), pos.getZ());
            if (context.getPlayer() != null) announce(context.getPlayer(), "Position set!");
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Original {@code onItemRightClick} of the long range designator: trace, then set. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.range <= 0) return InteractionResultHolder.pass(stack);
        HitResult hit = player.pick(this.range, 1F, false);
        if (!(hit instanceof BlockHitResult blockHit)) return InteractionResultHolder.pass(stack);
        BlockPos pos = blockHit.getBlockPos();
        if (level.getBlockState(pos).getBlock() instanceof MissilePad) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            this.setTarget(stack, player, pos.getX(), pos.getZ());
            announce(player, "Position set to X:" + pos.getX() + ", Z:" + pos.getZ());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Writes the original {@code xCoord}/{@code zCoord} tags and syncs the held stack. */
    public void setTarget(ItemStack stack, @Nullable Player player, int x, int z) {
        stack.getOrCreateTag().putInt("xCoord", x);
        stack.getOrCreateTag().putInt("zCoord", z);
        if (player instanceof ServerPlayer server) syncHeld(server, stack);
    }

    /** The original {@code player.addChatMessage} plus {@code world.playSoundAtEntity(NTMSounds.TECH_BLEEP)}. */
    public static void announce(Player player, String message) {
        player.displayClientMessage(Component.literal(message), false);
    }

    /**
     * Pushes the modified held stack to its owner; container id -2 is the player inventory and slot
     * 40 is the offhand, so the echo lands on the hand the designator is actually in.
     */
    public static void syncHeld(ServerPlayer player, ItemStack stack) {
        int slot = player.getMainHandItem() == stack ? player.getInventory().selected : 40;
        player.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, slot, stack));
    }

    @Override
    public boolean isReady(ItemStack stack) { return stack.hasTag(); }

    @Override
    public int targetX(ItemStack stack) { return stack.getOrCreateTag().getInt("xCoord"); }

    @Override
    public int targetZ(ItemStack stack) { return stack.getOrCreateTag().getInt("zCoord"); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag()) {
            tooltip.add(Component.literal("Target Coordinates:"));
            tooltip.add(Component.literal("X: " + stack.getTag().getInt("xCoord")));
            tooltip.add(Component.literal("Z: " + stack.getTag().getInt("zCoord")));
        } else {
            tooltip.add(Component.literal("Please select a target.").withStyle(ChatFormatting.GRAY));
        }
    }
}
