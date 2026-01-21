# Guía de Contribución para WarTankGame Educational 🚀

¡Gracias por tu interés en contribuir a **WarTankGame**!

Este no es solo un videojuego; es una **iniciativa educativa** del equipo **SYNC-ASTRA**. Nuestro objetivo principal es que este código sirva de guía para estudiantes y desarrolladores que quieran aprender **Java**, **Arquitectura Limpia** y **Patrones de Diseño**.

Queremos que tu código no solo funcione, sino que **enseñe**. Por eso, hemos establecido las siguientes pautas para asegurar que el proyecto siga siendo una herramienta de aprendizaje efectiva.

## 🎓 Filosofía del Proyecto

Antes de escribir código, recuerda:
* **Código Legible > Código Astuto:** Preferimos un código claro que un estudiante pueda entender, antes que una optimización compleja y oscura.
* **Patrones de Diseño:** Si implementas una nueva funcionalidad, intenta estructurarla bajo un patrón de diseño conocido y **explica por qué** elegiste ese patrón.

## 📝 Requisitos para Contribuir

Para que tu Pull Request (PR) sea aceptado, debes cumplir con estos 3 puntos clave:

### 1. Documentación Educativa (¡Muy Importante!)
Como este es un proyecto para aprender, **debes documentar tu código**.
* Si creas una nueva clase o método complejo, añade comentarios Javadoc explicando **qué hace** y **cómo funciona**.
* Si aplicas un Patrón de Diseño, deja un comentario breve explicando cómo este patrón resuelve el problema.
    * *Ejemplo:* `// Usamos el patrón Factory aquí para centralizar la creación de tanques enemigos...`

### 2. Créditos en el Juego
¡Tu trabajo merece reconocimiento!
* Es **obligatorio** que agregues tu nombre (o nickname) en la sección de **Créditos** que aparece en la **primera ventana del juego** (Menú Principal/Creditos).
* Busca la clase encargada de renderizar los créditos y añade tu nombre a la lista de colaboradores.

### 3. Responsabilidad y Calidad
* Asegúrate de que tu código compile y no rompa las funcionalidades existentes.
* Mantén el respeto por las buenas prácticas de Java (nombres de variables claros, encapsulamiento, etc.).

## 🔄 Flujo de Trabajo (Workflow)

Para mantener el orden y la estabilidad de la rama principal, seguimos este flujo:

1.  **Fork & Clone:** Haz un fork del repositorio y clónalo en tu máquina.
2.  **Crea una Rama:** Trabaja en una rama nueva (`git checkout -b feature/nueva-funcionalidad`). **Nunca trabajes directo en la rama main**.
3.  **Commit:** Haz commits con mensajes claros y descriptivos.
4.  **Pull Request (PR):**
    * Sube tus cambios y abre un Pull Request hacia nuestra rama de desarrollo (pr-social).
    * En la descripción del PR, explica qué cambios hiciste y qué valor educativo aportan.
5.  **Revisión (Code Review):**
    * El equipo de **SYNC-ASTRA** revisará tu código. No te tomes a mal si pedimos cambios; es parte del proceso de asegurar la calidad educativa.
    * Una vez aprobado, nosotros nos encargaremos de fusionarlo (merge) y pasarlo a producción.

## 🤝 Código de Conducta

Al participar en este proyecto, aceptas nuestro [Código de Conducta](CODE_OF_CONDUCT.md). Esperamos que todas las interacciones sean respetuosas y constructivas. Estamos aquí para aprender juntos.

---

¡Esperamos ver tus aportes y tu nombre en los créditos!

**El equipo SYNC-ASTRA**