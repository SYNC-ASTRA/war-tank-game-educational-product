package com.syncastra.Clases.Composite;

import com.syncastra.Clases.Bridge.ISkill;
import com.syncastra.Clases.Bridge.Skill;
import com.syncastra.Clases.FactoryMethod.*;
import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Tank;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class Maze {
    private BufferedImage imageMazeMap;
    private int high;
    private int width;
    private Random random;
    private List<Skill> skills;
    private long ultimeSkillsGeneration;
    private static final long SKILLS_INTERVAL = 15000; // 15 segundos en ms
    private static final int SKILLS_MAX = 3;

    public Maze() {
        // Array con los nombres de los archivos de los mapas
        String[] mapFiles = {
                "/ResourcesClases/MazeMap/Maze_Map_#01.png",
                "/ResourcesClases/MazeMap/Maze_Map_#02.png",
                "/ResourcesClases/MazeMap/Maze_Map_#03.png",
                "/ResourcesClases/MazeMap/Maze_Map_#04.png",
                "/ResourcesClases/MazeMap/Maze_Map_#05.png",
                "/ResourcesClases/MazeMap/Maze_Map_#06.png",
                "/ResourcesClases/MazeMap/Maze_Map_#07.png",
                "/ResourcesClases/MazeMap/Maze_Map_#08.png",
                "/ResourcesClases/MazeMap/Maze_Map_#09.png",
                "/ResourcesClases/MazeMap/Maze_Map_#10.png",
                "/ResourcesClases/MazeMap/Maze_Map_#11.png",
                "/ResourcesClases/MazeMap/Maze_Map_#12.png"
        };

        // Seleccionar un mapa aleatorio
        Random random = new Random();
        String selectedMap = mapFiles[random.nextInt(mapFiles.length)];

        // Cargar la imagen del Laberinto seleccionado
        try {
            imageMazeMap = ImageIO.read(getClass().getResource(selectedMap));
            this.width = imageMazeMap.getWidth();
            this.high = imageMazeMap.getHeight();
        } catch (IOException e) {
            System.err.println("Error al cargar el laberinto: " + e.getMessage());
        }

        this.random = new Random();

        //Cargar una lista de Habilidades en el Laberinto
        this.skills = new ArrayList<>();
        GenerateSkillsLaunch();
        //Generacion de Habilidades cada cierto tiempo
        this.ultimeSkillsGeneration = System.currentTimeMillis();
    }

    // Verifica la colisión de habilidades con los tanques
    public void CheckCollisionsSkills(Tank tank1, Tank tank2) {
        Iterator<Skill> iterator = skills.iterator();
        while (iterator.hasNext()) {
            Skill skillWrapper = iterator.next(); // Renombrado para claridad
            ISkill skill = skillWrapper.getSkill(); // Obtenemos la Clases.Bridge.ISkill
            // Dependiendo el tanque y la habilidad que seleccione se le aplicará
            if (tank1.isLive() && skillWrapper.collisionWith(tank1)) {
                tank1.applySkills(skill);
                iterator.remove();
            } else if (tank2.isLive() && skillWrapper.collisionWith(tank2)) {
                tank2.applySkills(skill);
                iterator.remove();
            }
        }
    }

    // Este metodo verifica cuando es muro en el mapa
    public boolean isWall(double x, double y) {
        // Verificar límites primero
        if (x < 0 || x >= width || y < 0 || y >= high) {
            return true;
        }

        // Verificar un área pequeña alrededor del punto
        int size = 3; // Radio de píxeles a verificar
        for (int i = -size; i <= size; i++) {
            for (int j = -size; j <= size; j++) {
                int px = (int)x + i;
                int py = (int)y + j;

                if (px >= 0 && px < width && py >= 0 && py < high) {
                    int pixel = imageMazeMap.getRGB(px, py);
                    Color color = new Color(pixel);
                    // Considerar como muro cualquier color oscuro
                    if (color.getRed() < 50 && color.getGreen() < 50 && color.getBlue() < 50) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // Obtiene una posición libre en el mapa para qeue el tanque pueda aparecer
    public Point getRandomFreePosition() {
        int intent = 0;
        while (intent++ < 1000) {
            int x = 30 + random.nextInt(width - 60);
            int y = 30 + random.nextInt(high - 60);

            // Verificar área de 40x40 px alrededor del punto
            boolean areaFree = true;
            for (int i = -20; i <= 20 && areaFree; i++) {
                for (int j = -20; j <= 20 && areaFree; j++) {
                    if (isWall(x + i, y + j)) {
                        areaFree = false;
                    }
                }
            }

            // Si encuentra una area libre manda la posicion
            if (areaFree) {
                return new Point(x, y);
            }
        }
        return new Point(60, 60); // Posición por defecto si no se encuentra una libre
    }

    // Se coloca el mapa en la ventana
    public void draw(Graphics2D g) {
        g.drawImage(imageMazeMap, 0, 0, null);
    }

    public int getWidth() {
        return width;
    }

    public int getHigh() {
        return high;
    }

    //Genera las habilidades en el mapa
    private void GenerateSkillsLaunch() {
        GameEngine ge = GameEngine.getInstance();

        for (int i = 0; i < 5; i++) {
            Point pos = getRandomFreePosition();
            ISkill skill = randomSkill(); // Usamos el método randomSkill
            skills.add(new Skill(pos.x, pos.y, skill));
        }
    }

    // Genera de manera aleatoria las habilidades
    private ISkill randomSkill() {
        int choice = random.nextInt(4);
        switch(choice) {
            case 0: return new Skill_Base_Armor();
            case 1: return new Skill_Canon_Shotgun();
            case 2: return new Skill_Canon_Laser();
            case 3: return new Skill_Canon_Rocket();
            default: return new Skill_Base_Armor();
        }
    }

    // Dibuja las habilidades en el mapa
    public void drawSkills(Graphics2D g) {
        skills.forEach(h -> h.draw(g));
    }

    // Asegura que cada cierto tiempo aparezca una habilidad nueva en el mapa
    public void upgradeSkills() {
        long now = System.currentTimeMillis();
        if (now - ultimeSkillsGeneration > SKILLS_INTERVAL) {
            generateNewSkills();
            ultimeSkillsGeneration = now;
        }
        skills.removeIf(skill -> !skill.isActive());
    }

    // Genera la nueva habilidad en una posicion libre
    private void generateNewSkills() {
        Point pos = getRandomFreePosition();
        ISkill newSkill = SkillFactory.randomSkill();

        if (newSkill != null && skills.size() < SKILLS_MAX) {
            skills.add(new Skill(pos.x, pos.y, newSkill));

            // Opcional: Log para debug
            System.out.println("Nueva habilidad generada: " + newSkill.getClass().getSimpleName() +
                    " en (" + pos.x + ", " + pos.y + ")");
        }
    }
}