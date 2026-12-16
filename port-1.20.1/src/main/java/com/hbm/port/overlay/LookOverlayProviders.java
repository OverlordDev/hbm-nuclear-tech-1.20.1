package com.hbm.port.overlay;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.block.crane.CraneSplitterEntity;
import com.hbm.port.block.drone.WaypointEntity;
import com.hbm.port.block.fluidvalves.FlowControlPumpEntity;
import com.hbm.port.block.fluidvalves.FluidCounterValveEntity;
import com.hbm.port.block.fluidvalves.FluidValveEntity;
import com.hbm.port.block.signals.RadioEntity;
import com.hbm.port.block.signals.SignalsRegistration.Kind;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.autosawicf.AutosawEntity;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.battery.BatterySocketEntity;
import com.hbm.port.machine.boiler.HeatBoilerEntity;
import com.hbm.port.machine.converters.ConverterHeRfEntity;
import com.hbm.port.machine.converters.ConverterRfHeEntity;
import com.hbm.port.machine.converters.MachineDrainEntity;
import com.hbm.port.machine.foundry.FoundryOutletEntity;
import com.hbm.port.machine.deuterium.DeuteriumExtractorEntity;
import com.hbm.port.machine.industrial.IndustrialBoilerEntity;
import com.hbm.port.machine.industrial.IndustrialGeneratorEntity;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Central registry replacing the per-class original {@code printHook} methods. Each branch
 * reproduces its original hook's lines, colours and number formatting exactly; blocks whose
 * port slice already draws the same overlay ({@code DuctsClient.Overlay},
 * {@code MachineOverlay}, {@code WiringOverlay}/{@code GaugeOverlay}, teleporter
 * {@code TableScreen}) are deliberately not claimed here so nothing draws twice.
 */
public final class LookOverlayProviders {
    private LookOverlayProviders() { }

    /**
     * The original resolution order: a held {@link ILookOverlay} item first, then the aimed
     * block entity (or block implementing {@link ILookOverlay}), then this registry.
     * Returns {@code null} when no overlay should be drawn.
     */
    @Nullable
    public static OverlayData dataFor(Level level, BlockPos pos, @Nullable ItemStack held) {
        if (held != null && held.getItem() instanceof ILookOverlay itemOverlay) {
            OverlayData data = itemOverlay.printHook(level, pos);
            if (data != null) return data;
        }
        if (level == null || pos == null) return null;
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof ILookOverlay blockOverlay) {
            OverlayData data = blockOverlay.printHook(level, pos);
            if (data != null) return data;
        }
        return dataFor(level, pos);
    }

    @Nullable
    public static OverlayData dataFor(Level level, BlockPos pos) {
        if (level == null || pos == null) return null;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return null;
        Component title = level.getBlockState(pos).getBlock().getName();

        if (blockEntity instanceof FluidCounterValveEntity valve) {
            List<String> text = new ArrayList<>();
            text.add(LookOverlayFormat.colorPrefix(valve.getFluidType().getColor(), fluidName(valve.getFluidType())));
            text.add("Counter: " + valve.getCounter());
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof FluidValveEntity valve) {
            // FluidValve and FluidSwitch share this entity, as in the original.
            List<String> text = new ArrayList<>();
            text.add(LookOverlayFormat.colorPrefix(valve.getFluidType().getColor(), fluidName(valve.getFluidType())));
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof FlowControlPumpEntity pump) {
            List<String> text = new ArrayList<>();
            text.add(LookOverlayFormat.GREEN + "-> " + LookOverlayFormat.RESET + fluidName(pump.tank.getTankType())
                    + " (" + pump.tank.getPressure() + " PU): " + LookOverlayFormat.format(pump.bufferSize) + "mB/t"
                    + LookOverlayFormat.RED + " ->");
            text.add("Priority: " + LookOverlayFormat.YELLOW + pump.priority.name());
            if (pump.redstone) text.add(LookOverlayFormat.RED + "Disabled by redstone");
            if (pump.tank.getFill() > 0) text.add(LookOverlayFormat.format(pump.tank.getFill()) + "mB buffered");
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof AutosawEntity saw) {
            List<String> text = new ArrayList<>();
            text.add(fluidName(saw.tank.getTankType()) + ": " + saw.tank.getFill() + "/" + saw.tank.getMaxFill() + "mB");
            if (saw.isSuspended) {
                text.add(LookOverlayFormat.RED + "! "
                        + Component.translatable("block.hbm.machine_autosaw.suspended").getString() + " !");
            }
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof HeatBoilerEntity boiler) {
            return boilerOverlay(title, boiler.heat, boiler.tanks);
        }
        if (blockEntity instanceof IndustrialBoilerEntity boiler) {
            return boilerOverlay(title, boiler.heat, boiler.tanks);
        }
        if (blockEntity instanceof DeuteriumExtractorEntity extractor) {
            // Covers the tower too: DeuteriumTowerEntity extends the extractor and the
            // original tower hook used the same power/tank lines.
            List<String> text = new ArrayList<>();
            text.add((extractor.power < extractor.getMaxPower() / 20 ? LookOverlayFormat.RED : LookOverlayFormat.GREEN)
                    + "Power: " + LookOverlayFormat.shortNumber(extractor.power) + "HE");
            for (int i = 0; i < extractor.tanks.length; i++) {
                text.add(tankText(i < 1, extractor.tanks[i], false));
            }
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof ConverterHeRfEntity converter) {
            List<String> text = new ArrayList<>();
            text.add(LookOverlayFormat.GREEN + "-> " + LookOverlayFormat.RESET
                    + LookOverlayFormat.shortNumber(converter.power) + "HE");
            text.add(LookOverlayFormat.RED + "<- " + LookOverlayFormat.RESET
                    + LookOverlayFormat.shortNumber(converter.storage.getEnergyStored()) + "RF");
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof ConverterRfHeEntity converter) {
            List<String> text = new ArrayList<>();
            text.add(LookOverlayFormat.GREEN + "-> " + LookOverlayFormat.RESET
                    + LookOverlayFormat.shortNumber(converter.storage.getEnergyStored()) + "RF");
            text.add(LookOverlayFormat.RED + "<- " + LookOverlayFormat.RESET
                    + LookOverlayFormat.shortNumber(converter.power) + "HE");
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof BatteryEntity battery) {
            List<String> text = new ArrayList<>();
            long max = battery.getMaxPower();
            text.add(LookOverlayFormat.shortNumber(battery.power) + " / " + LookOverlayFormat.shortNumber(max) + "HE");
            text.add(LookOverlayFormat.percentLine(max == 0 ? 0 : (double) battery.power / (double) max));
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof BatterySocketEntity socket) {
            ItemStack stack = socket.getItem(BatterySocketEntity.SLOT_BATTERY);
            if (stack == null || stack.isEmpty()) return null;
            List<String> text = new ArrayList<>();
            long max = socket.syncMaxPower;
            text.add(LookOverlayFormat.shortNumber(socket.syncPower) + " / " + LookOverlayFormat.shortNumber(max) + "HE");
            text.add(LookOverlayFormat.percentLine(max == 0 ? 0 : (double) socket.syncPower / (double) max));
            return OverlayData.standard(stack.getHoverName(), text);
        }
        if (blockEntity instanceof CraneSplitterEntity splitter) {
            List<String> text = new ArrayList<>();
            text.add("Splitter ratio: " + splitter.leftRatio + ":" + splitter.rightRatio);
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof WaypointEntity.Transport waypoint) {
            List<String> text = new ArrayList<>();
            text.add("Waypoint distance: " + waypoint.overlayHeight());
            BlockPos next = waypoint.overlayNext();
            if (next != null && next.getY() != -1) {
                text.add("Next waypoint: " + next.getX() + " / " + next.getY() + " / " + next.getZ());
            }
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof com.hbm.port.block.crate.DroneCrateEntity crate) {
            if (crate.nextY == -1) return null;
            List<String> text = new ArrayList<>();
            text.add("Next waypoint: " + crate.nextX + " / " + crate.nextY + " / " + crate.nextZ);
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof RadioEntity radio) {
            return radioOverlay(title, radio);
        }
        if (blockEntity instanceof MachineDrainEntity drain) {
            List<String> text = new ArrayList<>();
            text.add(LookOverlayFormat.GREEN + "-> " + LookOverlayFormat.RESET + fluidName(drain.tank.getTankType())
                    + ": " + drain.tank.getFill() + "/" + drain.tank.getMaxFill() + "mB");
            return OverlayData.standard(title, text);
        }
        if (blockEntity instanceof FoundryOutletEntity outlet) {
            List<String> text = new ArrayList<>();
            if (outlet.filter != null) {
                text.add(LookOverlayFormat.YELLOW + Component.translatable("foundry.filter",
                        Component.translatableWithFallback(outlet.filter.unlocalizedName(), outlet.filter.name())).getString());
            }
            if (outlet.invertFilter) {
                text.add(LookOverlayFormat.YELLOW + Component.translatable("foundry.invertFilter").getString());
            }
            if (outlet.invertRedstone) {
                text.add(LookOverlayFormat.DARK_RED + Component.translatable("foundry.inverted").getString());
            }
            return OverlayData.foundry(title, text);
        }
        if (blockEntity instanceof IndustrialGeneratorEntity) {
            return new OverlayData("Industrial Generator Memorial", 0xff8000, 0x804000,
                    List.of("In memory of all that we have lost"));
        }
        return null;
    }

    /** The aimed entity's own hook, called after the block paths (original order). */
    @Nullable
    public static OverlayData dataForEntity(net.minecraft.world.entity.Entity entity, Level level, BlockPos pos) {
        if (entity instanceof ILookOverlay overlay) return overlay.printHook(level, pos);
        return null;
    }

    private static OverlayData boilerOverlay(Component title, int heat, HbmFluidTank[] tanks) {
        List<String> text = new ArrayList<>();
        text.add(LookOverlayFormat.heatLineNoSpace(heat));
        if (tanks.length > 0) text.add(tankText(true, tanks[0], true));
        if (tanks.length > 1) text.add(tankText(false, tanks[1], true));
        return OverlayData.standard(title, text);
    }

    private static OverlayData radioOverlay(Component title, RadioEntity radio) {
        List<String> text = new ArrayList<>();
        Kind kind = radio.overlayKind();
        switch (kind) {
            case CONTROLLER -> text.add(LookOverlayFormat.AQUA + "Freq: " + radio.overlayChannel());
            case COUNTER -> {
                for (int i = 0; i < 3; i++) {
                    if (radio.overlayChannelAt(i).isEmpty()) continue;
                    text.add(LookOverlayFormat.AQUA + "Freq " + (i + 1) + ": " + radio.overlayChannelAt(i));
                    text.add(LookOverlayFormat.RED + "Signal " + (i + 1) + ": " + radio.overlayCount(i));
                }
            }
            case READER -> {
                for (int i = 0; i < 8; i++) {
                    if (radio.overlayChannelAt(i).isEmpty() || radio.overlayNameAt(i).isEmpty()) continue;
                    text.add(LookOverlayFormat.AQUA + radio.overlayChannelAt(i) + ": " + radio.overlayNameAt(i));
                }
            }
            default -> {
                // Logic, relay, receiver and sender share the RWBase shape.
                if (!radio.overlayChannel().isEmpty()) {
                    text.add(LookOverlayFormat.AQUA + "Freq: " + radio.overlayChannel());
                }
                text.add(LookOverlayFormat.RED + "Signal: " + radio.overlaySignal());
            }
        }
        return OverlayData.standard(title, text);
    }

    private static String tankText(boolean input, HbmFluidTank tank, boolean formatted) {
        return formatted
                ? LookOverlayFormat.tankLineFormatted(input, fluidName(tank.getTankType()), tank.getFill(), tank.getMaxFill())
                : LookOverlayFormat.tankLine(input, fluidName(tank.getTankType()), tank.getFill(), tank.getMaxFill());
    }

    private static String fluidName(@Nullable HbmFluid type) {
        if (type == null) return "";
        return Component.translatableWithFallback(type.getUnlocalizedName(), type.getName()).getString();
    }

    /** Registry presence check used by tests and the client handler for diagnostics. */
    public static boolean supports(Class<? extends BlockEntity> type) {
        return type != null && (FluidValveEntity.class.isAssignableFrom(type)
                || FlowControlPumpEntity.class.isAssignableFrom(type)
                || AutosawEntity.class.isAssignableFrom(type)
                || HeatBoilerEntity.class.isAssignableFrom(type)
                || IndustrialBoilerEntity.class.isAssignableFrom(type)
                || DeuteriumExtractorEntity.class.isAssignableFrom(type)
                || BatteryEntity.class.isAssignableFrom(type)
                || BatterySocketEntity.class.isAssignableFrom(type)
                || ConverterHeRfEntity.class.isAssignableFrom(type)
                || ConverterRfHeEntity.class.isAssignableFrom(type)
                || CraneSplitterEntity.class.isAssignableFrom(type)
                || WaypointEntity.Transport.class.isAssignableFrom(type)
                || RadioEntity.class.isAssignableFrom(type)
                || IndustrialGeneratorEntity.class.isAssignableFrom(type));
    }

    public static boolean isOverlayItem(Item item) {
        return item instanceof ILookOverlay;
    }
}
