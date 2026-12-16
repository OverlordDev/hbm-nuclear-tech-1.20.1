package com.hbm.port.item.miscitems;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code ItemToolBox}: a 24-slot (3 x 8) item inventory stored in the {@code items}
 * list of the stack's NBT ({@code slot} byte + {@code ItemStack.save}). Non-sneak use rotates
 * the hotbar through the box rows ({@code moveRows}); sneak-use opens the 176 x 211 toolbox menu.
 * Moving a toolbox from the hotbar into the box is refused and extra hotbar toolboxes are
 * dropped with the original red chat messages. NBT compressed over 6000 bytes ejects contents.
 *
 * <p>Deviation: the original two-pass open/closed icon and the crate open/close sounds are not
 * ported; the item uses the closed {@code kit_toolbox} generated model.</p>
 */
public class ToolboxItem extends Item {
    public static final int BOX_SIZE = 24;
    public static final int NBT_LIMIT = 6000;
    public static final String ITEMS_KEY = "items";

    public ToolboxItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (!player.isShiftKeyDown()) {
                moveRows(stack, player);
                player.inventoryMenu.broadcastChanges();
            } else {
                stack.getOrCreateTag().putBoolean("isOpen", true);
                if (player instanceof ServerPlayer serverPlayer) {
                    NetworkHooks.openScreen(serverPlayer, new net.minecraft.world.SimpleMenuProvider(
                            (id, inv, p) -> new ToolboxMenu(id, inv,
                                    new ToolboxInventory(p, p.getItemInHand(hand))),
                            Component.translatable("container.toolBox")), buf -> buf.writeBoolean(hand == InteractionHand.OFF_HAND));
                }
            }
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Click with the toolbox to swap hotbars in/out of the toolbox."));
        tooltip.add(Component.literal("Shift-click with the toolbox to open the toolbox."));
    }

    /** {@code ItemStackUtil.readStacksFromNBT}: {@code null} when the box has no tag at all. */
    @Nullable
    public static ItemStack[] readStacks(@Nullable ItemStack box, int count) {
        if (box == null || !box.hasTag()) return null;
        CompoundTag tag = box.getTag();
        if (tag == null) return null;
        ListTag list = tag.getList(ITEMS_KEY, Tag.TAG_COMPOUND);
        ItemStack[] stacks = new ItemStack[count];
        Arrays.fill(stacks, ItemStack.EMPTY);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag slotNbt = list.getCompound(i);
            int slot = slotNbt.getByte("slot");
            ItemStack loaded = ItemStack.of(slotNbt);
            if (slot >= 0 && slot < count && !loaded.isEmpty()) stacks[slot] = loaded;
        }
        return stacks;
    }

    public static ListTag makeItemsList(ItemStack[] stacks) {
        ListTag list = new ListTag();
        for (int i = 0; i < stacks.length; i++) {
            ItemStack stack = stacks[i];
            if (stack == null || stack.isEmpty()) continue;
            CompoundTag slotNbt = new CompoundTag();
            slotNbt.putByte("slot", (byte) i);
            stack.save(slotNbt);
            list.add(slotNbt);
        }
        return list;
    }

    /** {@code CompressedStreamTools.compress(nbt).length}. */
    public static int compressedSize(CompoundTag tag) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            NbtIo.writeCompressed(tag, out);
            return out.size();
        } catch (IOException e) {
            return 0;
        }
    }

    /** Random-direction item drops used by both the 6kB overflow paths. */
    public static void ejectStacks(Player player, ItemStack[] stacks) {
        Random random = new Random();
        Level level = player.level();
        for (int i = 0; i < stacks.length; i++) {
            ItemStack stack = stacks[i];
            if (stack == null || stack.isEmpty()) continue;
            float f = random.nextFloat() * 0.8F + 0.1F;
            float f1 = random.nextFloat() * 0.8F + 0.1F;
            float f2 = random.nextFloat() * 0.8F + 0.1F;
            ItemStack remaining = stack.copy();
            while (!remaining.isEmpty()) {
                int j1 = random.nextInt(21) + 10;
                if (j1 > remaining.getCount()) j1 = remaining.getCount();
                ItemStack part = remaining.split(j1);
                ItemEntity entity = new ItemEntity(level, player.getX() + f, player.getY() + f1,
                        player.getZ() + f2, part);
                double f3 = 0.05D;
                entity.setDeltaMovement(random.nextGaussian() * f3 + player.getDeltaMovement().x,
                        random.nextGaussian() * f3 + 0.2D + player.getDeltaMovement().y,
                        random.nextGaussian() * f3 + player.getDeltaMovement().z);
                level.addFreshEntity(entity);
            }
            stacks[i] = ItemStack.EMPTY;
        }
    }

    /** Saves the array into a fresh tag, enforcing the 6000 byte compressed limit. */
    public static void saveWithLimit(ItemStack box, ItemStack[] stacks, Player player) {
        CompoundTag tag = new CompoundTag();
        tag.put(ITEMS_KEY, makeItemsList(stacks));
        if (compressedSize(tag) > NBT_LIMIT) {
            player.sendSystemMessage(Component.literal(
                    "Warning: Container NBT exceeds 6kB, contents will be ejected!").withStyle(ChatFormatting.RED));
            ejectStacks(player, stacks);
            box.setTag(new CompoundTag());
        } else {
            box.setTag(tag);
        }
    }

    /** {@code getActiveRows}: rows (0..2) with at least one non-empty slot. */
    public List<Integer> getActiveRows(ItemStack box) {
        ItemStack[] stacks = readStacks(box, BOX_SIZE);
        List<Integer> rows = new ArrayList<>();
        if (stacks == null) return rows;
        for (int row = 0; row < 3; row++) {
            for (int slot = 0; slot < 8; slot++) {
                if (!stacks[row * 8 + slot].isEmpty()) {
                    rows.add(row);
                    break;
                }
            }
        }
        return rows;
    }

    public void moveRows(ItemStack box, Player player) {
        Inventory inv = player.getInventory();
        ItemStack[] endingHotBar = new ItemStack[9];
        Arrays.fill(endingHotBar, ItemStack.EMPTY);
        ItemStack[] stacksToTransferToBox = new ItemStack[8];
        Arrays.fill(stacksToTransferToBox, ItemStack.EMPTY);
        boolean hasToolbox = false;
        int extraToolboxes = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack slot = inv.getItem(i);
            if (!slot.isEmpty() && slot.getItem() == this && i != inv.selected) {
                extraToolboxes++;
                player.drop(slot.copy(), true);
                inv.setItem(i, ItemStack.EMPTY);
            } else if (i == inv.selected) {
                hasToolbox = true;
                endingHotBar[i] = slot;
            } else {
                stacksToTransferToBox[i - (hasToolbox ? 1 : 0)] = slot;
            }
        }
        if (extraToolboxes > 0) {
            String msg = extraToolboxes == 1 ? "You can't toolbox a toolbox... "
                    : "You can't toolbox a toolbox... (x" + extraToolboxes + ")";
            player.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.RED));
        }
        ItemStack[] stacks = readStacks(box, BOX_SIZE);
        ItemStack[] endingStacks = new ItemStack[BOX_SIZE];
        Arrays.fill(endingStacks, ItemStack.EMPTY);
        int lowestActiveIndex = Integer.MAX_VALUE;
        int lowestInactiveIndex = Integer.MAX_VALUE;
        if (stacks != null) {
            List<Integer> activeRows = getActiveRows(box);
            for (int i = 0; i < 3; i++) {
                if (activeRows.contains(i)) lowestActiveIndex = Math.min(i, lowestActiveIndex);
                else lowestInactiveIndex = Math.min(i, lowestInactiveIndex);
            }
            if (lowestInactiveIndex > 2) lowestInactiveIndex = 2;
            else lowestInactiveIndex = Math.max(0, lowestInactiveIndex - 1);
            for (Integer activeRowIndex : activeRows) {
                int activeIndex = 8 * activeRowIndex;
                if (activeRowIndex == lowestActiveIndex) {
                    hasToolbox = false;
                    for (int i = 0; i < 9; i++) {
                        if (i == inv.selected) {
                            hasToolbox = true;
                            continue;
                        }
                        int index = activeIndex + i - (hasToolbox ? 1 : 0);
                        if (index >= 0 && index < stacks.length) endingHotBar[i] = stacks[index];
                    }
                    continue;
                }
                int targetIndex = 8 * (activeRowIndex - 1);
                System.arraycopy(stacks, activeIndex, endingStacks, targetIndex, 8);
            }
        }
        if (stacks == null) lowestInactiveIndex = 0;
        if (lowestInactiveIndex * 8 + 8 <= endingStacks.length) {
            System.arraycopy(stacksToTransferToBox, 0, endingStacks, lowestInactiveIndex * 8, 8);
        }
        for (int i = 0; i < endingHotBar.length; i++) {
            inv.setItem(i, endingHotBar[i] == null ? ItemStack.EMPTY : endingHotBar[i]);
        }
        saveWithLimit(box, endingStacks, player);
    }
}
