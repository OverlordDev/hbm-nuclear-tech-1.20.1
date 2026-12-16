package com.hbm.port.block.pile;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

class Channel extends Graphite implements ISpecialToolable {
    // Low two bits select the bore axis, bit 2 is the stationary sleeve, bit 3 travels with the rod.
    static final IntegerProperty META = IntegerProperty.create("meta", 0, 15);
    enum Kind {
        DRILLED(null, false), FUEL("pile_rod_uranium", true), LITHIUM("pile_rod_lithium", true),
        PLUTONIUM("pile_rod_plutonium", true), SOURCE("pile_rod_source", true), TRITIUM("cell_tritium", false),
        DETECTOR("pile_rod_detector", true), ROD("pile_rod_boron", false);
        final String rod;
        final boolean ticking;
        RegistryObject<Block> block;
        Kind(String rod, boolean ticking) { this.rod = rod; this.ticking = ticking; }
        BlockState state(int meta) { return block.get().defaultBlockState().setValue(META, meta); }
        String inserted(int meta) { return this == FUEL && (meta & 8) != 0 ? "pile_rod_pu239" : rod; }
    }
    final Kind kind;
    Channel(Kind kind) { this.kind = kind; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(META); }

    static final class Active extends Channel implements EntityBlock {
        Active(Kind kind) { super(kind); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new LegacyEntity(p, s); }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
            return l.isClientSide ? null : (level, pos, state, tile) -> ((LegacyEntity) tile).tick();
        }
        @Override public boolean hasAnalogOutputSignal(BlockState s) { return kind == Kind.FUEL; }
        @Override public int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
            return l.getBlockEntity(p) instanceof LegacyEntity e ? net.minecraft.util.Mth.clamp(e.progress * 15 / (LegacyEntity.life() - 1000), 0, 15) : 0;
        }
    }

    private static BlockState insertion(ItemStack stack, int meta) {
        if (stack.is(PileRegistration.item("pile_rod_pu239"))) return Kind.FUEL.state(meta | 8);
        for (Kind k : Kind.values()) if (k.rod != null && stack.is(PileRegistration.item(k.rod))) return k.state(meta);
        return null;
    }

    @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        int m = s.getValue(META);
        if (hit.getDirection().ordinal() / 2 != (m & 3)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (kind == Kind.ROD && !player.isShiftKeyDown() && SpecialToolType.getType(held) != SpecialToolType.SCREWDRIVER) {
            if (!l.isClientSide) toggle(l, p, s);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        if (kind != Kind.DRILLED || held.isEmpty()) return InteractionResult.PASS;
        BlockState next = insertion(held, m);
        if (m >> 2 != 1) {
            if (held.is(PileRegistration.item("shell_aluminium"))) next = kind.state(m | 4);
            if (held.is(PileRegistration.item("ingot_graphite"))) next = PileRegistration.GRAPHITE.get().defaultBlockState();
        }
        if (next == null) return InteractionResult.PASS;
        if (!l.isClientSide) {
            held.shrink(1);
            l.setBlockAndUpdate(p, next);
            plug(l, p.above(), 1, 1);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    static void toggle(Level l, BlockPos p, BlockState s) {
        int m = s.getValue(META);
        l.setBlockAndUpdate(p, s.setValue(META, m ^ 8));
        if (s.is(Kind.DETECTOR.block.get())) HbmSounds.play(l, p.getX()+0.5, p.getY()+0.5, p.getZ()+0.5, "item.techBleep", 0.02F, 1);
        else l.playSound(null, p, SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.BLOCKS, 0.3F, (m & 8) == 0 ? 0.75F : 0.65F);
        for (Direction d : Direction.values()) if (d.ordinal() / 2 == (m & 3)) {
            for (BlockPos q = p.relative(d); l.getBlockState(q) == Kind.ROD.state(m); q = q.relative(d)) {
                l.setBlockAndUpdate(q, Kind.ROD.state(m ^ 8));
            }
        }
    }

    @Override public boolean onToolUse(Level l, Player player, BlockPos p, Direction d, float x, float y, float z, SpecialToolType tool) {
        boolean fuel = kind == Kind.FUEL || kind == Kind.LITHIUM;
        boolean detector = kind == Kind.DETECTOR;
        boolean screw = tool == SpecialToolType.SCREWDRIVER;
        if (!screw && !fuel && !detector) return false;
        if (l.isClientSide) return true;
        int m = l.getBlockState(p).getValue(META);
        if (detector && tool == SpecialToolType.DEFUSER && l.getBlockEntity(p) instanceof LegacyEntity e) {
            e.maxNeutrons = player.isShiftKeyDown() ? Math.max(1, e.maxNeutrons - 1) : e.maxNeutrons + 1;
            e.setChanged();
        } else if ((detector && screw && player.isShiftKeyDown() || fuel && tool == SpecialToolType.HAND_DRILL)
                && l.getBlockEntity(p) instanceof LegacyEntity e) {
            player.sendSystemMessage(Component.literal("CP1 FUEL ASSEMBLY " + p.getX() + " " + p.getY() + " " + p.getZ()).withStyle(ChatFormatting.GOLD));
            if (kind == Kind.FUEL) info(player, "HEAT: " + e.heat + "/1000");
            if (fuel) info(player, "DEPLETION: " + e.progress + "/" + (kind == Kind.FUEL ? LegacyEntity.life() : LegacyEntity.lithiumLife()));
            info(player, "FLUX: " + e.lastNeutrons + (detector ? "/" + e.maxNeutrons : ""));
            if (kind == Kind.FUEL && (m & 8) != 0) player.sendSystemMessage(Component.literal("PU-239 RICH").withStyle(ChatFormatting.DARK_GREEN));
        } else if (screw && d.ordinal() / 2 == (m & 3)) {
            if (kind != Kind.DRILLED) {
                l.setBlockAndUpdate(p, Kind.DRILLED.state(m & 7));
                eject(l, p, d, kind.inserted(m));
            } else if (m >> 2 == 1) {
                l.setBlockAndUpdate(p, Kind.DRILLED.state(m & 3));
                plug(l, p.above(), 1, 0.85F);
                eject(l, p, d, "shell_aluminium");
            }
        }
        return true;
    }

    private static void info(Player player, String text) { player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.YELLOW)); }
    private static void plug(Level l, BlockPos p, float volume, float pitch) {
        HbmSounds.play(l, p.getX()+0.5, p.getY()+0.5, p.getZ()+0.5, "item.upgradePlug", volume, pitch);
    }
    private static void eject(Level l, BlockPos p, Direction d, String id) {
        Vec3 v = Vec3.atLowerCornerOf(d.getNormal());
        Vec3 at = Vec3.atCenterOf(p).add(v.scale(0.75));
        ItemEntity drop = new ItemEntity(l, at.x, at.y, at.z, new ItemStack(PileRegistration.item(id)));
        drop.setDeltaMovement(v.scale(0.25));
        l.addFreshEntity(drop);
    }

    public boolean insertItem(Level l, BlockPos p, Direction d, ItemStack stack) {
        int axis = d.ordinal() / 2;
        BlockState carry = insertion(stack, axis);
        if (carry == null || l.isClientSide) return false;
        for (int i = 0; i <= 3; i++) {
            BlockPos q = p.relative(d, i);
            BlockState s = l.getBlockState(q);
            if (!(s.getBlock() instanceof Channel c)) {
                if (s.isRedstoneConductor(l, q)) return false;
                break;
            }
            if ((s.getValue(META) & 3) != axis) return false;
            if (c.kind == Kind.DRILLED) break;
            if (i == 3) return false;
        }
        CompoundTag data = null;
        for (int i = 0; i <= 3; i++) {
            BlockPos q = p.relative(d, i);
            BlockState s = l.getBlockState(q);
            if (!(s.getBlock() instanceof Channel c)) {
                eject(l, q.relative(d.getOpposite()), d, ((Channel) carry.getBlock()).kind.inserted(carry.getValue(META)));
                plug(l, q, 1.25F, 1);
                break;
            }
            CompoundTag next = l.getBlockEntity(q) instanceof LegacyEntity e ? e.saveWithoutMetadata() : null;
            l.setBlockAndUpdate(q, carry.setValue(META, (carry.getValue(META) & ~4) | (s.getValue(META) & 4)));
            if (l.getBlockEntity(q) instanceof LegacyEntity e) {
                e.load(data == null ? new CompoundTag() : data);
                e.setChanged();
            }
            if (c.kind == Kind.DRILLED) break;
            carry = s;
            data = next;
        }
        return true;
    }
}
