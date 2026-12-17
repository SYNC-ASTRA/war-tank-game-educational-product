package com.syncastra.assets;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Controlador centralizado de música y efectos de sonido (SFX) con <b>polifonía real</b>.
 *
 * <p><b>Patrones aplicados:</b>
 * <ul>
 *   <li><b>Singleton (Bill Pugh Holder):</b> Acceso único y thread-safe al subsistema de audio.</li>
 *   <li><b>Object Pool:</b> Cada efecto de sonido mantiene un pool de múltiples {@link Clip}
 *       pre-cargados en memoria para que disparos consecutivos del mismo tanque o disparos simultáneos
 *       de ambos jugadores se reproduzcan de forma independiente sin cortarse entre sí.</li>
 * </ul>
 */
public final class SoundManager {

    public static final String MUSIC_MENU = "music_menu";
    public static final String MUSIC_VICTORY = "music_victory";
    public static final String SFX_TANK_MOVE = "sfx_tank_move";
    public static final String SFX_SHOT_DEFAULT = "sfx_shot_default";
    public static final String SFX_SHOT_SHOTGUN = "sfx_shot_shotgun";
    public static final String SFX_SHOT_LASER = "sfx_shot_laser";
    public static final String SFX_SHOT_ROCKET = "sfx_shot_rocket";
    public static final String SFX_SHOT_RECHARGE = "sfx_shot_recharge";
    public static final String SFX_EXPLOSION = "sfx_explosion";
    public static final String SFX_DAMAGE = "sfx_damage";
    public static final String SFX_SKILL_ARMOR = "sfx_skill_armor";
    public static final String SFX_SKILL_WEAPON = "sfx_skill_weapon";

    private static final int DEFAULT_SFX_POOL_SIZE = 5;

    private final Map<String, Clip> musicClips = new ConcurrentHashMap<>();
    private final Map<String, ClipPool> sfxPools = new ConcurrentHashMap<>();
    private final Map<Integer, Clip> movementLoops = new ConcurrentHashMap<>();
    private final Map<String, Float> baseMultipliers = new ConcurrentHashMap<>();

    private float musicVolume = 0.6f;
    private float sfxVolume = 0.78f;
    private boolean muted = false;
    private Clip activeMusic;

    private SoundManager() {
        preloadSounds();
    }

    private static final class Holder {
        private static final SoundManager INSTANCE = new SoundManager();
    }

    /**
     * Devuelve la instancia única de {@link SoundManager}.
     */
    public static SoundManager getInstance() {
        return Holder.INSTANCE;
    }

    private void preloadSounds() {
        loadMusicClip(MUSIC_MENU, "/assets/sounds/music_menu.wav", 0.7f);
        loadMusicClip(MUSIC_VICTORY, "/assets/sounds/music_victory.wav", 0.75f);

        // Pools polifónicos para efectos concurrentes e independientes entre ambos jugadores
        loadSfxPool(SFX_TANK_MOVE, "/assets/sounds/sfx_tank_move.wav", 0.20f, 2);
        loadMovementLoop(1, "/assets/sounds/sfx_tank_move.wav", 0.22f);
        loadMovementLoop(2, "/assets/sounds/sfx_tank_move.wav", 0.22f);
        loadSfxPool(SFX_SHOT_DEFAULT, "/assets/sounds/sfx_shot_default.wav", 0.85f, 6);
        loadSfxPool(SFX_SHOT_SHOTGUN, "/assets/sounds/sfx_shot_shotgun.wav", 0.85f, 4);
        loadSfxPool(SFX_SHOT_LASER, "/assets/sounds/sfx_shot_laser.wav", 0.95f, 8);
        loadSfxPool(SFX_SHOT_ROCKET, "/assets/sounds/sfx_shot_rocket.wav", 0.90f, 4);
        loadSfxPool(SFX_SHOT_RECHARGE, "/assets/sounds/sfx_shot_recharge.wav", 0.95f, 4);
        loadSfxPool(SFX_EXPLOSION, "/assets/sounds/sfx_explosion.wav", 1.0f, 5);
        loadSfxPool(SFX_DAMAGE, "/assets/sounds/sfx_damage.wav", 0.95f, 5);
        loadSfxPool(SFX_SKILL_ARMOR, "/assets/sounds/sfx_skill_armor.wav", 0.95f, 3);
        loadSfxPool(SFX_SKILL_WEAPON, "/assets/sounds/sfx_skill_weapon.wav", 0.90f, 3);
    }

    private void loadMusicClip(String key, String path, float multiplier) {
        URL url = getClass().getResource(path);
        if (url == null) {
            System.err.println("[SoundManager] Música no encontrada: " + path);
            return;
        }
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
            Clip clip = AudioSystem.getClip();
            clip.open(stream);
            musicClips.put(key, clip);
            baseMultipliers.put(key, multiplier);
            applyGain(clip, musicVolume * multiplier);
        } catch (Exception e) {
            System.err.println("[SoundManager] Audio musical no disponible para " + key + ": " + e.getMessage());
        }
    }

    private void loadMovementLoop(int playerId, String path, float multiplier) {
        URL url = getClass().getResource(path);
        if (url == null) {
            return;
        }
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
            Clip clip = AudioSystem.getClip();
            clip.open(stream);
            applyGain(clip, sfxVolume * multiplier);
            movementLoops.put(playerId, clip);
        } catch (Exception e) {
            System.err.println("[SoundManager] Loop de movimiento no disponible para J" + playerId + ": " + e.getMessage());
        }
    }

    private void loadSfxPool(String key, String path, float multiplier, int poolSize) {
        URL url = getClass().getResource(path);
        if (url == null) {
            System.err.println("[SoundManager] SFX no encontrado: " + path);
            return;
        }
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
            AudioFormat format = stream.getFormat();
            byte[] pcmBytes = readAllBytes(stream);

            int safeSize = Math.max(1, poolSize > 0 ? poolSize : DEFAULT_SFX_POOL_SIZE);
            List<Clip> poolClips = new ArrayList<>(safeSize);
            for (int i = 0; i < safeSize; i++) {
                Clip clip = AudioSystem.getClip();
                clip.open(format, pcmBytes, 0, pcmBytes.length);
                applyGain(clip, sfxVolume * multiplier);
                poolClips.add(clip);
            }
            sfxPools.put(key, new ClipPool(poolClips));
            baseMultipliers.put(key, multiplier);
        } catch (Exception e) {
            // En entornos headless/CI sin tarjeta de sonido, degradar sin romper ejecución
            System.err.println("[SoundManager] Pool SFX no disponible para " + key + ": " + e.getMessage());
        }
    }

    private byte[] readAllBytes(AudioInputStream stream) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int read;
        while ((read = stream.read(chunk)) != -1) {
            buffer.write(chunk, 0, read);
        }
        return buffer.toByteArray();
    }

    /**
     * Reproduce un efecto de sonido tomando un {@link Clip} libre del pool para permitir
     * superposición natural sin cortar disparos previos ni el audio del otro jugador.
     *
     * @param key Clave del efecto de sonido.
     */
    public void playSfx(String key) {
        if (muted) {
            return;
        }
        ClipPool pool = sfxPools.get(key);
        if (pool == null) {
            return;
        }
        Clip clip = pool.acquire();
        if (clip == null) {
            return;
        }
        try {
            if (clip.isRunning()) {
                clip.stop();
            }
            clip.setFramePosition(0);
            clip.start();
        } catch (Exception ignored) {
            // Proteger el game loop frente a errores puntuales del mezclador de audio
        }
    }

    /**
     * Detiene inmediatamente todas las instancias activas de un efecto en el pool.
     * Se usa por ejemplo para cortar el sonido largo del cohete en el instante exacto en que explota.
     *
     * @param key Clave del efecto a detener.
     */
    public void stopSfx(String key) {
        ClipPool pool = sfxPools.get(key);
        if (pool == null) {
            return;
        }
        for (Clip clip : pool.clips) {
            try {
                if (clip.isRunning()) {
                    clip.stop();
                    clip.setFramePosition(0);
                }
            } catch (Exception ignored) {
                // Ignorar errores de hardware de audio
            }
        }
    }

    /**
     * Activa o detiene el sonido continuo de motor/orugas para un jugador específico (1 o 2).
     */
    public void setPlayerMovementSound(int playerId, boolean moving) {
        Clip clip = movementLoops.get(playerId);
        if (clip == null) {
            return;
        }
        try {
            if (moving && !muted) {
                if (!clip.isRunning()) {
                    clip.setFramePosition(0);
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            } else {
                if (clip.isRunning()) {
                    clip.stop();
                }
            }
        } catch (Exception ignored) {
            // Proteger el game loop
        }
    }

    /**
     * Detiene todos los sonidos de movimiento de motores (al pausar, terminar ronda o volver al menú).
     */
    public void stopAllMovementSounds() {
        for (Clip clip : movementLoops.values()) {
            try {
                if (clip.isRunning()) {
                    clip.stop();
                }
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * Inicia en bucle una pista musical, deteniendo la pista anterior si era distinta.
     */
    public void playMusic(String musicKey) {
        Clip target = musicClips.get(musicKey);
        if (target == null) {
            return;
        }
        if (activeMusic != null && activeMusic != target && activeMusic.isRunning()) {
            activeMusic.stop();
        }
        activeMusic = target;
        if (!muted && !activeMusic.isRunning()) {
            activeMusic.setFramePosition(0);
            activeMusic.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    public void stopMusic() {
        if (activeMusic != null && activeMusic.isRunning()) {
            activeMusic.stop();
        }
    }

    public void setMusicVolume(float volume) {
        this.musicVolume = clamp01(volume);
        for (Map.Entry<String, Clip> entry : musicClips.entrySet()) {
            float mult = baseMultipliers.getOrDefault(entry.getKey(), 1.0f);
            applyGain(entry.getValue(), musicVolume * mult);
        }
    }

    public void setSfxVolume(float volume) {
        this.sfxVolume = clamp01(volume);
        for (Map.Entry<String, ClipPool> entry : sfxPools.entrySet()) {
            float mult = baseMultipliers.getOrDefault(entry.getKey(), 1.0f);
            for (Clip clip : entry.getValue().clips) {
                applyGain(clip, sfxVolume * mult);
            }
        }
        for (Clip moveClip : movementLoops.values()) {
            applyGain(moveClip, sfxVolume * 0.22f);
        }
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) {
            stopMusic();
            stopAllMovementSounds();
        } else if (activeMusic != null && !activeMusic.isRunning()) {
            activeMusic.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    public float getMusicVolume() { return musicVolume; }
    public float getSfxVolume() { return sfxVolume; }
    public boolean isMuted() { return muted; }

    /**
     * Devuelve el tamaño del pool polifónico cargado para un SFX (útil en pruebas unitarias).
     */
    public int getPoolSize(String key) {
        ClipPool pool = sfxPools.get(key);
        return pool != null ? pool.clips.size() : 0;
    }

    private void applyGain(Clip clip, float linearVolume) {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float safeLinear = Math.max(0.0001f, Math.min(1.0f, linearVolume));
        float dB = 20.0f * (float) Math.log10(safeLinear);
        float clampedDb = Math.max(gainControl.getMinimum(), Math.min(gainControl.getMaximum(), dB));
        gainControl.setValue(clampedDb);
    }

    private float clamp01(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    /**
     * Pool circular (<b>Object Pool</b>) que prioriza clips inactivos antes de reciclar el más antiguo.
     */
    private static final class ClipPool {
        private final List<Clip> clips;
        private final AtomicInteger nextIndex = new AtomicInteger(0);

        ClipPool(List<Clip> clips) {
            this.clips = clips;
        }

        Clip acquire() {
            if (clips.isEmpty()) {
                return null;
            }
            // Primero buscar un clip libre que ya terminó su reproducción anterior
            for (Clip clip : clips) {
                if (!clip.isRunning()) {
                    return clip;
                }
            }
            // Si todos están sonando simultáneamente, reciclar por turno (round-robin)
            int idx = Math.floorMod(nextIndex.getAndIncrement(), clips.size());
            return clips.get(idx);
        }
    }
}
