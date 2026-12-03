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

/**
 * Optional local WAV sound effects. Each file is opened once as a Clip on a background thread;
 * a missing or unsupported file simply stays silent. Nothing here runs on the Swing thread.
 */
final class SoundBoard {
    enum Cue {
        INTRO("intro_theme.wav"), MOVE("move.wav"), COLLISION("collision.wav"),
        VICTORY("victory.wav"), CLICK("button_click.wav");

        final String file;
        Cue(String file) { this.file = file; }
    }

    static final int INTRO_LIMIT_SECONDS = 60;

    private final Map<Cue, Clip> clips = new EnumMap<>(Cue.class);
    private final List<Runnable> listeners = new ArrayList<>();
    private final ScheduledExecutorService worker;
    private volatile boolean muted;

    SoundBoard(Path folder) {
        worker = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "odyssey-audio");
            t.setDaemon(true);
            return t;
        });
        if (folder != null) worker.execute(() -> load(folder));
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

    void toggleMuted() {
        muted = !muted;
        if (muted) worker.execute(() -> clips.values().forEach(Clip::stop));
        listeners.forEach(Runnable::run);
    }

    /** Runs on the Swing thread whenever mute changes, so every toggle label stays in sync. */
    void onChange(Runnable listener) { listeners.add(listener); }

    /**
     * Restart one cue from the beginning. Never loops. A new gameplay effect cuts off the previous
     * one, so a long wall-hit sound is not heard after a successful move. The intro is left alone.
     */
    void play(Cue cue) {
        if (muted) return;
        worker.execute(() -> {
            Clip clip = clips.get(cue);
            if (clip == null || muted) return;
            if (cue != Cue.INTRO) {
                for (Cue other : new Cue[] {Cue.MOVE, Cue.COLLISION, Cue.VICTORY}) {
                    Clip c = clips.get(other);
                    if (c != null) c.stop();
                }
            }
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        });
    }

    /** Intro theme: plays once after START VOYAGE and is cut off after at most 60 seconds. */
    void playIntro() {
        play(Cue.INTRO);
        worker.schedule(() -> {
            Clip intro = clips.get(Cue.INTRO);
            if (intro != null) intro.stop();
        }, INTRO_LIMIT_SECONDS, TimeUnit.SECONDS);
    }
}
