package com.hbm.port.nuke;

import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.radiation.RadiationRegistration;
import com.hbm.port.radiation.contamination.Contamination;
import com.hbm.port.radiation.contamination.ContaminationEffect;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.generic.BlockFallout}: the eighth-of-a-block fallout layer the
 * fallout rain stamps onto the surface.
 *
 * <p>Original behaviour kept: sand material, hardness 0.1, resistance 0, gravel step sound, no
 * opacity, a 1/8 collision and selection shape, replaceable, breaks when the block below is
 * removed, refuses ice and packed ice, drops the {@code fallout} item, gives the radiation potion
 * (10 minutes, amplifier 0) to every non-creative living entity walking on it and adds the original
 * {@code ContaminationEffect(1F, 200, false)} to a player who hits it.</p>
 *
 * <p>1.20.1 substitutions: the material became block properties; the potion is the ported
 * {@code radiation} mob effect; {@code onEntityWalking} is {@link #stepOn} and
 * {@code onBlockClicked} is {@link #attack}. The block has no {@code BlockItem} because 1.20.1
 * shares one item namespace and {@code hbm:fallout} is already the material item - the original
 * 1.7.10 registries were separate and could hold both. Documented in
 * {@code merge/nuke/NOTES.md}.</p>
 */
public class FalloutBlock extends Block {
    /** The original {@code setBlockBounds(0, 0, 0, 1, 0.125, 1)}. */
    public static final VoxelShape SHAPE = Block.box(0D, 0D, 0D, 16D, 2D, 16D);

    public FalloutBlock() {
        super(BlockBehaviour.Properties.of()
                .strength(0.1F, 0.0F)
                .sound(SoundType.SAND)
                .noOcclusion()
                .replaceable());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** {@code canPlaceBlockAt}: ice and packed ice refuse, leaves and a full lower layer accept. */
    public boolean canPlaceAt(LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState state = level.getBlockState(below);
        if (state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE)) return false;
        if (state.is(BlockTags.LEAVES) && !state.isAir()) return true;
        return state.isSolidRender(level, below) && state.blocksMotion();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return this.canPlaceAt(level, pos);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return this.canPlaceAt(level, pos) ? super.updateShape(state, direction, neighbor, level, pos, neighborPos)
                : Blocks.AIR.defaultBlockState();
    }

    /** {@code getItemDropped}: the {@code fallout} item, which the port already registers. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        Item item = MissingItems2Registration.item("fallout");
        return item == null ? List.of() : List.of(new ItemStack(item));
    }

    /** {@code onEntityWalking}: the original 10 minute radiation potion, creative players exempt. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (entity instanceof Player player && player.isCreative()) return;
        living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 10 * 60 * 20, 0));
    }

    /** {@code onBlockClicked}: {@code HbmLivingProps.addCont(player, new ContaminationEffect(1F, 200, false))}. */
    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide) return;
        Contamination.addContamination(player, new ContaminationEffect(1F, 200, false));
    }
}
