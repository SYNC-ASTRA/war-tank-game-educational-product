package com.syncastra.patterns.factory;

import com.syncastra.assets.AssetManager;
import com.syncastra.domain.Tank;
import com.syncastra.patterns.state.tank.ArmoredBaseState;
import com.syncastra.patterns.strategy.weapon.HomingRocketCannon;
import com.syncastra.patterns.strategy.weapon.LaserCannon;
import com.syncastra.patterns.strategy.weapon.MineDispenser;
import com.syncastra.patterns.strategy.weapon.RocketCannon;
import com.syncastra.patterns.strategy.weapon.ShotgunCannon;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Implementación concreta del patrón <b>Factory Method</b> con selección ponderada.
 *
 * <p>Actúa como <b>única fuente de verdad</b> para instanciar los 5 power-ups del juego
 * (incluyendo el nuevo {@code MineSkill}), eliminando el {@code switch} duplicado que existía en {@code Maze}.
 */
public class WeightedSkillFactory implements SkillCreator {

    private record WeightedEntry(SkillType type, Supplier<SkillEffect> supplier, int weight) { }

    private final Random random;
    private final List<WeightedEntry> entries = new ArrayList<>();
    private final Map<SkillType, Supplier<SkillEffect>> byType = new EnumMap<>(SkillType.class);

    public WeightedSkillFactory() {
        this(new Random());
    }

    public WeightedSkillFactory(Random random) {
        this.random = random != null ? random : new Random();
        register(SkillType.ARMOR, ArmorSkill::new, 10);              // Común
        register(SkillType.SHOTGUN, ShotgunSkill::new, 8);           // Frecuente
        register(SkillType.MINE, MineSkill::new, 7);                 // Táctica
        register(SkillType.LASER, LaserSkill::new, 5);               // Rara
        register(SkillType.ROCKET, RocketSkill::new, 4);             // Cohete teledirigido manual
        register(SkillType.HOMING_ROCKET, HomingRocketSkill::new, 4);// Cohete perseguidor automático
    }

    /**
     * Permite registrar o ajustar habilidades sin modificar la lógica interna (Principio Abierto/Cerrado).
     */
    public final void register(SkillType type, Supplier<SkillEffect> supplier, int weight) {
        if (type == null || supplier == null || weight <= 0) {
            return;
        }
        entries.removeIf(e -> e.type() == type);
        entries.add(new WeightedEntry(type, supplier, weight));
        byType.put(type, supplier);
    }

    @Override
    public SkillEffect createSkill(SkillType type) {
        Supplier<SkillEffect> supplier = byType.get(type);
        if (supplier == null) {
            throw new IllegalArgumentException("Tipo de habilidad no registrado: " + type);
        }
        return supplier.get();
    }

    @Override
    public SkillEffect createRandomSkill() {
        int totalWeight = entries.stream().mapToInt(WeightedEntry::weight).sum();
        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (WeightedEntry entry : entries) {
            cumulative += entry.weight();
            if (roll < cumulative) {
                return entry.supplier().get();
            }
        }
        return entries.get(0).supplier().get();
    }

    // --- Productos concretos de habilidades ---

    public static final class ArmorSkill implements SkillEffect {
        @Override public SkillType getType() { return SkillType.ARMOR; }
        @Override public String getDisplayName() { return "Armadura Reforzada"; }
        @Override public BufferedImage getIcon() { return AssetManager.getInstance().getSprite(AssetManager.SKILL_ARMOR); }
        @Override public void applyTo(Tank tank) { tank.changeBaseState(new ArmoredBaseState()); }
    }

    public static final class ShotgunSkill implements SkillEffect {
        @Override public SkillType getType() { return SkillType.SHOTGUN; }
        @Override public String getDisplayName() { return "Escopeta Táctica"; }
        @Override public BufferedImage getIcon() { return AssetManager.getInstance().getSprite(AssetManager.SKILL_SHOTGUN); }
        @Override public void applyTo(Tank tank) { tank.equipWeapon(new ShotgunCannon()); }
    }

    public static final class LaserSkill implements SkillEffect {
        @Override public SkillType getType() { return SkillType.LASER; }
        @Override public String getDisplayName() { return "Cañón Láser"; }
        @Override public BufferedImage getIcon() { return AssetManager.getInstance().getSprite(AssetManager.SKILL_LASER); }
        @Override public void applyTo(Tank tank) { tank.equipWeapon(new LaserCannon()); }
    }

    public static final class RocketSkill implements SkillEffect {
        @Override public SkillType getType() { return SkillType.ROCKET; }
        @Override public String getDisplayName() { return "Cohete Manual"; }
        @Override public BufferedImage getIcon() { return AssetManager.getInstance().getSprite(AssetManager.SKILL_ROCKET); }
        @Override public void applyTo(Tank tank) { tank.equipWeapon(new RocketCannon()); }
    }

    public static final class HomingRocketSkill implements SkillEffect {
        private static BufferedImage cachedIcon;

        @Override public SkillType getType() { return SkillType.HOMING_ROCKET; }
        @Override public String getDisplayName() { return "Cohete Perseguidor"; }

        @Override
        public BufferedImage getIcon() {
            if (cachedIcon == null) {
                BufferedImage base = AssetManager.getInstance().getSprite(AssetManager.SKILL_ROCKET);
                if (base != null) {
                    BufferedImage copy = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = copy.createGraphics();
                    g.drawImage(base, 0, 0, null);
                    // Mira de fijación cian para distinguirlo visualmente del cohete manual
                    g.setColor(new Color(56, 189, 248, 225));
                    g.setStroke(new BasicStroke(6f));
                    int w = base.getWidth();
                    int h = base.getHeight();
                    g.drawOval(w / 4, h / 4, w / 2, h / 2);
                    g.drawLine(w / 2, 10, w / 2, h / 4 + 6);
                    g.drawLine(w / 2, h - 10, w / 2, (3 * h) / 4 - 6);
                    g.drawLine(10, h / 2, w / 4 + 6, h / 2);
                    g.drawLine(w - 10, h / 2, (3 * w) / 4 - 6, h / 2);
                    g.dispose();
                    cachedIcon = copy;
                }
            }
            return cachedIcon;
        }

        @Override public void applyTo(Tank tank) { tank.equipWeapon(new HomingRocketCannon()); }
    }

    public static final class MineSkill implements SkillEffect {
        @Override public SkillType getType() { return SkillType.MINE; }
        @Override public String getDisplayName() { return "Minas de Proximidad"; }
        @Override public BufferedImage getIcon() { return AssetManager.getInstance().getSprite(AssetManager.SKILL_MINE); }
        @Override public void applyTo(Tank tank) { tank.equipWeapon(new MineDispenser()); }
    }
}
