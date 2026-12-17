package com.syncastra.patterns.gamemode;

/**
 * Catálogo completo de los 7 modos de juego soportados por WarTankGame Educational.
 */
public enum GameModeType {
    PVP_CLASSIC(
            "PvP Clásico",
            "1 vs 1 Local",
            "Dos jugadores en el mismo teclado al mejor de N rondas."
    ),
    PVE_DUEL(
            "1P vs IA (Duelo)",
            "1 vs Bot IA",
            "Enfrenta a un bot inteligente con navegación A* y evasión."
    ),
    SURVIVAL(
            "Supervivencia",
            "Oleadas",
            "Resiste oleadas cada vez más difíciles de bots blindados."
    ),
    KING_OF_THE_HILL(
            "Rey de la Colina",
            "Control de Zona",
            "Domina la zona táctica central del laberinto para puntuar."
    ),
    CAPTURE_THE_FLAG(
            "Captura la Bandera",
            "3 vs 3 · CTF",
            "Infiltra la base enemiga, roba su bandera y tráela a tu base."
    ),
    DEATHMATCH(
            "Deathmatch",
            "FFA · Hasta 10 Bots",
            "Todos contra todos con hasta 10 tanques de colores únicos."
    ),
    TEAM_BATTLE(
            "Batalla por Equipos",
            "5 vs 5 · Rojo vs Azul",
            "Combate masivo de 5 tanques Rojos contra 5 tanques Azules."
    );

    private final String displayName;
    private final String badgeText;
    private final String description;

    GameModeType(String displayName, String badgeText, String description) {
        this.displayName = displayName;
        this.badgeText = badgeText;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
