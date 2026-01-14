package com.syncastra.Clases.Singleton;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.util.HashMap;
import java.util.Map;

public class SoundController {
    private static SoundController instance;
    private Map<String, Clip> soundClips;
    private Clip backgroundMusic;
    private Clip backgroundFinalMusic;
    private float volume = 0.7f; // Volumen por defecto (70%)

    // Se carga en el constructor todos los sonidos
    private SoundController() {
        soundClips = new HashMap<>();
        preloadSounds();
    }

    // Se aplica la instancia ya que es una clase Singleton
    public static SoundController getInstance() {
        if (instance == null) {
            instance = new SoundController();
        }
        return instance;
    }

    // Precargar sonidos importantes
    private void preloadSounds() {

        // Sonido Principal de fondo
        loadSound("background", "/ResourcesClases/Sounds/Sound_Game_WarTank.wav");

        // Sonido Final del fondo
        loadSound("backgroundfinal", "/ResourcesClases/Sounds/Sound_Event_Final_WarTank.wav");

        // Sonido de Tanque en Movimiento
        loadSoundDown("move_Tank", "/ResourcesClases/Sounds/Sound_Move_Tank.wav");

        // Sonidos de disparos de Cañones
        loadSound("shot_Default", "/ResourcesClases/Sounds/Sound_Canon_Default_Tank.wav");
        loadSound("shot_Shotgun", "/ResourcesClases/Sounds/Sound_Canon_Shotgun_Tank.wav");
        loadSound("shot_Rocket", "/ResourcesClases/Sounds/Sound_Canon_Rocket_Tank.wav");
        loadSoundUp("shot_Laser", "/ResourcesClases/Sounds/Sound_Canon_Laser_Tank.wav");
        loadSound("shot_Recharge", "/ResourcesClases/Sounds/Sound_Canon_Recharge_Tank.wav");

        // Sonido al explotar un tanque
        loadSoundUp("explosion", "/ResourcesClases/Sounds/Sound_Explosion_Tank.wav");
        loadSoundUp("damage", "/ResourcesClases/Sounds/Sound_Damage_Tank.wav");

        // Sonido de habilidades
        loadSoundUp("skill_Base", "/ResourcesClases/Sounds/Sound_Skills_Base_Tank.wav");
        loadSound("skill_Canon", "/ResourcesClases/Sounds/Sound_Skills_Canon_Tank.wav");
    }

    // Carga los sonidos con un sonido por defecto
    private void loadSound(String key, String path) {
        try {
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(
                    getClass().getResource(path));
            Clip clip = AudioSystem.getClip();
            clip.open(audioStream);
            soundClips.put(key, clip);

            // Configurar control de volumen
            FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gainControl.setValue(20f * (float) Math.log10(volume));
        } catch (Exception e) {
            System.err.println("Error al cargar sonido " + key + ": " + e.getMessage());
        }
    }

    // Carga los sonidos con un sonido mas fuerte
    private void loadSoundUp(String key, String path) {
        try {
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(
                    getClass().getResource(path));
            Clip clip = AudioSystem.getClip();
            clip.open(audioStream);
            soundClips.put(key, clip);

            // Configurar control de volumen
            FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gainControl.setValue(20f * (float) Math.log10(2F));
        } catch (Exception e) {
            System.err.println("Error al cargar sonido " + key + ": " + e.getMessage());
        }
    }

    // Carga los sonidos con un sonido mas bajo
    private void loadSoundDown(String key, String path) {
        try {
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(
                    getClass().getResource(path));
            Clip clip = AudioSystem.getClip();
            clip.open(audioStream);
            soundClips.put(key, clip);

            // Configurar control de volumen
            FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gainControl.setValue(20f * (float) Math.log10(0.1));
        } catch (Exception e) {
            System.err.println("Error al cargar sonido " + key + ": " + e.getMessage());
        }
    }

    //Inicia el sonido con una llave
    public void playSound(String key) {
        Clip clip = soundClips.get(key);
        if (clip != null) {
            if (clip.isRunning()) {
                clip.stop();
            }
            clip.setFramePosition(0);
            clip.start();
        }
    }

    //Inicia el sonido de fondo del juego
    public void playBackgroundMusic() {
        if (backgroundMusic == null) {
            backgroundMusic = soundClips.get("background");
        }

        if (backgroundMusic != null && !backgroundMusic.isRunning()) {
            backgroundMusic.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    // Detiene el sonido de fondo del juego
    public void stopBackgroundMusic() {
        if (backgroundMusic != null && backgroundMusic.isRunning()) {
            backgroundMusic.stop();
        }
    }

    // Inicia el sondido de fondo en las interfaces finales del juego
    public void playBackgroundFinalMusic() {
        if (backgroundFinalMusic == null) {
            backgroundFinalMusic = soundClips.get("backgroundfinal");
        }

        if (backgroundFinalMusic != null && !backgroundFinalMusic.isRunning()) {
            backgroundFinalMusic.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    // Detiene el sondido de fondo en las interfaces finales del juego
    public void stopBackgroundFinalMusic() {
        if (backgroundFinalMusic != null && backgroundFinalMusic.isRunning()) {
            backgroundFinalMusic.stop();
        }
    }

    // Genera los clips de sonidos independientes para que los tanques no compartan el mismo sonido
    public Clip createIndependentClip(String key) {
        try {
            String fileName = switch (key) {
                case "move_Tank" -> "Sound_Move_Tank.wav";
                case "skill_Base" -> "Sound_Skills_Base_Tank.wav";
                case "skill_Canon" -> "Sound_Skills_Canon_Tank.wav";
                case "damage" -> "Sound_Damage_Tank.wav";
                case "shot_Shotgun" -> "Sound_Canon_Shotgun_Tank.wav";
                case "shot_Rocket" -> "Sound_Canon_Rocket_Tank.wav";
                case "shot_Recharge" -> "Sound_Canon_Recharge_Tank.wav";
                case "shot_Laser" -> "Sound_Canon_Laser_Tank.wav";
                case "shot_Default" -> "Sound_Canon_Default_Tank.wav";

                default -> null;
            };

            if (fileName == null) return null;

            AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                    getClass().getResource("/ResourcesClases/Sounds/" + fileName)
            );

            Clip newClip = AudioSystem.getClip();
            newClip.open(audioIn);
            // Ajuste de volumen según el sonido
            if (newClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gainControl = (FloatControl) newClip.getControl(FloatControl.Type.MASTER_GAIN);
                float volumeFactor;

                switch (key) {
                    case "move_Tank":
                        volumeFactor = 0.1f; // Bajo
                        break;
                    case "skill_Base", "damage", "shot_Laser":
                        volumeFactor = 2.0f; // Alto
                        break;
                    default:
                        volumeFactor = 1.0f; // Normal
                }

                float dB = 20f * (float) Math.log10(volumeFactor);
                gainControl.setValue(dB);
            }
            return newClip;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}