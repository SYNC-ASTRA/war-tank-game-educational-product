package com.syncastra.patterns.factory;

/**
 * Interfaz del patrón <b>Factory Method</b> para la creación de power-ups.
 *
 * <p>Permite intercambiar o extender cómo se generan las habilidades (por ejemplo, una fábrica
 * balanceada por pesos probabilísticos o una fábrica temática de solo armas pesadas para eventos).
 */
public interface SkillCreator {

    /**
     * Crea una habilidad específica por su tipo.
     */
    SkillEffect createSkill(SkillType type);

    /**
     * Crea una habilidad seleccionada aleatoriamente según la estrategia de la fábrica.
     */
    SkillEffect createRandomSkill();
}
