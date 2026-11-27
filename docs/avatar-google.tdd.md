# Avatares y acceso con Google: pruebas

## Alcance

- Una persona autenticada sube una foto JPEG o PNG y la ve en la barra superior.
- Una persona crea una cuenta o inicia sesión con Google; una cuenta existente solo se vincula desde una sesión autenticada.

## Evidencia

| Comportamiento | Prueba | Resultado |
|---|---|---|
| Foto válida, archivo falso y tamaño excesivo | `AvatarServiceTests` | RED: faltaba el servicio; GREEN: 3 pruebas aprobadas. |
| Foto privada por usuario y subida autenticada | `DomainApiIntegrationTests#avatarUploadIsAuthenticatedAndPrivateToTheCurrentUser` | Aprobada con MySQL y migraciones V1–V11. |
| Registro, vinculación explícita, cuenta deshabilitada y correo no administrado por Google | `GoogleAuthServiceTests`, `GoogleAuthIntegrationTests` | RED: faltaba el servicio; GREEN: 7 pruebas aprobadas. |
| Firma, emisor, audiencia, caducidad y correo verificado del ID token | `GoogleIdentityVerifierTests` | Aprobada con claves y servidor JWKS locales. |
| Tipo y tamaño de foto; JWT solo en la vinculación autenticada | `frontend/src/auth/avatar.test.js`, `frontend/src/api/client.test.js` | Aprobadas con `npm test`. |

La suite completa del backend pasó 64 pruebas en una base MySQL temporal con `SPRING_DATA_WEB_PAGEABLE_MAX_PAGE_SIZE=2000`. Con la configuración de ejemplo sin ese ajuste, una prueba existente de paginación esperaba 400 pero recibió 200 porque Spring limita el tamaño solicitado a 100 antes de validarlo. El frontend pasó 21 pruebas, lint y compilación.

No se midió cobertura. No se verificó un acceso real a Google ni la interfaz completa en navegador; hacen falta un cliente OAuth configurado y una prueba en el entorno de destino. Las bases temporales se eliminaron después de las pruebas.
