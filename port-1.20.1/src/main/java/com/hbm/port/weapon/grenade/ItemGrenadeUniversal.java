package com.hbm.port.weapon.grenade;

import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Port of {@code ItemGrenadeUniversal}.

 * <p>The assembly NBT is unchanged: integer keys {@code shell}, {@code filling}, {@code fuze} and an
 * optional {@code extra}, each holding the original enum ordinal. Missing tags fall back to the
 * original defaults FRAG / HE / S3 / no extra. The port has no player-property draw counter, so the
 * item throws on right click instead of waiting for the shell's 30/43 tick deployment; the draw
 * durations are still exposed by {@link GrenadeShell#drawDuration()}.</p>
 */
public class ItemGrenadeUniversal extends Item {
    public static final String KEY_SHELL = "shell";
    public static final String KEY_FILLING = "filling";
    public static final String KEY_FUZE = "fuze";
    public static final String KEY_EXTRA = "extra";

    public ItemGrenadeUniversal() {
        super(new Item.Properties().stacksTo(64));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return getShell(stack).stackLimit();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(level, player, stack);
        level.addFreshEntity(grenade);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 0.5F, 0.4F / (player.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(GrenadeRegistration.shellItem(getShell(stack)).getDescriptionId())
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable(GrenadeRegistration.fillingItem(getFilling(stack)).getDescriptionId())
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable(GrenadeRegistration.fuzeItem(getFuze(stack)).getDescriptionId())
                .withStyle(ChatFormatting.YELLOW));
        GrenadeExtra extra = getExtra(stack);
        if (extra != null) {
            tooltip.add(Component.translatable(GrenadeRegistration.extraItem(extra).getDescriptionId())
                    .withStyle(ChatFormatting.RED));
        }
    }

    public static GrenadeShell getShell(ItemStack stack) {
        if (stack == null || !stack.hasTag()) return GrenadeShell.FRAG;
        return GrenadeShell.byOrdinal(stack.getTag().getInt(KEY_SHELL));
    }

    public static GrenadeFilling getFilling(ItemStack stack) {
        if (stack == null || !stack.hasTag()) return GrenadeFilling.HE;
        return GrenadeFilling.byOrdinal(stack.getTag().getInt(KEY_FILLING));
    }

    public static GrenadeFuze getFuze(ItemStack stack) {
        if (stack == null || !stack.hasTag()) return GrenadeFuze.S3;
        return GrenadeFuze.byOrdinal(stack.getTag().getInt(KEY_FUZE));
    }

    public static GrenadeExtra getExtra(ItemStack stack) {
        if (stack == null || !stack.hasTag() || !stack.getTag().contains(KEY_EXTRA)) return null;
        return GrenadeExtra.byOrdinal(stack.getTag().getInt(KEY_EXTRA));
    }

    public static ItemStack make(GrenadeShell shell, GrenadeFilling filling, GrenadeFuze fuze) {
        return make(shell, filling, fuze, null, 1);
    }

    public static ItemStack make(GrenadeShell shell, GrenadeFilling filling, GrenadeFuze fuze,
            GrenadeExtra extra) {
        return make(shell, filling, fuze, extra, 1);
    }

    /** The original {@code ItemGrenadeUniversal.make}: same keys, same ordinals, same defaults. */
    public static ItemStack make(GrenadeShell shell, GrenadeFilling filling, GrenadeFuze fuze,
            GrenadeExtra extra, int amount) {
        ItemStack stack = new ItemStack(GrenadeRegistration.GRENADE_UNIVERSAL.get(), amount);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(KEY_SHELL, shell.ordinal());
        tag.putInt(KEY_FILLING, filling.ordinal());
        tag.putInt(KEY_FUZE, fuze.ordinal());
        if (extra != null) tag.putInt(KEY_EXTRA, extra.ordinal());
        return stack;
    }
}
