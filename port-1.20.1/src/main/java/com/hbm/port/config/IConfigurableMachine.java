package com.hbm.port.config;

import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;

/**
 * Port of {@code com.hbm.tileentity.IConfigurableMachine}: the per-machine dynamic-config
 * contract behind {@code hbmMachines.json}. The {@code grab} helpers are the original ones.
 */
public interface IConfigurableMachine {
    /** The name of the JSON object for this machine. */
    String getConfigName();

    /** Reads the JSON object and sets the machine's parameters, keeping defaults for absent values. */
    void readIfPresent(JsonObject obj);

    /** Writes the entire config for this machine using the relevant values. */
    void writeConfig(JsonWriter writer) throws IOException;

    static boolean grab(JsonObject obj, String name, boolean def) {
        return obj.has(name) ? obj.get(name).getAsBoolean() : def;
    }

    static int grab(JsonObject obj, String name, int def) {
        return obj.has(name) ? obj.get(name).getAsInt() : def;
    }

    static long grab(JsonObject obj, String name, long def) {
        return obj.has(name) ? obj.get(name).getAsLong() : def;
    }

    static double grab(JsonObject obj, String name, double def) {
        return obj.has(name) ? obj.get(name).getAsDouble() : def;
    }
}
