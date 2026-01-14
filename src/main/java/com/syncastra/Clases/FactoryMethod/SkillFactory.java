package com.syncastra.Clases.FactoryMethod;



import com.syncastra.Clases.Bridge.ISkill;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

public class SkillFactory {
    private static final Random random = new Random();
    private static final List<WeightedSkill> weightedSkills = new ArrayList<>();

    // Se le asigna probabilidades de aparecer en el mapa las diferentes habilidades
    static {
        // Configuración inicial de habilidades con sus pesos
        registerWeightedSkill(Skill_Base_Armor::new, 10);    // Más común
        registerWeightedSkill(Skill_Canon_Shotgun::new, 8);  // Frecuente
        registerWeightedSkill(Skill_Canon_Laser::new, 3);    // Rara
        registerWeightedSkill(Skill_Canon_Rocket::new, 2);   // Muy rara
    }

    // Define una clase auxiliar que representa una habilidad (ISkill) con un peso asociado.
    private static class WeightedSkill {
        final Supplier<ISkill> supplier;
        final int weight;

        WeightedSkill(Supplier<ISkill> supplier, int weight) {
            this.supplier = supplier;
            this.weight = weight;
        }
    }

    // Registra una nueva habilidad con peso en la lista
    public static void registerWeightedSkill(Supplier<ISkill> skillSupplier, int weight) {
        weightedSkills.add(new WeightedSkill(skillSupplier, weight));
    }

    // Verifica si hay habilidades registradas. Si no, retorna null
    public static ISkill randomSkill() {
        if (weightedSkills.isEmpty()) {
            return null;
        }

        int totalWeight = weightedSkills.stream().mapToInt(ws -> ws.weight).sum();
        int randomValue = random.nextInt(totalWeight);
        int cumulativeWeight = 0;

        for (WeightedSkill ws : weightedSkills) {
            cumulativeWeight += ws.weight;
            if (randomValue < cumulativeWeight) {
                return ws.supplier.get();
            }
        }

        return weightedSkills.get(0).supplier.get(); // Fallback a la primera habilidad
    }
}