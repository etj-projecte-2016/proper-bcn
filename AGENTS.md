# Proper BCN — instrucciones de desarrollo

## Contexto técnico

- Aplicación Android en Kotlin con arquitectura MVVM.
- La interfaz objetivo es Jetpack Compose con Material 3 Expressive.
- Mantener los colores oficiales de las líneas de TMB.
- Priorizar accesibilidad, rendimiento y layouts adaptables.
- No modificar pantallas, dependencias Android, credenciales ni realizar commits/pushes sin petición explícita.

## Skills de diseño instaladas

- `m3-expressive-compose`: usar para APIs de Jetpack Compose Material 3 Expressive, compatibilidad de versiones, componentes expresivos, animaciones, formas y auditorías de código Compose. Comprobar primero la versión efectiva de `androidx.compose.material3`; la skill está validada contra `1.5.0-beta02`.
- `android-design`: cargar para decisiones visuales de cualquier pantalla Android: jerarquía, color, tipografía, formas, movimiento, componentes y adaptación a distintos tamaños. Usarla antes de implementar o rediseñar UI.
- `mobile-android-design`: usar para patrones generales de Compose/Material 3, navegación, accesibilidad, estado, previews y layouts adaptables.

Cuando una tarea trate de interfaz Compose, aplicar primero `android-design` para las decisiones de diseño y después `m3-expressive-compose` y/o `mobile-android-design` para las APIs y patrones concretos. No ejecutar scripts incluidos en las skills sin revisar antes su contenido.


La referencia visual aprobada de la pantalla Home está en `docs/design/mockups/home-approved.png`. Utilizarla como fuente de referencia para implementar la interfaz con Jetpack Compose y Material 3 Expressive. Respetar la jerarquía visual, los colores, las proporciones y la distribución general. No modificar el diseño sin aprobación.