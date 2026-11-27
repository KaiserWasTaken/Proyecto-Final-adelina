# Evidencia TDD — Fase 10: pulido

## Alcance

Fuente: Fase 10 y checklist de `copilot-instructions.md`. Se excluye el despliegue VPS.

- USER, MODERATOR y ADMIN pueden recorrer sus pantallas sin desbordamiento horizontal en móvil, tablet y escritorio.
- El catálogo conserva la paleta azul de la referencia Figma.
- La versión de Java documentada coincide con `backend/pom.xml`.

## Evidencia RED/GREEN

| Garantía | RED | Cambio | GREEN |
|---|---|---|---|
| Los filtros del catálogo caben en tablet | A 768 px, `document.scrollWidth` era 1010 px | Rejilla adaptable con `auto-fit` y mínimo fluido | A 320, 375, 420, 760, 768, 900, 1024 y 1280 px, el documento no excede el viewport |
| El catálogo sigue la paleta de Figma | La tabla usaba fondo claro | Fondo azul y texto claro, limitados al catálogo | Verificado visualmente en navegador; las tablas administrativas conservan su estilo |

## Validación

| Prueba | Comando o recorrido | Resultado |
|---|---|---|
| Suite frontend | `npm.cmd test` | 17 pruebas aprobadas |
| Lint | `npm.cmd run lint` | Correcto |
| Build | `npm.cmd run build` | Correcto |
| Responsive USER | Catálogo, watchlist, reseñas y perfil a 320, 390, 768 y 1280 px | Sin desbordamiento de página |
| Responsive MODERATOR | Moderación a 320, 390, 768 y 1280 px | Sin desbordamiento de página; cinco reseñas pendientes visibles |
| Responsive ADMIN | Catálogo y CRUD a 320, 768 y 1280 px | Sin desbordamiento de página; tablas anchas se desplazan dentro de su contenedor |
| Documentación | Java en `README.md` frente a `backend/pom.xml` | Ambos indican Java 21 |

## Pendientes fuera del alcance local

- Repositorio público, GitHub Project y enlaces externos aún requieren sus URLs definitivas.
- No se probaron entregas reales de correo, SMS ni WhatsApp.
- El paquete frontend no configura un runner E2E ni cobertura; la matriz visual se verificó en el navegador.
