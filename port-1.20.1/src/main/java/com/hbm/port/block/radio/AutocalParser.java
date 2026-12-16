package com.hbm.port.block.radio;

import com.hbm.port.api.rtty.RTTYSystem;
import java.util.HashMap;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.module.IParse}, {@code ParseMSES1} and {@code ParseMSES1Ext1}
 * (MS-ES1 / MS-ES1 FEID v1.1) with the original server config defaults.
 */
final class AutocalParser {
    static final int AUTOCAL_MAX_CLOCK = 20;
    static final int MAX_BUFFER_LENGTH = 256;
    static final int MAX_STACK_SIZE = 256;

    enum StatementReturn {
        OK(false), UNRECOGNIZED_COMMAND(true), END_TICK(false), SHUTDOWN(false), SKIP(false), UNDEFINED(true),
        STACK_EXCEEDED(true), PARAMETER_MISSING(true), PARAMETER_OOB(true), PARAMETER_PARSE_ERROR(true),
        NO_DESTINATION(true), ARITHMETIC_EXCEPTION(true), BUFFER_EMPTY(true);

        final boolean error;

        StatementReturn(boolean error) {
            this.error = error;
        }
    }

    static final class Context {
        Level world;
        CompoundTag variables = new CompoundTag();
        HashMap<String, Integer> jmp = new HashMap<>();
        private String buffer = "";
        private final String[] stack = new String[MAX_STACK_SIZE];
        private int stackSize = 0;
        String splitString = ";";
        int clockSpeed = 1;
        int current = 0;

        Context(Level world) {
            this.world = world;
            for (int i = 0; i < stack.length; i++) stack[i] = "";
        }

        String readBuffer() { return buffer; }

        boolean writeBuffer(String value) {
            if (value.length() > MAX_BUFFER_LENGTH) {
                buffer = value.substring(0, MAX_BUFFER_LENGTH);
                return false;
            }
            buffer = value;
            return true;
        }

        boolean push(String line) {
            if (stackSize >= stack.length) return false;
            if (line.length() > MAX_BUFFER_LENGTH) line = line.substring(0, MAX_BUFFER_LENGTH);
            stack[stackSize] = line;
            stackSize++;
            return true;
        }

        String pop() {
            if (stackSize <= 0) return null;
            if (stackSize > stack.length) stackSize = stack.length;
            String ret = stack[stackSize - 1];
            stack[stackSize - 1] = "";
            stackSize--;
            return ret;
        }

        String peek() {
            if (stackSize <= 0) return null;
            if (stackSize > stack.length) stackSize = stack.length;
            return stack[stackSize - 1];
        }

        void turnOff() {
            clockSpeed = 1;
            current = 0;
            buffer = "";
            if (!variables.getAllKeys().isEmpty()) variables = new CompoundTag();
        }

        void readFromNBT(CompoundTag tag, String[] script) {
            current = tag.getInt("current");
            clockSpeed = tag.getInt("clockSpeed");
            buffer = tag.getString("buffer");
            splitString = tag.getString("splitString");
            variables = tag.getCompound("variables").copy();
            stackSize = tag.getInt("stackSize");
            for (int i = 0; i < stack.length; i++) stack[i] = tag.getString("st" + i);
            for (int i = 0; i < script.length; i++) generateJumpPoints(this, script[i], i);
        }

        void writeToNBT(CompoundTag tag) {
            tag.putInt("current", current);
            tag.putInt("clockSpeed", clockSpeed);
            tag.putString("buffer", buffer);
            tag.putString("splitString", splitString);
            tag.put("variables", variables.copy());
            tag.putInt("stackSize", stackSize);
            for (int i = 0; i < stack.length; i++) tag.putString("st" + i, stack[i]);
        }
    }

    static StatementReturn eval(Context ctx, String line) {
        String lower = line.toLowerCase(Locale.US);

        if (lower.startsWith("splitter ")) {
            if (line.length() <= 9) return StatementReturn.PARAMETER_MISSING;
            ctx.splitString = substitute(ctx, line.substring(9), false);
            return StatementReturn.OK;
        }
        if (lower.startsWith("split ")) {
            if (line.length() <= 6) return StatementReturn.PARAMETER_MISSING;
            try {
                int index = Integer.parseInt(substitute(ctx, line.substring(6), true));
                if (index < 1) return StatementReturn.PARAMETER_OOB;
                String[] frags = ctx.readBuffer().split(Pattern.quote(ctx.splitString));
                if (index > frags.length) return StatementReturn.PARAMETER_OOB;
                ctx.writeBuffer(frags[index - 1]);
                return StatementReturn.OK;
            } catch (Throwable ex) {
                return StatementReturn.PARAMETER_PARSE_ERROR;
            }
        }
        if (lower.equals("splitcount")) {
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            String[] frags = ctx.readBuffer().split(Pattern.quote(ctx.splitString));
            ctx.writeBuffer(frags.length + "");
            return StatementReturn.OK;
        }
        if (lower.equals("push")) {
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            return ctx.push(ctx.readBuffer()) ? StatementReturn.OK : StatementReturn.STACK_EXCEEDED;
        }
        if (lower.startsWith("push ")) {
            if (line.length() <= 5) return StatementReturn.PARAMETER_MISSING;
            return ctx.push(substitute(ctx, line.substring(5), false)) ? StatementReturn.OK : StatementReturn.STACK_EXCEEDED;
        }
        if (lower.equals("pop")) {
            String val = ctx.pop();
            if (val == null) return StatementReturn.UNDEFINED;
            ctx.writeBuffer(val);
            return StatementReturn.OK;
        }
        if (lower.equals("peek")) {
            String val = ctx.peek();
            if (val == null) return StatementReturn.UNDEFINED;
            ctx.writeBuffer(val);
            return StatementReturn.OK;
        }
        if (lower.equals("length")) {
            ctx.writeBuffer("" + ctx.readBuffer().length());
            return StatementReturn.OK;
        }
        if (lower.startsWith("first ")) {
            if (line.length() <= 6) return StatementReturn.PARAMETER_MISSING;
            try {
                int length = Integer.parseInt(substitute(ctx, line.substring(6), true));
                int max = ctx.readBuffer().length();
                if (length > max) length = max;
                ctx.writeBuffer(ctx.readBuffer().substring(0, length));
                return StatementReturn.OK;
            } catch (Exception ex) {
                return StatementReturn.PARAMETER_PARSE_ERROR;
            }
        }
        if (lower.startsWith("last ")) {
            if (line.length() <= 5) return StatementReturn.PARAMETER_MISSING;
            try {
                int length = Integer.parseInt(substitute(ctx, line.substring(5), true));
                int max = ctx.readBuffer().length();
                if (length > max) length = max;
                ctx.writeBuffer(ctx.readBuffer().substring(max - length, max));
                return StatementReturn.OK;
            } catch (Exception ex) {
                return StatementReturn.PARAMETER_PARSE_ERROR;
            }
        }
        if (lower.startsWith("poll ")) {
            if (line.length() <= 5) return StatementReturn.PARAMETER_MISSING;
            RTTYSystem.Channel chan = RadioBus.listen(ctx.world, substitute(ctx, line.substring(5), false));
            if (chan != null && chan.signal != null && chan.timeStamp >= ctx.world.getGameTime() - 1) {
                ctx.writeBuffer(chan.signal + "");
            }
            return StatementReturn.OK;
        }
        if (lower.equals("worldtime")) {
            ctx.writeBuffer("" + ctx.world.getGameTime());
            return StatementReturn.OK;
        }
        return evalMsEs1(ctx, line, lower);
    }

    private static StatementReturn evalMsEs1(Context ctx, String line, String lower) {
        if (line.isEmpty() || lower.startsWith("dest ") || lower.startsWith("# ")) return StatementReturn.SKIP;
        if (lower.equals("nop")) return StatementReturn.OK;

        if (lower.startsWith("clockspeed ")) {
            if (line.length() <= 11) return StatementReturn.PARAMETER_MISSING;
            try {
                int speed = Integer.parseInt(line.substring(11));
                if (speed < 1 || speed > AUTOCAL_MAX_CLOCK) return StatementReturn.PARAMETER_OOB;
                ctx.clockSpeed = speed;
            } catch (Throwable ex) {
                return StatementReturn.PARAMETER_PARSE_ERROR;
            }
            return StatementReturn.SKIP;
        }
        if (lower.startsWith("jmp ")) {
            if (line.length() <= 4) return StatementReturn.PARAMETER_MISSING;
            String key = substitute(ctx, line.substring(4), false);
            if (ctx.jmp.containsKey(key)) {
                ctx.current = ctx.jmp.get(key);
                return StatementReturn.OK;
            }
            return StatementReturn.NO_DESTINATION;
        }
        if (lower.startsWith("jmpif ")) {
            if (line.length() <= 6) return StatementReturn.PARAMETER_MISSING;
            if (!ctx.readBuffer().equals("true")) return StatementReturn.OK;
            String key = substitute(ctx, line.substring(6), false);
            if (ctx.jmp.containsKey(key)) {
                ctx.current = ctx.jmp.get(key);
                return StatementReturn.OK;
            }
            return StatementReturn.NO_DESTINATION;
        }
        if (lower.startsWith("jmpnot ")) {
            if (line.length() <= 7) return StatementReturn.PARAMETER_MISSING;
            if (ctx.readBuffer().equals("true")) return StatementReturn.OK;
            String key = substitute(ctx, line.substring(7), false);
            if (ctx.jmp.containsKey(key)) {
                ctx.current = ctx.jmp.get(key);
                return StatementReturn.OK;
            }
            return StatementReturn.NO_DESTINATION;
        }
        if (lower.equals("endtick")) return StatementReturn.END_TICK;
        if (lower.equals("shutdown")) return StatementReturn.SHUTDOWN;

        if (lower.startsWith("load ")) {
            if (line.length() <= 5) return StatementReturn.PARAMETER_MISSING;
            ctx.writeBuffer(ctx.variables.getString(line.substring(5)));
            return StatementReturn.OK;
        }
        if (lower.startsWith("save ")) {
            if (line.length() <= 5) return StatementReturn.PARAMETER_MISSING;
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            ctx.variables.putString(line.substring(5), ctx.readBuffer());
            return StatementReturn.OK;
        }
        if (lower.startsWith("buffer ")) {
            if (line.length() <= 7) return StatementReturn.PARAMETER_MISSING;
            ctx.writeBuffer(line.substring(7));
            return StatementReturn.OK;
        }
        if (lower.startsWith("eval ")) {
            if (line.length() <= 5) return StatementReturn.PARAMETER_MISSING;
            try {
                ctx.writeBuffer("" + RadioCalculator.evaluateExpression(substitute(ctx, line.substring(5), true)));
            } catch (Throwable ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.equals("eval")) {
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            try {
                ctx.writeBuffer("" + RadioCalculator.evaluateExpression(substitute(ctx, ctx.readBuffer(), true)));
            } catch (Throwable ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.startsWith("evalr ")) {
            if (line.length() <= 6) return StatementReturn.PARAMETER_MISSING;
            try {
                ctx.writeBuffer("" + (int) Math.round(RadioCalculator.evaluateExpression(substitute(ctx, line.substring(6), true))));
            } catch (Throwable ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.equals("evalr")) {
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            try {
                ctx.writeBuffer("" + (int) Math.round(RadioCalculator.evaluateExpression(substitute(ctx, ctx.readBuffer(), true))));
            } catch (Throwable ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.equals("rounddown") || lower.equals("floor")) {
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            try {
                ctx.writeBuffer("" + (int) Math.floor(Double.parseDouble(ctx.readBuffer())));
            } catch (Exception ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.equals("roundup") || lower.equals("ceil")) {
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            try {
                ctx.writeBuffer("" + (int) Math.ceil(Double.parseDouble(ctx.readBuffer())));
            } catch (Exception ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.equals("round") || lower.equals("nearest")) {
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            try {
                ctx.writeBuffer("" + (int) Math.round(Double.parseDouble(ctx.readBuffer())));
            } catch (Exception ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.startsWith("concat ")) {
            if (line.length() <= 7) return StatementReturn.PARAMETER_MISSING;
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            ctx.writeBuffer(substitute(ctx, line.substring(7), false));
            return StatementReturn.OK;
        }
        if (lower.startsWith("eq ")) {
            if (line.length() <= 3) return StatementReturn.PARAMETER_MISSING;
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            ctx.writeBuffer(ctx.readBuffer().equals(substitute(ctx, line.substring(3), false)) ? "true" : "false");
            return StatementReturn.OK;
        }
        if (lower.startsWith("gtb ") || lower.startsWith("ltb ") || lower.startsWith("geb ") || lower.startsWith("leb ")) {
            String op = lower.substring(0, 3);
            if (line.length() <= 4) return StatementReturn.PARAMETER_MISSING;
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            try {
                double buffer = Double.parseDouble(ctx.readBuffer());
                double val = Double.parseDouble(substitute(ctx, line.substring(4), false));
                boolean result = switch (op) {
                    case "gtb" -> val > buffer;
                    case "ltb" -> val < buffer;
                    case "geb" -> val >= buffer;
                    default -> val <= buffer;
                };
                ctx.writeBuffer(result ? "true" : "false");
            } catch (Exception ex) {
                return StatementReturn.ARITHMETIC_EXCEPTION;
            }
            return StatementReturn.OK;
        }
        if (lower.startsWith("send ")) {
            if (line.length() <= 5) return StatementReturn.PARAMETER_MISSING;
            if (ctx.readBuffer().isEmpty()) return StatementReturn.BUFFER_EMPTY;
            RTTYSystem.broadcast(ctx.world, substitute(ctx, line.substring(5), false), ctx.readBuffer());
            return StatementReturn.OK;
        }
        if (lower.startsWith("listen ")) {
            if (line.length() <= 7) return StatementReturn.PARAMETER_MISSING;
            RTTYSystem.Channel chan = RadioBus.listen(ctx.world, substitute(ctx, line.substring(7), false));
            if (chan != null) ctx.writeBuffer(chan.signal + "");
            return StatementReturn.OK;
        }
        return StatementReturn.UNRECOGNIZED_COMMAND;
    }

    static String substitute(Context ctx, String statement, boolean forceNumber) {
        if (!statement.contains("$")) return statement;
        StringBuilder joined = new StringBuilder();
        StringBuilder var = new StringBuilder();
        boolean readingVar = false;
        for (char c : statement.toCharArray()) {
            if (c == '$') {
                if (!readingVar) {
                    readingVar = true;
                } else {
                    String varName = var.toString();
                    String variable = "buffer".equals(varName) ? ctx.readBuffer() : ctx.variables.getString(varName);
                    if (forceNumber && variable.isEmpty()) variable = "0";
                    joined.append(variable);
                    var.setLength(0);
                    readingVar = false;
                }
            } else if (readingVar) {
                var.append(c);
            } else {
                joined.append(c);
            }
        }
        return joined.toString();
    }

    static void generateJumpPoints(Context ctx, String line, int index) {
        if (line.startsWith("dest ") && line.length() > 5) ctx.jmp.put(line.substring(5), index);
    }

    private AutocalParser() { }
}
