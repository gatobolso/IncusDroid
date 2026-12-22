# Changelog

Cambios destacados de IncusDroid, del más reciente al más antiguo.
El formato se basa en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [Sin publicar]

### Añadido
- Licencia MIT y avisos de licencia de spice-html5 y xterm.js.

### Cambiado
- Icono con fondo claro en el tema claro; el degradado oscuro queda para el tema oscuro.

## [1.0] - 2026-12-18

Primer lanzamiento (`versionCode` 1).

### Añadido
- Autenticación mTLS: certificados generados en el dispositivo, registro con Trust Token o importación de `.p12` / `.pem`.
- Verificación TOFU de la huella SHA-256 del certificado del servidor.
- Exportación e importación de perfiles de servidores y certificados en JSON.
- Cambio rápido entre proyectos, con resumen, uso y configuración.
- Contenedores y VMs: creación, eliminación, búsqueda, filtros, IPs, uso de RAM y disco, y acciones de energía.
- Detalle de instancia con métricas, snapshots, configuración, dispositivos y logs.
- Terminal interactiva (`xterm.js`), consola de texto y consola gráfica VGA (SPICE).
- Redes, ACLs, IPAM, pools, volúmenes, buckets e ISOs personalizadas.
- Imágenes remotas, alias y edición de perfiles.
- Clúster, operaciones, advertencias, eventos en tiempo real, permisos y ajustes del servidor.
- Tema Material 3 claro, oscuro o del sistema.

[Sin publicar]: https://github.com/gatobolso/IncusDroid/compare/v1.0...master
[1.0]: https://github.com/gatobolso/IncusDroid/releases/tag/v1.0
