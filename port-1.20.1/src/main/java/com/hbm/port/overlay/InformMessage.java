package com.hbm.port.overlay;

import java.util.Objects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

/**
 * Wire form of the original {@code PlayerInformPacket}: a slot id, a display duration in
 * milliseconds and the fancy (component) payload. The port always sends the component
 * form, serialised with {@link Component#toJson(Component)} /
 * {@link Component.Serializer#fromJson(String)}.
 */
public record InformMessage(Component text, int id, int millis) {
    public InformMessage {
        Objects.requireNonNull(text, "text");
    }

    public InformMessage(FriendlyByteBuf buffer) {
        this(Component.Serializer.fromJson(buffer.readUtf(32767)), buffer.readVarInt(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(Component.Serializer.toJson(text), 32767);
        buffer.writeVarInt(id);
        buffer.writeVarInt(millis);
    }
}
