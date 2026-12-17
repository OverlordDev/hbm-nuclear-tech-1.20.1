package com.hbm.port.item.rebar;

import com.hbm.port.block.barbwire.BarbwireRegistration;
import com.hbm.port.block.barbwire.RebarEntity;
import com.hbm.port.item.ammobag.BagInventory;
import com.hbm.port.item.miscitems.ToolboxItem;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code ItemRebarPlacer}: the first click on a block marks one corner, the second fills the box between the
 * two with rebar (taken from the inventory) that is set up to turn into the concrete shown in the placer's slot.
 * Sneaking and using it opens the one slot menu. A fresh placer holds reinforced concrete.
 */
public class RebarPlacerItem extends Item {
    public static final String POS_KEY = "pos";
    private static final Set<String> PLAIN = Set.of("concrete", "concrete_rebar", "concrete_smooth", "concrete_pillar");

    public RebarPlacerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** {@code isValidConk}: the plain concrete blocks, the sixteen coloured ones and the coloured ext family. */
    public static boolean isValidConcrete(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) return false;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!key.getNamespace().equals("hbm")) return false;
        String path = key.getPath();
        return PLAIN.contains(path) || path.startsWith("concrete_colored_");
    }

    static BagInventory slot(ItemStack box) {
        return new BagInventory(box, 1, s -> true);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean held) {
        if (level.isClientSide || !stack.hasTag() || !stack.getTag().contains(POS_KEY)) return;
        ItemStack concrete = slot(stack).getItem(0);
        if (!held || !isValidConcrete(concrete)) stack.getTag().remove(POS_KEY);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player.isShiftKeyDown() && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider((id, inv, p) ->
                    new RebarPlacerMenu(RebarPlacerRegistration.MENU.get(), id, inv, slot(p.getItemInHand(hand))),
                    Component.translatable("container.rebar")), buf -> buf.writeBoolean(hand == InteractionHand.OFF_HAND));
        }
        return InteractionResultHolder.pass(stack);
    }

    private static void say(Player player, ItemStack stack, String text, ChatFormatting color) {
        MutableComponent name = Component.translatable(stack.getDescriptionId());
        player.sendSystemMessage(Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
                .append(name.copy().withStyle(ChatFormatting.DARK_AQUA)).append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA))
                .append(Component.literal(text).withStyle(color)));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.isClientSide || player == null) return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        if (!stack.hasTag()) {
            stack.setTag(new CompoundTag());
            BagInventory inv = slot(stack);
            inv.setItem(0, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "concrete_rebar"))));
        }
        ItemStack concrete = slot(stack).getItem(0);
        if (!isValidConcrete(concrete)) {
            say(player, stack, "No valid concrete type set!", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        CompoundTag tag = stack.getTag();
        if (!tag.contains(POS_KEY)) {
            tag.putIntArray(POS_KEY, new int[] {at.getX(), at.getY(), at.getZ()});
            return InteractionResult.SUCCESS;
        }
        Item rebarItem = BarbwireRegistration.REBAR.get().asItem();
        int rebarLeft = countRebar(player, rebarItem);
        if (rebarLeft <= 0) {
            say(player, stack, "Out of rebar!", ChatFormatting.RED);
            tag.remove(POS_KEY);
            return InteractionResult.SUCCESS;
        }
        int[] first = tag.getIntArray(POS_KEY);
        ResourceLocation concreteId = BuiltInRegistries.ITEM.getKey(concrete.getItem());
        int used = 0;
        outer:
        for (int y = Math.min(first[1], at.getY()); y <= Math.max(first[1], at.getY()); y++) {
            for (int z = Math.min(first[2], at.getZ()); z <= Math.max(first[2], at.getZ()); z++) {
                for (int x = Math.min(first[0], at.getX()); x <= Math.max(first[0], at.getX()); x++) {
                    if (rebarLeft <= 0) break outer;
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.canBeReplaced() || !player.mayInteract(level, pos)) continue;
                    level.setBlockAndUpdate(pos, BarbwireRegistration.REBAR.get().defaultBlockState());
                    if (level.getBlockEntity(pos) instanceof RebarEntity entity) entity.setConcrete(concreteId);
                    used++;
                    rebarLeft--;
                }
            }
        }
        consumeRebar(player, rebarItem, used);
        say(player, stack, "Placed " + used + " rebar!", ChatFormatting.GREEN);
        tag.remove(POS_KEY);
        player.inventoryMenu.broadcastChanges();
        return InteractionResult.SUCCESS;
    }

    private static int countRebar(Player player, Item rebar) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.getItem() == rebar) count += stack.getCount();
        return count;
    }

    private static void consumeRebar(Player player, Item rebar, int amount) {
        for (ItemStack stack : player.getInventory().items) {
            if (amount <= 0) return;
            if (stack.getItem() != rebar) continue;
            int take = Math.min(stack.getCount(), amount);
            stack.shrink(take);
            amount -= take;
        }
    }
}
