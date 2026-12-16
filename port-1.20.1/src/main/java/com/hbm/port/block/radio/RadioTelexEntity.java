package com.hbm.port.block.radio;

import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.api.rtty.RTTYSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.tileentity.network.TileEntityRadioTelex}. */
public class RadioTelexEntity extends BlockEntity implements MenuProvider, ComputerPeripheral {
    public static final int lineWidth = 33;
    public String txChannel = "";
    public String rxChannel = "";
    public String[] txBuffer = new String[]{"", "", "", "", ""};
    public String[] rxBuffer = new String[]{"", "", "", "", ""};
    public int sendingLine = 0;
    public int sendingIndex = 0;
    public boolean isSending = false;
    public int sendingWait = 0;
    public int writingLine = 0;
    public boolean printAfterRx = false;
    public boolean deleteOnReceive = true;
    public char sendingChar = ' ';
    public static final char eol = '\n';
    public static final char eot = '\u0004';
    public static final char bell = '\u0007';
    public static final char print = '\u000c';
    public static final char pause = '\u0016';
    public static final char clear = '\u007f';
    private CompoundTag lastClientTag;

    RadioTelexEntity(BlockPos pos, BlockState state) {
        super(RadioRegistration.TELEX_ENTITY.get(), pos, state);
    }

    void tick() {
        if (level == null || level.isClientSide) return;
        RTTYSystem.serverTick(level);
        sendingChar = ' ';
        if (isSending && txChannel.isEmpty()) isSending = false;
        if (isSending) {
            if (sendingWait > 0) {
                sendingWait--;
            } else {
                String line = txBuffer[sendingLine];
                if (line.length() > sendingIndex) {
                    char c = line.charAt(sendingIndex);
                    sendingIndex++;
                    if (c == pause) {
                        sendingWait = 20;
                    } else {
                        RTTYSystem.broadcast(level, txChannel, c);
                        sendingChar = c;
                    }
                } else if (sendingLine >= 4) {
                    isSending = false;
                    RTTYSystem.broadcast(level, txChannel, eot);
                    sendingLine = 0;
                    sendingIndex = 0;
                } else {
                    RTTYSystem.broadcast(level, txChannel, eol);
                    sendingLine++;
                    sendingIndex = 0;
                }
            }
        }
        if (!rxChannel.isEmpty()) {
            RTTYSystem.Channel chan = RadioBus.listen(level, rxChannel);
            // RbmkRtty stamps at publication time; equality is the port equivalent of the
            // original PRE-phase timestamp window (timeStamp > worldTime - 2).
            if (chan != null && chan.signal instanceof Character && chan.timeStamp == level.getGameTime() && chan.timeStamp != -1) {
                char c = (Character) chan.signal;
                if (deleteOnReceive) {
                    deleteOnReceive = false;
                    for (int i = 0; i < 5; i++) rxBuffer[i] = "";
                    writingLine = 0;
                }
                if (c == eot) {
                    if (printAfterRx) {
                        printAfterRx = false;
                        print();
                    }
                    deleteOnReceive = true;
                } else if (c == eol) {
                    if (writingLine < 4) writingLine++;
                    setChanged();
                } else if (c == bell) {
                    level.playSound(null, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 2F, 0.5F);
                } else if (c == print) {
                    printAfterRx = true;
                } else if (c == clear) {
                    for (int i = 0; i < 5; i++) rxBuffer[i] = "";
                    writingLine = 0;
                } else {
                    rxBuffer[writingLine] += c;
                    setChanged();
                }
            }
        }
        syncClient();
    }

    private CompoundTag clientTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("syncOnly", true);
        for (int i = 0; i < 5; i++) {
            tag.putString("cTx" + i, txBuffer[i]);
            tag.putString("cRx" + i, rxBuffer[i]);
        }
        tag.putString("txChan", txChannel);
        tag.putString("rxChan", rxChannel);
        tag.putInt("sendingChar", sendingChar);
        return tag;
    }

    private void syncClient() {
        CompoundTag tag = clientTag();
        if (!tag.equals(lastClientTag)) {
            lastClientTag = tag;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public void applyControl(CompoundTag data) {
        for (int i = 0; i < 5; i++) {
            if (data.contains("tx" + i)) txBuffer[i] = data.getString("tx" + i);
        }
        String cmd = data.getString("cmd");
        if ("snd".equals(cmd) && !isSending) {
            isSending = true;
            sendingLine = 0;
            sendingIndex = 0;
        }
        if ("rxprt".equals(cmd)) print();
        if ("rxcls".equals(cmd)) {
            for (int i = 0; i < 5; i++) rxBuffer[i] = "";
            writingLine = 0;
        }
        if ("sve".equals(cmd)) {
            txChannel = data.getString("txChan");
            rxChannel = data.getString("rxChan");
            setChanged();
        }
        if (level != null) syncClient();
    }

    public void print() {
        ItemStack stack = new ItemStack(Items.PAPER);
        List<String> text = new ArrayList<>();
        for (int i = 0; i < 5; i++) if (!rxBuffer[i].isEmpty()) text.add(rxBuffer[i]);
        if (!stack.hasTag()) stack.setTag(new CompoundTag());
        CompoundTag display = new CompoundTag();
        ListTag lore = new ListTag();
        for (String line : text) lore.add(StringTag.valueOf("\u00a7r\u00a77" + line));
        display.put("Lore", lore);
        stack.getOrCreateTag().put("display", display);
        stack.setHoverName(Component.literal("Message"));
        level.addFreshEntity(new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
                worldPosition.getZ() + 0.5, stack));
    }

    /* ComputerPeripheral: exact original OpenComputers callbacks of TileEntityRadioTelex. */

    @Override public String componentName() { return "ntm_telex"; }

    @Override public String[] methods() {
        return new String[]{"getChannels", "setChannels", "getSendingTexts", "getReceivingText",
                "setSendingText", "printMessage", "clearAll", "sendMessage"};
    }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        return switch (method) {
            case "getChannels" -> new Object[]{txChannel, rxChannel};
            case "setChannels" -> {
                String[] old = {txChannel, rxChannel};
                rxChannel = args.checkString(0);
                txChannel = args.checkString(1);
                setChanged();
                syncClient();
                yield new Object[]{old[0], old[1]};
            }
            case "getSendingTexts" -> new Object[]{txBuffer[0], txBuffer[1], txBuffer[2], txBuffer[3], txBuffer[4]};
            case "getReceivingText" -> new Object[]{rxBuffer[0], rxBuffer[1], rxBuffer[2], rxBuffer[3], rxBuffer[4]};
            case "setSendingText" -> {
                for (int i = 0; i < 5; i++) {
                    if (args.checkAny(i) == null || args.checkString(i).isEmpty()) {
                        txBuffer[i] = "";
                        continue;
                    }
                    String text = args.checkString(i);
                    txBuffer[i] = text.length() > lineWidth ? text.substring(0, lineWidth) : text;
                }
                setChanged();
                syncClient();
                yield new Object[]{true};
            }
            case "printMessage" -> { print(); yield new Object[0]; }
            case "clearAll" -> {
                for (int i = 0; i < 5; i++) rxBuffer[i] = "";
                writingLine = 0;
                setChanged();
                syncClient();
                yield new Object[0];
            }
            case "sendMessage" -> {
                if (!isSending) {
                    isSending = true;
                    sendingLine = 0;
                    sendingIndex = 0;
                    yield new Object[]{true};
                }
                yield new Object[]{false};
            }
            default -> throw new NoSuchMethodException(method);
        };
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < 5; i++) {
            tag.putString("tx" + i, txBuffer[i]);
            tag.putString("rx" + i, rxBuffer[i]);
        }
        tag.putString("txChan", txChannel);
        tag.putString("rxChan", rxChannel);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.getBoolean("syncOnly")) {
            for (int i = 0; i < 5; i++) {
                txBuffer[i] = tag.getString("cTx" + i);
                rxBuffer[i] = tag.getString("cRx" + i);
            }
            txChannel = tag.getString("txChan");
            rxChannel = tag.getString("rxChan");
            sendingChar = (char) tag.getInt("sendingChar");
            return;
        }
        for (int i = 0; i < 5; i++) {
            txBuffer[i] = tag.getString("tx" + i);
            rxBuffer[i] = tag.getString("rx" + i);
        }
        txChannel = tag.getString("txChan");
        rxChannel = tag.getString("rxChan");
    }

    @Override public CompoundTag getUpdateTag() { return clientTag(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm.radio_telex"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new TelexMenu(id, inv, this);
    }
}
