package com.syncastra.GUI;

import com.syncastra.Clases.Singleton.GameEngine;
import com.syncastra.Clases.Singleton.SoundController;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.*;

public class GameStartScreen extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(GameStartScreen.class.getName());
    GameEngine ge = GameEngine.getInstance();
    public GameStartScreen() {
        SoundController.getInstance().stopBackgroundFinalMusic();
        initComponents();
        SoundController.getInstance().playBackgroundMusic();
        try {
            Font fuenteTitulo = Font.createFont(Font.TRUETYPE_FONT, getClass().getResourceAsStream("/ResourcesGUI/PressStart.ttf")).deriveFont(50f);
            Titulo.setFont(fuenteTitulo);
            Titulo.setForeground(new Color(0, 0, 0)); 
            
        } catch (Exception e) {
                e.printStackTrace();
        }

        setTitle("WAR TANK - Batalla de Tanques");
        // Establecer ícono de la ventana
        try {
            ImageIcon icon = new ImageIcon(getClass().getResource("/ResourcesClases/Icon/Icon_War_Tank.png"));
            setIconImage(icon.getImage());
        } catch (Exception e) {
            System.out.println("No se pudo cargar el icono de la ventana");
        }

        btnIniciar.setIcon(new ImageIcon(getClass().getResource("/ResourcesGUI/StartScreen/BotonInicio.png")));
        btnIniciar.setPreferredSize(new Dimension(150, 69));
        btnIniciar.setText("");
        btnIniciar.setContentAreaFilled(false);
        btnIniciar.setBorderPainted(false);
        btnIniciar.setFocusPainted(false);
        btnIniciar.setOpaque(false);
        
        btnCreditos.setIcon(new ImageIcon(getClass().getResource("/ResourcesGUI/StartScreen/BotonCreditos.png")));
        btnCreditos.setPreferredSize(new Dimension(150, 69));
        btnCreditos.setText("");
        btnCreditos.setContentAreaFilled(false);
        btnCreditos.setBorderPainted(false);
        btnCreditos.setFocusPainted(false);
        btnCreditos.setOpaque(false);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        Titulo = new javax.swing.JLabel();
        btnIniciar = new javax.swing.JButton();
        btnCreditos = new javax.swing.JButton();
        Fondo = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        Titulo.setText("WAR TANK");
        getContentPane().add(Titulo, new org.netbeans.lib.awtextra.AbsoluteConstraints(170, 110, -1, -1));

        btnIniciar.setIcon(new javax.swing.ImageIcon(getClass().getResource("/ResourcesGUI/StartScreen/BotonInicio.png"))); // NOI18N
        btnIniciar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnIniciarActionPerformed(evt);
            }
        });
        getContentPane().add(btnIniciar, new org.netbeans.lib.awtextra.AbsoluteConstraints(280, 240, 150, 70));

        btnCreditos.setIcon(new javax.swing.ImageIcon(getClass().getResource("/ResourcesGUI/StartScreen/BotonCreditos.png"))); // NOI18N
        btnCreditos.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCreditosActionPerformed(evt);
            }
        });
        getContentPane().add(btnCreditos, new org.netbeans.lib.awtextra.AbsoluteConstraints(280, 320, 150, 70));

        Fondo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/ResourcesGUI/StartScreen/Fondo3_1.png"))); // NOI18N
        getContentPane().add(Fondo, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 700, 470));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnCreditosActionPerformed(java.awt.event.ActionEvent evt) {
        JOptionPane.showMessageDialog(
        this,
                """
                        - Italo Vasquez
                        - Victor Chung
                        - Gabriela Espinoza
                        - Noemi Cusquisiban
                        - Omar Aquino
                        - Renzo Sandoval
                        """,
        "Créditos del Juego",
            JOptionPane.INFORMATION_MESSAGE
    );
    }

    private void btnIniciarActionPerformed(java.awt.event.ActionEvent evt) {
        // Cierra el GameStartScreen antes de abrir el juego
        this.dispose(); // Cierra la ventana actual

        //Restablecemos los Valores en null
        ge.setPlayer1Name("");
        ge.setPlayer2Name("");
        ge.setPlayer1Score(0);
        ge.setPlayer2Score(0);
        TankColorData.player1Name = "";
        TankColorData.player2Name = "";
        TankColorData.cannonColorPlayer1 = null;
        TankColorData.baseColorPlayer1 = null;
        TankColorData.cannonColorPlayer2 = null;
        TankColorData.baseColorPlayer2 = null;

        //Llamamos a la interfaz de seleccion de colores en el jugador 1
        ChooseColorPlayer1 obj = new ChooseColorPlayer1();
        obj.setVisible(true);
        dispose();
    }

    public static void main(String args[]) {

        // Forzar aceleración OpenGL en Linux/Mac para evitar LAG
        System.setProperty("sun.java2d.opengl", "true");

        // Si tienes problemas de escala en monitores HiDPI en Linux
        System.setProperty("sun.java2d.uiScale.enabled", "true");

        // 1. 🎨 ACTIVAR FLATLAF
        try {
            // Hace que el marco de la ventana sea oscuro también
            JFrame.setDefaultLookAndFeelDecorated(true);

            // Iniciamos el tema Oscuro
            com.formdev.flatlaf.FlatDarkLaf.setup();

        } catch (Exception ex) {
            System.err.println("No se pudo iniciar FlatLaf");
        }

        // 2. 🚀 INICIAR LA VENTANA
        java.awt.EventQueue.invokeLater(() -> new GameStartScreen().setVisible(true));
    }

    private javax.swing.JLabel Fondo;
    private javax.swing.JLabel Titulo;
    private javax.swing.JButton btnCreditos;
    private javax.swing.JButton btnIniciar;
}
