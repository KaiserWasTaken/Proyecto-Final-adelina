# Evidencia TDD — Fase 7

## Alcance

Sin plan separado; los recorridos se derivan de la Fase 7 del checklist del proyecto:

- USER consulta el catálogo, abre detalles, revisa y administra sus reseñas, guarda títulos y actualiza su perfil.
- ADMIN administra títulos, géneros, personas, usuarios y reseñas; ADMIN y MODERATOR moderan reseñas.

## Ciclo RED/GREEN

| Garantía | Prueba | RED | GREEN |
|---|---|---|---|
| Las solicitudes administrativas normalizan títulos, géneros, personas y usuarios al contrato de API, incluyendo películas/series y créditos existentes. | `frontend/src/admin/resources.test.js` | `node --test src\admin\resources.test.js` falló al importar `resources.js`, que aún no existía. | El mismo comando pasó: 3 pruebas. |

## Validación

- `npm.cmd test` desde `frontend/`: PASS, 14/14.
- `npm.cmd run lint` desde `frontend/`: PASS.
- `npm.cmd run build` desde `frontend/`: PASS.
- Prueba manual en navegador contra MySQL local: login y lectura de catálogo paginado, detalle/reseñas, watchlist, perfil, moderación y módulos administrativos; el formulario de título cargó sus 15 géneros. El menú móvil abrió y navegó correctamente.

No se ejecutaron acciones de escritura de reseñas, watchlist ni CRUD para preservar los datos seed.

## Cobertura y límites

`frontend/package.json` no define un script de cobertura, por lo que no se midió el 80%. Los flujos de UI se validaron manualmente; no hay pruebas automatizadas de componentes ni de las acciones mutables. No se añadieron dependencias para ello.

No se creó checkpoint Git: el directorio de trabajo no está dentro de un repositorio Git.
