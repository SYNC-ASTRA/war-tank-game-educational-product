package com.syncastra.patterns.strategy.ai;

import com.syncastra.core.GameWorld;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.command.TankCommand;

import java.util.List;

/**
 * Interfaz del patrón <b>Strategy</b> para controlar tanques mediante Inteligencia Artificial.
 *
 * <p><b>Sinergia educativa (Strategy + Command):</b>
 * Cada algoritmo de IA decide qué acciones tomar y devuelve una lista de {@link TankCommand},
 * exactamente los mismos comandos que genera el teclado de un jugador humano.
 */
public interface TankAiStrategy {

    /**
     * Nombre descriptivo de la estrategia de IA (para mostrar en el HUD o Inspector de Patrones).
     */
    String getStrategyName();

    /**
     * Calcula los comandos que debe ejecutar el bot en el fotograma actual.
     *
     * @param self         Tanque controlado por este bot.
     * @param world        Estado actual del mundo de juego.
     * @param deltaSeconds Tiempo transcurrido en segundos.
     * @return Lista de comandos a ejecutar sobre {@code self}.
     */
    List<TankCommand> decideCommands(Tank self, GameWorld world, double deltaSeconds);
}
