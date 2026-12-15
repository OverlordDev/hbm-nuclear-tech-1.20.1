package com.hbm.port.api.copy;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Port of {@code com.hbm.interfaces.ICopiable}: a block or block entity whose settings can be
 * copied with the settings tool and pasted onto another of its kind.
 *
 * <p>The 1.7.10 source-id/display methods took an {@code Either<TileEntity, Block>}; the port
 * equivalent is the {@link Block} itself, which a block entity exposes through its block state
 * and a plain block is directly. The values are unchanged: the description id stands in for
 * {@code getUnlocalizedName()} and the translated name for {@code getLocalizedName()}.</p>
 */
public interface ICopiable {

    /** {@code getSettings}: the settings snapshot stored on the tool stack; {@code null} means unsupported. */
    @Nullable
    CompoundTag getSettings(Level level, BlockPos pos);

    /** {@code pasteSettings}: applies entry {@code index} of a copied snapshot. */
    void pasteSettings(CompoundTag nbt, int index, Level level, @Nullable Player player, BlockPos pos);

    /** {@code getSettingsSourceID}: the block description id of the copy source. */
    default String getSettingsSourceID(Block block) {
        return block.getDescriptionId();
    }

    /** {@code getSettingsSourceDisplay}: the translated block name of the copy source. */
    default String getSettingsSourceDisplay(Block block) {
        return block.getName().getString();
    }

    /** {@code infoForDisplay}: translation keys shown for the copied entries; {@code null} for none. */
    default String[] infoForDisplay(Level level, BlockPos pos) {
        return null;
    }
}
