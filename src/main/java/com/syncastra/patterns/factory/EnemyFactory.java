package com.syncastra.patterns.factory;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.builder.TankBuilder;
import com.syncastra.patterns.observer.GameEventBus;
import com.syncastra.patterns.state.tank.ArmoredBaseState;
import com.syncastra.patterns.state.tank.DefaultBaseState;
import com.syncastra.patterns.strategy.weapon.DefaultCannon;
import com.syncastra.patterns.strategy.weapon.LaserCannon;
import com.syncastra.patterns.strategy.weapon.ShotgunCannon;

import java.awt.Color;
import java.awt.Point;

/**
 * Fábrica (<b>Factory Method</b>) encargada de generar tanques enemigos para PvE y oleadas de Supervivencia.
 *
 * <p>Combina el patrón <b>Factory Method</b> con {@link TankBuilder} (<b>Builder</b>) para escalar
 * la dificultad progresivamente en oleadas avanzadas (bots blindados o con armas especiales).
 */
public final class EnemyFactory {

    private EnemyFactory() {
    }

    /**
     * Crea un tanque bot adaptado al número de oleada y su índice dentro de la misma.
     *
     * @param botIndex Número secuencial del bot en la oleada (1, 2, ...).
     * @param wave     Número de oleada actual (incrementa dificultad).
     * @param spawn    Posición segura de aparición.
     * @param eventBus Bus de eventos del mundo.
     * @return Tanque enemigo configurado.
     */
    public static Tank createWaveBot(int botIndex, int wave, Point spawn, GameEventBus eventBus) {
        boolean heavyBot = wave >= 3 && botIndex == 1;
        boolean eliteWeapon = wave >= 2 && (botIndex % 2 == 0);

        TankBuilder builder = new TankBuilder()
                .withPlayerId(100 + botIndex)
                .withTeamId(2)
                .withName(heavyBot ? "Bot Blindado #" + botIndex : "Bot #" + botIndex)
                .atPosition(spawn.x, spawn.y)
                .facingAngle(Math.PI)
                .asBot(true)
                .withEventBus(eventBus);

        if (heavyBot) {
            builder.withColors(new Color(147, 51, 234), new Color(244, 63, 94))
                    .withBaseState(new ArmoredBaseState())
                    .withWeapon(new ShotgunCannon());
        } else if (eliteWeapon) {
            builder.withColors(new Color(234, 88, 12), new Color(34, 197, 94))
                    .withBaseState(new DefaultBaseState())
                    .withWeapon(new LaserCannon());
        } else {
            builder.withColors(new Color(220, 38, 38), new Color(251, 146, 60))
                    .withBaseState(new DefaultBaseState())
                    .withWeapon(new DefaultCannon());
        }

        return builder.build();
    }
}
