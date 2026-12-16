package com.hbm.port.api.upgrade;

import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

/**
 * Port of {@code com.hbm.tileentity.IUpgradeInfoProvider}. A machine that accepts
 * {@code MachineUpgradeItem}s implements this interface, {@code getValidUpgrades()} returns
 * the per-type level caps the {@link UpgradeManagerNT} enforces, and the two info methods
 * produce the original tooltip/GUI lines verbatim (including the {@code §} colour codes).
 * Lines are plain strings exactly like the original; the item tooltip turns them into
 * components at the client boundary.
 */
public interface IUpgradeInfoProvider {

    /** If any of the automated display stuff should be applied for this upgrade. A level of 0 is used by the GUI's indicator, as opposed to the item tooltips. */
    boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo);

    void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo);

    HashMap<UpgradeType, Integer> getValidUpgrades();

    String KEY_ACID = "upgrade.acid";
    String KEY_BURN = "upgrade.burn";
    String KEY_CONSUMPTION = "upgrade.consumption";
    String KEY_COOLANT_CONSUMPTION = "upgrade.coolantConsumption";
    String KEY_DELAY = "upgrade.delay";
    String KEY_SPEED = "upgrade.speed";
    String KEY_EFFICIENCY = "upgrade.efficiency";
    String KEY_PRODUCTIVITY = "upgrade.productivity";
    String KEY_FORTUNE = "upgrade.fortune";
    String KEY_RANGE = "upgrade.range";

    /** Original {@code I18nUtil.resolveKey}: the translation of {@code key} with {@code args} substituted. */
    static String resolveKey(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** Original {@code BobMathUtil.getBlink()}. */
    static boolean getBlink() {
        return System.currentTimeMillis() % 1000 < 500;
    }

    /** The original overdrive line: blinking red/dark gray {@code YES}. */
    static String blinkYes() {
        return (getBlink() ? ChatFormatting.RED : ChatFormatting.DARK_GRAY) + "YES";
    }

    /**
     * Original {@code getStandardLabel(Block)}: {@code EnumChatFormatting.GREEN.YELLOW} is a
     * static-field access through the GREEN constant, i.e. simply YELLOW. The port resolves
     * the block's description id, which already is its name key (no {@code .name} suffix).
     */
    static String getStandardLabel(Block block) {
        return getStandardLabel(block.getDescriptionId());
    }

    static String getStandardLabel(String descriptionId) {
        return ChatFormatting.YELLOW + ">>> " + resolveKey(descriptionId) + " <<<";
    }

    /**
     * Port of {@code GuiInfoContainer.getUpgradeInfo}: the title line plus one line per
     * type {@link #canProvideInfo} accepts, in {@code UpgradeType} declaration order.
     * Types other than SPEED/POWER/EFFECT/AFTERBURN/OVERDRIVE produce no line, exactly
     * like the original switch.
     */
    static List<String> getUpgradeInfo(Object tile) {
        List<String> lines = new ArrayList<>();
        if (tile instanceof IUpgradeInfoProvider provider) {
            int[] levels = infoLevels(provider);
            lines.add(resolveKey("upgrade.gui.title"));
            appendUpgradeInfo(lines, levels);
        }
        return lines;
    }

    /**
     * Server-side caps for the GUI info panel, indexed like {@code UpgradeType.values()}:
     * {@code -1} when {@link #canProvideInfo} rejects the type, otherwise the provider's
     * {@code getValidUpgrades()} level. Synced through {@code ContainerData} so the client screen
     * can rebuild the exact {@code GuiInfoContainer.getUpgradeInfo} lines without the tile entity.
     */
    static int[] infoLevels(IUpgradeInfoProvider provider) {
        UpgradeType[] types = UpgradeType.values();
        int[] levels = new int[types.length];
        HashMap<UpgradeType, Integer> valid = provider.getValidUpgrades();
        for (int i = 0; i < types.length; i++) {
            levels[i] = provider.canProvideInfo(types[i], 0, false) ? valid.getOrDefault(types[i], 0) : -1;
        }
        return levels;
    }

    /** Client half: {@code GuiInfoContainer.getUpgradeInfo} from the synced {@link #infoLevels} array. */
    static List<String> getUpgradeInfo(int[] levels) {
        List<String> lines = new ArrayList<>();
        if (levels == null || levels.length != UpgradeType.values().length) return lines;
        lines.add(resolveKey("upgrade.gui.title"));
        appendUpgradeInfo(lines, levels);
        return lines;
    }

    private static void appendUpgradeInfo(List<String> lines, int[] levels) {
        for (UpgradeType type : UpgradeType.values()) {
            int maxLevel = levels[type.ordinal()];
            if (maxLevel < 0) continue;
            switch (type) {
                case SPEED -> lines.add(resolveKey("upgrade.gui.speed", maxLevel));
                case POWER -> lines.add(resolveKey("upgrade.gui.power", maxLevel));
                case EFFECT -> lines.add(resolveKey("upgrade.gui.effectiveness", maxLevel));
                case AFTERBURN -> lines.add(resolveKey("upgrade.gui.afterburner", maxLevel));
                case OVERDRIVE -> lines.add(resolveKey("upgrade.gui.overdrive", maxLevel));
                default -> { }
            }
        }
    }
}
