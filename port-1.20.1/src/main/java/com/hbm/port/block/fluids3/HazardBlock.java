package com.hbm.port.block.fluids3;

import com.hbm.port.block.fluids3.Fluids3Registration.Kind;
import com.hbm.port.entity.glyphid.GlyphidDamage;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationDamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

public final class HazardBlock extends Block {
    private static final IntegerProperty QUANTA = IntegerProperty.create("quanta", 1, 8);
    private static final ResourceKey<DamageType> MUD = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("hbm", "mud_poisoning"));
    final Kind kind;

    HazardBlock(Kind kind) {
        super(properties(kind));
        this.kind = kind;
        registerDefaultState(amount(kind.capacity));
    }

    private static Properties properties(Kind kind) {
        Properties properties = Properties.of().mapColor(kind.color).strength(0, 300).liquid().noCollission().noOcclusion()
                .randomTicks().pushReaction(PushReaction.DESTROY).lightLevel(s -> (Math.min(s.getValue(QUANTA), kind.capacity) - 1)
                        * kind.luminosity / kind.capacity);
        return kind == Kind.CORIUM ? properties : properties.replaceable();
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(QUANTA); }
    BlockState amount(int q) { return defaultBlockState().setValue(QUANTA, q); }
    int quanta(BlockState state) { return state.is(this) ? Math.min(kind.capacity, state.getValue(QUANTA)) : state.isAir() ? 0 : -1; }
    @Override public FluidState getFluidState(BlockState state) {
        return kind.fluid.get().defaultFluidState().setValue(FlowingFluid.LEVEL, quanta(state));
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) level.scheduleTick(pos, this, kind.delay());
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level instanceof ServerLevel server) {
            level.scheduleTick(pos, this, kind.delay());
            Reactions.neighbors(server, pos, kind);
        }
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        LegacyFlow flow = new LegacyFlow(level, this);
        if (kind == Kind.CORIUM) flow.finite(pos, quanta(state), random);
        else flow.classic(pos, quanta(state));
        Reactions.afterFlow(level, pos, kind, random);
    }

    @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (kind == Kind.SULFURIC_ACID) {
            sulfuric(level, entity);
            return;
        }
        if (!kind.lava()) entity.makeStuckInBlock(state, new Vec3(0.25, 0.05, 0.25));
        if (level.isClientSide) return;
        if (kind.lava()) entity.lavaHurt();
        switch (kind) {
            case ACID -> entity.hurt(GlyphidDamage.acid(level), 10000);
            case MUD -> {
                if (!(entity instanceof Player player && hazmat(player))) {
                    entity.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MUD)), 8);
                }
            }
            case CORIUM -> {
                entity.setSecondsOnFire(3);
                entity.hurt(RadiationDamageSource.of(level), 2);
                irradiate(entity, 1);
            }
            case TOXIC, SCHRABIDIC -> irradiate(entity, 1);
            case RAD_LAVA -> irradiate(entity, 5);
            default -> { }
        }
    }

    private static void irradiate(Entity entity, float dose) {
        if (entity instanceof LivingEntity living) {
            RadiationContamination.contaminate(living, RadiationContamination.ContaminationType.CREATIVE, dose);
        }
    }

    private static boolean hazmat(Player player) {
        ResourceLocation helmet = ForgeRegistries.ITEMS.getKey(player.getItemBySlot(EquipmentSlot.HEAD).getItem());
        if (helmet == null || !helmet.getNamespace().equals("hbm")) return false;
        return switch (helmet.getPath()) {
            case "hazmat_helmet", "hazmat_helmet_red", "hazmat_helmet_grey", "hazmat_paa_helmet", "schrabidium_helmet",
                    "liquidator_helmet", "euphemium_helmet", "rpa_helmet", "fau_helmet", "dns_helmet" ->
                    piece(player, EquipmentSlot.CHEST, helmet, "plate") && piece(player, EquipmentSlot.LEGS, helmet, "legs")
                            && piece(player, EquipmentSlot.FEET, helmet, "boots");
            default -> false;
        };
    }

    private static boolean piece(Player player, EquipmentSlot slot, ResourceLocation helmet, String part) {
        return new ResourceLocation("hbm", helmet.getPath().replace("helmet", part))
                .equals(ForgeRegistries.ITEMS.getKey(player.getItemBySlot(slot).getItem()));
    }

    private static void sulfuric(Level level, Entity entity) {
        if (entity instanceof ItemEntity item) {
            entity.setDeltaMovement(Vec3.ZERO);
            if (level instanceof ServerLevel server && entity.tickCount % 20 == 0) {
                entity.hurt(GlyphidDamage.acid(level), 0.5F);
                if (item.isRemoved() && item.getItem().is(Items.SLIME_BALL)) {
                    var award = server.getServer().getAdvancements().getAdvancement(new ResourceLocation("hbm", "sulfuric"));
                    if (award != null) {
                        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, item.getBoundingBox().inflate(10))) {
                            player.getAdvancements().award(award, "dissolve");
                        }
                    }
                }
            }
            if (level.isClientSide && entity.tickCount % 5 == 0) {
                level.addParticle(ParticleTypes.CLOUD, entity.getX(), entity.getY(), entity.getZ(), 0, 0, 0);
            }
        } else {
            if (entity.getDeltaMovement().y < -0.2) entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0.5, 1));
            if (!level.isClientSide) entity.hurt(GlyphidDamage.acid(level), 5);
        }
        if (!level.isClientSide && entity.tickCount % 5 == 0) {
            level.playSound(null, entity, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.2F, 1);
        }
    }

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (kind == Kind.SCHRABIDIC) {
            Fluids3Client.fog(pos.getX() - 0.5 + random.nextDouble() * 2, pos.getY() - 0.5 + random.nextDouble() * 2,
                    pos.getZ() - 0.5 + random.nextDouble() * 2);
        }
        if (!kind.lava()) return;
        if (level.isEmptyBlock(pos.above())) {
            if (random.nextInt(100) == 0) {
                double x = pos.getX() + random.nextFloat(), y = pos.getY() + 1, z = pos.getZ() + random.nextFloat();
                level.addParticle(ParticleTypes.LAVA, x, y, z, 0, 0, 0);
                level.playLocalSound(x, y, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.2F + random.nextFloat() * 0.2F,
                        0.9F + random.nextFloat() * 0.15F, false);
            }
            if (random.nextInt(200) == 0) level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), SoundEvents.LAVA_AMBIENT,
                    SoundSource.BLOCKS, 0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false);
        }
        if (random.nextInt(10) == 0 && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && !level.getBlockState(pos.below(2)).blocksMotion()) {
            level.addParticle(ParticleTypes.DRIPPING_LAVA, pos.getX() + random.nextFloat(), pos.getY() - 1.05,
                    pos.getZ() + random.nextFloat(), 0, 0, 0);
        }
    }
}
