package com.hbm.port.block.lighting;

import com.hbm.port.HbmPort;
import com.hbm.port.item.bobmazon.BobmazonCrateEntity;
import com.hbm.port.material.tool.special.ISpecialRepairable;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

final class BlockLanternBehemoth extends BlockLantern implements ISpecialRepairable, EntityBlock {
    static final BooleanProperty BROKEN = BooleanProperty.create("broken");
    private static final String REPUTATION = "hbm.behemothReputation";

    BlockLanternBehemoth() {
        super(0);
        registerDefaultState(defaultBlockState().setValue(BROKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BROKEN);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) { }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new Communication(pos, state) : null;
    }

    static final class Communication extends BlockEntity {
        int timer = -1;
        int reputation;

        Communication(BlockPos pos, BlockState state) {
            super(LightingRegistration.COMMUNICATION.get(), pos, state);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            timer = tag.contains("comTimer") ? tag.getInt("comTimer") : -1;
            reputation = tag.getInt("reputation");
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putInt("comTimer", timer);
            tag.putInt("reputation", reputation);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this) && state.getValue(PART) == 0) {
            for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(50))) {
                CompoundTag data = player.getPersistentData();
                int rep = data.getInt(REPUTATION);
                if (rep > -25) data.putInt(REPUTATION, rep - 1);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public boolean isDamaged(Level level, BlockPos pos, BlockState state) {
        BlockState base = level.getBlockState(pos.below(state.getValue(PART)));
        return base.is(this) && base.getValue(BROKEN);
    }

    private static ItemStack item(String id, int count) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)), count);
    }

    @Override
    public List<ItemStack> getRepairMaterials(Level level, BlockPos pos, BlockState state) {
        return List.of(item("plate_steel", 2), item("circuit_basic", 1));
    }

    @Override
    public void repair(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos base = pos.below(state.getValue(PART));
        if (!(level.getBlockEntity(base) instanceof Communication signal)) return;
        CompoundTag data = player.getPersistentData();
        int rep = data.getInt(REPUTATION);
        if (rep < 25) data.putInt(REPUTATION, rep + 1);
        level.setBlockAndUpdate(base, defaultBlockState());
        signal.reputation = rep;
        signal.timer = 400;
        signal.setChanged();
        level.scheduleTick(base, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof Communication signal) || signal.timer < 0) return;
        int timer = signal.timer--;
        signal.setChanged();
        if (timer > 0) {
            String horn = switch (timer) {
                case 360 -> "block.hornNearSingle";
                case 280 -> "block.hornFarSingle";
                case 220 -> "block.hornNearDual";
                case 100 -> "block.hornFarDual";
                default -> null;
            };
            if (horn != null) HbmSounds.play(level, pos.getX(), pos.getY(), pos.getZ(), horn,
                    timer == 280 || timer == 100 ? 10000F : 10F, 1F);
            level.scheduleTick(pos, this, 1);
            return;
        }
        double x = pos.getX() + .5 + random.nextGaussian() * 10;
        double z = pos.getZ() + .5 + random.nextGaussian() * 10;
        ItemStack supplies = new ItemStack(Items.BUNDLE).setHoverName(Component.literal("Supplies"));
        ListTag items = new ListTag();
        for (ItemStack stack : List.of(item("circuit_basic", 4 + random.nextInt(4)), item("circuit_advanced", 4 + random.nextInt(2)),
                item("coin_token", Math.max(1, signal.reputation)), signal.reputation >= 10 ? item("gem_alexandrite", 1)
                        : new ItemStack(Items.DIAMOND, 6 + random.nextInt(6)), new ItemStack(Items.POPPY))) {
            items.add(stack.save(new CompoundTag()));
        }
        supplies.getOrCreateTag().put("Items", items);
        level.addFreshEntity(new BobmazonCrateEntity(level, x, 300, z, supplies));
    }
}
