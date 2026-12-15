package com.hbm.port.block.power3;

import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class Tesla extends Block implements EntityBlock {
    private static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("hbm", "electricity"));
    private static final List<String> METALS = List.of("chainmail", "iron", "silver", "gold", "platinum", "tin", "lead",
            "liquidator", "schrabidium", "euphemium", "steel", "cmb", "titanium", "alloy", "copper", "bronze", "electrum",
            "t45", "t51", "bj", "starmetal", "hazmat", "rubber", "hev", "ajr", "rpa", "spacesuit");

    Tesla() { super(Power3Registration.properties().noOcclusion()); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Coil(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != Power3Registration.COIL.get() ? null :
                (world, pos, block, tile) -> ((Coil) tile).tick((ServerLevel) world);
    }

    static boolean faraday(Player player) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.isEmpty()) return false;
            if (stack.hasTag() && stack.getTag().getFloat("hfr_cladding") > 0) continue;
            String name = stack.getDescriptionId().toLowerCase(Locale.US);
            if (METALS.stream().noneMatch(name::contains)) return false;
        }
        return true;
    }

    static float damage(float health, int count) { return Math.min(20, Math.max(3, health * 0.5F)) / count; }

    static final class Coil extends PowerReceiver {
        private long power;
        private String name;
        final List<Vec3> targets = new ArrayList<>();

        Coil(BlockPos pos, BlockState state) { super(Power3Registration.COIL.get(), pos, state); }
        @Override public long getPower() { return power; }
        @Override public void setPower(long value) { power = value; }
        @Override public long getMaxPower() { return 100_000L; }
        @Override public AABB getRenderBoundingBox() { return INFINITE_EXTENT_AABB; }

        // TileEntityMachineBase saved only its empty inventory and optional name. HE is transient.
        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.put("items", new ListTag());
            if (name != null) tag.putString("name", name);
        }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            name = tag.contains("name") ? tag.getString("name") : null;
            targets.clear();
            for (var entry : tag.getList("targets", 10)) {
                var t = (CompoundTag) entry;
                targets.add(new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")));
            }
        }

        @Override public CompoundTag getUpdateTag() {
            var tag = saveWithoutMetadata();
            var list = new ListTag();
            for (Vec3 target : targets) {
                var t = new CompoundTag();
                t.putDouble("x", target.x);
                t.putDouble("y", target.y);
                t.putDouble("z", target.z);
                list.add(t);
            }
            tag.put("targets", list);
            return tag;
        }

        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        void tick(ServerLevel world) {
            boolean hadTargets = !targets.isEmpty();
            targets.clear();
            if (world.getBlockState(worldPosition.below()).is(Power3Registration.METEOR.get())) power = getMaxPower();
            if (power >= 5_000) {
                power -= 5_000;
                zap(world, Vec3.atBottomCenterOf(worldPosition).add(0, 1.75, 0));
            }
            if (hadTargets || !targets.isEmpty()) world.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), UPDATE_CLIENTS);
        }

        private void zap(ServerLevel world, Vec3 origin) {
            var nearby = world.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(10));
            for (LivingEntity entity : nearby) {
                if (entity instanceof Ocelot) continue;
                Vec3 middle = entity.position().add(0, entity.getBbHeight() / 2, 0);
                if (origin.distanceToSqr(middle) > 100 || world.clip(new ClipContext(origin, middle,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getType() != HitResult.Type.MISS) continue;
                switch (ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()).toString()) {
                    case "hbm:entity_taint_crab" -> {
                        targets.add(entity.position().add(0, 1.25, 0));
                        entity.heal(15);
                        continue;
                    }
                    case "hbm:entity_tesla_crab" -> {
                        targets.add(entity.position().add(0, 1, 0));
                        entity.heal(10);
                        continue;
                    }
                    case "hbm:entity_cyber_crab" -> {
                        targets.add(middle);
                        continue;
                    }
                }
                targets.add(middle);
                if (entity instanceof Creeper creeper) {
                    if (!creeper.isPowered()) {
                        var tag = new CompoundTag();
                        creeper.addAdditionalSaveData(tag);
                        tag.putBoolean("powered", true);
                        creeper.readAdditionalSaveData(tag);
                    }
                    continue;
                }
                if (entity instanceof Player player && faraday(player)) continue;
                DamageSource source = new DamageSource(world.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ELECTRICITY)) {
                    @Override public boolean is(TagKey<DamageType> tag) {
                        return tag == DamageTypeTags.BYPASSES_ARMOR || tag == DamageTypeTags.BYPASSES_RESISTANCE
                                || tag == DamageTypeTags.BYPASSES_ENCHANTMENTS || super.is(tag);
                    }
                };
                // Original denominator includes obstructed, exempt and out-of-sphere AABB candidates.
                if (entity.hurt(source, damage(entity.getMaxHealth(), nearby.size()))) {
                    HbmSounds.play(world, middle.x, middle.y, middle.z, "weapon.tesla", 1, 1);
                }
            }
        }
    }
}
