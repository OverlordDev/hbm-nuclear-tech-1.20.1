package com.hbm.port.block.wands;

import com.hbm.port.item.lock.ILockable;
import com.hbm.port.block.ladders.LootPile;
import com.hbm.port.world.loot.LootGenerator;
import com.hbm.port.world.loot.LootPool;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import org.slf4j.Logger;

/** Port of {@code BlockWandLoot.TileEntityWandLoot}. */
public class WandLootEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();

    static final List<String> LOOT_NAMES = List.of(
            "LOOT_BOOKLET", "LOOT_CAPNUKE", "LOOT_MEDICINE", "LOOT_CAPSTASH", "LOOT_MAKESHIFT_GUN",
            "LOOT_NUKE_STORAGE", "LOOT_BONES", "LOOT_GLYPHID_HIVE", "LOOT_METEOR", "LOOT_FLAREGUN",
            "LOOT_MECHANICAL", "LOOT_SHIT", "LOOT_GEAR", "LOOT_SUPPLIES");
    static final List<String> ITEM_POOL_NAMES = List.of(
            "POOL_SUPPLIES", "POOL_WEAPONS", "POOL_AMMO", "POOL_MACHINE_PARTS", "POOL_NUKE_FUEL",
            "POOL_SILO", "POOL_OFFICE_TRASH", "POOL_FILING_CABINET", "POOL_SOLID_FUEL", "POOL_VAULT_LAB",
            "POOL_VAULT_LOCKERS", "POOL_METEOR_SAFE", "POOL_OIL_RIG", "POOL_RTG", "POOL_REPAIR_MATERIALS",
            "POOL_GENERIC", "POOL_ANTENNA", "POOL_EXPENSIVE", "POOL_NUKE_TRASH", "POOL_NUKE_MISC",
            "POOL_VERTIBIRD", "POOL_SPACESHIP", "POOL_PILE_HIVE", "POOL_PILE_BONES", "POOL_PILE_CAPS",
            "POOL_PILE_MED_SYRINGE", "POOL_PILE_MED_PILLS", "POOL_PILE_MAKESHIFT_GUN", "POOL_PILE_MAKESHIFT_WRENCH",
            "POOL_PILE_MAKESHIFT_PLATES", "POOL_PILE_MAKESHIFT_WIRE", "POOL_PILE_NUKE_STORAGE", "POOL_PILE_OF_GARBAGE",
            "POOL_PILE_MECHANICAL", "POOL_PILE_GEAR", "POOL_PILE_SUPPLIES", "POOL_RED_PEDESTAL", "POOL_BLACK_SLAB",
            "POOL_BLACK_PART", "POOL_SAT_MINER", "POOL_SAT_LUNAR", "POOL_VAULT_RUSTY", "POOL_VAULT_STANDARD",
            "POOL_VAULT_REINFORCED", "POOL_VAULT_UNBREAKABLE", "POOL_METEORITE_TREASURE", "POOL_BLUEPRINTS",
            "POOL_SODA", "POOL_SNACKS", "TEMPORARY_GLUNCH_BEYOND_BLACK_ROOM_ITEM_POOL");

    private static final GameProfile FAKE_PROFILE = new GameProfile(UUID.fromString("839eb18c-50bc-400c-8291-9383f09763e7"), "[NTM]");
    private static FakePlayer fakePlayer;

    public boolean triggerReplace;
    public Block replaceBlock = WandUtil.decoLoot();
    public int replaceMeta;
    public String poolName = "LOOT_BOOKLET";
    public int minItems;
    public int maxItems = 1;
    public float placedRotation;
    public float lockMod = 0;
    public int lockCode = 0;
    public boolean cheesable = true;

    WandLootEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.WAND_LOOT_ENTITY.get(), pos, state);
    }

    public static List<String> getPoolNames(boolean loot) {
        return loot ? LOOT_NAMES : ITEM_POOL_NAMES;
    }

    void serverTick() {
        if (level == null || level.isClientSide) return;
        if (triggerReplace) replace();
        else if (level.getGameTime() % 20 == 0) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Original {@code replace()}: swap this placeholder for the configured block and rotate it. */
    void replace() {
        if (!(level.getBlockState(worldPosition).getBlock() instanceof WandLootBlock)) {
            LOGGER.warn("Somehow the block at: {}, {}, {} isn't a loot block but we're doing a TE update as if it is, cancelling!",
                    worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            return;
        }
        Block block = replaceBlock == null || replaceBlock == net.minecraft.world.level.block.Blocks.AIR
                ? WandUtil.decoLoot() : replaceBlock;
        BlockState state = block.defaultBlockState();
        level.setBlock(worldPosition, state, 2);
        BlockEntity te = level.getBlockEntity(worldPosition);
        if (te == null || te instanceof WandLootEntity) {
            LOGGER.warn("TE set incorrectly at: {}, {}, {}.", worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
            if (block instanceof EntityBlock entityBlock) {
                te = entityBlock.newBlockEntity(worldPosition, state);
                if (te != null) level.setBlockEntity(te);
            }
        }
        if (!(level instanceof ServerLevel server)) return;
        try {
            if (fakePlayer == null || fakePlayer.level() != level) fakePlayer = FakePlayerFactory.get(server, FAKE_PROFILE);
            fakePlayer.setYRot(placedRotation);
            fakePlayer.setYHeadRot(placedRotation);
            fakePlayer.setXRot(0F);
            ItemStack fakeStack = new ItemStack(block, 1);
            block.setPlacedBy(level, worldPosition, level.getBlockState(worldPosition), fakePlayer, fakeStack);
            if (block instanceof net.minecraft.world.level.block.ChestBlock) {
                // The vanilla chest takes its facing in getStateForPlacement, which a fake placement skips.
                level.setBlock(worldPosition, level.getBlockState(worldPosition).setValue(
                        net.minecraft.world.level.block.ChestBlock.FACING,
                        net.minecraft.core.Direction.fromYRot(placedRotation).getOpposite()), 2);
            }
        } catch (Exception ex) {
            LOGGER.warn("Failed to correctly rotate loot block at: {}, {}, {}", worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
        }
        // Lock and fill run after the fake-player placement: the original fills first, but
        // the port storage crate unpacks (clears) its inventory in setPlacedBy, which would
        // wipe both. The net effect matches the original order.
        te = level.getBlockEntity(worldPosition);
        if (te instanceof ILockable lockable && lockCode != 0) {
            lockable.setPins(lockCode);
            lockable.setMod(lockMod);
            lockable.setCheesable(lockMod != 0);
            lockable.lock();
        }
        if (te instanceof Container inventory) {
            int count = minItems;
            if (maxItems - minItems > 0) count += level.random.nextInt(maxItems - minItems);
            LootPool.fillContainer(inventory, poolName, level.random, count);
        } else if (te instanceof LootPile) {
            LootGenerator.applyLoot(level, worldPosition, poolName, level.random);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        Block writeBlock = replaceBlock == null ? WandUtil.decoLoot() : replaceBlock;
        tag.putString("block", WandUtil.blockId(writeBlock));
        tag.putInt("meta", replaceMeta);
        tag.putInt("min", minItems);
        tag.putInt("max", maxItems);
        tag.putString("pool", poolName);
        tag.putFloat("rot", placedRotation);
        tag.putInt("lockCode", lockCode);
        tag.putFloat("lockMod", lockMod);
        tag.putBoolean("cheesable", cheesable);
        tag.putBoolean("trigger", triggerReplace);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        replaceBlock = WandUtil.blockById(tag.getString("block"), null);
        replaceMeta = tag.getInt("meta");
        minItems = tag.getInt("min");
        maxItems = tag.getInt("max");
        poolName = tag.getString("pool");
        placedRotation = tag.getFloat("rot");
        if (replaceBlock == null) replaceBlock = WandUtil.decoLoot();
        lockCode = tag.getInt("lockCode");
        lockMod = tag.getFloat("lockMod");
        cheesable = tag.getBoolean("cheesable");
        triggerReplace = tag.getBoolean("trigger");
    }

    /** Original {@code ICopiable.getSettings}; block ids stay raw registry ids like the original ints. */
    public CompoundTag getSettings() {
        CompoundTag nbt = new CompoundTag();
        Block block = replaceBlock != null ? replaceBlock : WandUtil.decoLoot();
        nbt.putInt("replaceBlock", BuiltInRegistries.BLOCK.getId(block));
        nbt.putInt("replaceMeta", replaceMeta);
        nbt.putInt("minItems", minItems);
        nbt.putInt("maxItems", maxItems);
        nbt.putString("poolName", poolName);
        nbt.putInt("lockCode", lockCode);
        nbt.putFloat("lockMod", lockMod);
        nbt.putBoolean("cheesable", cheesable);
        return nbt;
    }

    /** Original {@code ICopiable.pasteSettings}. */
    public void pasteSettings(CompoundTag nbt, int index, Level world, Player player, int x, int y, int z) {
        replaceBlock = BuiltInRegistries.BLOCK.byId(nbt.getInt("replaceBlock"));
        replaceMeta = nbt.getInt("replaceMeta");
        minItems = nbt.getInt("minItems");
        maxItems = nbt.getInt("maxItems");
        poolName = nbt.getString("poolName");
        lockCode = nbt.getInt("lockCode");
        lockMod = nbt.getFloat("lockMod");
        cheesable = nbt.getBoolean("cheesable");
        setChanged();
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
