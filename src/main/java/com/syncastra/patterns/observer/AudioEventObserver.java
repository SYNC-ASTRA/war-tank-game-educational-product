package com.syncastra.patterns.observer;

import com.syncastra.assets.SoundManager;

/**
 * Observador concreto que traduce eventos del dominio en efectos de sonido.
 *
 * <p><b>Patrón aplicado: Observer.</b>
 * Gracias a esta clase, el dominio del juego (tanques, armas, mapa) no depende en absoluto
 * del hardware de audio ni de {@link SoundManager}, facilitando las pruebas unitarias.
 */
public class AudioEventObserver implements GameEventListener {

    private final SoundManager soundManager;

    public AudioEventObserver(SoundManager soundManager) {
        this.soundManager = soundManager;
    }

    @Override
    public void onEvent(GameEvent event) {
        if (soundManager == null || event == null) {
            return;
        }
        switch (event.type()) {
            case PROJECTILE_FIRED -> playWeaponSound(String.valueOf(event.payload()));
            case WEAPON_RECHARGE_DENIED -> soundManager.playSfx(SoundManager.SFX_SHOT_RECHARGE);
            case MINE_DEPLOYED -> soundManager.playSfx(SoundManager.SFX_SKILL_WEAPON);
            case TANK_DAMAGED -> soundManager.playSfx(SoundManager.SFX_DAMAGE);
            case PROJECTILE_EXPLODED -> {
                // Si el proyectil que explotó era un cohete (manual o perseguidor), cortar su sonido largo de vuelo
                if ("ROCKET".equals(event.payload())) {
                    soundManager.stopSfx(SoundManager.SFX_SHOT_ROCKET);
                }
                soundManager.playSfx(SoundManager.SFX_EXPLOSION);
            }
            case TANK_DESTROYED, WALL_DESTROYED -> soundManager.playSfx(SoundManager.SFX_EXPLOSION);
            case GAME_STATE_CHANGED -> {
                if (event.payload() != com.syncastra.patterns.state.game.GameStateType.PLAYING) {
                    soundManager.stopAllMovementSounds();
                }
            }
            case BASE_STATE_CHANGED -> soundManager.playSfx(SoundManager.SFX_SKILL_ARMOR);
            case WEAPON_CHANGED -> soundManager.playSfx(SoundManager.SFX_SKILL_WEAPON);
            default -> {
                // Otros eventos no requieren efecto de sonido directo
            }
        }
    }

    private void playWeaponSound(String weaponCode) {
        switch (weaponCode) {
            case "SHOTGUN" -> soundManager.playSfx(SoundManager.SFX_SHOT_SHOTGUN);
            case "LASER" -> soundManager.playSfx(SoundManager.SFX_SHOT_LASER);
            case "ROCKET", "HOMING_ROCKET" -> soundManager.playSfx(SoundManager.SFX_SHOT_ROCKET);
            case "MINE" -> soundManager.playSfx(SoundManager.SFX_SKILL_WEAPON);
            default -> soundManager.playSfx(SoundManager.SFX_SHOT_DEFAULT);
        }
    }
}
