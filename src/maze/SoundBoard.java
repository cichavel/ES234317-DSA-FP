/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #7
 * 1 - 5026251027 - Veronica Ega Putri Habibie
 * 2 - 5026251043 - Tantrana Cinta Veliansyah
 * 3 - 5026251107 - Najwalina Azzahra
 */
package maze;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/**
 * Optional local WAV audio: a looping background track during gameplay plus one-shot effects.
 * Each file is opened once as a Clip on one background thread; a missing or unsupported file simply
 * stays silent. Nothing here runs on the Swing thread, and no cue ever has two copies playing.
 *
 * Volume is shaped by a small mixer tick on the same thread (every 20 ms): the music fades in,
 * settles to an ambience level, ducks under the collision sound, and effects fade out at the end
 * of their window. The audio files themselves are never modified: offsets are playback positions.
 */
final class SoundBoard {
    /** file, playback start (s), playback length (s, 0 = to the end). */
    enum Cue {
        MUSIC("intro_theme.wav", 3.0f, 0f),        // skip the near-silent first 3 s of the track
        MOVE("move.wav", 0.7f, 1.2f),              // the whoosh swells slowly; start where it is audible
        COLLISION("collision.wav", 1.5f, 1.6f),    // likewise, so the hit is heard when it is seen
        VICTORY("victory.wav", 0f, 0f),
        CLICK("button_click.wav", 0f, 0f);

        final String file;
        final float startSec;
        final float lengthSec;
        Cue(String file, float startSec, float lengthSec) {
            this.file = file;
            this.startSec = startSec;
            this.lengthSec = lengthSec;
        }
    }

    /** The music file ends with a fade-out; looping stops this many seconds early to skip it. */
    private static final float LOOP_SKIP_TAIL_SECONDS = 2f;
    private static final int TICK_MS = 20;
    /** Music level during gameplay, relative to the file's own level. */
    static final float AMBIENT_DB = -8f;
    /** Extra reduction of the music while the collision sound plays. */
    static final float DUCK_DB = -12f;
    private static final float SILENT_DB = -40f;
    private static final int FADE_IN_MS = 400;        // music start, so it never begins abruptly
    private static final int SETTLE_MS = 3000;        // after START VOYAGE: full level down to ambience
    private static final int DUCK_ATTACK_MS = 60;
    private static final int DUCK_RELEASE_MS = 500;
    private static final int SFX_FADE_MS = 350;

    private final Map<Cue, Clip> clips = new EnumMap<>(Cue.class);
    private final List<Runnable> listeners = new ArrayList<>();
    private final ScheduledExecutorService worker;
    private volatile boolean muted;
    private volatile boolean musicWanted;   // true while a voyage is in progress

    // Mixer state. Only touched on the worker thread.
    private float musicDb = SILENT_DB;      // base music level (before ducking)
    private float duckDb;                   // 0 or down to DUCK_DB
    private boolean rising;                 // fading in to leadInDb; afterwards settling to ambience
    private float leadInDb;                 // 0 dB after START VOYAGE, ambience after Restart
    private long duckUntil;
    private Clip sfx;                       // effect currently inside its playback window
    private long sfxEnd;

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
                Clip clip = AudioSystem.getClip();
                clip.open(in);
                clips.put(cue, clip);
                found.add(cue.file);
            } catch (Exception | LinkageError unsupported) {
                missing.add(cue.file + " (unreadable: " + unsupported.getClass().getSimpleName() + ")");
            }
        }
        System.out.println("Audio loaded: " + found + (missing.isEmpty() ? "" : "  skipped: " + missing));
    }

    boolean muted() { return muted; }

    /** Mute stops everything; unmute resumes the background loop only if a voyage is in progress. */
    void toggleMuted() {
        muted = !muted;
        boolean nowMuted = muted;
        worker.execute(() -> {
            if (nowMuted) {
                clips.values().forEach(Clip::stop);
                sfx = null;
            } else if (musicWanted) {
                Clip music = clips.get(Cue.MUSIC);
                if (music != null && !music.isRunning()) {
                    musicDb = SILENT_DB;
                    rising = true;
                    leadInDb = AMBIENT_DB;
                    setGain(music, SILENT_DB);
                    loop(music, false);
                }
            }
        });
        listeners.forEach(Runnable::run);
    }

    /** Runs on the Swing thread whenever mute changes, so every toggle label stays in sync. */
    void onChange(Runnable listener) { listeners.add(listener); }

    /**
     * Play a one-shot effect. A new effect cuts off the previous one, so effects never overlap.
     * The collision effect ducks the background music while it plays; the music keeps its place.
     */
    void play(Cue cue) {
        if (muted || cue == Cue.MUSIC) return;
        worker.execute(() -> {
            Clip clip = clips.get(cue);
            if (clip == null || muted) return;
            for (Cue other : new Cue[] {Cue.MOVE, Cue.COLLISION, Cue.VICTORY}) {
                Clip c = clips.get(other);
                if (c != null) c.stop();
            }
            setGain(clip, 0f);
            clip.setFramePosition(frameAt(clip, cue.startSec));
            clip.start();
            long now = System.currentTimeMillis();
            sfx = cue.lengthSec > 0 ? clip : null;
            sfxEnd = now + (long) (cue.lengthSec * 1000);
            if (cue == Cue.COLLISION) duckUntil = sfxEnd;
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
            music.stop();
            musicDb = SILENT_DB;
            duckDb = 0f;
            duckUntil = 0;
            rising = true;
            leadInDb = fromTitle ? 0f : AMBIENT_DB;
            setGain(music, SILENT_DB);
            if (!muted) loop(music, true);
        });
    }

    /** Voyage completed: the background music stops until the next voyage starts. */
    void stopMusic() {
        musicWanted = false;
        worker.execute(() -> {
            Clip music = clips.get(Cue.MUSIC);
            if (music != null) music.stop();
        });
    }

    /** Loop the same Clip forever (never a second copy), from 3 s in, skipping the faded tail. */
    private static void loop(Clip music, boolean fromStart) {
        int first = frameAt(music, Cue.MUSIC.startSec);
        int tail = (int) (music.getFormat().getFrameRate() * LOOP_SKIP_TAIL_SECONDS);
        int end = music.getFrameLength() - 1 - tail;
        try {
            music.setLoopPoints(first, end > first ? end : -1);
        } catch (IllegalArgumentException tooShort) {
            music.setLoopPoints(0, -1);   // loop the whole file instead
        }
        if (fromStart) music.setFramePosition(first);
        music.loop(Clip.LOOP_CONTINUOUSLY);
    }

    private static int frameAt(Clip clip, float seconds) {
        int f = (int) (clip.getFormat().getFrameRate() * seconds);
        return f < clip.getFrameLength() ? f : 0;
    }

    /** Mixer tick: move every level a small step toward its target, so no change is abrupt. */
    private void tick() {
        try {
            long now = System.currentTimeMillis();
            Clip music = clips.get(Cue.MUSIC);
            if (music != null && musicWanted && !muted) {
                if (rising) {   // fade in, then settle: phases, so a slow line start cannot skip one
                    musicDb = approach(musicDb, leadInDb, -SILENT_DB / FADE_IN_MS * TICK_MS);
                    rising = musicDb != leadInDb;
                } else {
                    musicDb = approach(musicDb, AMBIENT_DB, -AMBIENT_DB / SETTLE_MS * TICK_MS);
                }
                float duckTarget = now < duckUntil ? DUCK_DB : 0f;
                float duckRate = (duckTarget < duckDb ? -DUCK_DB / DUCK_ATTACK_MS : -DUCK_DB / DUCK_RELEASE_MS) * TICK_MS;
                duckDb = approach(duckDb, duckTarget, duckRate);
                setGain(music, musicDb + duckDb);
            }
            if (sfx != null) {
                long left = sfxEnd - now;
                if (left <= 0) {
                    sfx.stop();
                    setGain(sfx, 0f);
                    sfx = null;
                } else if (left < SFX_FADE_MS) {
                    setGain(sfx, (float) (20 * Math.log10(left / (double) SFX_FADE_MS)));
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
