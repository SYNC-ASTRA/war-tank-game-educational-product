package com.syncastra.patterns.composite;

import java.awt.Graphics2D;

/**
 * Interfaz Componente (Component) del patrón <b>Composite</b> para los elementos del mapa.
 *
 * <p><b>¿Qué problema resuelve?</b>
 * Permite tratar de forma uniforme tanto a un elemento individual (una capa de laberinto, un muro
 * destructible o una zona de captura) como a un grupo compuesto de elementos ({@link MapGroup}).
 */
public interface MapElement {

    /**
     * Dibuja este elemento (o todos sus hijos si es un grupo) sobre el lienzo 2D.
     *
     * @param g2d Contexto gráfico.
     */
    void render(Graphics2D g2d);

    /**
     * Verifica si un punto específico colisiona con un obstáculo sólido en este elemento.
     *
     * @param x Coordenada X en el mundo.
     * @param y Coordenada Y en el mundo.
     * @return {@code true} si existe colisión sólida.
     */
    boolean collidesWithPoint(double x, double y);

    /**
     * Verifica si un círculo (por ejemplo, la hitbox de un tanque) colisiona con este elemento.
     *
     * @param centerX Coordenada X del centro.
     * @param centerY Coordenada Y del centro.
     * @param radius  Radio de colisión.
     * @return {@code true} si existe solapamiento sólido.
     */
    boolean collidesWithCircle(double centerX, double centerY, double radius);

    /**
     * Intenta aplicar daño a un elemento destructible en las coordenadas dadas.
     *
     * @param x      Coordenada X del impacto.
     * @param y      Coordenada Y del impacto.
     * @param damage Cantidad de daño.
     * @return {@code true} si algún elemento destructible absorbió el daño.
     */
    default boolean damageAt(double x, double y, int damage) {
        return false;
    }

    /**
     * Indica si el elemento sigue activo en el mapa (por ejemplo, un muro destruido pasa a inactivo).
     *
     * @return {@code true} si el elemento debe seguir renderizándose y colisionando.
     */
    default boolean isActive() {
        return true;
    }
}
