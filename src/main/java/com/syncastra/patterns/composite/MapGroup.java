package com.syncastra.patterns.composite;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nodo compuesto (Composite) que agrupa múltiples {@link MapElement}.
 *
 * <p><b>Patrón aplicado: Composite.</b>
 * Delega el renderizado, la detección de colisiones y el daño de forma recursiva a todos sus hijos,
 * limpiando automáticamente los elementos destructibles que hayan quedado inactivos.
 */
public class MapGroup implements MapElement {

    private final String name;
    private final List<MapElement> children = new ArrayList<>();

    public MapGroup(String name) {
        this.name = name;
    }

    /**
     * Agrega un elemento hijo (hoja u otro subgrupo) al mapa compuesto.
     *
     * @param element Elemento a agregar.
     */
    public void add(MapElement element) {
        if (element != null) {
            children.add(element);
        }
    }

    /**
     * Remueve un elemento hijo del grupo.
     *
     * @param element Elemento a remover.
     */
    public void remove(MapElement element) {
        children.remove(element);
    }

    /**
     * Devuelve una vista de solo lectura de los elementos hijos.
     */
    public List<MapElement> getChildren() {
        return Collections.unmodifiableList(children);
    }

    /**
     * Elimina elementos inactivos (por ejemplo, muros destruidos).
     *
     * @return Cantidad de elementos removidos.
     */
    public int pruneInactive() {
        int before = children.size();
        children.removeIf(child -> !child.isActive());
        int removed = before - children.size();
        for (MapElement child : children) {
            if (child instanceof MapGroup group) {
                removed += group.pruneInactive();
            }
        }
        return removed;
    }

    @Override
    public void render(Graphics2D g2d) {
        for (MapElement child : children) {
            if (child.isActive()) {
                child.render(g2d);
            }
        }
    }

    @Override
    public boolean collidesWithPoint(double x, double y) {
        for (MapElement child : children) {
            if (child.isActive() && child.collidesWithPoint(x, y)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean collidesWithCircle(double centerX, double centerY, double radius) {
        for (MapElement child : children) {
            if (child.isActive() && child.collidesWithCircle(centerX, centerY, radius)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean damageAt(double x, double y, int damage) {
        boolean damaged = false;
        for (MapElement child : children) {
            if (child.isActive() && child.damageAt(x, y, damage)) {
                damaged = true;
            }
        }
        return damaged;
    }

    public String getName() {
        return name;
    }
}
