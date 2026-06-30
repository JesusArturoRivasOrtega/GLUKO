import jsPDF from "jspdf";
import autoTable from "jspdf-autotable";
import type { PatientBundle } from "../types";
import { bmiLabel, buildClinicalPayload, calculateBmi, latestByType, patientName } from "./metrics";

export function downloadPatientPdf(bundle: PatientBundle, recommendation = "") {
  const doc = new jsPDF({ unit: "pt", format: "letter" });
  const payload = buildClinicalPayload(bundle);
  const name = patientName(bundle);
  const bmi = calculateBmi(bundle);
  const latestGlucose = latestByType(bundle.records, "Glucosa");
  const latestPressure = latestByType(bundle.records, "Presión");
  const latestWeight = latestByType(bundle.records, "Peso");
  const now = new Intl.DateTimeFormat("es-MX", { dateStyle: "medium", timeStyle: "short" }).format(new Date());

  doc.setFillColor(24, 170, 167);
  doc.roundedRect(40, 36, 532, 86, 16, 16, "F");
  doc.setTextColor(255, 255, 255);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(23);
  doc.text("GLUKO Médico", 64, 72);
  doc.setFont("helvetica", "normal");
  doc.setFontSize(11);
  doc.text(`Reporte clínico de seguimiento · ${now}`, 64, 94);
  doc.text(name, 410, 72, { align: "left" });
  doc.text(bundle.patient.email, 410, 92, { align: "left" });

  doc.setTextColor(20, 28, 38);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(15);
  doc.text("Resumen", 40, 154);

  autoTable(doc, {
    startY: 168,
    theme: "grid",
    styles: { fontSize: 9, cellPadding: 8, lineColor: [224, 231, 235] },
    headStyles: { fillColor: [24, 170, 167], textColor: 255 },
    head: [["Dato", "Valor", "Estado"]],
    body: [
      ["Glucosa", latestGlucose?.value || "Sin registro", latestGlucose?.status || "N/D"],
      ["Presión", latestPressure?.value || "Sin registro", latestPressure?.status || "N/D"],
      ["Peso", latestWeight?.value || bundle.profile?.weightKg || "Sin registro", latestWeight?.status || "N/D"],
      ["IMC", bmi ? bmi.toFixed(1) : "N/D", bmiLabel(bmi)],
      ["Registros totales", String(bundle.records.length), `${payload.automaticAlerts.length} alerta(s)`]
    ]
  });

  autoTable(doc, {
    startY: (doc as unknown as { lastAutoTable: { finalY: number } }).lastAutoTable.finalY + 24,
    theme: "striped",
    styles: { fontSize: 8.5, cellPadding: 6 },
    headStyles: { fillColor: [6, 95, 95], textColor: 255 },
    head: [["Fecha", "Tipo", "Valor", "Detalle", "Estado"]],
    body: bundle.records.slice(0, 18).map((item) => [item.timestamp, item.type, item.value, item.detail, item.status])
  });

  const finalY = (doc as unknown as { lastAutoTable: { finalY: number } }).lastAutoTable.finalY + 28;
  doc.setFont("helvetica", "bold");
  doc.setFontSize(13);
  doc.text("Alertas automáticas", 40, finalY);
  doc.setFont("helvetica", "normal");
  doc.setFontSize(9);
  payload.automaticAlerts.slice(0, 6).forEach((alert, index) => {
    doc.text(`• ${alert.title}: ${alert.detail}`, 52, finalY + 18 + index * 14, { maxWidth: 500 });
  });

  if (recommendation.trim()) {
    const recY = finalY + 120;
    if (recY > 690) doc.addPage();
    const y = recY > 690 ? 48 : recY;
    doc.setFont("helvetica", "bold");
    doc.setFontSize(13);
    doc.text("Recomendación con IA", 40, y);
    doc.setFont("helvetica", "normal");
    doc.setFontSize(9);
    doc.text(doc.splitTextToSize(recommendation, 510), 40, y + 20);
  }

  doc.save(`GLUKO_${name.replace(/\s+/g, "_")}_${new Date().toISOString().slice(0, 10)}.pdf`);
}
