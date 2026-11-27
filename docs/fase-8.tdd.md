# Evidencia TDD — Fase 8: comunicación

## Recorridos cubiertos

- Una persona solicita recuperar su contraseña sin poder averiguar si el correo está registrado.
- Un token de recuperación válido cambia la contraseña una sola vez; tokens inválidos se rechazan.
- El envío de bienvenida, recuperación, aviso SMS y WhatsApp ocurre después del commit y no revierte la operación principal ante fallos de entrega.
- Las solicitudes de recuperación se limitan por IP y correo normalizado.

## Evidencia

| Garantía | Prueba / comando | Resultado |
|---|---|---|
| Recuperación pública y respuesta genérica; token inválido rechazado; token válido de un solo uso | `.\mvnw.cmd '-Dtest=PasswordResetIntegrationTests,DatabaseMigrationContractTests' test` | GREEN: 9 pruebas |
| El límite rechaza la sexta solicitud desde la misma IP | `.\mvnw.cmd '-Dtest=PasswordResetIntegrationTests#passwordResetRequestsAreLimitedPerSourceAddress' test` | RED antes de implementar: HTTP 200; GREEN tras implementar: HTTP 429 |
| El límite por correo aplica incluso desde IP distintas | `.\mvnw.cmd '-Dtest=PasswordResetIntegrationTests#passwordResetRequestsAreLimitedPerEmailAcrossDifferentAddresses' test` | RED antes de implementar: HTTP 200; GREEN tras implementar: HTTP 429 |
| Mensajes construidos correctamente y fallos de proveedor no escapan a los servicios | `NotificationServiceTests` | Incluido en la suite backend final |
| Regresión backend y empaquetado | `.\mvnw.cmd package` | GREEN: 36 pruebas, 0 fallos; `BUILD SUCCESS` y JAR generado en `backend/target/backend-0.0.1-SNAPSHOT.jar` |
| Validaciones y cliente público de recuperación | `npm.cmd test` | GREEN: 17 pruebas |
| Estilo y bundle frontend | `npm.cmd run lint`; `npm.cmd run build` | GREEN |
| Respuesta visible para correo no registrado | Prueba manual en navegador con `missing@bodriopopcorn.test` | GREEN: se muestra el mensaje genérico |
| Cliente WhatsApp de Meta aún inexistente | `.\mvnw.cmd '-Dtest=NotificationServiceTests' test` | RED: `MetaWhatsAppClient` no se resolvía |
| Petición de texto autenticada, errores de Meta y conservación de SMS por Twilio | `.\mvnw.cmd '-Dtest=NotificationServiceTests' test`; `.\mvnw.cmd package` | GREEN: 8 pruebas de notificaciones y 39 pruebas backend en total |

## Notas y límites

- Flyway aplicó `V6__create_password_reset_tokens.sql` en MySQL 8 local (`localhost:3306`).
- No se enviaron correos/SMS/WhatsApp reales. SMTP/Postfix, Twilio, DNS SPF/DKIM y la entrega final requieren un VPS, dominio y credenciales configuradas allí.
- Desde esa validación inicial, se comprobaron en el VPS la bienvenida y la recuperación de contraseña por correo. Meta entregó su mensaje de prueba desde su consola, pero la integración de WhatsApp de la aplicación aún no se ha desplegado ni probado con Meta. No hay medición de cobertura configurada.
- El rate limiter está limitado a 10.000 claves y vive en memoria del proceso; con múltiples instancias o reinicios se requiere un almacén compartido para conservar el límite.
- El repositorio de trabajo no tiene metadatos Git, así que no se crearon commits de checkpoint.
