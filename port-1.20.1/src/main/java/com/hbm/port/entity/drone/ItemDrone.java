package com.hbm.port.entity.drone;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.tool.ItemDrone}: the five drone item variants of the original
 * metadata item {@code ModItems.drone} ({@code EnumDroneType} order), flattened into separate
 * registry items like the port's battery-pack family: metadata 0 keeps the unsuffixed
 * {@code drone} id, the others are {@code drone_<enum name lower case>}.
 *
 * <p>Use on the top face of a block spawns the delivery drone one block above the clicked
 * block and consumes one item; odd metadata loads chunks, metadata above 1 is express. The
 * request variant spawns nothing (it belongs in a logistics dock) but the original still
 * consumes the clicked stack, which is kept here. The tooltip shows the original
 * {@code .desc} lines while shift is held.</p>
 */
public class ItemDrone extends Item {
    public enum Kind {
        PATROL("drone"),
        PATROL_CHUNKLOADING("drone_patrol_chunkloading"),
        PATROL_EXPRESS("drone_patrol_express"),
        PATROL_EXPRESS_CHUNKLOADING("drone_patrol_express_chunkloading"),
        REQUEST("drone_request");

        public final String id;

        Kind(String id) {
            this.id = id;
        }

        public int meta() {
            return ordinal();
        }

        public String descKey() {
            return "item.hbm." + id + ".desc";
        }
    }

    private final Kind kind;

    public ItemDrone(Kind kind) {
        super(new Item.Properties());
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        ItemStack stack = context.getItemInHand();
        if (this.kind != Kind.REQUEST) {
            BlockPos pos = context.getClickedPos();
            EntityDeliveryDrone drone = new EntityDeliveryDrone(level);
            if (this.kind.meta() % 2 == 1) drone.setChunkLoading();
            if (this.kind.meta() > 1) drone.setExpress(true);
            drone.setPos(pos.getX() + 0.5D, pos.getY() + 1, pos.getZ() + 0.5D);
            level.addFreshEntity(drone);
        }
        stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!Screen.hasShiftDown()) {
            tooltip.add(Component.literal("Hold <").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
                    .append(Component.literal("LSHIFT").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC))
                    .append(Component.literal("> to display more info")
                            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
            return;
        }
        for (String line : Component.translatable(this.kind.descKey()).getString().split("\n")) {
            if (!line.isEmpty()) tooltip.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
        }
    }
}
