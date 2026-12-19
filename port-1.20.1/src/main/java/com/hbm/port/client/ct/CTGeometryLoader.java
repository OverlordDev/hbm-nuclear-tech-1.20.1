package com.hbm.port.client.ct;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.model.geometry.IGeometryLoader;

/**
 * Loader of the {@code hbm:ct} block model:
 * {@code {"loader": "hbm:ct", "base": "hbm:block/deco_steel", "ct": "hbm:block/deco_steel_ct"}}.
 */
public final class CTGeometryLoader implements IGeometryLoader<CTGeometry> {
    @Override
    public CTGeometry read(JsonObject json, JsonDeserializationContext context) {
        try {
            Material base = new Material(InventoryMenu.BLOCK_ATLAS, read(json, "base"));
            Material connected = new Material(InventoryMenu.BLOCK_ATLAS, read(json, "ct"));
            return new CTGeometry(base, connected);
        } catch (IllegalArgumentException e) {
            throw new JsonParseException("The hbm:ct model needs a 'base' and a 'ct' texture", e);
        }
    }

    private static ResourceLocation read(JsonObject json, String key) {
        if (!json.has(key)) throw new IllegalArgumentException("missing " + key);
        return new ResourceLocation(json.get(key).getAsString());
    }
}
