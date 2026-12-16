package com.hbm.port.entity.train;

import com.hbm.port.block.rails.IRailNTM;
import com.hbm.port.block.rails.IRailNTM.MoveContext;
import com.hbm.port.block.rails.IRailNTM.RailCheckType;
import com.hbm.port.block.rails.RailVec3;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemTrain} ({@code ModItems.train}, metadata item).
 * The two original subtypes are flattened into separate registry items like the port's
 * drone items: metadata 0 keeps the unsuffixed {@code train} id
 * ({@code CARGO_TRAM}), metadata 1 is {@code train_cargo_tram_trailer}. The original had
 * no recipe and a null creative tab, so neither is added here either.
 */
public class ItemTrain extends Item {
    public enum EnumTrainType {
        CARGO_TRAM("Electric", "Standard Gauge", "10m/s", "0.2m/s²", "<1m/s", "Yes"),
        CARGO_TRAM_TRAILER(null, "Standard Gauge", "Yes", null, null, "No");

        public final String engine;
        public final String gauge;
        public final String maxSpeed;
        public final String acceleration;
        public final String brakeThreshold;
        public final String parkingBrake;

        EnumTrainType(String engine, String gauge, String maxSpeed, String acceleration,
                String brakeThreshold, String parkingBrake) {
            this.engine = engine;
            this.gauge = gauge;
            this.maxSpeed = maxSpeed;
            this.acceleration = acceleration;
            this.brakeThreshold = brakeThreshold;
            this.parkingBrake = parkingBrake;
        }

        public int meta() { return ordinal(); }

        public EntityRailCarBase create(Level level) {
            return switch (this) {
                case CARGO_TRAM -> new TrainCargoTram(level);
                case CARGO_TRAM_TRAILER -> new TrainCargoTramTrailer(level);
            };
        }
    }

    private final EnumTrainType type;

    public ItemTrain(EnumTrainType type) {
        super(new Item.Properties().stacksTo(1));
        this.type = type;
    }

    public EnumTrainType type() { return type; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        EnumTrainType train = type;
        if (train.engine != null) addLine(tooltip, "Engine: ", train.engine);
        addLine(tooltip, "Gauge: ", train.gauge);
        if (train.maxSpeed != null) addLine(tooltip, "Max Speed: ", train.maxSpeed);
        if (train.acceleration != null) addLine(tooltip, "Acceleration: ", train.acceleration);
        if (train.brakeThreshold != null) addLine(tooltip, "Engine Brake Threshold: ", train.brakeThreshold);
        if (train.parkingBrake != null) addLine(tooltip, "Parking Brake: ", train.parkingBrake);
    }

    private static void addLine(List<Component> tooltip, String label, String value) {
        tooltip.add(Component.literal(label).withStyle(ChatFormatting.GREEN)
                .append(Component.literal(value).withStyle(ChatFormatting.RESET)));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof IRailNTM rail)) return InteractionResult.PASS;
        EntityRailCarBase train = type.create(level);
        if (train.getGauge() != rail.getGauge(level, pos)) return InteractionResult.PASS;
        var hit = context.getClickLocation();
        train.setPos(hit.x(), hit.y(), hit.z());
        Player player = context.getPlayer();
        train.setYRot(player != null ? player.getYRot() : 0.0F);
        BlockPos anchor = train.getCurrentAnchorPos();
        RailVec3 corePos = train.getRelPosAlongRail(anchor, 0.0D, new MoveContext(RailCheckType.CORE, 0.0D));
        if (corePos != null) {
            train.setPos(corePos.x, corePos.y, corePos.z);
            RailVec3 frontPos = train.getRelPosAlongRail(anchor, train.getLengthSpan(),
                    new MoveContext(RailCheckType.FRONT, train.getCollisionSpan() - train.getLengthSpan()));
            RailVec3 backPos = train.getRelPosAlongRail(anchor, -train.getLengthSpan(),
                    new MoveContext(RailCheckType.BACK, train.getCollisionSpan() - train.getLengthSpan()));
            if (frontPos != null && backPos != null) {
                if (!level.isClientSide) {
                    train.setYRot(EntityRailCarBase.generateYaw(frontPos, backPos));
                    level.addFreshEntity(train);
                }
                context.getItemInHand().shrink(1);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }
}
