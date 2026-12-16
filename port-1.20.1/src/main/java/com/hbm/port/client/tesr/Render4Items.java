package com.hbm.port.client.tesr;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Attachment point for the tesr4 item renderers, used by {@link Render4BlockItem}.
 * Client-only, like {@code Render3Items}: the hooks reference it from method bodies Forge
 * only invokes on the client dist.
 */
public final class Render4Items {
    private static final Map<String, Render4ItemRenderer> RENDERERS = new HashMap<>();

    private Render4Items() { }

    /** Attaches the item's spec renderer when the tesr4 slice covers the item. */
    public static void attach(Item item, Consumer<IClientItemExtensions> consumer) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (id == null) return;
        var spec = Render4ItemSpecs.forId(id.getPath());
        if (spec == null) return;
        var renderer = RENDERERS.computeIfAbsent(spec.id(), key -> new Render4ItemRenderer(spec));
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return renderer;
            }
        });
    }
}
