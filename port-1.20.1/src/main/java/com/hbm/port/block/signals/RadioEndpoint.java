package com.hbm.port.block.signals;

import com.hbm.port.machine.rbmk.RbmkControlEntity;
import com.hbm.port.machine.rbmk.RbmkControlManualEntity;
import com.hbm.port.machine.rbmk.RbmkTerminalEntity;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Original VAL:/FUN: contracts and adapters for machines predating this slice. */
public final class RadioEndpoint {
    public interface Provider { String provideRORValue(String name); }
    public interface Interactive { void runRORFunction(String name, String[] params); }

    public static Provider reader(BlockEntity tile) {
        if (tile instanceof Provider provider) return provider;
        if (tile instanceof RbmkControlEntity rods) {
            return key -> key.equals("VAL:extraction") ? Integer.toString((int) (rods.level * 100)) : null;
        }
        return null;
    }

    public static Interactive controller(BlockEntity tile) {
        if (tile instanceof com.hbm.port.block.pneumatic.PneumaticEntity pneumatic) {
            return pneumatic.isExporter() ? pneumatic : null;
        }
        if (tile instanceof Interactive target) return target;
        if (tile instanceof RbmkControlManualEntity rods) return (key, args) -> {
            if (args.length == 0) return;
            int percent = number(args[0]);
            if (key.equals("FUN:setrods") && percent >= 0 && percent <= 100) rods.setTarget(percent / 100D);
            else if (key.equals("FUN:extendrods") && percent >= -100 && percent <= 100) {
                rods.setTarget(Mth.clamp(rods.targetLevel + percent / 100D, 0D, 1D));
            } else return;
            rods.setChanged();
        };
        if (tile instanceof RbmkTerminalEntity terminal) return (key, args) -> {
            String text = String.join(" ", args);
            if (key.equals("FUN:clear")) Arrays.fill(terminal.history, "");
            else if (key.equals("FUN:write")) terminal.push(text);
            else if (key.equals("FUN:submit")) terminal.eval(text);
            else if (key.startsWith("FUN:set")) {
                int line = number(key.substring(7));
                if (line >= 1 && line <= 17) terminal.history[line - 1] = text;
            } else return;
            terminal.setChanged();
        };
        return null;
    }

    private static int number(String text) {
        try { return Integer.parseInt(text); }
        catch (NumberFormatException ex) { return (int) Math.round(Double.parseDouble(text)); }
    }

    public static void dispatch(Interactive target, String message) {
        String[] parts = message.split("!");
        if (parts.length == 0 || parts.length > 2 || parts[0].isEmpty()) return;
        try {
            target.runRORFunction("FUN:" + parts[0].toLowerCase(Locale.US), parts.length == 1 ? new String[0] : parts[1].split(":"));
        } catch (IllegalArgumentException ignored) { } // Malformed ROR parameter.
    }
}
