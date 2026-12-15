package com.hbm.port.item.copytool;

import com.hbm.port.api.copy.ICopiable;
import com.hbm.port.fluid.IFluidProxy;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.items.tool.ItemSettingsTool} ({@code settings_tool}): copies the
 * {@link ICopiable} settings of a machine onto the stack NBT with a sneaking right click and
 * pastes entry {@code copyIndex} with a plain right click.
 *
 * <p>Interaction mirrors {@code onItemUseFirst}: the block entity at the clicked position wins,
 * then a block implementing {@link ICopiable}; fluid-proxy part cells resolve to their core,
 * replacing the {@code BlockDummyable} core lookup. The copy snapshot, {@code tileName},
 * {@code copyIndex}, {@code inputDelay} and {@code displayInfo} keys, the copy/failure chat
 * lines and the tooltip lines are the original ones. The held-key cycling of {@code onUpdate}
 * is kept in {@link #inventoryTick} over the server-side {@link CopyToolKeys} state; the
 * multi-line inform-packet HUD has no 1.20.1 equivalent, so the selected entry is shown in the
 * action bar instead.</p>
 */
public class ItemSettingsTool extends Item {

    public ItemSettingsTool(Properties properties) {
        super(properties);
    }

    /** A resolved copy target: the copiable owner and the position its settings live at. */
    record Target(ICopiable copiable, BlockPos pos) { }

    /** {@code getCopyInfoSource}, plus {@code IFluidProxy} core resolution for part cells. */
    @Nullable
    static Target resolve(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof IFluidProxy proxy) {
            var core = proxy.getFluidCore();
            if (core instanceof ICopiable copiable) {
                return new Target(copiable, ((BlockEntity) core).getBlockPos());
            }
        }
        if (be instanceof ICopiable copiable) return new Target(copiable, pos);
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof ICopiable copiable) return new Target(copiable, pos);
        return null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos();
        Target target = resolve(level, pos);
        if (target == null) return InteractionResult.PASS;
        Block block = level.getBlockState(target.pos()).getBlock();
        ItemStack stack = context.getItemInHand();

        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                CompoundTag settings = target.copiable().getSettings(level, target.pos());
                if (settings != null) {
                    stack.setTag(settings);
                    settings.putString("tileName", target.copiable().getSettingsSourceID(block));
                    settings.putInt("copyIndex", 0);
                    settings.putInt("inputDelay", 0);
                    String[] info = target.copiable().infoForDisplay(level, target.pos());
                    if (info != null) {
                        ListTag displayInfo = new ListTag();
                        for (String str : info) {
                            CompoundTag nbt = new CompoundTag();
                            nbt.putString("info", str);
                            displayInfo.add(nbt);
                        }
                        settings.put("displayInfo", displayInfo);
                    }
                    player.displayClientMessage(message(player, "Copied settings of "
                            + target.copiable().getSettingsSourceDisplay(block), ChatFormatting.AQUA), false);
                } else {
                    player.displayClientMessage(message(player, "Copy failed, machine has no settings tool support: "
                            + target.copiable().getSettingsSourceDisplay(block), ChatFormatting.RED), false);
                }
            } else if (stack.hasTag()) {
                int index = stack.getTag().getInt("copyIndex");
                target.copiable().pasteSettings(stack.getTag(), index, level, player, target.pos());
                BlockEntity be = level.getBlockEntity(target.pos());
                if (be != null) be.setChanged();
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The original {@code [Settings Tool] ...} chat prefix. */
    private Component message(Player player, String text, ChatFormatting color) {
        return Component.literal("[")
                .append(Component.translatable(getDescriptionId()).withStyle(ChatFormatting.DARK_AQUA))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA))
                .append(Component.literal(text).withStyle(color));
    }

    /** {@code onUpdate}: alt-key {@code copyIndex} cycling and the display-info heartbeat. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (player.getMainHandItem() != stack || !stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        int delay = tag.getInt("inputDelay") + 1;
        ListTag displayInfo = tag.getList("displayInfo", Tag.TAG_COMPOUND);

        if (CopyToolKeys.isAltDown(player) && delay > 4) {
            int index = tag.getInt("copyIndex") + 1;
            if (index > displayInfo.size() - 1) index = 0;
            tag.putInt("copyIndex", index);
            delay = 0;
        }
        tag.putInt("inputDelay", delay);
        if (level.getGameTime() % 5 != 0) return;

        if (!displayInfo.isEmpty()) {
            int index = tag.getInt("copyIndex");
            if (index < 0 || index >= displayInfo.size()) index = 0;
            String info = displayInfo.getCompound(index).getString("info");
            player.displayClientMessage(Component.translatable(info).withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** {@code addInformation}: the three original lines plus the copied source line. */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Can copy the settings (filters, fluid ID, etc) of machines"));
        tooltip.add(Component.literal("Shift right-click to copy, right click to paste"));
        tooltip.add(Component.literal("Ctrl click on pipes to paste settings to multiple pipes"));
        if (stack.hasTag()) {
            CompoundTag nbt = stack.getTag();
            if (nbt.contains("tileName")) {
                tooltip.add(Component.translatable(nbt.getString("tileName"))
                        .withStyle(ChatFormatting.BLUE));
            } else {
                tooltip.add(Component.literal(" None ").withStyle(ChatFormatting.RED));
            }
        }
    }
}
