package com.hbm.port.item.miscitems;

import com.hbm.port.api.energy.IEnergyConnector;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.energy.PowerNode;
import com.hbm.port.energy.UniNodespace;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code ItemPowerNetTool}: prints the six diagnostic chat lines of the clicked cable's
 * network (id, link count, providers, receivers, tracker flow, id). The original debug particle
 * markers over the network link positions are not ported (no AuxParticle debug type in the port);
 * {@link UniNodespace#linkPositions(PowerNet)} exposes the same positions for future use.
 */
public class PowerNetToolItem extends Item {
    public static final int RADIUS = 20;

    public PowerNetToolItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity te = level.getBlockEntity(pos);
        if (!(te instanceof IEnergyConnector) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        PowerNode node = UniNodespace.getNode(serverLevel, pos);
        if (node != null && node.hasValidNet()) {
            PowerNet net = node.net;
            String id = Integer.toHexString(net.hashCode());
            if (player != null) {
                send(player, "Start of diagnostic for network " + id, ChatFormatting.GOLD);
                send(player, "Links: " + UniNodespace.linkCount(net), ChatFormatting.YELLOW);
                send(player, "Providers: " + net.providerCount(), ChatFormatting.YELLOW);
                send(player, "Receivers: " + net.receiverCount(), ChatFormatting.YELLOW);
                send(player, "Last flow: " + String.format(Locale.ROOT, "%,d", net.energyTracker) + " HE/t",
                        ChatFormatting.YELLOW);
                send(player, "End of diagnostic for network " + id, ChatFormatting.GOLD);
            }
        } else if (player != null) {
            send(player, "Error: No network found!", ChatFormatting.RED);
        }
        return InteractionResult.SUCCESS;
    }

    private static void send(Player player, String text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(text).withStyle(color));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String[] lines = {
                "Right-click cable to analyze the power net.",
                "Links (cables, poles, etc.) are YELLOW",
                "Subscribers (any receiver) are BLUE",
                "Links with mismatching network info (BUGGED!) are RED",
                "Displays stats such as link and subscriber count",
                "Proxies are connection points for multiblock links (e.g. 4 for substations)",
                "Particles only spawn in a " + RADIUS + " block radius!"};
        for (String line : lines) tooltip.add(Component.literal(line).withStyle(ChatFormatting.RED));
    }
}
