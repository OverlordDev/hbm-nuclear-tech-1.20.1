package com.hbm.port.sound;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class HbmSounds {
    static final DeferredRegister<SoundEvent> EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HbmPort.MOD_ID);
    private static final Set<String> EXISTING = Set.of("block.open_door", "block.reactor_start", "block.reactor_stop",
            "block.centrifuge_operate", "item.upgradeplug", "weapon.fstbmb_ping", "weapon.fstbmb_start");
    private record Entry(RegistryObject<SoundEvent> event, SoundSource source) {}
    private static final Map<String, Entry> BY_KEY = new HashMap<>();

    /** One broadcast play, captured only while {@link #startRecording()} is active (GameTests). */
    public record Played(String key, double x, double y, double z, float volume, float pitch) {}
    private static final List<Played> RECORDED = new ArrayList<>();
    private static boolean recording;

    public static void startRecording() { RECORDED.clear(); recording = true; }
    public static void stopRecording() { recording = false; RECORDED.clear(); }
    public static List<Played> recorded() { return List.copyOf(RECORDED); }
    /** Records a vanilla stand-in play (e.g. woodbreak) through the same test hook. */
    public static void note(String key, double x, double y, double z, float volume, float pitch) {
        if (recording) RECORDED.add(new Played(key, x, y, z, volume, pitch));
    }

    static {
        catalog().entrySet().forEach(pair -> {
            String path = pair.getKey();
            JsonObject definition = pair.getValue().getAsJsonObject();
            String key = definition.get("legacyKey").getAsString();
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, path);
            RegistryObject<SoundEvent> event = EXISTING.contains(path)
                    ? RegistryObject.create(id, ForgeRegistries.SOUND_EVENTS)
                    : EVENTS.register(path, () -> SoundEvent.createVariableRangeEvent(id));
            SoundSource source = switch (definition.get("category").getAsString()) {
                case "block" -> SoundSource.BLOCKS;
                case "player" -> SoundSource.PLAYERS;
                case "record" -> SoundSource.RECORDS;
                case "ambient" -> SoundSource.AMBIENT;
                case "hostile" -> SoundSource.HOSTILE;
                case "neutral" -> SoundSource.NEUTRAL;
                default -> throw new IllegalArgumentException("Unknown sound category for " + key);
            };
            if (BY_KEY.put(key, new Entry(event, source)) != null) throw new IllegalStateException("Duplicate sound " + key);
        });
    }

    private HbmSounds() {}

    static JsonObject catalog() {
        var stream = HbmSounds.class.getResourceAsStream("/assets/hbm/sounds.json");
        if (stream == null) throw new IllegalStateException("Missing HBM sounds.json");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Entry entry(String key) {
        Entry entry = BY_KEY.get(key);
        if (entry == null) throw new IllegalArgumentException("Unknown HBM sound " + key);
        return entry;
    }

    public static SoundEvent get(String key) { return entry(key).event().get(); }

    public static void play(Level level, double x, double y, double z, String key, float volume, float pitch) {
        if (level.isClientSide) return;
        Entry entry = entry(key);
        note(key, x, y, z, volume, pitch);
        level.playSound(null, x, y, z, entry.event().get(), entry.source(), volume, pitch);
    }

    public static void playAt(Player player, String key, float volume, float pitch) {
        play(player.level(), player.getX(), player.getY(), player.getZ(), key, volume, pitch);
    }
}
