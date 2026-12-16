package com.hbm.port.block.final1;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code DungeonSpawner.TileEntityDungeonSpawner} and both phase tables. The spire
 * waits for a player, spawns ten undead soldiers in a radius-10 ring (twice, at least 60 ticks
 * apart with none alive within 50 blocks), then gifts the skeleton holder 18 blocks above and
 * turns to obsidian. The altar gifts the pedestal above it, waits for a nearby player, then
 * explodes (vanilla power 3 in place of the original {@code ExplosionVNT} weapon effect),
 * spawns ten soldiers in a radius-5 ring and turns to obsidian. Soldier spawning and the two
 * secret gifts look their registry ids up and no-op while absent; see {@link MobSpawn}.
 * NBT round-trips {@code phase} and {@code type} only, as the original (never {@code timer}).
 */
public class DungeonSpawnerBlockEntity extends BlockEntity {
    public enum Type {
        SPIRE, ALTAR
    }

    public int phase;
    public int timer;
    public Type type = Type.SPIRE;

    public DungeonSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(Final1Registration.DUNGEON_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DungeonSpawnerBlockEntity tile) {
        tile.tick();
    }

    /** {@code TileEntityDungeonSpawner.updateEntity}, server side. */
    public void tick() {
        if (level == null || level.isClientSide) return;
        if (type == Type.SPIRE) phaseSpire();
        else phaseAltar();
        if (phaseCondition()) {
            phase++;
            timer = 0;
        } else {
            timer++;
        }
        setChanged();
    }

    public boolean phaseCondition() {
        return type == Type.SPIRE ? conditionSpire() : conditionAltar();
    }

    private boolean conditionSpire() {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        BlockPos p = worldPosition;
        if (phase == 0) {
            if (level.getGameTime() % 20 != 0) return false;
            AABB box = new AABB(p.getX(), p.getY() - 2, p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1).inflate(20, 10, 20);
            return !level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, box).isEmpty();
        }
        if (phase < 3) {
            if (level.getGameTime() % 20 != 0 || timer < 60) return false;
            AABB box = new AABB(p.getX(), p.getY() - 2, p.getZ(), p.getX() + 1, p.getY() + 1, p.getZ() + 1).inflate(50, 20, 50);
            return countSoldiers(box) == 0;
        }
        return false;
    }

    private boolean conditionAltar() {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        BlockPos p = worldPosition;
        if (phase == 0) {
            AABB box = new AABB(p.getX(), p.getY() + 2, p.getZ(), p.getX() + 1, p.getY() + 3, p.getZ() + 1).inflate(100, 20, 100);
            return !level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, box).isEmpty();
        }
        if (phase == 2) {
            AABB box = new AABB(p.getX(), p.getY() + 2, p.getZ(), p.getX() + 1, p.getY() + 3, p.getZ() + 1).inflate(25, 15, 25);
            return !level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, box).isEmpty();
        }
        return false;
    }

    private void phaseSpire() {
        BlockPos p = worldPosition;
        if ((phase == 1 || phase == 2) && timer == 0) spawnRing(10.0);
        if (phase > 2) {
            BlockPos holder = p.above(18);
            if (level.getBlockEntity(holder) != null && level.getBlockState(holder).is(blockById("skeleton_holder"))) {
                ItemStack gift = level.random.nextInt(5) == 0 ? itemStack("item_secret_aberrator") : itemStack("clay_tablet");
                setDisplayItem(holder, gift);
            }
            level.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
        }
    }

    private void phaseAltar() {
        BlockPos p = worldPosition;
        if (phase == 1) {
            BlockPos pedestal = p.above();
            if (level.getBlockEntity(pedestal) != null && level.getBlockState(pedestal).is(blockById("pedestal"))) {
                ItemStack gift = itemStack(level.random.nextBoolean() ? "item_secret_folly" : "item_secret_aberrator");
                setDisplayItem(pedestal, gift);
                phase++;
                setChanged();
                return;
            }
        }
        if (phase == 3) {
            BlockPos pedestal = p.above();
            if (level.getBlockEntity(pedestal) != null && level.getBlockState(pedestal).is(blockById("pedestal"))) {
                setDisplayItem(pedestal, ItemStack.EMPTY);
                level.explode(null, p.getX() + 0.5, p.getY() + 2.5, p.getZ() + 0.5, 3.0F, Level.ExplosionInteraction.BLOCK);
                spawnRing(5.0);
            }
            level.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
        }
    }

    /** Ten soldiers on the {@code Vec3NT} ring: start (radius,0,0), rotate 36 degrees per step. */
    private void spawnRing(double radius) {
        BlockPos p = worldPosition;
        double x = radius;
        double z = 0.0;
        double cos = Math.cos(Math.PI / 5.0);
        double sin = Math.sin(Math.PI / 5.0);
        for (int i = 0; i < 10; i++) {
            Entity mob = MobSpawn.create(level, "entity_ntm_undead_soldier");
            if (mob != null) {
                for (int j = 0; j < 7; j++) {
                    double px = p.getX() + 0.5 + x;
                    double py = p.getY() - 3 + j;
                    double pz = p.getZ() + 0.5 + z;
                    mob.moveTo(px, py, pz, i * 36.0F, 0F);
                    if (MobSpawn.canSpawnHere(level, mob)) {
                        MobSpawn.finalizeSpawn(level, mob);
                        level.addFreshEntity(mob);
                        break;
                    }
                }
            }
            double nx = x * cos + z * sin;
            double nz = z * cos - x * sin;
            x = nx;
            z = nz;
        }
    }

    private int countSoldiers(AABB box) {
        if (!(level instanceof ServerLevel server)) return 0;
        int count = 0;
        for (Entity entity : server.getAllEntities()) {
            if (entity.getType() == MobSpawn.type("entity_ntm_undead_soldier") && box.contains(entity.position())) count++;
        }
        return count;
    }

    private static net.minecraft.world.level.block.Block blockById(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id));
    }

    private static ItemStack itemStack(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Writes the deco2 display entity's item through its NBT, as the stones slice does. */
    private void setDisplayItem(BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity == null) return;
            CompoundTag tag = entity.saveWithoutMetadata();
            tag.remove("item");
            entity.load(tag);
            entity.setChanged();
            level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 2);
            return;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) return;
        BlockState state = level.getBlockState(pos);
        CompoundTag tag = entity.saveWithoutMetadata();
        tag.put("item", stack.save(new CompoundTag()));
        entity.load(tag);
        entity.setChanged();
        level.sendBlockUpdated(pos, state, state, 2);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("phase", phase);
        tag.putByte("type", (byte) type.ordinal());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        phase = tag.getInt("phase");
        int ordinal = tag.getByte("type");
        type = ordinal >= 0 && ordinal < Type.values().length ? Type.values()[ordinal] : Type.SPIRE;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
}
