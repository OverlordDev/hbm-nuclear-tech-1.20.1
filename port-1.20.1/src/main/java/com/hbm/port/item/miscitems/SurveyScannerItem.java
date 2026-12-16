package com.hbm.port.item.miscitems;

import com.hbm.port.machine.bedrock.BedrockOreEntity;
import com.hbm.port.machine.bedrock.BedrockRegistration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code ItemSurveyScanner}: the 11 x 11 column scan (every 5 blocks, step 2 downward)
 * for oil, coltan, depth rock, gneiss, australium and bedrock oil, the 5 x 5 bedrock-layer scan
 * for {@code ore_bedrock} with its resource name, and the sneak-use Nether trip on a beryllium
 * block while carrying an entanglement kit.
 *
 * <p>Deviations: the original marker {@code AuxParticlePacketNT} packets have no port particle
 * counterpart and are omitted; the Nether trip uses coordinate-scaled {@code ServerPlayer.teleportTo}
 * instead of vanilla portal placement.</p>
 */
public class SurveyScannerItem extends Item {
    public SurveyScannerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", id));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int x = (int) Math.floor(player.getX());
            int y = (int) Math.floor(player.getY());
            int z = (int) Math.floor(player.getZ());
            Block oil = block("ore_oil"), coltan = block("ore_coltan"), depth = block("stone_depth"),
                    depthNether = block("stone_depth_nether"), gneiss = block("stone_gneiss"),
                    australium = block("ore_australium"), bedrockOil = block("ore_bedrock_oil");
            boolean hasOil = false, hasColtan = false, hasBedrockOil = false, hasDepth = false,
                    hasSchist = false, hasAussie = false;
            BedrockOreEntity tile = null;
            for (int a = -5; a <= 5; a++) {
                for (int b = -5; b <= 5; b++) {
                    for (int i = y + 15; i > 1; i -= 2) {
                        BlockPos pos = new BlockPos(x + a * 5, i, z + b * 5);
                        if (level.getBlockState(pos).is(oil)) hasOil = true;
                        else if (level.getBlockState(pos).is(coltan)) hasColtan = true;
                        else if (level.getBlockState(pos).is(depth)) hasDepth = true;
                        else if (level.getBlockState(pos).is(depthNether)) hasDepth = true;
                        else if (level.getBlockState(pos).is(gneiss)) hasSchist = true;
                        else if (level.getBlockState(pos).is(australium)) hasAussie = true;
                        else if (level.getBlockState(pos).is(bedrockOil)) {
                            hasBedrockOil = true;
                            break;
                        }
                    }
                }
            }
            int cX = ((x >> 4) << 4) + 8;
            int cZ = ((z >> 4) << 4) + 8;
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    BlockPos center = new BlockPos(cX + i, 0, cZ + j);
                    if (!level.getBlockState(center).is(BedrockRegistration.ORE_BEDROCK.get())) continue;
                    BlockEntity be = level.getBlockEntity(center);
                    if (be instanceof BedrockOreEntity ore) tile = ore;
                }
            }
            if (hasOil) chat(player, "Found OIL!", ChatFormatting.BLACK);
            if (hasBedrockOil) chat(player, "Found BEDROCK OIL!", ChatFormatting.BLACK);
            if (hasColtan) chat(player, "Found COLTAN!", ChatFormatting.GOLD);
            if (hasDepth) chat(player, "Found DEPTH ROCK!", ChatFormatting.GRAY);
            if (hasSchist) chat(player, "Found SCHIST!", ChatFormatting.DARK_AQUA);
            if (hasAussie) chat(player, "Found AUSTRALIUM!", ChatFormatting.YELLOW);
            if (tile != null && tile.resource != null && !tile.resource.isEmpty()) {
                chat(player, "Found BEDROCK ORE for " + tile.resource.getHoverName().getString() + "!",
                        ChatFormatting.RED);
            }
        }
        player.swing(hand, true);
        return InteractionResultHolder.success(stack);
    }

    private static void chat(Player player, String text, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(text).withStyle(color));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (!level.getBlockState(context.getClickedPos()).is(block("block_beryllium"))) return InteractionResult.PASS;
        Item kit = MiscItemsRegistration.existing("entanglement_kit");
        if (kit == null) return InteractionResult.PASS;
        boolean hasKit = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(kit)) { hasKit = true; break; }
        }
        if (!hasKit) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ServerLevel nether = serverPlayer.server.getLevel(Level.NETHER);
            if (nether != null) {
                serverPlayer.teleportTo(nether, serverPlayer.getX() / 8.0D, serverPlayer.getY(),
                        serverPlayer.getZ() / 8.0D, serverPlayer.getYRot(), serverPlayer.getXRot());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
    }
}
