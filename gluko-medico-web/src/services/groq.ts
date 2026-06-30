import type { PatientBundle } from "../types";
import { buildClinicalPayload } from "../utils/metrics";

export async function requestClinicalRecommendation(bundle: PatientBundle) {
  const response = await fetch("/api/groq/clinical-summary", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(buildClinicalPayload(bundle))
  });

  if (!response.ok) {
    const text = await response.text();
    throw new Error(text || "No se pudo generar la recomendación clínica.");
  }

  return response.json() as Promise<{ source: "groq" | "local"; content: string; error?: string }>;
}
