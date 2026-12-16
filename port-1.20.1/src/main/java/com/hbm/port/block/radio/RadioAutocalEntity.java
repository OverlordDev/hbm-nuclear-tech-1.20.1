package com.hbm.port.block.radio;

import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.block.signals.RadioEndpoint;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.tileentity.network.TileEntityRadioAUTOCAL}. */
public class RadioAutocalEntity extends BlockEntity implements MenuProvider, RadioEndpoint.Interactive, ComputerPeripheral {
    public boolean isOn = false;
    public boolean ignoreError = false;
    public boolean autoReboot = false;
    public boolean suspended = false;
    public String[] script = new String[0];
    public AutocalParser.Context ctx;
    public String[] history = new String[]{"", "", "", "", "", ""};
    private CompoundTag lastClientTag;

    RadioAutocalEntity(BlockPos pos, BlockState state) {
        super(RadioRegistration.AUTOCAL_ENTITY.get(), pos, state);
    }

    private void ensureContext() {
        if (ctx == null) ctx = new AutocalParser.Context(level);
        if (ctx.world != level) ctx.world = level;
    }

    void tick() {
        if (level == null || level.isClientSide) return;
        RTTYSystem.serverTick(level);
        if (level.getGameTime() % 60 == 0) setChanged();
        ensureContext();
        if (!isOn && autoReboot) isOn = true;
        if (!isOn) suspended = false;
        if (isOn && !suspended) {
            int emergencyBrake = 100;
            for (int i = 0; i < ctx.clockSpeed && emergencyBrake > 0; i++) {
                emergencyBrake--;
                if (ctx.current == script.length) {
                    stop("Program has terminated");
                    break;
                }
                if (ctx.current < 0 || ctx.current >= script.length) {
                    stop("Program index is out of bounds");
                    break;
                }
                try {
                    int index = ctx.current;
                    ctx.current++;
                    String line = script[index];
                    AutocalParser.StatementReturn ret = AutocalParser.eval(ctx, line);
                    if (ret != AutocalParser.StatementReturn.SKIP) pushMsg(index + ": " + line);
                    history[0] = "Buffer: " + ctx.readBuffer();
                    if (ret == AutocalParser.StatementReturn.END_TICK) break;
                    if (ret == AutocalParser.StatementReturn.SHUTDOWN) stop("Program requested shutdown");
                    if (!ignoreError) {
                        switch (ret) {
                            case UNRECOGNIZED_COMMAND -> stop("Unrecognized command");
                            case PARAMETER_MISSING -> stop("Parameter missing");
                            case PARAMETER_OOB -> stop("Parameter out of bounds");
                            case PARAMETER_PARSE_ERROR -> stop("Error parsing parameter");
                            case NO_DESTINATION -> stop("Missing JMP destination");
                            case ARITHMETIC_EXCEPTION -> stop("Arithmetic error");
                            case BUFFER_EMPTY -> stop("Buffer empty");
                            case UNDEFINED -> stop("Undefined behavior");
                            case STACK_EXCEEDED -> stop("Stack exceeded capacity");
                            default -> { }
                        }
                    } else if (ret.error) {
                        ctx.variables.putString("last_error", ret.name().toLowerCase(Locale.US));
                    }
                    if (ret == AutocalParser.StatementReturn.SKIP) i--;
                } catch (Exception ex) {
                    stop("Evaluation unsuccessful");
                }
            }
        }
        syncClient();
    }

    private CompoundTag clientTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("isOn", isOn);
        tag.putBoolean("ignoreError", ignoreError);
        tag.putBoolean("autoReboot", autoReboot);
        tag.putBoolean("suspended", suspended);
        ListTag lines = new ListTag();
        for (String line : history) lines.add(StringTag.valueOf(line == null ? "" : line));
        tag.put("history", lines);
        return tag;
    }

    private void syncClient() {
        CompoundTag tag = clientTag();
        if (!tag.equals(lastClientTag)) {
            lastClientTag = tag;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public void pushMsg(String msg) {
        for (int i = 2; i < history.length; i++) history[i - 1] = history[i];
        history[history.length - 1] = msg;
    }

    public void stop(String reason) {
        isOn = false;
        ensureContext();
        ctx.turnOff();
        pushMsg(reason);
    }

    public void suspend(String reason) {
        suspended = true;
        pushMsg(reason);
    }

    public void applyControl(CompoundTag data) {
        ensureContext();
        if (data.contains("on")) {
            if (suspended) suspended = false;
            else if (isOn) stop("User requested shutdown");
            else isOn = true;
        }
        if (data.contains("ignore")) ignoreError = !ignoreError;
        if (data.contains("auto")) autoReboot = !autoReboot;
        if (data.contains("payload")) {
            ctx.jmp.clear();
            script = data.getString("payload").split("\n");
            for (int i = 0; i < script.length; i++) {
                script[i] = script[i].trim();
                AutocalParser.generateJumpPoints(ctx, script[i], i);
            }
            if (isOn) stop("Script has changed");
        }
        setChanged();
        if (level != null) syncClient();
    }

    public String[] getFunctionInfo() {
        return new String[]{"FUN:enable", "FUN:disable", "FUN:suspend", "FUN:resume"};
    }

    @Override public void runRORFunction(String name, String[] params) {
        if (name.equals("FUN:enable") && !isOn) isOn = true;
        if (name.equals("FUN:disable") && isOn) stop("RoR requested shutdown");
        if (name.equals("FUN:suspend") && !suspended) suspend("Suspended");
        if (name.equals("FUN:resume") && suspended) suspended = false;
        setChanged();
        if (level != null) syncClient();
    }

    /* ComputerPeripheral: exact original OpenComputers callbacks of TileEntityRadioAUTOCAL. */

    @Override public String componentName() { return "radio_autocal"; }

    @Override public String[] methods() {
        return new String[]{"setBuffer", "getBuffer", "setScript", "getScript", "setState", "getState",
                "setIgnoreError", "getIgnoreError", "setAutoReboot", "getAutoReboot", "getHistory"};
    }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        return switch (method) {
            case "setBuffer" -> setBuffer(args.checkString(0));
            case "getBuffer" -> new Object[]{getBuffer()};
            case "setScript" -> { setScript(args.checkString(0)); yield new Object[0]; }
            case "getScript" -> new Object[]{getScript()};
            case "setState" -> { setState(args.checkBoolean(0)); yield new Object[0]; }
            case "getState" -> new Object[]{isOn};
            case "setIgnoreError" -> { ignoreError = args.checkBoolean(0); setChanged(); yield new Object[0]; }
            case "getIgnoreError" -> new Object[]{ignoreError};
            case "setAutoReboot" -> { autoReboot = args.checkBoolean(0); setChanged(); yield new Object[0]; }
            case "getAutoReboot" -> new Object[]{autoReboot};
            case "getHistory" -> {
                int index = args.checkInteger(0);
                if (index >= 0 && index < history.length) yield new Object[]{history[index]};
                yield new Object[0];
            }
            default -> throw new NoSuchMethodException(method);
        };
    }

    public Object[] setBuffer(String value) {
        ensureContext();
        return new Object[]{ctx.writeBuffer(value)};
    }

    public String getBuffer() {
        ensureContext();
        return ctx.readBuffer();
    }

    public void setScript(String data) {
        ensureContext();
        ctx.jmp.clear();
        script = data.split("\n");
        for (int i = 0; i < script.length; i++) {
            script[i] = script[i].trim();
            AutocalParser.generateJumpPoints(ctx, script[i], i);
        }
        if (isOn) stop("Script has changed");
        setChanged();
        if (level != null) syncClient();
    }

    public String getScript() {
        StringBuilder joined = new StringBuilder();
        for (String line : script) joined.append(line).append('\n');
        return joined.toString();
    }

    public void setState(boolean state) {
        if (state) {
            isOn = true;
        } else {
            ensureContext();
            stop("User requested shutdown");
        }
        setChanged();
        if (level != null) syncClient();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("isOn", isOn);
        tag.putBoolean("ignoreError", ignoreError);
        tag.putBoolean("autoReboot", autoReboot);
        tag.putBoolean("suspended", suspended);
        ListTag lineList = new ListTag();
        for (String line : script) lineList.add(StringTag.valueOf(line));
        tag.put("script", lineList);
        ensureContext();
        ctx.writeToNBT(tag);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (!tag.contains("script") && !tag.contains("variables")) {
            isOn = tag.getBoolean("isOn");
            ignoreError = tag.getBoolean("ignoreError");
            autoReboot = tag.getBoolean("autoReboot");
            suspended = tag.getBoolean("suspended");
            ListTag lines = tag.getList("history", Tag.TAG_STRING);
            for (int i = 0; i < history.length; i++) history[i] = i < lines.size() ? lines.getString(i) : "";
            return;
        }
        isOn = tag.getBoolean("isOn");
        ignoreError = tag.getBoolean("ignoreError");
        autoReboot = tag.getBoolean("autoReboot");
        ListTag lineList = tag.getList("script", Tag.TAG_STRING);
        script = new String[lineList.size()];
        for (int i = 0; i < script.length; i++) script[i] = lineList.getString(i);
        ctx = new AutocalParser.Context(null);
        ctx.readFromNBT(tag, script);
    }

    @Override public CompoundTag getUpdateTag() { return clientTag(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm.radio_autocal"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new AutocalMenu(id, inv, this);
    }
}
