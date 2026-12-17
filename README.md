# 🛡️ WarTankGame Educational 2.0

> **Juego arcade táctico Open Source impulsado por SYNC-ASTRA para aprender Java 17+, Arquitectura Limpia y Patrones de Diseño.**

![Java](https://img.shields.io/badge/Java-17+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Design Patterns](https://img.shields.io/badge/Design_Patterns-9_Applied-blueviolet?style=for-the-badge)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![JUnit5](https://img.shields.io/badge/JUnit5-Tested-25A162?style=for-the-badge)
![License](https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge)

---

## 🎓 Sobre el Proyecto

**WarTankGame Educational** es un proyecto de código abierto diseñado para estudiantes y desarrolladores Junior que están entrando al mundo de **Java**, la **Programación Orientada a Objetos** y los **Patrones de Diseño**.

El motor del juego (`core`, `domain`, `patterns`) está completamente desacoplado de la interfaz gráfica (`ui`), usa **Swing moderno + FlatLaf** (ventana única con `CardLayout`, sin archivos `.form` ni `AbsoluteLayout`) e incluye un **Inspector de Patrones en vivo (`F2`)** para ver qué patrón se ejecuta en cada acción.

---

## 🏛️ Arquitectura y Patrones de Diseño

Consulta la guía completa en **[PATTERNS_GUIDE.md](PATTERNS_GUIDE.md)**. El código fuente sigue nomenclatura estándar en **inglés** con documentación y comentarios educativos en **español**:

* 📂 `com.syncastra.patterns.state` — **State:** Ciclo de vida del juego (`GameStateMachine`) y chasis del tanque (`DefaultBaseState` / `ArmoredBaseState`).
* 📂 `com.syncastra.patterns.strategy` — **Strategy & Template Method:** Armas (`Default`, `Shotgun`, `Laser`, `Rocket`, `MineDispenser`), proyectiles, bots de IA (`EasyBotStrategy`, `HunterBotStrategy`) y modos de juego.
* 📂 `com.syncastra.patterns.factory` — **Factory Method:** `WeightedSkillFactory`, `EnemyFactory` y `GameModeFactory`.
* 📂 `com.syncastra.patterns.observer` — **Observer:** `GameEventBus`, `AudioEventObserver` y `PatternEventLog`.
* 📂 `com.syncastra.patterns.composite` — **Composite:** `GameMap` compuesto por capa de laberinto optimizada O(1), muros destructibles y zonas capturables.
* 📂 `com.syncastra.patterns.builder` — **Builder:** `TankBuilder` para ensamblar tanques humanos y bots.
* 📂 `com.syncastra.patterns.command` — **Command:** `MoveCommand`, `RotateCommand`, `FireCommand` y controles remapeables (`InputBinding`).
* 📂 `com.syncastra.assets` — **Flyweight + Singleton (Bill Pugh):** `AssetManager` con spritesheets animados, recoloreo pixel-art por luminancia/saturación y `SoundManager`.

---

## 🎮 Características y 7 Modos de Juego

* ⚔️ **PvP Clásico:** 2 jugadores locales al mejor de N rondas.
* 🤖 **1P vs IA (PvE):** Duelo individual contra bots inteligentes con navegación A* y demolición de cajas.
* 🌊 **Supervivencia (Oleadas):** Resiste oleadas crecientes de bots enemigos.
* 👑 **Rey de la Colina (King of the Hill):** Captura y defiende la zona táctica central.
* 🚩 **Captura la Bandera (3 vs 3 · CTF):** Roba la bandera enemiga y llévala a tu base.
* 💀 **Deathmatch (FFA · hasta 10 Bots):** Todos contra todos donde cada tanque tiene un color único.
* 🔴🔵 **Batalla por Equipos (5 vs 5):** 5 Tanques Rojos contra 5 Tanques Azules sin fuego amigo.
* 🚀 **6 Armas Pixel-Art:** Cañón Estándar, Escopeta, Láser, Cohete Manual, **Cohete Perseguidor (con humo difuminado bicolor del objetivo)** y **Minas de Proximidad con camuflaje a los 5s**.
* 🧱 **Muros Destructibles, Huellas de Orugas y Humo de Motor:** Suelo táctico con huellas que se desvanecen y escape trasero del motor.
* 🔬 **Herramientas Educativas en Combate:** `ESC` (Pausa), `F1` (Contornos de colisión chasis + cañón) y **`F2` (Inspector de Patrones en vivo)**.

---

## ⚙️ Instalación, Pruebas y Ejecución

1. **Clona el repositorio:**
   ```bash
   git clone https://github.com/SYNC-ASTRA/war-tank-game-educational-product.git
   cd war-tank-game-educational-product
   ```
2. **Ejecuta las pruebas unitarias y compila con Maven:**
   ```bash
   mvn clean test package
   ```
3. **Ejecuta el juego directamente con Maven:**
   ```bash
   mvn exec:java
   ```
   O ejecuta el JAR autocontenido generado en `target/`:
   ```bash
   java -jar target/WarTankGame-2.0.0-SNAPSHOT.jar
   ```

---

## 🤝 Contribuye

Lee nuestra [Guía de Contribución](CONTRIBUTING.md) y [PATTERNS_GUIDE.md](PATTERNS_GUIDE.md) para ideas de primeros Pull Requests.

## 💜 Apoya el Proyecto

* 💳 **Donación vía PayPal:** https://www.paypal.com/ncp/payment/ZX86AG8BEAWZG
* ⭐ **¡Danos una estrella en GitHub!**

---

## 📄 Licencia

Distribuido bajo licencia **GNU General Public License v3.0 (GPLv3)**.
