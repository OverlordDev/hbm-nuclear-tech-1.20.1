package com.hbm.port.api.rtty;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of {@code com.hbm.util.NoteBuilder}: the beat string format {@code instrument:note:octave}
 * joined with {@code -}. The enum orders are the original ones because the encoded ordinals are
 * part of the RTTY test channel signal and of the FM radio decoder.
 */
public final class NoteBuilder {
    public enum Instrument { PIANO, BASSDRUM, SNARE, CLICKS, BASSGUITAR }
    public enum Note { F_SHARP, G, G_SHARP, A, A_SHARP, B, C, C_SHARP, D, D_SHARP, E, F }
    public enum Octave { LOW, MID, HIGH }

    public record Beat(Instrument instrument, Note note, Octave octave) { }

    private final StringBuilder beat = new StringBuilder();

    private NoteBuilder() { }

    public static NoteBuilder start() { return new NoteBuilder(); }

    public NoteBuilder add(Instrument instrument, Note note, Octave octave) {
        if (beat.length() > 0) beat.append('-');
        beat.append(instrument.ordinal()).append(':').append(note.ordinal()).append(':').append(octave.ordinal());
        return this;
    }

    public String end() { return beat.toString(); }

    /** {@code NoteBuilder.translate}: malformed input yields an empty list, never an exception. */
    public static List<Beat> translate(String beat) {
        List<Beat> notes = new ArrayList<>();
        if (beat == null || beat.isEmpty()) return notes;
        String[] hits = beat.split("-");
        try {
            for (String hit : hits) {
                String[] parts = hit.split(":");
                notes.add(new Beat(Instrument.values()[Integer.parseInt(parts[0])],
                        Note.values()[Integer.parseInt(parts[1])], Octave.values()[Integer.parseInt(parts[2])]));
            }
        } catch (RuntimeException ex) {
            return List.of();
        }
        return notes;
    }
}
