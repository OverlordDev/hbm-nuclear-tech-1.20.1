package com.hbm.port.entity.fx;

import com.hbm.port.block.deco.DecoRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code ExplosionTom}: the spiral column machine of the Horizons crater. Each
 * {@link #update()} breaks one ring column, shaping the crater bowl at terrain height 63 with the
 * original bowl/peak-ring/rim gaussian formulas, placing tektite (1/200 osmiridium ore), clearing
 * water/ice/snow/burnable blocks inside the rim and flooding the lower interior with lava.
 * NBT keys are the original {@code exp_} prefixed fields.
 */
public class ExplosionTom {
    public int posX;
    public int posY;
    public int posZ;
    public int lastposX = 0;
    public int lastposZ = 0;
    public int radius;
    public int radius2;
    private final Level level;
    private int n = 1;
    private int nlimit;
    private int shell;
    private int leg;
    private int element;

    public ExplosionTom(int x, int y, int z, Level level, int radius) {
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.level = level;
        this.radius = radius;
        this.radius2 = radius * radius;
        this.nlimit = this.radius2 * 4;
    }

    public boolean update() {
        this.breakColumn(this.lastposX, this.lastposZ);
        this.shell = (int) Math.floor((Math.sqrt(this.n) + 1D) / 2D);
        int shell2 = this.shell * 2;
        this.leg = (int) Math.floor((this.n - (shell2 - 1) * (shell2 - 1)) / (double) shell2);
        this.element = (this.n - (shell2 - 1) * (shell2 - 1)) - shell2 * this.leg - this.shell + 1;
        this.lastposX = this.leg == 0 ? this.shell : this.leg == 1 ? -this.element : this.leg == 2 ? -this.shell : this.element;
        this.lastposZ = this.leg == 0 ? this.element : this.leg == 1 ? this.shell : this.leg == 2 ? -this.element : -this.shell;
        this.n++;
        return this.n > this.nlimit;
    }

    private void breakColumn(int x, int z) {
        int dist = this.radius2 - (x * x + z * z);
        if (dist <= 0 || this.radius <= 0) return;
        int pX = this.posX + x;
        int pZ = this.posZ + z;
        double flatDist = Math.sqrt(x * x + z * z);

        int y = 256;
        int terrain = 63;
        double cA = (terrain - Math.pow(Math.E, -flatDist * flatDist / 40000D) * 13D) + this.level.random.nextInt(2);
        double cB = cA + Math.pow(Math.E, -Math.pow(flatDist - 200D, 2) / 400D) * 13D;
        int craterFloor = (int) (cB + Math.pow(Math.E, -Math.pow(flatDist - 500D, 2) / 2000D) * 37D);
        for (int i = 256; i > 0; i--) {
            BlockPos probe = new BlockPos(pX, i, pZ);
            if (i == craterFloor || !this.level.getBlockState(probe).isAir()) {
                y = i;
                break;
            }
        }
        int height = terrain - 14;
        int offset = 20;
        int threshold = (int) (flatDist * (height + offset) / this.radius) + this.level.random.nextInt(2) - offset;

        while (y > threshold) {
            if (y <= 0) break;
            BlockPos center = new BlockPos(pX, y, pZ);
            if (y <= craterFloor) {
                if (this.level.random.nextInt(200) == 0) {
                    this.level.setBlock(center, DecoRegistration.ORE_TEKTITE_OSMIRIDIUM.get().defaultBlockState(), 2);
                } else {
                    this.level.setBlock(center, DecoRegistration.TEKTITE.get().defaultBlockState(), 2);
                }
            } else if (y > terrain + 1) {
                if (flatDist < 500D) {
                    for (int i = -2; i < 3; i++) for (int j = -2; j < 3; j++) for (int k = -2; k < 3; k++) {
                        BlockPos side = new BlockPos(pX + i, y + j, pZ + k);
                        BlockState state = this.level.getBlockState(side);
                        if (isCraterLiquid(state) || isBurnable(state, side)) {
                            this.level.setBlock(side, Blocks.AIR.defaultBlockState(), 2);
                            this.level.setBlock(center, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                    this.level.setBlock(center, Blocks.AIR.defaultBlockState(), 2);
                }
            } else {
                for (int i = -2; i < 3; i++) for (int j = -2; j < 3; j++) for (int k = -2; k < 3; k++) {
                    BlockState side = this.level.getBlockState(new BlockPos(pX + i, y + j, pZ + k));
                    BlockState sameLayer = this.level.getBlockState(new BlockPos(pX + i, y, pZ + k));
                    if (isCraterLiquid(side) || sameLayer.isAir()) {
                        this.level.setBlock(new BlockPos(pX + i, y, pZ + k), Blocks.LAVA.defaultBlockState(), 2);
                        this.level.setBlock(center, Blocks.LAVA.defaultBlockState(), 2);
                    }
                }
                this.level.setBlock(center, Blocks.LAVA.defaultBlockState(), 2);
            }
            y--;
        }
    }

    private static boolean isCraterLiquid(BlockState state) {
        return state.is(Blocks.WATER) || state.is(Blocks.ICE) || state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.POWDER_SNOW);
    }

    private boolean isBurnable(BlockState state, BlockPos pos) {
        return state.is(Blocks.WATER) || state.is(Blocks.ICE) || state.is(Blocks.SNOW)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)
                || state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.LEAVES)
                || state.is(BlockTags.FLOWERS) || state.isFlammable(this.level, pos, Direction.UP);
    }

    public void saveToNbt(CompoundTag tag, String name) {
        tag.putInt(name + "posX", this.posX);
        tag.putInt(name + "posY", this.posY);
        tag.putInt(name + "posZ", this.posZ);
        tag.putInt(name + "lastposX", this.lastposX);
        tag.putInt(name + "lastposZ", this.lastposZ);
        tag.putInt(name + "radius", this.radius);
        tag.putInt(name + "radius2", this.radius2);
        tag.putInt(name + "n", this.n);
        tag.putInt(name + "nlimit", this.nlimit);
        tag.putInt(name + "shell", this.shell);
        tag.putInt(name + "leg", this.leg);
        tag.putInt(name + "element", this.element);
    }

    public void readFromNbt(CompoundTag tag, String name) {
        this.posX = tag.getInt(name + "posX");
        this.posY = tag.getInt(name + "posY");
        this.posZ = tag.getInt(name + "posZ");
        this.lastposX = tag.getInt(name + "lastposX");
        this.lastposZ = tag.getInt(name + "lastposZ");
        this.radius = tag.getInt(name + "radius");
        this.radius2 = tag.getInt(name + "radius2");
        this.n = tag.getInt(name + "n");
        this.nlimit = tag.getInt(name + "nlimit");
        this.shell = tag.getInt(name + "shell");
        this.leg = tag.getInt(name + "leg");
        this.element = tag.getInt(name + "element");
    }
}
