# GLUKO

GLUKO es una plataforma de apoyo para pacientes con diabetes. Incluye una app Android para registrar datos clinicos cotidianos y un panel web para que personal medico revise pacientes, tendencias y reportes.

## Componentes

- `app/`: aplicacion Android en Kotlin y Jetpack Compose.
- `gluko-medico-web/`: panel medico en React, Vite y TypeScript.
- Modelos TensorFlow Lite para clasificacion local de alimentos y revision visual orientativa de pie diabetico.
- Firebase Auth y Firestore para sincronizacion entre app y panel.
- Integracion opcional con Groq para asistente, recomendaciones alimentarias y resumen clinico.

## Configuracion Android

1. Copia `app/google-services.example.json` como `app/google-services.json`.
2. Completa el archivo con tu configuracion real de Firebase.
3. Configura Groq en `local.properties` o variables de entorno:

```properties
groq.api.key=TU_GROQ_API_KEY
# opcional: varias keys separadas por coma
groq.api.keys=TU_GROQ_API_KEY_1,TU_GROQ_API_KEY_2
```

`local.properties` y `app/google-services.json` no deben subirse al repositorio.

## Configuracion Web

```bash
cd gluko-medico-web
npm install
copy .env.example .env
npm run dev
```

Completa `.env` con las variables de Firebase y `GROQ_API_KEY` si quieres usar el proxy de Groq. Sin key de Groq, el panel conserva un resumen local de respaldo.

## Verificacion

```bash
./gradlew.bat :app:assembleDebug
./gradlew.bat :app:testDebugUnitTest

cd gluko-medico-web
npm run lint
npm run build
npm audit --omit=dev
```

## Seguridad

- No se versionan `.env`, `local.properties`, `google-services.json`, builds, logs ni dependencias instaladas.
- La app desactiva backups automaticos de datos locales porque contiene informacion de salud.
- Las reglas de Firestore de ejemplo estan en `gluko-medico-web/firestore.rules.example`.
