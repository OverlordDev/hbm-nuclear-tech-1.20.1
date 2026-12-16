package com.hbm.port.api.rtty;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mod-owned, ComputerCraft/OpenComputers-style peripheral surface.
 *
 * <p>OpenComputers is an optional external mod that is not installed in this workspace, so the
 * callbacks that the original tile entities exposed with {@code @Callback} are not registered
 * with OpenComputers. Instead every such tile entity implements this interface and exposes the
 * exact original method names, argument rules and return arrays. The merge step can later wrap a
 * {@code ComputerPeripheral} in an OC {@code SimpleComponent}/{@code ManagedPeripheral} driver
 * without touching the machine logic again. Nothing here references {@code li.cil.oc}.</p>
 */
public interface ComputerPeripheral {
    /** Original {@code getComponentName()}; null when the original tile had no OC component. */
    String componentName();

    /** Original {@code methods()} in declaration order. */
    String[] methods();

    /** Original {@code invoke(method, context, args)} with {@code context} omitted (no OC machine). */
    Object[] invoke(String method, Arguments args) throws Exception;

    /**
     * Minimal OC-compatible argument reader. {@code checkAny} returns null for a missing argument
     * (the original {@code setSendingText} relies on that); the typed checkers throw
     * {@link IllegalArgumentException} on missing or mistyped values.
     */
    final class Arguments {
        private final Object[] args;

        public Arguments(Object... args) { this.args = args == null ? new Object[0] : args; }

        public int size() { return this.args.length; }

        public boolean isString(int index) { return index >= 0 && index < args.length && args[index] instanceof String; }

        public Object checkAny(int index) { return index >= 0 && index < args.length ? args[index] : null; }

        public String checkString(int index) {
            Object value = checkAny(index);
            if (!(value instanceof String text)) throw new IllegalArgumentException("bad argument #" + (index + 1) + " (string expected)");
            return text;
        }

        public int checkInteger(int index) {
            Object value = checkAny(index);
            if (value instanceof Number number) return (int) number.longValue();
            throw new IllegalArgumentException("bad argument #" + (index + 1) + " (number expected)");
        }

        public double checkDouble(int index) {
            Object value = checkAny(index);
            if (value instanceof Number number) return number.doubleValue();
            throw new IllegalArgumentException("bad argument #" + (index + 1) + " (number expected)");
        }

        public boolean checkBoolean(int index) {
            Object value = checkAny(index);
            if (value instanceof Boolean bool) return bool;
            throw new IllegalArgumentException("bad argument #" + (index + 1) + " (boolean expected)");
        }

        @SuppressWarnings("unchecked")
        public Map<Object, Object> checkTable(int index) {
            Object value = checkAny(index);
            if (!(value instanceof Map<?, ?> map)) throw new IllegalArgumentException("bad argument #" + (index + 1) + " (table expected)");
            Map<Object, Object> copy = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) copy.put(entry.getKey(), entry.getValue());
            return copy;
        }
    }
}
