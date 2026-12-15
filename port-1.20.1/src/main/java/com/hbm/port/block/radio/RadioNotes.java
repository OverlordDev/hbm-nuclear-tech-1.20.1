package com.hbm.port.block.radio;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Port of {@code com.hbm.util.NoteBuilder} and the instrumentation table of {@code TileEntityRadioRec}. */
final class RadioNotes {
    enum Instrument { PIANO, BASSDRUM, SNARE, CLICKS, BASSGUITAR }
    enum Note { F_SHARP, G, G_SHARP, A, A_SHARP, B, C, C_SHARP, D, D_SHARP, E, F }
    enum Octave { LOW, MID, HIGH }
    record Beat(Instrument instrument, Note note, Octave octave) { }

    private RadioNotes() { }

    static List<Beat> translate(String beat) {
        String[] hits = beat.split("-");
        List<Beat> notes = new ArrayList<>(hits.length);
        try {
            for (String hit : hits) {
                String[] parts = hit.split(":");
                notes.add(new Beat(Instrument.values()[Integer.parseInt(parts[0])], Note.values()[Integer.parseInt(parts[1])],
                        Octave.values()[Integer.parseInt(parts[2])]));
            }
        } catch (RuntimeException ex) {
            return List.of();
        }
        return notes;
    }

    static SoundEvent sound(Instrument instrument) {
        return switch (instrument) {
            case BASSDRUM -> SoundEvents.NOTE_BLOCK_BASEDRUM.value();
            case SNARE -> SoundEvents.NOTE_BLOCK_SNARE.value();
            case CLICKS -> SoundEvents.NOTE_BLOCK_HAT.value();
            case BASSGUITAR -> SoundEvents.NOTE_BLOCK_BASS.value();
            default -> SoundEvents.NOTE_BLOCK_HARP.value();
        };
    }

    static float pitch(Note note, Octave octave) {
        int noteId = note.ordinal() + octave.ordinal() * 12;
        return (float) Math.pow(2.0D, (noteId - 12) / 12.0D);
    }
}
