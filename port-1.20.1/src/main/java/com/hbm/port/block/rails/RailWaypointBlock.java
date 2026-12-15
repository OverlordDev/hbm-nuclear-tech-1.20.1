package com.hbm.port.block.rails;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Port of {@code BlockRailWaypointSystem}: the polyline snapping and travel logic of the two
 * switches. The original debug particle line ({@code ParticleUtil.spawnDroneLine}) is omitted.
 */
public abstract class RailWaypointBlock extends RailDummyBlock {
    public final List<RailDef> railDefs = new ArrayList<>();

    protected RailWaypointBlock(Properties properties, RailVisual visual) {
        super(properties, visual);
    }

    public static final class RailDef {
        public final String name;
        public final List<RailVec3> nodes = new ArrayList<>();

        public RailDef(String name) {
            this.name = name;
        }
    }

    protected static RailVec3 node(double x, double z) {
        return new RailVec3(x, 0.1875D, z);
    }

    private record Link(RailVec3[] points, RailDef def) { }

    public boolean canCross(Level world, int x, int y, int z, RailVec3 from, RailVec3 to, RailDef def) {
        return true;
    }

    @Override
    public TrackGauge getGauge(Level world, BlockPos pos) {
        return TrackGauge.STANDARD;
    }

    @Override
    protected int[] dimensions() {
        return new int[] {0, 0, 7, 7, 1, 0};
    }

    @Override
    protected int placementOffset() {
        return 7;
    }

    @Override
    protected boolean supportsSwitch() {
        return true;
    }

    /** Original getPositionFromNode; the core facing replaces the core metadata rotation. */
    public RailVec3 getPositionFromNode(RailVec3 core, RailVec3 node, Direction dir) {
        float rotation = switch (dir) {
            case NORTH -> 90.0F / 180.0F * (float) Math.PI;
            case WEST -> 180.0F / 180.0F * (float) Math.PI;
            case SOUTH -> 270.0F / 180.0F * (float) Math.PI;
            default -> 0.0F;
        };
        RailVec3 copy = new RailVec3(node.x, node.y, node.z);
        copy.rotateAroundY(rotation);
        return core.addVector(copy.x, copy.y, copy.z);
    }

    /** Original getClosestPointOnLink. */
    public RailVec3 getClosestPointOnLink(RailVec3 pointA, RailVec3 pointB, RailVec3 pointP) {
        RailVec3 ap = new RailVec3(pointP.x - pointA.x, 0.0D, pointP.z - pointA.z);
        RailVec3 ab = new RailVec3(pointB.x - pointA.x, 0.0D, pointB.z - pointA.z);
        double magAB = ab.x * ab.x + ab.z * ab.z;
        double dotProd = ap.x * ab.x + ap.z * ab.z;
        double dist = dotProd / magAB;
        if (dist < 0.0D) return pointA;
        if (dist > 1.0D) return pointB;
        if (dist < 0.0D || dist > 1.0D) return null;
        return new RailVec3(pointA.x + ab.x * dist, pointA.y + (pointB.y - pointA.y) * dist, pointA.z + ab.z * dist);
    }

    protected static boolean checkSwitchBranch(Level level, BlockPos placed, Direction dir) {
        Direction d = dir.getOpposite();
        Direction r = dir.getClockWise();
        for (int i = 0; i < 4; i++) if (!free(level, branch(placed, d, r, 2 + i, 2))) return false;
        for (int i = 0; i < 2; i++) if (!free(level, branch(placed, d, r, 4 + i, 3))) return false;
        if (!free(level, branch(placed, d, r, 5, 4))) return false;
        for (int j = 0; j < 2; j++) for (int i = 0; i < 2; i++)
            if (!free(level, branch(placed, d, r, 6 + j, 3 + i))) return false;
        if (!free(level, branch(placed, d, r, 7, 5))) return false;
        for (int j = 0; j < 7; j++) for (int i = 0; i < 2; i++)
            if (!free(level, branch(placed, d, r, 8 + j, 4 + i))) return false;
        return true;
    }

    protected static BlockPos branch(BlockPos placed, Direction d, Direction r, int alongD, int alongR) {
        return placed.offset(d.getStepX() * alongD + r.getStepX() * alongR, 0,
                d.getStepZ() * alongD + r.getStepZ() * alongR);
    }

    private static boolean free(Level level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced();
    }

    @Override
    protected boolean checkRequirement(Level level, BlockPos placed, Direction dir, int offset) {
        return super.checkRequirement(level, placed, dir, offset) && checkSwitchBranch(level, placed, dir);
    }

    @Override
    protected RailVec3 snapAndMove(Level world, BlockPos pos, double trainX, double trainY, double trainZ,
            double motionX, double motionY, double motionZ, double speed, RailContext info, MoveContext context) {
        BlockPos corePos = findCore(world, pos);
        if (corePos == null) return new RailVec3(trainX, trainY, trainZ);
        int cX = corePos.getX();
        int cY = corePos.getY();
        int cZ = corePos.getZ();
        Direction dir = world.getBlockState(corePos).getValue(FACING);
        double moveAngle = Math.atan2(motionX, motionZ) * 180.0D / Math.PI + 90.0D;
        RailVec3 trainPos = new RailVec3(trainX, trainY, trainZ);
        RailVec3 train = new RailVec3(trainX, trainY, trainZ);
        RailVec3 core = new RailVec3(cX + 0.5D, cY, cZ + 0.5D);

        List<List<Link>> links = new ArrayList<>();
        for (RailDef def : railDefs) {
            List<Link> linkList = new ArrayList<>();
            links.add(linkList);
            for (int i = 0; i < def.nodes.size() - 1; i++) {
                RailVec3 vec1 = getPositionFromNode(core, def.nodes.get(i), dir);
                RailVec3 vec2 = getPositionFromNode(core, def.nodes.get(i + 1), dir);
                linkList.add(new Link(new RailVec3[] {vec1, vec2}, def));
            }
        }

        Link closest = null;
        RailVec3 startingPos = null;
        List<Link> cDef = null;
        double angularDiff;
        double linkAngle;
        double dist = Double.MAX_VALUE;
        boolean d = true;

        for (List<Link> chain : links) {
            for (Link link : chain) {
                RailVec3[] array = link.points;
                RailVec3 point = getClosestPointOnLink(array[0], array[1], train);
                if (point != null) {
                    RailVec3 delta = point.subtract(train);
                    double length = delta.lengthVector();
                    if (!canCross(world, cX, cY, cZ, trainPos, point, link.def)) continue;
                    linkAngle = RailMath.generateYaw(array[1], array[0]);
                    angularDiff = RailMath.angularDifference(linkAngle, -moveAngle);
                    if (angularDiff < -180.0D) {
                        angularDiff += 180.0D;
                        linkAngle += 180.0D;
                        d = false;
                    }
                    if (angularDiff > 0.0D) {
                        angularDiff -= 180.0D;
                        linkAngle -= 180.0D;
                        d = false;
                    }
                    if (length < dist) {
                        closest = link;
                        startingPos = point;
                        cDef = chain;
                        dist = length;
                    }
                }
            }
        }

        if (closest == null) return new RailVec3(trainX, trainY, trainZ);

        double distRemaining = speed;
        boolean engaged = false;
        RailVec3 currentPos = startingPos;
        for (int i = d ? 0 : cDef.size() - 1; d ? (i < cDef.size()) : (i >= 0); i += d ? 1 : -1) {
            Link link = cDef.get(i);
            RailVec3[] array = link.points;
            if (!engaged) {
                if (link == closest) engaged = true;
                else continue;
            }
            RailVec3 nextNode = array[d ? 1 : 0];
            RailVec3 delta = nextNode.subtract(currentPos);
            if (!canCross(world, cX, cY, cZ, currentPos, nextNode, link.def)) break;
            double len = delta.lengthVector();
            if (len >= distRemaining) {
                info.overshoot = 0.0D;
                double newYaw = RailMath.generateYaw(nextNode, currentPos);
                if (Math.abs(RailMath.angularDifference(newYaw, moveAngle)) < 45.0D) info.yaw = (float) newYaw;
                else info.yaw = (float) moveAngle;
                delta.normalize();
                return new RailVec3(currentPos.x - delta.x * distRemaining / len,
                        currentPos.y - delta.y * distRemaining / len,
                        currentPos.z - delta.z * distRemaining / len);
            }
            distRemaining -= len;
            currentPos = nextNode;
        }

        info.overshoot = distRemaining;
        info.pos = BlockPos.containing(currentPos.x, currentPos.y, currentPos.z);
        return currentPos;
    }
}
