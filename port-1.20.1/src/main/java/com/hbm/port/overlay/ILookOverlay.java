package com.hbm.port.overlay;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.blocks.ILookOverlay}. The 1.7.10 hook received the client
 * {@code RenderGameOverlayEvent.Pre} and drew directly; that event type is client-only, so
 * the 1.20.1 hook returns the same title/colours/lines as data and the client renderer in
 * {@code com.hbm.port.client.overlay.LookOverlayClient} performs the original
 * {@code printGeneric} drawing (shadowed title at centre+8, 10px line pitch).
 *
 * <p>Resolution order mirrors the original {@code ModEventHandlerClient}: a held item
 * implementing this interface wins over the aimed block, which wins over the central
 * {@link LookOverlayProviders} registry; an aimed entity implementing it follows the block.
 * Returning {@code null} draws nothing, exactly like an original hook that returned early.</p>
 */
public interface ILookOverlay {
    @Nullable
    OverlayData printHook(Level level, BlockPos pos);
}
