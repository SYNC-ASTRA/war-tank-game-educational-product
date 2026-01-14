package com.syncastra.Clases.Singleton;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

public class GameEngine {
    private static GameEngine instancia;

    // Colores
    private Color player1BodyColor = Color.GREEN;
    private Color player1CannonColor = Color.YELLOW;
    private Color player2BodyColor = Color.RED;
    private Color player2CannonColor = Color.ORANGE;
    private String player1Name = "Jugador 1";
    private String player2Name = "Jugador 2";
    private int player1Score = 0;
    private int player2Score = 0;

    // Imágenes
    private BufferedImage imageBaseDefault;
    private BufferedImage imageBaseProtected;
    private BufferedImage imageCanonDefault;
    private BufferedImage imageCanonShotgun;
    private BufferedImage imageCanonLaser;
    private BufferedImage imageCanonRocket;
    private BufferedImage imageSkillsShotgun;
    private BufferedImage imageSkillsLaser;
    private BufferedImage imageSkillsRocket;
    private BufferedImage imageSkillsArmor;

    //Constructor Singleton
    private GameEngine() {
        LoadResources();
    }

    //Método de instanciasión del Sigletón
    public static GameEngine getInstance() {
        if (instancia == null) {
            instancia = new GameEngine();
        }
        return instancia;
    }

    // Se cargan los recursos - imágenes
    private void LoadResources() {
        // Intentar cargar imágenes PNG
        imageBaseDefault = UploadImageSecure("/ResourcesClases/Images_Base/Base_Default_Tank.png");
        imageBaseProtected = UploadImageSecure("/ResourcesClases/Images_Base/Base_Protected_Tank.png");
        imageCanonDefault = UploadImageSecure("/ResourcesClases/Images_Canon/Canon_Default_Tank.png");
        imageCanonShotgun = UploadImageSecure("/ResourcesClases/Images_Canon/Canon_Shotgun_Tank.png");
        imageCanonLaser = UploadImageSecure("/ResourcesClases/Images_Canon/Canon_Laser_Tank.png");
        imageCanonRocket = UploadImageSecure("/ResourcesClases/Images_Canon/Canon_Rocket_Tank.png");
        imageSkillsShotgun = UploadImageSecure("/ResourcesClases/Skills_Canon/Skills_Canon_Shotgun_Tank.png");
        imageSkillsLaser = UploadImageSecure("/ResourcesClases/Skills_Canon/Skills_Canon_Laser_Tank.png");
        imageSkillsRocket = UploadImageSecure("/ResourcesClases/Skills_Canon/Skills_Canon_Rocket_Tank.png");
        imageSkillsArmor = UploadImageSecure("/ResourcesClases/Skills_Base/Skills_Base_Tank.png");
    }

    // Método que hará que las imágenes se carguen de manera segura
    private BufferedImage UploadImageSecure(String routeResource) {
        // Verificar si se cargó correctamente las imágenes
        try (InputStream is = getClass().getResourceAsStream(routeResource)) {
            if (is != null) {
                return ImageIO.read(is);
            } else {
                System.err.println("No se encontró el recurso: " + routeResource);
                return null;
            }
        } catch (IOException e) {
            System.err.println("Error al leer el recurso: " + routeResource);
            return null;
        }
    }

    // Método para sumar puntajes
    public void addPointToPlayer1() { player1Score++; }
    public void addPointToPlayer2() { player2Score++; }

    // Setters para los Colores
    public void setPlayer1BodyColor(Color player1BodyColor) {
        this.player1BodyColor = player1BodyColor;
    }
    public void setPlayer1CannonColor(Color player1CannonColor) {
        this.player1CannonColor = player1CannonColor;
    }
    public void setPlayer2BodyColor(Color player2BodyColor) {
        this.player2BodyColor = player2BodyColor;
    }
    public void setPlayer2CannonColor(Color player2CannonColor) {
        this.player2CannonColor = player2CannonColor;
    }

    // Setters para los Nombres
    public void setPlayer1Name(String player1Name) {
        this.player1Name = player1Name;
    }
    public void setPlayer2Name(String player2Name) {
        this.player2Name = player2Name;
    }

    // Getters para los Nombres
    public String getPlayer1Name() { return player1Name; }
    public String getPlayer2Name() { return player2Name; }

    // Setters para los puntajes
    public void setPlayer1Score(int player1Score) {
        this.player1Score = player1Score;
    }
    public void setPlayer2Score(int player2Score) {
        this.player2Score = player2Score;
    }

    // Getters para los Puntajes
    public int getPlayer1Score() { return player1Score; }
    public int getPlayer2Score() { return player2Score; }

    // Getters para los Colores
    public Color getPlayer1BodyColor() { return player1BodyColor; }
    public Color getPlayer1CannonColor() { return player1CannonColor; }
    public Color getPlayer2BodyColor() { return player2BodyColor; }
    public Color getPlayer2CannonColor() { return player2CannonColor; }

    // Getters para las imágenes
    public BufferedImage getImageBaseDefault() { return imageBaseDefault; }
    public BufferedImage getImageBaseProtected() { return imageBaseProtected; }
    public BufferedImage getImageCanonDefault() { return imageCanonDefault; }
    public BufferedImage getImageCanonShotgun() { return imageCanonShotgun; }
    public BufferedImage getImageCanonLaser() { return imageCanonLaser; }
    public BufferedImage getImageCanonRocket() { return imageCanonRocket; }
    public BufferedImage getImageSkillsShotgun() { return imageSkillsShotgun; }
    public BufferedImage getImageSkillsLaser() { return imageSkillsLaser; }
    public BufferedImage getImageSkillsRocket() { return imageSkillsRocket; }
    public BufferedImage getImageSkillsArmor() { return imageSkillsArmor; }

    // Método para aplicar color a una imagen (reemplaza el blanco por el color deseado)
    public BufferedImage ApplyColor(BufferedImage imagen, Color color) {
        BufferedImage newImage = new BufferedImage(imagen.getWidth(), imagen.getHeight(), BufferedImage.TYPE_INT_ARGB);
        //Recorre por todas las dimensiones de la imagen
        for (int y = 0; y < imagen.getHeight(); y++) {
            for (int x = 0; x < imagen.getWidth(); x++) {
                int pixel = imagen.getRGB(x, y);
                Color pixelColor = new Color(pixel, true);
                // Si el pixel es blanco (o casi blanco), lo reemplazamos con el color deseado
                if (pixelColor.getRed() > 200 && pixelColor.getGreen() > 200 && pixelColor.getBlue() > 200) {
                    newImage.setRGB(x, y, color.getRGB());
                } else {
                    newImage.setRGB(x, y, pixel);
                }
            }
        }
        // Una vez aplicado el color en las zonas blancas se envía la imágen
        return newImage;
    }
}
