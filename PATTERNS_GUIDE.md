# 🏛️ Guía Educativa de Patrones de Diseño — WarTankGame 2.0

Esta guía mapea cada **Patrón de Diseño** aplicado en **WarTankGame Educational** con las clases reales del repositorio, explicando **qué problema resuelve** y **cómo puedes extenderlo en tu primer Pull Request**.

> 💡 **Tip interactivo:** Ejecuta el juego y presiona **`F2`** durante una partida para abrir el **Inspector de Patrones en vivo** y observar cada patrón activarse en tiempo real.

---

## 1. Mapa de Patrones Implementados

| Patrón | Categoría | Dónde está en el código | Problema que resuelve |
|---|---|---|---|
| **State** | Comportamiento | `patterns/state/game/GameStateMachine.java`<br>`patterns/state/tank/TankBaseState.java` | Controla el ciclo de vida de la partida (*Menú, Jugando, Pausa, Fin de Ronda, Fin de Partida*) y el chasis del tanque (*Normal* vs *Blindada*) sin cadenas de `if/else` ni `instanceof`. |
| **Strategy** | Comportamiento | `patterns/strategy/weapon/WeaponStrategy.java`<br>`patterns/strategy/projectile/Projectile.java`<br>`patterns/strategy/ai/TankAiStrategy.java`<br>`patterns/gamemode/GameMode.java` | Permite intercambiar armas (Estándar, Escopeta, Láser, Cohete, Minas), algoritmos de IA (Patrulla / Cazador) y modos de juego en tiempo de ejecución. |
| **Template Method** | Comportamiento | `patterns/strategy/weapon/AbstractWeapon.java`<br>`patterns/strategy/projectile/AbstractProjectile.java` | Centraliza enfriamiento, límites de proyectiles, tiempo de vida y colisiones comunes para evitar código duplicado entre armas y proyectiles. |
| **Observer** | Comportamiento | `patterns/observer/GameEventBus.java`<br>`patterns/observer/AudioEventObserver.java`<br>`core/PatternEventLog.java` | Desacopla el dominio (`Tank`, `GameWorld`) del audio y de la UI: el dominio publica eventos y cada observador reacciona independientemente. |
| **Command** | Comportamiento | `patterns/command/TankCommand.java`<br>`MoveCommand`, `RotateCommand`, `FireCommand` | Encapsula acciones del tanque para que tanto el teclado reconfigurable (`InputBinding`) como los bots de IA ejecuten las mismas órdenes. |
| **Factory Method** | Creacional | `patterns/factory/WeightedSkillFactory.java`<br>`patterns/factory/EnemyFactory.java`<br>`patterns/gamemode/GameModeFactory.java` | Centraliza la creación de power-ups con probabilidades, oleadas de bots enemigos y modos de juego cumpliendo el Principio Abierto/Cerrado. |
| **Builder** | Creacional | `patterns/builder/TankBuilder.java` | Construye tanques humanos y bots paso a paso con valores seguros por defecto, evitando constructores con demasiados parámetros. |
| **Composite** | Estructural | `patterns/composite/MapElement.java`<br>`MapGroup`, `ImageMazeLayer`, `DestructibleWallElement`, `ControlZoneElement` | Trata de forma uniforme la capa base del laberinto (matriz O(1)), bloques destructibles y zonas de captura dentro de un árbol de mapa. |
| **Flyweight + Singleton** | Estructural / Creacional | `assets/AssetManager.java`<br>`assets/SoundManager.java` | Comparte sprites, spritesheets y variantes recoloreadas en caché evitando duplicar memoria RAM. Además, `GameSession` enseña **cuándo NO usar Singleton** (estado mutable de la partida). |

---

## 2. Ideas de Primeros Pull Requests para Juniors 🚀

1. **Añadir una nueva arma (Strategy + Factory):**
   * Crea una subclase de `AbstractProjectile` y otra de `AbstractWeapon` (por ejemplo, `BouncingPlasmaCannon` o `FreezeCannon`).
   * Regístrala en `WeightedSkillFactory` añadiendo un nuevo valor en `SkillType`.
   * Agrega un test en `DesignPatternsTest.java`.
2. **Añadir una nueva IA (Strategy + Command):**
   * Implementa `TankAiStrategy` (por ejemplo, una IA que busque rutas con BFS/A* sobre `GameMap`).
   * Conéctala en `PveDuelMode` o `SurvivalMode`.
3. **Añadir un nuevo elemento de mapa (Composite):**
   * Implementa `MapElement` (por ejemplo, `MudZoneElement` que ralentice el tanque o `BushElement` que lo camufle).
   * Agrégalo al `MapGroup` en `GameMap`.
4. **Añadir un nuevo Observador (Observer):**
   * Implementa `GameEventListener` para guardar estadísticas de partida o logros en un archivo JSON.

---

## 3. Estándares del Repositorio
* **Código 100% en inglés** (`com.syncastra.*` en minúsculas, clases `PascalCase`, métodos y variables `camelCase`, constantes `UPPER_SNAKE_CASE`).
* **Comentarios y Javadoc en español**, explicando **por qué** se elige cada patrón.
* **Pruebas unitarias con JUnit 5** en `src/test/java` para toda lógica nueva del dominio.
