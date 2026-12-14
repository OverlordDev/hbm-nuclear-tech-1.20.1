package com.hbm.port.block.crate;

import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.sound.HbmSounds;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

final class StorageCrateItem extends BlockItem {
    private final int size;

    StorageCrateItem(BlockStorageCrate block) {
        super(block, new Properties());
        size = block.size;
    }

    static void readSlots(Container inventory, CompoundTag tag) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            String key = "slot" + i;
            inventory.setItem(i, tag.contains(key) ? ItemStack.of(tag.getCompound(key)) : ItemStack.EMPTY);
        }
    }

    static void writeSlots(Container inventory, CompoundTag tag) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            String key = "slot" + i;
            ItemStack item = inventory.getItem(i);
            if (item.isEmpty()) tag.remove(key);
            else tag.put(key, item.save(new CompoundTag()));
        }
    }

    static boolean tooLarge(ItemStack stack, Player player) {
        if (!stack.hasTag()) return false;
        try {
            var stream = new ByteArrayOutputStream();
            NbtIo.writeCompressed(stack.getTag(), stream);
            if (stream.size() <= 6000) return false;
        } catch (IOException ignored) {
            // An unserializable inventory should also be ejected.
        }
        player.displayClientMessage(Component.literal("Warning: Container NBT exceeds 6kB, contents will be ejected!")
                .withStyle(ChatFormatting.RED), false);
        return true;
    }

    static boolean matchesKey(ItemStack item, CompoundTag tag, boolean placed) {
        var id = ForgeRegistries.ITEMS.getKey(item.getItem());
        if (placed && id != null && id.toString().equals("hbm:key_red")) return true;
        return item.getItem() instanceof ItemKeyPin && (placed || item.hasTag()) && ItemKeyPin.getPins(item) == tag.getInt("lock");
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (CrateRegistration.OPEN_HELD.get() && context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!CrateRegistration.OPEN_HELD.get() || stack.getCount() != 1) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            CompoundTag tag = stack.getOrCreateTag();
            if (tag.contains("lock") && player.getInventory().items.stream().noneMatch(item -> matchesKey(item, tag, false))) {
                return InteractionResultHolder.fail(stack);
            }
            CrateEntity.spiders(player, player.position(), tag);
            CrateMenu.open(player, held(player, hand), stack.getHoverName(), hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    SimpleContainer held(Player player, InteractionHand hand) {
        ItemStack target = player.getItemInHand(hand);
        CompoundTag tag = target.getOrCreateTag();
        tag.putLong("stacklock", player.getRandom().nextLong());
        SimpleContainer inventory = new SimpleContainer(size) {
            @Override public boolean stillValid(Player user) { return user.getItemInHand(hand) == target; }
            @Override public void startOpen(Player user) { HbmSounds.playAt(user, "block.crateOpen", 1, .8F); }
            @Override public void stopOpen(Player user) {
                HbmSounds.playAt(user, "block.crateClose", 1, .8F);
                writeSlots(this, tag);
                if (tooLarge(target, user)) {
                    Containers.dropContents(user.level(), user.blockPosition(), this);
                    target.setTag(null);
                } else {
                    tag.remove("stacklock");
                    if (tag.isEmpty()) target.setTag(null);
                    else tag.putLong("stacklock", user.getRandom().nextLong());
                }
            }
        };
        readSlots(inventory, tag);
        inventory.addListener(container -> {
            writeSlots(container, tag);
            tag.putLong("stacklock", player.getRandom().nextLong());
        });
        return inventory;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (!stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        boolean locked = tag.contains("lock");
        if (locked) lines.add(Component.literal("This container is locked.").withStyle(ChatFormatting.RED));
        if (tag.getBoolean("spiders")) {
            lines.add(Component.literal("Skittering emanates from within...").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return;
        }
        int count = 0;
        for (int i = 0; i < size; i++) {
            if (!tag.contains("slot" + i)) continue;
            if (++count > 10 || locked) continue;
            if (count == 1) lines.add(Component.literal("Contains:").withStyle(ChatFormatting.AQUA));
            ItemStack item = ItemStack.of(tag.getCompound("slot" + i));
            lines.add(Component.literal(" - ").append(item.getHoverName()).append(item.getCount() > 1 ? " x" + item.getCount() : "").withStyle(ChatFormatting.AQUA));
        }
        if (locked) lines.add(Component.literal(count > 0 ? "It feels heavy..." : "It feels empty...").withStyle(ChatFormatting.YELLOW));
        else if (count > 10) lines.add(Component.literal("...and " + (count - 10) + " more.").withStyle(ChatFormatting.AQUA));
    }
}
