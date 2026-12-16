package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.material.armor.powered.PoweredArmorHandler;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code JetpackRegular}, {@code JetpackVectorized}, {@code JetpackBooster} and
 * {@code JetpackBreak} ({@code JetpackFueledBase}/{@code JetpackBase}): chestplate armor mods
 * with the original fluid, tank size, thrust formulas, fuel-use intervals, tooltips and
 * {@code item.jetpackTank} refuelling surface. Updates persist through
 * {@link ArmorModHandler#applyMod(ItemStack, ItemStack)} because port mod stacks are stored in
 * the armour piece's NBT.
 */
public class JetpackItem extends ArmorModItem implements FueledJetpack {
    public enum Kind {
        FLY("jetpack_fly", HbmFluids.KEROSENE, 12_000, List.of(
                "Regular jetpack for simple upwards momentum.")),
        BREAK("jetpack_break", HbmFluids.KEROSENE, 12_000, List.of(
                "Regular jetpack that will automatically hover mid-air.",
                "Sneaking will stop hover mode.",
                "Hover mode will consume less fuel and increase air-mobility.")),
        VECTOR("jetpack_vector", HbmFluids.KEROSENE, 16_000, List.of(
                "High-mobility jetpack.",
                "Higher fuel consumption.")),
        BOOST("jetpack_boost", HbmFluids.BALEFIRE, 32_000, List.of(
                "High-powered vectorized jetpack.",
                "Highly increased fuel consumption."));

        public final String id;
        public final HbmFluid fuel;
        public final int maxFuel;
        public final List<String> description;

        Kind(String id, HbmFluid fuel, int maxFuel, List<String> description) {
            this.id = id;
            this.fuel = fuel;
            this.maxFuel = maxFuel;
            this.description = description;
        }
    }

    public static final String KEY_FUEL = "fuel";
    private final Kind kind;

    public JetpackItem(Kind kind) {
        super(ArmorModHandler.plate_only, false, true, false, false);
        this.kind = kind;
    }

    public Kind kind() { return this.kind; }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (!(entity instanceof Player player)) return;
        ItemStack jetpack = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (jetpack == null) return;
        onArmorTick(player, jetpack);
        ArmorModHandler.applyMod(armor, jetpack);
    }

    /** {@code JetpackFueledBase.onArmorTick} of each of the four original subclasses. */
    public void onArmorTick(Player player, ItemStack stack) {
        if (stack.isEmpty() || this.getFuel(stack) <= 0) return;
        boolean enabled = PoweredArmorHandler.isJetpackEnabled(player);
        boolean active = PoweredArmorHandler.isJetpackActive(player);

        if (this.kind == Kind.BREAK) {
            boolean triesHover = player.isShiftKeyDown() && active;
            boolean shouldHover = triesHover || !player.isShiftKeyDown();
            if (active && !triesHover) {
                player.resetFallDistance();
                Vec3 motion = player.getDeltaMovement();
                if (motion.y < 0.4D) player.setDeltaMovement(motion.x, motion.y + 0.1D, motion.z);
                HbmSounds.playAt(player, "weapon.flamethrowerShoot", 0.25F, 1.5F);
                this.useUpFuel(player, stack, 5);
            } else if (shouldHover && !player.onGround() && enabled) {
                player.resetFallDistance();
                Vec3 motion = player.getDeltaMovement();
                double y = motion.y;
                if (y < -1D) y += 0.2D;
                else if (y < -0.1D) y += 0.1D;
                else if (y < 0D) y = 0D;
                player.setDeltaMovement(motion.x * 1.025D, y, motion.z * 1.025D);
                HbmSounds.playAt(player, "weapon.flamethrowerShoot", 0.25F, 1.5F);
                this.useUpFuel(player, stack, 10);
            }
            return;
        }

        if (!active) return;
        Vec3 motion = player.getDeltaMovement();
        switch (this.kind) {
            case FLY -> {
                player.resetFallDistance();
                if (motion.y < 0.4D) player.setDeltaMovement(motion.x, motion.y + 0.1D, motion.z);
                HbmSounds.playAt(player, "weapon.flamethrowerShoot", 0.25F, 1.5F);
                this.useUpFuel(player, stack, 5);
            }
            case VECTOR -> {
                if (motion.y < 0.4D) motion = motion.add(0D, 0.1D, 0D);
                Vec3 look = player.getLookAngle();
                if (motion.length() < 2D) {
                    motion = motion.add(look.x * 0.1D, look.y * 0.1D, look.z * 0.1D);
                    if (look.y > 0D) player.resetFallDistance();
                }
                player.setDeltaMovement(motion);
                HbmSounds.playAt(player, "weapon.flamethrowerShoot", 0.25F, 1.5F);
                this.useUpFuel(player, stack, 3);
            }
            case BOOST -> {
                if (motion.y < 0.6D) motion = motion.add(0D, 0.1D, 0D);
                Vec3 look = player.getLookAngle();
                if (motion.length() < 5D) {
                    motion = motion.add(look.x * 0.25D, look.y * 0.25D, look.z * 0.25D);
                    if (look.y > 0D) player.resetFallDistance();
                }
                player.setDeltaMovement(motion);
                HbmSounds.playAt(player, "weapon.flamethrowerShoot", 0.25F, 1.0F);
                this.useUpFuel(player, stack, 1);
            }
            default -> { }
        }
    }

    /** Original {@code useUpFuel}: one micro-bucket every {@code rate} player ticks. */
    private void useUpFuel(Player player, ItemStack stack, int rate) {
        if (player.tickCount % rate == 0) setFuel(stack, getFuel(stack) - 1);
    }

    @Override
    public boolean acceptsFluid(HbmFluid fluid, ItemStack stack) {
        return fluid == this.kind.fuel;
    }

    @Override
    public int tryFill(HbmFluid fluid, int amount, ItemStack stack) {
        if (!acceptsFluid(fluid, stack)) return amount;
        int fill = getFuel(stack);
        int toFill = Math.min(amount, this.kind.maxFuel - fill);
        if (toFill <= 0) return amount;
        setFuel(stack, fill + toFill);
        return amount - toFill;
    }

    @Override
    public int getFuel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(KEY_FUEL);
    }

    @Override
    public void setFuel(ItemStack stack, int fuel) {
        stack.getOrCreateTag().putInt(KEY_FUEL, fuel);
    }

    @Override
    public int getMaxFuel(ItemStack stack) {
        return this.kind.maxFuel;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String line : this.kind.description) tooltip.add(Component.literal(line));
        tooltip.add(Component.literal(Component.translatable(this.kind.fuel.getUnlocalizedName()).getString()
                + ": " + this.getFuel(stack) + "mB / " + this.kind.maxFuel + "mB")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.empty());
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Can be worn on its own!").withStyle(ChatFormatting.GOLD));
    }
}
