# Fase 9 — Despliegue en VPS

## Estado

El frontend y el backend están desplegados en el VPS con HTTPS. El backend se ejecuta con systemd habilitado; Flyway aplicó las migraciones hasta V11. El usuario confirmó que Google y el avatar funcionan en producción; Nginx permite solicitudes de hasta 3 MiB en `/api/`. Se confirmó la búsqueda real de TMDB y la recepción de un WhatsApp de aprobación de reseña desde la aplicación. También se recibió un SMS de prueba de Twilio tras cambiar una contraseña. No pongas contraseñas, llaves privadas ni tokens en el repositorio ni en el chat.

Se respaldó la base antes de desplegar V9 y se ejecutó `python scripts/sync_tmdb_metadata.py` desde el equipo del administrador: se procesaron 24 títulos vinculados sin errores. El usuario confirmó los géneros y directores disponibles en el catálogo, y que la búsqueda se recupera al volver desde un detalle. El script completa datos vacíos sin sobrescribir géneros ni directores existentes e informa los fallos para repetirlos. La disponibilidad de esos datos depende de TMDB.

## Artefactos

- `deployment/systemd/bodriopopcorn.service`: servicio Java, backend enlazado a loopback y endurecimiento básico.
- `deployment/nginx/bodriopopcorn.conf.template`: frontend estático, fallback SPA y proxy `/api` a Spring Boot. Reemplaza `__DOMAIN__` por el dominio real antes de instalarlo.

## Preparación de artefactos

Desde PowerShell, en la raíz del proyecto:

```powershell
Set-Location .\backend
.\mvnw.cmd -DskipTests package
Set-Location ..\frontend
npm.cmd ci
npm.cmd run build
```

El empaquetado puede incluir `application.properties` local con credenciales: inspecciona el JAR antes de publicarlo y no subas la configuración local. Para el VPS se prepara una copia con `application.properties.example` en lugar de la configuración local. Si se recompila el backend, hay que volver a preparar y verificar la copia sin secretos.

Publica el JAR verificado como `/opt/bodriopopcorn/backend.jar` y el contenido de `frontend\dist\` en `/var/www/bodriopopcorn/`.

El backend y el frontend actualizados fueron compilados y probados localmente antes del despliegue. Tras subirlos, se verificó la respuesta del backend, la migración V9 y la publicación del frontend.

## Instalación en Linux

1. Instala Java 21+, MySQL 8 y Nginx desde los repositorios oficiales de la distribución; crea un usuario de sistema `bodriopopcorn` sin acceso interactivo.
2. Mantén MySQL accesible solo desde el VPS y crea la base `bodriopopcorn`; el backend aplicará las migraciones Flyway al iniciar.
3. Crea `/etc/bodriopopcorn/backend.env` con permisos `0600`, propietario `root:root`. Define allí `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `APP_FRONTEND_URL` y, cuando estén habilitados, `TMDB_ACCESS_TOKEN`, `MAIL_*`, `MAIL_FROM` y `TWILIO_*`. Genera `JWT_SECRET` en el VPS; no lo copies al repo. `TMDB_ACCESS_TOKEN` es el API Read Access Token de TMDB; no lo expongas al frontend.
4. Copia `deployment/systemd/bodriopopcorn.service` a `/etc/systemd/system/`, instala el JAR y directorios con propietario y permisos mínimos, y ejecuta:

   ```sh
   sudo systemctl daemon-reload
   sudo systemctl enable --now bodriopopcorn
   sudo systemctl status bodriopopcorn
   sudo journalctl -u bodriopopcorn -n 100 --no-pager
   ```

5. Sustituye `__DOMAIN__` en la plantilla Nginx, instala el archivo en la ruta de configuración propia de la distribución y valida antes de recargar:

   ```sh
   sudo nginx -t
   sudo systemctl reload nginx
   ```

   La configuración reemplaza `X-Forwarded-For` por `$remote_addr`; esto permite que Tomcat y el limitador de recuperación usen la IP observada por Nginx, no un valor enviado por el cliente.

6. Cuando DNS A/AAAA apunte al VPS y el puerto 80 sea accesible, instala Certbot desde la guía oficial de la distribución y solicita el certificado para el dominio real. Verifica renovación automática y redirección HTTP→HTTPS; no actives referencias a certificados que aún no existan.
7. Limita el firewall a SSH, HTTP y HTTPS. No expongas 8089 ni MySQL a Internet.

## Correo y mensajería

- Postfix acepta correo local desde `localhost:25` y usa el SMTP autenticado de IONOS como relay. Se verificaron la bienvenida y la recuperación de contraseña; Outlook indicó `pass` para SPF, DKIM y DMARC en un mensaje de recuperación. Ese mensaje fue clasificado como correo no deseado, por lo que la entrega en bandeja de entrada sigue pendiente de revisión.
- Publica en DNS solo los registros SPF, DKIM y DMARC generados para ese dominio. No se incluyen valores de ejemplo porque deben corresponder a las claves reales.
- Twilio rechazó el aviso personalizado por las restricciones de la cuenta de prueba. Para una demo temporal, `TWILIO_SMS_TRIAL_MODE=true` envía la plantilla fija `sms_2fa` a destinatarios permitidos: es un mensaje de prueba con un código ficticio, no un aviso real de cambio de contraseña. Se confirmó su recepción desde la aplicación después de cambiar una contraseña. No usarlo para usuarios reales; al quitar la variable y reiniciar el backend se restaura el aviso personalizado, sujeto a las restricciones de Twilio.
- Para varios destinatarios verificados del trial, configura en el entorno privado `TWILIO_SMS_TRIAL_SENDERS` como pares `destinatario:remitente` separados por comas, con ambos números en formato E.164 y sin espacios. Usa el remitente que Twilio asigna a cada destinatario. Si la lista está configurada, un destinatario no incluido no recibe SMS; si está vacía, se conserva el remitente único `TWILIO_PHONE_NUMBER`. La lista solo se usa en modo trial. El usuario confirmó la recepción en dos destinatarios configurados.
- WhatsApp está configurado con `META_WHATSAPP_PHONE_NUMBER_ID` y `META_WHATSAPP_ACCESS_TOKEN` en el entorno privado del backend; se verificó la recepción de una notificación de aprobación con un destinatario de prueba. El token temporal debe renovarse cuando caduque. Los mensajes libres requieren un destinatario habilitado y una ventana de 24 horas iniciada por el usuario; fuera de ella se necesita una plantilla aprobada.
- Comprueba primero logs y conectividad. Un mensaje de prueba real requiere un destinatario de prueba y autorización expresa; no uses los contactos de seed.

## Verificación posterior

- `systemctl is-active bodriopopcorn` y `nginx -t`.
- HTTPS válido, rutas del frontend con fallback a `index.html` y `/api` proxificado a `127.0.0.1:8089`.
- Flyway al día, MySQL no accesible desde Internet y puerto 8089 cerrado externamente.
- Registro, recuperación, SMS y WhatsApp validados solo con cuentas/contactos de prueba autorizados.

El servicio systemd está habilitado para iniciar el backend tras un reinicio; todavía no se ha comprobado con un reinicio real del VPS.
