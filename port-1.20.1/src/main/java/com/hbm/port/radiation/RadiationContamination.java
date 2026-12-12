package com.hbm.port.radiation;

import com.hbm.port.material.hazmat.HazmatProtection;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;

/**
 * Radiation part of {@code ContaminationUtil}. Only {@code HazardType.RADIATION} exists in this
 * slice; the {@link ContaminationType} values kept here are the two the radiation systems use.
 *
 * <p>{@link #calculateRadiationMod} is the original {@code 10^-resistance}, with the resistance
 * summed from the port's {@link HazmatProtection} pieces. The original also registered small
 * coefficients for iron, gold, steel, titanium and cobalt armour, armour cladding, the Pu-238
 * player UUID bonus and the radx potion; none of those systems is part of this slice, so a player
 * wearing only ordinary armour has resistance 0 here. A full hazmat suit still totals the original
 * 0.6, red 1.0, grey 2.0 or PaA 1.7 coefficient.</p>
 */
public final class RadiationContamination {
    /** The contamination modes used by radiation sources in this slice. */
    public enum ContaminationType {
        /** Original CREATIVE: blocked by creative mode, still applies armour resistance. */
        CREATIVE,
        /** Original RAD_BYPASS: blocked by creative mode, ignores armour resistance. */
        RAD_BYPASS
    }

    /** {@code ContaminationUtil.calculateRadiationMod}. */
    public static float calculateRadiationMod(LivingEntity entity) {
        if (entity instanceof Player player) {
            return (float) Math.pow(10D, -HazmatProtection.getRadiationResistance(player));
        }
        return 1F;
    }

    /** {@code ContaminationUtil.getRads}. */
    public static float getRads(Entity entity) {
        if (!(entity instanceof LivingEntity living) || isRadImmune(living)) return 0F;
        return EntityRadiation.getRadiation(living);
    }

    /**
     * {@code ContaminationUtil.isRadImmune}. The unported original classes (nuclear creeper,
     * quackos) are absent; the vanilla equivalents of the remaining list are checked directly.
     * The original mutation-potion exemption has no equivalent because that potion is not ported.
     */
    public static boolean isRadImmune(Entity entity) {
        if (entity instanceof IRadiationImmune) return true;
        return entity instanceof Zombie || entity instanceof Skeleton
                || entity instanceof MushroomCow || entity instanceof Ocelot;
    }

    /**
     * {@code ContaminationUtil.contaminate} for radiation. The environmental counter is increased
     * before any immunity/creative/grace check, exactly like the original, so the geiger reading
     * still sees the environment while the entity itself stays clean.
     */
    public static boolean contaminate(LivingEntity entity, ContaminationType type, float amount) {
        EntityRadiation.setRadEnv(entity, EntityRadiation.getRadEnv(entity) + amount);

        if (entity instanceof Player player) {
            if (player.isCreative()) return false;
            if (player.tickCount < 200) return false;
        }

        if (isRadImmune(entity)) return false;

        EntityRadiation.incrementRadiation(entity, amount * (type == ContaminationType.RAD_BYPASS
                ? 1F : calculateRadiationMod(entity)));
        return true;
    }

    /** {@code ContaminationUtil.printGeigerData}. */
    public static void printGeigerData(Player player) {
        double entityRad = ((int) (EntityRadiation.getRadiation(player) * 10D)) / 10D;
        double chunkRad = ((int) (RadiationData.get(player.level(), (int) Math.floor(player.getX()),
                (int) Math.floor(player.getY()), (int) Math.floor(player.getZ())) * 10D)) / 10D;
        double envRad = ((int) (EntityRadiation.getRadBuf(player) * 10D)) / 10D;
        double resistance = ((int) (10000D - calculateRadiationMod(player) * 10000D)) / 100D;
        double resistanceCoefficient = ((int) (HazmatProtection.getRadiationResistance(player) * 100D)) / 100D;

        ChatFormatting radColor = entityRad < 200 ? ChatFormatting.GREEN
                : entityRad < 400 ? ChatFormatting.YELLOW
                : entityRad < 600 ? ChatFormatting.GOLD
                : entityRad < 800 ? ChatFormatting.RED
                : entityRad < 1000 ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GRAY;
        ChatFormatting resistanceColor = resistanceCoefficient > 0 ? ChatFormatting.GREEN : ChatFormatting.WHITE;

        player.displayClientMessage(Component.literal("===== \u2622 ").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("geiger.title").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" \u2622 =====").withStyle(ChatFormatting.GOLD)), false);
        player.displayClientMessage(Component.translatable("geiger.chunkRad").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" " + chunkRad + " RAD/s").withStyle(getPrefixFromRad(chunkRad))), false);
        player.displayClientMessage(Component.translatable("geiger.envRad").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" " + envRad + " RAD/s").withStyle(getPrefixFromRad(envRad))), false);
        player.displayClientMessage(Component.translatable("geiger.playerRad").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" " + entityRad + " RAD").withStyle(radColor)), false);
        player.displayClientMessage(Component.translatable("geiger.playerRes").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" " + resistance + "% (" + resistanceCoefficient + ")")
                        .withStyle(resistanceColor)), false);
    }

    /** {@code ContaminationUtil.printDosimeterData}. */
    public static void printDosimeterData(Player player) {
        double envRad = ((int) (EntityRadiation.getRadBuf(player) * 10D)) / 10D;
        boolean limited = false;
        if (envRad > 3.6D) {
            envRad = 3.6D;
            limited = true;
        }

        player.displayClientMessage(Component.literal("===== \u2622 ").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("geiger.title.dosimeter").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" \u2622 =====").withStyle(ChatFormatting.GOLD)), false);
        player.displayClientMessage(Component.translatable("geiger.envRad").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" " + (limited ? ">" : "") + envRad + " RAD/s")
                        .withStyle(getPrefixFromRad(envRad))), false);
    }

    /** {@code ContaminationUtil.getPreffixFromRad} (the original typo is not carried over). */
    public static ChatFormatting getPrefixFromRad(double rads) {
        if (rads == 0D) return ChatFormatting.GREEN;
        if (rads < 1D) return ChatFormatting.YELLOW;
        if (rads < 10D) return ChatFormatting.GOLD;
        if (rads < 100D) return ChatFormatting.RED;
        if (rads < 1000D) return ChatFormatting.DARK_RED;
        return ChatFormatting.DARK_GRAY;
    }

    private RadiationContamination() { }
}
