package com.syncastra.patterns.command;

import com.syncastra.domain.Tank;
import com.syncastra.patterns.composite.GameMap;
import com.syncastra.patterns.strategy.projectile.Projectile;

import java.util.List;

/**
 * Interfaz del patrón <b>Command</b> para encapsular acciones ejecutables sobre un tanque.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Desacopla el origen de una orden (teclado de jugador humano, bot de IA o replay) de su
 * ejecución sobre {@link Tank}. Tanto humanos como bots generan y ejecutan los mismos comandos.
 */
@FunctionalInterface
public interface TankCommand {

    /**
     * Ejecuta la orden sobre el tanque objetivo.
     *
     * @param tank            Tanque receptor.
     * @param deltaSeconds    Tiempo transcurrido en segundos.
     * @param map             Mapa para validar colisiones.
     * @param allTanks        Todos los tanques presentes en el combate.
     * @param worldProjectiles Lista global de proyectiles donde se agregan los disparos creados.
     */
    void execute(Tank tank, double deltaSeconds, GameMap map, List<Tank> allTanks, List<Projectile> worldProjectiles);
}
