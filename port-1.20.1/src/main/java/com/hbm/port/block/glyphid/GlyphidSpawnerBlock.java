package com.hbm.port.block.glyphid;

import com.hbm.port.entity.glyphid.Glyphid2Registration;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Port of {@code com.hbm.blocks.generic.BlockGlyphidSpawner}, the egg cluster inside a hive.
 *
 * <p>The original was a {@code BlockContainer} with three metadata subtypes; 1.20.1 gets one
 * block per subtype and the subtype is a constant of the block. The block itself only renders the
 * egg texture and hosts {@link GlyphidSpawnerBlockEntity}, which runs the original swarm wave.
 * The original drop (1 to 3 {@code egg_glyphid} plus the fortune level) cannot be expressed by a
 * 1.20.1 loot function, which only offers random bonus formulas, so {@link #getDrops} computes
 * the exact original expression.</p>
 */
public class GlyphidSpawnerBlock extends BaseEntityBlock {
    private final int variant;

    public GlyphidSpawnerBlock(Properties properties, int variant) {
        super(properties);
        this.variant = variant;
    }

    /** Original metadata 0 normal, 1 infested, 2 radioactive. */
    public int variant() {
        return this.variant;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GlyphidSpawnerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, Glyphid2Registration.GLYPHID_SPAWNER_ENTITY.get(),
                        GlyphidSpawnerBlockEntity::serverTick);
    }

    /** {@code 1 + rand.nextInt(3) + fortune} of {@code ModItems.egg_glyphid}. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack tool = params.getOptionalParameter(LootContextParams.TOOL);
        int fortune = tool == null || tool.isEmpty() ? 0
                : EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
        int count = 1 + params.getLevel().random.nextInt(3) + fortune;
        return List.of(new ItemStack(GlyphidRegistration.EGG_GLYPHID.get(), count));
    }
}
