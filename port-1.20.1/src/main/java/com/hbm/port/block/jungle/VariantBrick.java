package com.hbm.port.block.jungle;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

class VariantBrick extends Block {
    static final IntegerProperty GLYPH = IntegerProperty.create("meta", 0, 15);
    private static final String[] NAMES = {"Hourglass", "Eye", "'Pillar'", "IOI", "Delta", "VTPC", "Cool S", "Trefoil",
            "Pony", "Sparkle", "PiP", "Triangles", "Linux Mint", "13", "Digamma", "Celestial Altar"};

    VariantBrick(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(variant(), 0));
    }

    IntegerProperty variant() { return GLYPH; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(variant());
    }

    static ItemStack stack(Block block, int meta) {
        ItemStack stack = new ItemStack(block);
        if (meta != 0) stack.getOrCreateTagElement("BlockStateTag").putString("meta", Integer.toString(meta));
        return stack;
    }

    private int meta(ItemStack stack) {
        var tag = stack.getTagElement("BlockStateTag");
        return tag == null ? 0 : variant().getValue(tag.getString("meta")).orElse(0);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(variant(), meta(context.getItemInHand()));
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return stack(this, state.getValue(variant()));
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        if (variant() == GLYPH) lines.add(Component.literal(NAMES[meta(stack)]));
        if (this instanceof TrappedBrick) lines.add(Component.literal(TrappedBrick.Trap.values()[meta(stack)].name()));
    }

    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Models {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                for (var entry : List.of(JungleRegistration.GLYPH, JungleRegistration.FORGOTTEN, JungleRegistration.LOCK)) {
                    VariantBrick block = (VariantBrick) entry.get();
                    ItemProperties.register(block.asItem(), JungleRegistration.id("meta"),
                            (stack, level, entity, seed) -> block.meta(stack) / 15F);
                }
            });
        }
    }
}

final class ForgottenBrick extends VariantBrick {
    static final IntegerProperty META = IntegerProperty.create("meta", 0, 6);

    ForgottenBrick() { super(JungleRegistration.stone(-1, 666666)); }

    @Override IntegerProperty variant() { return META; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(META) != 3 || !player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            player.setItemInHand(hand, new ItemStack(ForgeRegistries.ITEMS.getValue(JungleRegistration.id("coal_eternal"))));
            level.setBlockAndUpdate(pos, state.setValue(META, 4));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

final class ForgottenLock extends VariantBrick {
    static final IntegerProperty META = IntegerProperty.create("meta", 0, 2);

    ForgottenLock() { super(JungleRegistration.stone(-1, 666666)); }

    @Override IntegerProperty variant() { return META; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean cracked = held.is(JungleRegistration.CRACKED_KEY.get());
        if (hit.getDirection().getAxis().isVertical() || !(cracked || held.is(JungleRegistration.KEY.get()))) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (cracked) held.shrink(1);
            Direction face = hit.getDirection();
            for (int w = -2; w <= 2; w++) for (int h = -2; h <= 2; h++) for (int d = 0; d < 15; d++) {
                Block block = Math.abs(w) == 2 || Math.abs(h) == 2 || d == 14 ? JungleRegistration.FORGOTTEN.get() : Blocks.AIR;
                level.setBlockAndUpdate(pos.relative(face, -d).relative(face.getClockWise(), w).above(h), block.defaultBlockState());
            }
            HbmSounds.playAt(player, "block.lockOpen", 1, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
