/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #6 - Warga Keren Bissmillah Cumlaude
 * 1 - 5026251027 - Veronica Ega Putri Habibie
 * 2 - 5026251043 - Tantrana Cinta Veliansyah
 * 3 - 5026251107 - Najwalina Azzahra
 */
package maze;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/**
 * Optional local WAV audio: a looping background track during gameplay plus one-shot effects.
 * Each file is opened once as a Clip on one background thread; a missing or unsupported file simply
 * stays silent. Nothing here runs on the Swing thread, and no cue ever has two copies playing.
 *
 * Nothing is ever cut off. Effects are trimmed to a short piece with soft ends when they are
 * loaded, the end of the music is blended into its loop point, and a small mixer tick (every
 * 20 ms) moves every volume in steps. All of this happens in memory; the files stay as they are.
 */
final class SoundBoard {
    /** file, start (s), length (s, 0 = to the end), loudness factor. Order is priority: a later effect may take over. */
    enum Cue {
        MUSIC("intro_theme.wav", 3f, 0f, 1f),          // skip the near-silent first 3 s of the track
        CLICK("button_click.wav", 0f, 0f, 1f),
        MOVE("move.wav", 1.5f, 0.35f, 3f),             // one short swish out of a 5 s recording
        COLLISION("collision.wav", 1.9f, 0.9f, 2f),    // start where the hit is loud
        VICTORY("victory.wav", 0f, 0f, 1f);

        final String file;
        final float startSec;
        final float lengthSec;
        final float loudness;
        Cue(String file, float startSec, float lengthSec, float loudness) {
            this.file = file;
            this.startSec = startSec;
            this.lengthSec = lengthSec;
            this.loudness = loudness;
        }
    }

    /** The music file ends with a fade-out; the loop leaves this many seconds of it unused. */
    private static final float LOOP_SKIP_TAIL_SECONDS = 2f;
    /** Length of the blend from the end of the music back into its beginning. */
    private static final float LOOP_BLEND_SECONDS = 3f;
    /** Where every repeat starts: after the quiet opening, so the music never sinks mid-voyage. */
    private static final float LOOP_FROM_SECONDS = 9f;
    private static final int TICK_MS = 20;
    /** Music level during gameplay, relative to the file's own level. */
    static final float AMBIENT_DB = -8f;
    private static final float SILENT_DB = -40f;
    private static final int FADE_IN_MS = 400;        // music start, so it never begins abruptly
    private static final int SETTLE_MS = 3000;        // after START VOYAGE: full level down to ambience
    private static final int MUSIC_OUT_MS = 400;      // music end or restart
    private static final int SFX_OUT_MS = 80;         // an effect that gives way to a more important one

    private final Map<Cue, Clip> clips = new EnumMap<>(Cue.class);
    private final List<Runnable> listeners = new ArrayList<>();
    private final ScheduledExecutorService worker;
    private volatile boolean muted;
    private volatile boolean musicWanted;   // true while a voyage is in progress

    // Mixer state. Only touched on the worker thread.
    private float musicDb = SILENT_DB;      // current music level
    private boolean rising;                 // fading in to leadInDb; afterwards settling to ambience
    private boolean ending;                 // fading out; then stop, or start again if still wanted
    private float leadInDb;                 // 0 dB after START VOYAGE, ambience after Restart
    private final Map<Cue, Float> leaving = new EnumMap<>(Cue.class);   // effects fading out, in dB

    SoundBoard(Path folder) {
        worker = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "odyssey-audio");
            t.setDaemon(true);
            return t;
        });
        if (folder != null) {
            worker.execute(() -> load(folder));
            worker.scheduleAtFixedRate(this::tick, TICK_MS, TICK_MS, TimeUnit.MILLISECONDS);
        }
    }

    /** A board with no sounds, for tests or callers that do not want audio. */
    static SoundBoard silent() { return new SoundBoard(null); }

    private void load(Path folder) {
        List<String> found = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Cue cue : Cue.values()) {
            File f = folder.resolve(cue.file).toFile();
            if (!f.isFile()) {
                missing.add(cue.file);
                continue;
            }
            try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) {
                AudioFormat format = in.getFormat();
                byte[] pcm = shape(cue, in.readAllBytes(), format);
                Clip clip = AudioSystem.getClip();
                clip.open(format, pcm, 0, pcm.length);
                clips.put(cue, clip);
                found.add(cue.file);
            } catch (Exception | LinkageError unsupported) {
                missing.add(cue.file + " (unreadable: " + unsupported.getClass().getSimpleName() + ")");
            }
        }
        System.out.println("Audio loaded: " + found + (missing.isEmpty() ? "" : "  skipped: " + missing));
    }

    /** The part of a recording the game uses, with soft ends. Only 16-bit little-endian is touched. */
    static byte[] shape(Cue cue, byte[] pcm, AudioFormat format) {
        if (format.getSampleSizeInBits() != 16 || format.isBigEndian()) return pcm;
        int frame = format.getFrameSize();
        float rate = format.getFrameRate();
        if (cue == Cue.MUSIC) return blendLoop(pcm, frame, rate);
        int from = (int) (cue.startSec * rate) * frame, length = (int) (cue.lengthSec * rate) * frame;
        if (length == 0 || from + length > pcm.length) return pcm;
        byte[] piece = Arrays.copyOfRange(pcm, from, from + length);
        int samples = length / 2, attack = samples / 12;
        for (int i = 0; i < samples; i++) {
            double fall = 1 - i / (double) samples;   // loud at once, then dying away like a splash
            put(piece, i, sample(piece, i) * cue.loudness * Math.min(1.0, i / (double) attack) * fall);
        }
        return piece;
    }

    /**
     * Makes the end of the music flow into its own loop point: the last seconds fade out while the
     * seconds just before the loop point fade in, so the jump back lands on the very next sample.
     */
    private static byte[] blendLoop(byte[] pcm, int frame, float rate) {
        int blend = (int) (LOOP_BLEND_SECONDS * rate) * frame / 2;
        int lead = (int) ((LOOP_FROM_SECONDS - LOOP_BLEND_SECONDS) * rate) * frame / 2;
        int end = pcm.length / 2 - (int) (LOOP_SKIP_TAIL_SECONDS * rate) * frame / 2;
        if (end < lead + 2 * blend) return pcm;   // too short to blend
        byte[] music = Arrays.copyOf(pcm, end * 2);
        for (int i = 0; i < blend; i++) {
            double t = i / (double) blend * Math.PI / 2;
            put(music, end - blend + i,
                    sample(pcm, end - blend + i) * Math.cos(t) + sample(pcm, lead + i) * Math.sin(t));
        }
        return music;
    }

    private static int sample(byte[] pcm, int i) { return pcm[2 * i + 1] << 8 | pcm[2 * i] & 0xff; }

    private static void put(byte[] pcm, int i, double value) {
        int v = (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value)));
        pcm[2 * i] = (byte) v;
        pcm[2 * i + 1] = (byte) (v >> 8);
    }

    boolean muted() { return muted; }

    /** Mute stops everything; unmute resumes the background loop only if a voyage is in progress. */
    void toggleMuted() {
        muted = !muted;
        boolean nowMuted = muted;
        worker.execute(() -> {
            if (nowMuted) {
                clips.values().forEach(Clip::stop);
                leaving.clear();
                ending = false;
            } else if (musicWanted) {
                Clip music = clips.get(Cue.MUSIC);
                if (music != null && !music.isRunning()) {
                    musicDb = SILENT_DB;
                    rising = true;
                    leadInDb = AMBIENT_DB;
                    setGain(music, SILENT_DB);
                    loop(music);
                }
            }
        });
        listeners.forEach(Runnable::run);
    }

    /** Runs on the Swing thread whenever mute changes, so every toggle label stays in sync. */
    void onChange(Runnable listener) { listeners.add(listener); }

    /**
     * Play a one-shot effect, never two at once and never cut off. While one is playing, a less
     * important one (or the same one again) is skipped; a more important one takes over softly.
     * The music keeps its level: effects are heard because they are louder (see Cue.loudness).
     */
    void play(Cue cue) {
        if (muted || cue == Cue.MUSIC) return;
        worker.execute(() -> {
            Clip clip = clips.get(cue);
            if (clip == null || muted) return;
            for (Map.Entry<Cue, Clip> other : clips.entrySet()) {
                if (other.getKey() == Cue.MUSIC || leaving.containsKey(other.getKey())
                        || !other.getValue().isRunning()) continue;
                if (other.getKey().compareTo(cue) >= 0) return;
                leaving.put(other.getKey(), 0f);
            }
            leaving.remove(cue);
            clip.stop();
            setGain(clip, 0f);
            clip.setFramePosition(0);
            clip.start();
        });
    }

    /** START VOYAGE: music from the top, fading in, then settling down to ambience. */
    void startMusic() { startMusic(true); }

    /** Restart / SAIL AGAIN: music from the top again, fading straight in at ambience level. */
    void restartMusic() { startMusic(false); }

    private void startMusic(boolean fromTitle) {
        musicWanted = true;
        worker.execute(() -> {
            Clip music = clips.get(Cue.MUSIC);
            if (music == null) return;
            leadInDb = fromTitle ? 0f : AMBIENT_DB;
            ending = music.isRunning();   // still playing: fade out first, then start over
            if (!ending) begin(music);
        });
    }

    private void begin(Clip music) {
        musicDb = SILENT_DB;
        rising = true;
        setGain(music, SILENT_DB);
        music.setFramePosition(frameAt(music, Cue.MUSIC.startSec));
        if (!muted) loop(music);
    }

    /** Voyage completed: the background music fades out until the next voyage starts. */
    void stopMusic() {
        musicWanted = false;
        worker.execute(() -> {
            Clip music = clips.get(Cue.MUSIC);
            ending = music != null && music.isRunning();
        });
    }

    /** Loop the same Clip forever (never a second copy). blendLoop made the jump back seamless. */
    private static void loop(Clip music) {
        int first = frameAt(music, LOOP_FROM_SECONDS);
        music.setLoopPoints(first, -1);
        music.loop(Clip.LOOP_CONTINUOUSLY);
    }

    private static int frameAt(Clip clip, float seconds) {
        int f = (int) (clip.getFormat().getFrameRate() * seconds);
        return f < clip.getFrameLength() ? f : 0;
    }

    /** Mixer tick: move every level a small step toward its target, so no change is abrupt. */
    private void tick() {
        try {
            Clip music = clips.get(Cue.MUSIC);
            if (music != null && (musicWanted || ending) && !muted) {
                if (ending) {
                    musicDb = approach(musicDb, SILENT_DB, -SILENT_DB / MUSIC_OUT_MS * TICK_MS);
                    if (musicDb == SILENT_DB) {
                        ending = false;
                        music.stop();
                        if (musicWanted) begin(music);
                    }
                } else if (rising) {   // fade in, then settle: phases, so a slow line start cannot skip one
                    musicDb = approach(musicDb, leadInDb, -SILENT_DB / FADE_IN_MS * TICK_MS);
                    rising = musicDb != leadInDb;
                } else {
                    musicDb = approach(musicDb, AMBIENT_DB, -AMBIENT_DB / SETTLE_MS * TICK_MS);
                }
                setGain(music, musicDb);
            }
            for (Cue cue : List.copyOf(leaving.keySet())) {
                float db = approach(leaving.get(cue), SILENT_DB, -SILENT_DB / SFX_OUT_MS * TICK_MS);
                setGain(clips.get(cue), db);
                leaving.put(cue, db);
                if (db == SILENT_DB) {
                    clips.get(cue).stop();
                    leaving.remove(cue);
                }
            }
        } catch (RuntimeException keepTicking) {
            // a misbehaving audio line must never stop the mixer
        }
    }

    private static float approach(float value, float target, float step) {
        return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
    }

    /** Volume in dB relative to the file; ignored on lines without a gain control. */
    private static void setGain(Clip clip, float db) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
    }

}
