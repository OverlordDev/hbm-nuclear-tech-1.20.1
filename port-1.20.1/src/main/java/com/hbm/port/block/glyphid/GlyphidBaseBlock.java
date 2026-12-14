package com.hbm.port.block.glyphid;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

/**
 * Port of {@code com.hbm.blocks.generic.BlockGlyphid}, the hive wall.
 *
 * <p>The original block had three metadata subtypes (normal, infested, radioactive) and drew one
 * of two textures per subtype from a position hash. 1.20.1 has no block metadata and no
 * position-dependent model, so each subtype is its own block
 * ({@code glyphid_base}, {@code glyphid_base_infested}, {@code glyphid_base_rad}) with the first
 * texture of its pair. The type is a marker for the hive scan and the block drops nothing, which
 * is the original {@code getItemDropped -> null}. Hardness 0.5 and blast resistance 0 are the
 * original {@code setHardness(0.5F)} values; the original {@code ModSoundTypes.flesh} step sound
 * is not in the port's sound set, so wart block stands in for it.</p>
 */
public class GlyphidBaseBlock extends Block {
    public GlyphidBaseBlock(Properties properties) {
        super(properties);
    }

    /** {@code getItemDropped -> null}: hive walls never drop anything. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of();
    }
}
