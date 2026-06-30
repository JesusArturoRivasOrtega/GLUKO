import type { ClinicalAlert, HealthRecord, PatientBundle } from "../types";

export function numericValue(value = "") {
  const match = value.match(/-?\d+(?:[.,]\d+)?/);
  return match ? Number(match[0].replace(",", ".")) : Number.NaN;
}

export function secondaryNumericValue(value = "") {
  const matches = Array.from(value.matchAll(/-?\d+(?:[.,]\d+)?/g)).map((item) => Number(item[0].replace(",", ".")));
  return matches[1] ?? Number.NaN;
}

export function sortByAppTimestamp<T extends { timestamp?: string; updatedAt?: string }>(a: T, b: T) {
  return timestampScore(b.timestamp || b.updatedAt) - timestampScore(a.timestamp || a.updatedAt);
}

export function timestampScore(value?: string) {
  if (!value) return 0;
  const monthMap: Record<string, string> = {
    ene: "01",
    feb: "02",
    mar: "03",
    abr: "04",
    may: "05",
    jun: "06",
    jul: "07",
    ago: "08",
    sep: "09",
    oct: "10",
    nov: "11",
    dic: "12"
  };
  const normalized = value
    .toLowerCase()
    .replace(/(\d{1,2})\s+([a-záéíóúñ]{3,})\s+(\d{4})\s+-\s+(\d{1,2}):(\d{2})/, (_all, day, month, year, hour, minute) => {
      const key = String(month).slice(0, 3).normalize("NFD").replace(/\p{Diacritic}/gu, "");
      return `${year}-${monthMap[key] || "01"}-${String(day).padStart(2, "0")}T${String(hour).padStart(2, "0")}:${minute}:00`;
    });
  const score = Date.parse(normalized);
  return Number.isNaN(score) ? 0 : score;
}

export function latestByType(records: HealthRecord[], type: string) {
  return records.find((item) => item.type === type);
}

export function calculateBmi(bundle?: PatientBundle) {
  if (!bundle) return undefined;
  const latestWeight = latestByType(bundle.records, "Peso");
  const weight = numericValue(latestWeight?.value || bundle.profile?.weightKg || "");
  const heightCm = numericValue(bundle.profile?.heightCm || "");
  if (!Number.isFinite(weight) || !Number.isFinite(heightCm) || heightCm <= 0) return undefined;
  const heightM = heightCm / 100;
  return weight / (heightM * heightM);
}

export function bmiLabel(bmi?: number) {
  if (!bmi) return "Pendiente";
  if (bmi < 18.5) return "Bajo peso";
  if (bmi < 25) return "Saludable";
  if (bmi < 30) return "Sobrepeso";
  return "Alto";
}

export function chartSeries(records: HealthRecord[], type: string, limit = 14) {
  return records
    .filter((item) => item.type === type)
    .slice(0, limit)
    .reverse()
    .map((item) => ({
      name: shortDate(item.timestamp),
      valor: numericValue(item.value),
      secundario: secondaryNumericValue(item.value),
      estado: item.status
    }))
    .filter((item) => Number.isFinite(item.valor));
}

export function measurementStats(records: HealthRecord[], type: string) {
  const values = records
    .filter((item) => item.type === type)
    .map((item) => ({ record: item, value: numericValue(item.value) }))
    .filter((item) => Number.isFinite(item.value));
  const numbers = values.map((item) => item.value);
  const latest = values[0];
  const previous = values[1];
  return {
    latestRecord: latest?.record,
    latest: latest?.value,
    previous: previous?.value,
    delta: latest && previous ? latest.value - previous.value : undefined,
    average: numbers.length ? Math.round(numbers.reduce((sum, item) => sum + item, 0) / numbers.length) : undefined,
    min: numbers.length ? Math.min(...numbers) : undefined,
    max: numbers.length ? Math.max(...numbers) : undefined,
    count: numbers.length
  };
}

export function pressureStats(records: HealthRecord[]) {
  const values = records
    .filter((item) => item.type === "Presión")
    .map((item) => ({
      record: item,
      systolic: numericValue(item.value),
      diastolic: secondaryNumericValue(item.value)
    }))
    .filter((item) => Number.isFinite(item.systolic) && Number.isFinite(item.diastolic));
  const latest = values[0];
  const previous = values[1];
  return {
    latestRecord: latest?.record,
    systolic: latest?.systolic,
    diastolic: latest?.diastolic,
    previousSystolic: previous?.systolic,
    previousDiastolic: previous?.diastolic,
    deltaSystolic: latest && previous ? latest.systolic - previous.systolic : undefined,
    deltaDiastolic: latest && previous ? latest.diastolic - previous.diastolic : undefined,
    averageSystolic: values.length ? Math.round(values.reduce((sum, item) => sum + item.systolic, 0) / values.length) : undefined,
    averageDiastolic: values.length ? Math.round(values.reduce((sum, item) => sum + item.diastolic, 0) / values.length) : undefined,
    count: values.length
  };
}

export function glucoseRangeMix(records: HealthRecord[]) {
  const glucose = records
    .filter((item) => item.type === "Glucosa")
    .map((item) => numericValue(item.value))
    .filter(Number.isFinite);
  return [
    { name: "Baja", value: glucose.filter((item) => item < 70).length, color: "#ef4444" },
    { name: "En rango", value: glucose.filter((item) => item >= 70 && item <= 180).length, color: "#22c55e" },
    { name: "Elevada", value: glucose.filter((item) => item > 180 && item <= 250).length, color: "#eab308" },
    { name: "Muy elevada", value: glucose.filter((item) => item > 250).length, color: "#f97316" }
  ];
}

export function recordsByDate(records: HealthRecord[], limit = 6) {
  const groups = new Map<string, HealthRecord[]>();
  records.forEach((record) => {
    const date = record.timestamp.split(" - ")[0] || "Sin fecha";
    groups.set(date, [...(groups.get(date) || []), record]);
  });
  return Array.from(groups.entries())
    .map(([date, items]) => ({
      date,
      registros: items.length,
      glucosa: items.filter((item) => item.type === "Glucosa").length,
      comida: items.filter((item) => item.type === "Comida").length,
      peso: items.filter((item) => item.type === "Peso").length,
      presion: items.filter((item) => item.type === "Presión").length
    }))
    .slice(0, limit)
    .reverse();
}

export function foodCalories(records: HealthRecord[]) {
  return records
    .filter((item) => item.type === "Comida")
    .map((item) => numericValue(item.value))
    .filter(Number.isFinite)
    .reduce((sum, item) => sum + item, 0);
}

export function lastRecordTimestamp(records: HealthRecord[]) {
  return records[0]?.timestamp || "Sin registros";
}

export function formatDelta(delta?: number, unit = "") {
  if (delta === undefined || !Number.isFinite(delta)) return "Sin comparación";
  const rounded = Math.round(delta * 10) / 10;
  if (rounded === 0) return "Sin cambio";
  return `${rounded > 0 ? "+" : ""}${rounded}${unit ? ` ${unit}` : ""}`;
}

export function recordMix(records: HealthRecord[]) {
  const counts = new Map<string, number>();
  records.forEach((item) => counts.set(item.type, (counts.get(item.type) || 0) + 1));
  return Array.from(counts.entries()).map(([name, value]) => ({ name, value }));
}

export function statusMix(records: HealthRecord[]) {
  const counts = new Map<string, number>();
  records.forEach((item) => counts.set(item.status || "Sin estado", (counts.get(item.status || "Sin estado") || 0) + 1));
  return Array.from(counts.entries()).slice(0, 6).map(([name, value]) => ({ name, value }));
}

export function todayRecords(records: HealthRecord[]) {
  const today = new Intl.DateTimeFormat("es-MX", { day: "2-digit", month: "short", year: "numeric" }).format(new Date()).replace(".", "");
  return records.filter((item) => item.timestamp.toLowerCase().startsWith(today.toLowerCase()));
}

export function clinicalAlerts(bundle?: PatientBundle): ClinicalAlert[] {
  if (!bundle) return [];
  const alerts: ClinicalAlert[] = [];
  const glucose = latestByType(bundle.records, "Glucosa");
  const glucoseValue = numericValue(glucose?.value || "");
  if (Number.isFinite(glucoseValue)) {
    if (glucoseValue >= 300) alerts.push({ level: "critical", title: "Glucosa crítica", detail: `${glucose?.value} registrado ${glucose?.timestamp}` });
    else if (glucoseValue > 250) alerts.push({ level: "high", title: "Glucosa muy elevada", detail: `${glucose?.value} con estado ${glucose?.status}` });
    else if (glucoseValue < 70) alerts.push({ level: "high", title: "Hipoglucemia", detail: `${glucose?.value}; revisar síntomas y tratamiento indicado.` });
  }

  const pressure = latestByType(bundle.records, "Presión");
  const systolic = numericValue(pressure?.value || "");
  const diastolic = secondaryNumericValue(pressure?.value || "");
  if (systolic >= 180 || diastolic >= 120) {
    alerts.push({ level: "critical", title: "Presión en rango de crisis", detail: `${pressure?.value} registrado ${pressure?.timestamp}` });
  } else if (pressure?.status?.match(/alta|elevada/i)) {
    alerts.push({ level: "watch", title: "Presión elevada", detail: `${pressure.value}; seguimiento recomendado.` });
  }

  const foot = bundle.footDetections[0];
  if (foot?.riskLevel?.match(/critical/i)) {
    alerts.push({ level: "critical", title: "Pie diabético prioritario", detail: foot.summary || foot.displayName });
  } else if (foot?.riskLevel?.match(/high/i)) {
    alerts.push({ level: "high", title: "Revisión de pie recomendada", detail: foot.summary || foot.displayName });
  }

  const pendingMeds = bundle.medications.filter((item) => !item.taken);
  if (pendingMeds.length > 0) {
    alerts.push({ level: "watch", title: "Medicamentos pendientes", detail: `${pendingMeds.length} registro(s) sin marcar como tomado.` });
  }

  if (alerts.length === 0) {
    alerts.push({ level: "stable", title: "Sin alertas críticas", detail: "Los datos recientes no muestran señales críticas automáticas." });
  }
  return alerts;
}

export function shortDate(value = "") {
  return value.replace(/\s?-\s?/, "\n").slice(0, 13);
}

export function patientName(bundle?: PatientBundle) {
  return bundle?.profile?.name?.trim() || bundle?.patient.email || "Paciente";
}

export function buildClinicalPayload(bundle: PatientBundle) {
  return {
    patient: {
      id: bundle.patient.id,
      email: bundle.patient.email,
      profile: bundle.profile || null,
      bmi: calculateBmi(bundle),
      bmiLabel: bmiLabel(calculateBmi(bundle))
    },
    records: bundle.records.slice(0, 40),
    medications: bundle.medications.slice(0, 20),
    footDetections: bundle.footDetections.slice(0, 10),
    foodDetections: bundle.foodDetections.slice(0, 10),
    dietPreferences: bundle.dietPreferences || null,
    automaticAlerts: clinicalAlerts(bundle),
    generatedAt: new Date().toISOString()
  };
}
