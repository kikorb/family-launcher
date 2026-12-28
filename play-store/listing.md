# Play Store listing

Dos fichas en Play: `com.familyboard.tv` (Family Board TV) y `com.familyboard.phone` (Family Board). Ambos comparten nombre, diseño y datos; la ficha de TV destaca el mando y la de móvil, el uso desde el sofá o la calle.

## Assets

| Asset | Archivo | Notas |
| --- | --- | --- |
| Icono 512x512 | `icon-512.png` | Glyph cian sobre `#0F172A`, sin safe zone extra |
| Feature graphic 1024x500 | `feature-1024x500.png` | Texto "Family Board" + tagline |
| Screenshots móvil (4) | `screenshots/phone/*.png` | Tareas, calendario con evento, Ver, Ajustes |
| Screenshots TV (3) | `screenshots/tv/*.png` | Home, calendario, listas |

Generados con Pillow (`/tmp/mkstore.py` en esta sesión); los PNG del store viven aquí para no perder el estado.

## Ficha TV (`com.familyboard.tv`)

**Título:** Family Board

**Descripción corta (80):** Listas, calendario y ver para toda la familia, en la pantalla del salón.

**Descripción completa (es):**

> Family Board convierte la tele de casa en el panel de la familia: las tareas, la compra, el calendario y las pelis y series pendientes, todo en una pantalla y todo sincronizado con Notion.
>
> Funciona sin configuración: instala, pega el token de tu integración de Notion y la app encuentra (o crea) tus bases de datos. Desde ahí, toda la familia puede añadir cosas con el mando, ver qué toca hoy y qué hay que ver este fin de semana.
>
> - Tareas con fecha límite, lista de la compra y calendario mensual con avisos de vencidas.
> - Pelis y series con pósteres desde TMDB: añade una a "Ver" y tenla en la tele.
> - Fondo de pantalla y clima del día al arrancar.
> - Funciona sin conexión: los datos viven en el dispositivo y se sincronizan cuando hay red.
> - Pensada para el mando: foco siempre visible, D-pad en todas las pantallas.
>
> Tus datos son tuyos: cada familia conecta su propio Notion. Sin cuentas, sin anuncios, sin analítica.

**Descripción completa (en):**

> Family Board turns the living-room TV into the family's dashboard: chores, shopping, the calendar and the movies and shows to watch, all on one screen and all synced with Notion.
>
> It works out of the box: install, paste your Notion integration token, and the app finds (or creates) your databases. From then on the whole family can add things with the remote, see what's due today and what to watch this weekend.
>
> - Tasks with due dates, a shopping list, and a monthly calendar that flags overdue items.
> - Movies and shows with posters from TMDB: add one to "Watch" and it shows up on the TV.
> - Wallpaper and today's weather on launch.
> - Works offline: data lives on the device and syncs when you're back online.
> - Built for the remote: focus always visible, D-pad on every screen.
>
> Your data is yours: every family connects their own Notion. No accounts, no ads, no analytics.

**Categoría:** Familia (Family). **Email de contacto:** el de la cuenta de Play.

## Ficha móvil (`com.familyboard.phone`)

**Título:** Family Board

**Descripción corta (80):** Añade a las listas de tu familia desde el móvil. Sincroniza con la tele.

**Descripción completa (es):**

> Family Board es la app del móvil para la familia: añade una tarea, apunta la compra o marca una peli pendiente desde cualquier sitio, y todo aparece en la tele de casa.
>
> Mismas cuatro listas que en la TV (tareas, compra, calendario, ver), más un calendario mensual con las fechas límite marcadas. Funciona sin conexión: lo que apuntas en el metro se sincroniza cuando vuelves la red.
>
> - Añade y edita en segundos: título, fecha, hora y repeticiones.
> - Calendario mensual con los días que tienen algo pendiente.
- Notion es opcional pero recomendado: conecta tu integración y los datos viven en tus bases.
- Temas claro y oscuro, en español e inglés.
- Sin cuentas, sin anuncios, sin analítica: tus datos son tuyos.

**Descripción completa (en):**

> Family Board is the phone app for the family: add a chore, jot down a shopping item or flag a movie to watch from anywhere, and it all shows up on the TV at home.
>
> The same four lists as the TV app (tasks, shopping, calendar, watch), plus a monthly calendar with due dates marked. Works offline: what you jot on the subway syncs when you're back online.
>
> - Add and edit in seconds: title, date, time and repeats.
> - Monthly calendar with the days that have something pending.
> - Notion is optional but recommended: connect your integration and the data lives in your databases.
> - Light and dark themes, in English and Spanish.
> - No accounts, no ads, no analytics: your data is yours.

**Categoría:** Familia (Family).

## Privacy policy

URL pública: `https://blog.kikorb.com/family-launcher/privacy.html` (repo doc en `docs/privacy.md`, publicada por Pages desde `docs/`; `kikorb.github.io/family-launcher/privacy.html` redirige ahí). Texto corto:

> Family Board no recoge datos personalmente identificables. No hay cuentas, analítica ni publicidad. Los datos que introduces (tareas, compra, calendario, ver) se guardan en el dispositivo y, si conectas Notion, en tus propias bases de Notion. La app pide permiso de red para sincronizar con Notion, TMDB y (en la TV) el clima y el fondo de pantalla. Nada más.

## Data safety (ambas fichas)

- Recogida de datos: ninguna enviada a nuestros servidores (no hay servidores). Los datos van del dispositivo a Notion (los datos de la familia) y a TMDB/Watchmode (búsquedas de pósters), y en la TV a las APIs del clima y el fondo.
- Cifrado en tránsito: sí (HTTPS).
- Eliminación: los datos se borran desde Notion o desinstalando la app.
- Permisos: INTERNET (sync y APIs). Ninguno de ubicación, cámara ni almacenamiento.

## Content rating

Cuestionario IARC: ninguna de las preguntas de violencia, lenguaje, compras (sin compras in-app), compartición o ubicación es relevante; todo "ninguno". Resultado: **Everyone / T para todos**.

## Checklist de publicación

- [x] Upload key `keystore/upload.keystore` generada y cableada (build type `play`, `bundlePlay`).
- [x] Icono 512 y feature graphic.
- [x] Screenshots de los dos emuladores.
- [ ] Crear las dos apps en Play Console (account personal, $25).
- [ ] Subir AABs de `bundlePlay` a la pista de closed testing.
- [ ] Rellenar fichas (copy de arriba), privacy policy y data safety.
- [ ] Closed testing: 12 testers, 14 días.
- [ ] Promover a producción.