package com.syncastra.Clases;

import javax.swing.*;
import java.awt.*;

public class GameFrame extends JFrame {
    public GameFrame() {
        // Configuración del layout y contenido principal
        setLayout(new BorderLayout());
        add(new GamePanel(), BorderLayout.CENTER);

        // Configuración básica de la ventana
        setTitle("WAR TANK - Batalla de Tanques");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Iniciar en pantalla completa
        setResizable(true); // Permite redimensionar manualmente
        setMinimumSize(new Dimension(800, 600)); // Tamaño mínimo permitido
        setLocationRelativeTo(null); // Centrar ventana en pantalla

        // Mostrar la ventana
        setVisible(true);

        // Escucha cambios en el estado de la ventana
        addWindowStateListener(e -> {
            // Si pasa de maximizado a restaurado
            if ((e.getOldState() & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH &&
                    (e.getNewState() & Frame.MAXIMIZED_BOTH) == 0) {

                // Tamaño predeterminado al restaurar
                setSize(1000, 700);
                setLocationRelativeTo(null); // Volver a centrar
            }
        });

        // Establecer ícono de la ventana
        try {
            ImageIcon icon = new ImageIcon(getClass().getResource("/ResourcesClases/Icon/Icon_War_Tank.png"));
            setIconImage(icon.getImage());
        } catch (Exception e) {
            System.out.println("No se pudo cargar el icono de la ventana");
        }
    }
}
