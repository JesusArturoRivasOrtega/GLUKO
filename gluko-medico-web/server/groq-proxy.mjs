import "dotenv/config";
import express from "express";
import cors from "cors";

const app = express();
const port = Number(process.env.PORT || 8787);
const endpoint = "https://api.groq.com/openai/v1/chat/completions";
const model = process.env.GROQ_MODEL || "llama-3.3-70b-versatile";

app.use(cors());
app.use(express.json({ limit: "1mb" }));

app.get("/api/health", (_req, res) => {
  res.json({ ok: true, service: "gluko-medico-groq" });
});

app.post("/api/groq/clinical-summary", async (req, res) => {
  const payload = req.body || {};
  const apiKey = process.env.GROQ_API_KEY;

  if (!apiKey) {
    return res.json({
      source: "local",
      content: buildLocalClinicalSummary(payload)
    });
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${apiKey}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model,
        temperature: 0.22,
        max_completion_tokens: 1200,
        messages: [
          {
            role: "system",
            content:
              "Eres un asistente clínico de GLUKO para médicos que cuidan pacientes con diabetes. Analiza datos registrados por el paciente, detecta riesgos, resume tendencias y sugiere acciones de seguimiento. No diagnostiques; prioriza seguridad, señales de alarma y recomendaciones verificables. Responde en español, con secciones breves."
          },
          {
            role: "user",
            content:
              "Genera un resumen médico accionable con estos datos de GLUKO. Incluye: 1) estado actual, 2) riesgos, 3) recomendaciones para el médico, 4) preguntas para la próxima consulta, 5) señales de alarma.\n\n" +
              JSON.stringify(payload, null, 2)
          }
        ]
      })
    });

    const text = await response.text();
    if (!response.ok) {
      return res.status(response.status).json({
        source: "groq",
        error: `Groq respondió ${response.status}`,
        content: buildLocalClinicalSummary(payload),
        detail: text
      });
    }

    const json = JSON.parse(text);
    res.json({
      source: "groq",
      content: json.choices?.[0]?.message?.content || buildLocalClinicalSummary(payload)
    });
  } catch (error) {
    res.status(500).json({
      source: "local",
      error: error instanceof Error ? error.message : "Error desconocido",
      content: buildLocalClinicalSummary(payload)
    });
  }
});

function buildLocalClinicalSummary(payload) {
  const records = Array.isArray(payload.records) ? payload.records : [];
  const latestGlucose = records.find((item) => item.type === "Glucosa");
  const latestPressure = records.find((item) => item.type === "Presión");
  const foot = Array.isArray(payload.footDetections) ? payload.footDetections[0] : null;
  const pendingMeds = Array.isArray(payload.medications)
    ? payload.medications.filter((item) => !item.taken).length
    : 0;

  const risks = [];
  const glucoseValue = numericValue(latestGlucose?.value);
  if (glucoseValue >= 250) risks.push(`glucosa elevada reciente (${latestGlucose.value})`);
  if (latestPressure?.status?.match(/alta|crisis/i)) risks.push(`presión con estado ${latestPressure.status}`);
  if (foot?.riskLevel?.match(/high|critical/i)) risks.push(`detección de pie con riesgo ${foot.displayName || foot.riskLevel}`);
  if (pendingMeds > 0) risks.push(`${pendingMeds} medicamento(s) pendiente(s)`);

  return [
    "Resumen clínico GLUKO",
    "",
    `Estado actual: ${latestGlucose ? `glucosa ${latestGlucose.value}` : "sin glucosa reciente"}; ${latestPressure ? `presión ${latestPressure.value}` : "sin presión reciente"}.`,
    `Riesgos detectados: ${risks.length ? risks.join("; ") : "sin alertas críticas con los datos disponibles"}.`,
    "Recomendaciones: revisar adherencia, confirmar técnica de medición, correlacionar comidas con glucosa y valorar exploración de pies si hay lesión o cambios de color.",
    "Próxima consulta: preguntar por hipoglucemias, horarios de comida, actividad física, hidratación, dolor o pérdida de sensibilidad en pies.",
    "Señales de alarma: fiebre, secreción o mal olor en herida, dolor intenso, glucosa mayor a 300 mg/dL, presión igual o mayor a 180/120, confusión o dolor torácico."
  ].join("\n");
}

function numericValue(value = "") {
  const match = String(value).match(/-?\d+(?:[.,]\d+)?/);
  return match ? Number(match[0].replace(",", ".")) : Number.NaN;
}

app.listen(port, () => {
  console.log(`GLUKO médico API escuchando en http://localhost:${port}`);
});
