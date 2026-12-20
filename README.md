# VzVoid

Plugin para Paper/Spigot 1.20+ que envía a `/warp void` a quien entre al portal, solo si cumple los requisitos (por defecto 250K de dinero, 50 kills y 15 horas jugadas). Quien no cumple ve un panel con su progreso y puede renacer desde ahí.

## Compilar
```
mvn clean package
```
El jar queda en `target/VzVoid.jar`. En GitHub, el workflow `.github/workflows/build.yml` lo compila solo en cada push; al subir un tag `v1.0.0` crea además un Release con el jar.

## Uso
- `/vzvoid reload` (`vzvoid.admin`)
- `/vzvoid menu` (`vzvoid.menu`)
- Permiso `vzvoid.bypass`: entra sin requisitos.

## Configuración
Todo está en `plugins/VzVoid/config.yml`: requisitos, textos, colores, slots, materiales, sonidos, comando del warp y comando de renacer. Dinero con Vault o PlaceholderAPI; kills y horas con estadísticas de Minecraft o placeholders.
