# GLUKO Médico Web

Panel React para médicos conectado al mismo Firebase de la app móvil GLUKO.

## Funciones

- Login con Firebase Auth.
- Lectura en tiempo real de `users/{uid}`.
- Perfil, registros, medicamentos, detecciones de pie, detecciones de alimentos y preferencias de dieta.
- Gráficas clínicas con Recharts.
- Alertas automáticas por glucosa, presión, pie diabético y medicamentos pendientes.
- Recomendaciones clínicas con Groq mediante proxy local.
- Reporte PDF descargable por paciente.

## Estructura Firebase esperada

```text
users/{uid}
users/{uid}/profile/current
users/{uid}/records/{recordId}
users/{uid}/medications/{medicationId}
users/{uid}/footDetections/{detectionId}
users/{uid}/foodDetections/{detectionId}
users/{uid}/dietPreferences/current
```

## Desarrollo

```bash
npm install
npm run dev
```

El frontend abre en `http://localhost:5173` y el proxy de Groq en `http://localhost:8787`.

## Variables

Copia `.env.example` a `.env` y agrega `GROQ_API_KEY` para recomendaciones con Groq. Si no hay key, el panel genera un resumen local de respaldo.

Para producción, configura reglas de Firestore para que solo usuarios médicos autorizados puedan leer pacientes.
Incluí `firestore.rules.example` como base para usar un custom claim `role: "doctor"`.
