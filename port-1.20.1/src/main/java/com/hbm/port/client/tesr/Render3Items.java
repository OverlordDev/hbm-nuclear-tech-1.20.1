package com.hbm.port.client.tesr;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Attachment point for the render3 item renderers, used by {@link Render3BlockItem} (and the
 * existing {@code SawmillItem} through it). Client-only, like {@code Render2Items}: the hooks
 * reference it from method bodies Forge only invokes on the client dist.
 */
public final class Render3Items {
    private static final Map<String, Render3ItemRenderer> RENDERERS = new HashMap<>();

    private Render3Items() { }

    /** Attaches the item's spec renderer when the render3 slice covers the item. */
    public static void attach(Item item, Consumer<IClientItemExtensions> consumer) {
        // Forge calls initializeClient from the Item constructor: the item is not registered yet
        // and its id reads as minecraft:air, so the spec can only be looked up on first use.
        consumer.accept(new IClientItemExtensions() {
            private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) this.renderer = resolve(item);
                return this.renderer;
            }
        });
    }

    private static net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer resolve(Item item) {
        var spec = Render3ItemSpecs.forId(BuiltInRegistries.ITEM.getKey(item).getPath());
        if (spec == null) return IClientItemExtensions.DEFAULT.getCustomRenderer();
        return RENDERERS.computeIfAbsent(spec.id(), key -> new Render3ItemRenderer(spec));
    }
}
