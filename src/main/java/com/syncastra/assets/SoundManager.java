package com.syncastra.assets;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controlador centralizado de música y efectos de sonido (SFX).
 *
 * <p><b>Patrón aplicado: Singleton (Bill Pugh Holder)</b> para administrar el acceso único al
 * hardware de audio. Incluye control seguro de ganancia en decibelios (evitando excepciones en
 * Linux/ALSA), ajuste de volumen separado para música y efectos, y silenciado instantáneo.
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

    private final Map<String, Clip> clips = new ConcurrentHashMap<>();
    private final Map<String, Float> baseMultipliers = new ConcurrentHashMap<>();

    private float musicVolume = 0.6f;
    private float sfxVolume = 0.75f;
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
     *
     * @return Instancia global del controlador de audio.
     */
    public static SoundManager getInstance() {
        return Holder.INSTANCE;
    }

    private void preloadSounds() {
        loadClip(MUSIC_MENU, "/assets/sounds/music_menu.wav", 0.7f, true);
        loadClip(MUSIC_VICTORY, "/assets/sounds/music_victory.wav", 0.75f, true);

        loadClip(SFX_TANK_MOVE, "/assets/sounds/sfx_tank_move.wav", 0.15f, false);
        loadClip(SFX_SHOT_DEFAULT, "/assets/sounds/sfx_shot_default.wav", 0.85f, false);
        loadClip(SFX_SHOT_SHOTGUN, "/assets/sounds/sfx_shot_shotgun.wav", 0.85f, false);
        loadClip(SFX_SHOT_LASER, "/assets/sounds/sfx_shot_laser.wav", 1.0f, false);
        loadClip(SFX_SHOT_ROCKET, "/assets/sounds/sfx_shot_rocket.wav", 0.9f, false);
        loadClip(SFX_SHOT_RECHARGE, "/assets/sounds/sfx_shot_recharge.wav", 0.65f, false);
        loadClip(SFX_EXPLOSION, "/assets/sounds/sfx_explosion.wav", 1.0f, false);
        loadClip(SFX_DAMAGE, "/assets/sounds/sfx_damage.wav", 0.95f, false);
        loadClip(SFX_SKILL_ARMOR, "/assets/sounds/sfx_skill_armor.wav", 0.95f, false);
        loadClip(SFX_SKILL_WEAPON, "/assets/sounds/sfx_skill_weapon.wav", 0.9f, false);
    }

    private void loadClip(String key, String path, float multiplier, boolean isMusic) {
        URL url = getClass().getResource(path);
        if (url == null) {
            System.err.println("[SoundManager] Archivo de sonido no encontrado: " + path);
            return;
        }
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
            Clip clip = AudioSystem.getClip();
            clip.open(stream);
            clips.put(key, clip);
            baseMultipliers.put(key, multiplier);
            applyGain(clip, (isMusic ? musicVolume : sfxVolume) * multiplier);
        } catch (Exception e) {
            // En entornos sin dispositivo de audio (ej. CI/tests headless), degradar sin romper el juego
            System.err.println("[SoundManager] Audio no disponible para " + key + ": " + e.getMessage());
        }
    }

    /**
     * Reproduce un efecto de sonido desde el inicio.
     *
     * @param key Clave del efecto de sonido.
     */
    public void playSfx(String key) {
        if (muted) {
            return;
        }
        Clip clip = clips.get(key);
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
            // Proteger el game loop frente a errores de hardware de audio
        }
    }

    /**
     * Inicia en bucle una pista musical, deteniendo la pista anterior si era distinta.
     *
     * @param musicKey Clave de la música ({@link #MUSIC_MENU} o {@link #MUSIC_VICTORY}).
     */
    public void playMusic(String musicKey) {
        Clip target = clips.get(musicKey);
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

    /**
     * Detiene cualquier música de fondo activa.
     */
    public void stopMusic() {
        if (activeMusic != null && activeMusic.isRunning()) {
            activeMusic.stop();
        }
    }

    /**
     * Ajusta el volumen global de la música (0.0 a 1.0).
     *
     * @param volume Volumen normalizado entre 0.0 y 1.0.
     */
    public void setMusicVolume(float volume) {
        this.musicVolume = clamp01(volume);
        refreshClipGain(MUSIC_MENU, true);
        refreshClipGain(MUSIC_VICTORY, true);
    }

    /**
     * Ajusta el volumen global de efectos de sonido (0.0 a 1.0).
     *
     * @param volume Volumen normalizado entre 0.0 y 1.0.
     */
    public void setSfxVolume(float volume) {
        this.sfxVolume = clamp01(volume);
        for (String key : clips.keySet()) {
            if (!MUSIC_MENU.equals(key) && !MUSIC_VICTORY.equals(key)) {
                refreshClipGain(key, false);
            }
        }
    }

    /**
     * Activa o desactiva el silencio global.
     *
     * @param muted {@code true} para silenciar todo el audio.
     */
    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) {
            stopMusic();
        } else if (activeMusic != null && !activeMusic.isRunning()) {
            activeMusic.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public boolean isMuted() {
        return muted;
    }

    private void refreshClipGain(String key, boolean isMusic) {
        Clip clip = clips.get(key);
        if (clip != null) {
            float mult = baseMultipliers.getOrDefault(key, 1.0f);
            applyGain(clip, (isMusic ? musicVolume : sfxVolume) * mult);
        }
    }

    /**
     * Convierte un factor lineal [0..1] a decibelios respetando los límites reales del mezclador del SO.
     */
    private void applyGain(Clip clip, float linearVolume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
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
}
