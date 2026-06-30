import { useEffect, useMemo, useState } from "react";
import { onAuthStateChanged, signInWithEmailAndPassword, signOut, type User } from "firebase/auth";
import { motion } from "framer-motion";
import {
  Activity,
  AlertTriangle,
  Bot,
  BookOpen,
  CalendarClock,
  CheckCircle2,
  ClipboardList,
  Download,
  Droplets,
  FileText,
  Gauge,
  HeartPulse,
  LogOut,
  Mail,
  Pill,
  RefreshCw,
  Ruler,
  Search,
  ShieldCheck,
  Stethoscope,
  Syringe,
  TrendingDown,
  TrendingUp,
  Utensils,
  Weight
} from "lucide-react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from "recharts";
import { auth } from "./firebase";
import { usePatientBundle, usePatients } from "./hooks/useDoctorData";
import { requestClinicalRecommendation } from "./services/groq";
import type { ClinicalAlert, HealthRecord, Patient, PatientBundle } from "./types";
import { downloadPatientPdf } from "./utils/report";
import {
  bmiLabel,
  calculateBmi,
  chartSeries,
  clinicalAlerts,
  foodCalories,
  formatDelta,
  glucoseRangeMix,
  lastRecordTimestamp,
  latestByType,
  measurementStats,
  numericValue,
  patientName,
  pressureStats,
  recordMix,
  recordsByDate,
  statusMix,
  todayRecords
} from "./utils/metrics";
import { Logo } from "./components/Logo";

const palette = ["#18aaa7", "#2563eb", "#f97316", "#22c55e", "#eab308", "#ef4444", "#7c3aed"];

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [checking, setChecking] = useState(true);

  useEffect(() => {
    return onAuthStateChanged(auth, (next) => {
      setUser(next);
      setChecking(false);
    });
  }, []);

  if (checking) return <SplashLoader />;
  if (!user) return <AuthPanel />;
  return <DoctorDashboard user={user} />;
}

function SplashLoader() {
  return (
    <main className="splash-screen">
      <div className="splash-pulse">
        <Logo size={82} dark />
      </div>
      <h1>GLUKO Médico</h1>
      <p>Sincronizando panel clínico</p>
    </main>
  );
}

function AuthPanel() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError("");
    try {
      await signInWithEmailAndPassword(auth, email.trim(), password);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "No se pudo iniciar sesión.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <div className="brand-lockup">
          <Logo size={74} dark />
          <div>
            <span className="eyebrow">Panel médico</span>
            <h1>GLUKO</h1>
          </div>
        </div>
        <p className="auth-copy">Seguimiento clínico en tiempo real para pacientes con diabetes.</p>
        <form onSubmit={submit} className="auth-form">
          <label>
            Correo
            <div className="input-shell">
              <Mail size={18} />
              <input value={email} onChange={(event) => setEmail(event.target.value)} type="email" autoComplete="email" />
            </div>
          </label>
          <label>
            Contraseña
            <div className="input-shell">
              <ShieldCheck size={18} />
              <input value={password} onChange={(event) => setPassword(event.target.value)} type="password" autoComplete="current-password" />
            </div>
          </label>
          {error && <div className="error-banner">{error}</div>}
          <button className="primary-button" disabled={loading || !email || !password}>
            {loading ? "Conectando..." : "Entrar al panel"}
          </button>
        </form>
      </section>
    </main>
  );
}

function DoctorDashboard({ user }: { user: User }) {
  const { patients, loading, error } = usePatients(true);
  const [selectedId, setSelectedId] = useState("");
  const [query, setQuery] = useState("");
  const [recommendation, setRecommendation] = useState("");
  const [recommendationSource, setRecommendationSource] = useState<"groq" | "local" | "">("");
  const [isAnalyzing, setIsAnalyzing] = useState(false);
  const [aiError, setAiError] = useState("");

  useEffect(() => {
    if (!selectedId && patients.length > 0) setSelectedId(patients[0].id);
  }, [patients, selectedId]);

  useEffect(() => {
    setRecommendation("");
    setRecommendationSource("");
    setAiError("");
  }, [selectedId]);

  const filteredPatients = useMemo(
    () => patients.filter((patient) => patient.email.toLowerCase().includes(query.toLowerCase()) || patient.id.toLowerCase().includes(query.toLowerCase())),
    [patients, query]
  );
  const selectedPatient = patients.find((patient) => patient.id === selectedId);
  const { bundle, error: bundleError } = usePatientBundle(selectedPatient);

  async function runClinicalAi() {
    if (!bundle) return;
    setIsAnalyzing(true);
    setAiError("");
    try {
      const result = await requestClinicalRecommendation(bundle);
      setRecommendation(result.content);
      setRecommendationSource(result.source);
    } catch (reason) {
      setAiError(reason instanceof Error ? reason.message : "No se pudo generar la recomendación.");
    } finally {
      setIsAnalyzing(false);
    }
  }

  return (
    <main className="dashboard-shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <Logo size={44} dark />
          <div>
            <strong>GLUKO Médico</strong>
            <span>Monitoreo clínico</span>
          </div>
        </div>
        <div className="search-box">
          <Search size={17} />
          <input placeholder="Buscar paciente" value={query} onChange={(event) => setQuery(event.target.value)} />
        </div>
        <div className="patient-list">
          {loading && <p className="muted">Cargando pacientes...</p>}
          {error && <p className="error-text">{error}</p>}
          {filteredPatients.map((patient) => (
            <PatientButton key={patient.id} patient={patient} selected={patient.id === selectedId} onClick={() => setSelectedId(patient.id)} />
          ))}
          {!loading && filteredPatients.length === 0 && <p className="muted">Sin pacientes visibles.</p>}
        </div>
        <button className="ghost-button" onClick={() => signOut(auth)}>
          <LogOut size={17} />
          Salir
        </button>
      </aside>

      <section className="content">
        <header className="topbar">
          <div>
            <span className="live-chip">
              <span />
              En tiempo real
            </span>
            <h1>{bundle ? patientName(bundle) : "Selecciona un paciente"}</h1>
            <p>{bundle?.patient.email || user.email}</p>
          </div>
          <div className="topbar-actions">
            {bundle && (
              <>
                <button className="secondary-button" onClick={runClinicalAi} disabled={isAnalyzing}>
                  {isAnalyzing ? <RefreshCw className="spin" size={18} /> : <Bot size={18} />}
                  {isAnalyzing ? "Analizando" : "Recomendación IA"}
                </button>
                <button className="primary-button compact" onClick={() => downloadPatientPdf(bundle, recommendation)}>
                  <Download size={18} />
                  PDF
                </button>
              </>
            )}
          </div>
        </header>

        {bundleError && <div className="error-banner">{bundleError}</div>}
        {aiError && <div className="error-banner">{aiError}</div>}
        {!bundle ? (
          <EmptyState />
        ) : (
          <PatientWorkspace bundle={bundle} recommendation={recommendation} recommendationSource={recommendationSource} />
        )}
      </section>
    </main>
  );
}

function PatientButton({ patient, selected, onClick }: { patient: Patient; selected: boolean; onClick: () => void }) {
  return (
    <button className={`patient-button ${selected ? "selected" : ""}`} onClick={onClick}>
      <div className="patient-avatar">{patient.email.slice(0, 1).toUpperCase()}</div>
      <div>
        <strong>{patient.email}</strong>
        <span>{patient.id.slice(0, 12)}</span>
      </div>
    </button>
  );
}

function PatientWorkspace({
  bundle,
  recommendation,
  recommendationSource
}: {
  bundle: PatientBundle;
  recommendation: string;
  recommendationSource: string;
}) {
  const records = bundle.records;
  const latestGlucose = latestByType(records, "Glucosa");
  const latestPressure = latestByType(records, "Presión");
  const latestWeight = latestByType(records, "Peso");
  const bmi = calculateBmi(bundle);
  const alerts = clinicalAlerts(bundle);
  const today = todayRecords(records);
  const glucoseStats = measurementStats(records, "Glucosa");
  const weightStats = measurementStats(records, "Peso");
  const pressure = pressureStats(records);
  const totalFoodCalories = foodCalories(records);

  return (
    <div className="workspace">
      <motion.section className="hero-panel" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}>
        <div>
          <span className="eyebrow">Vista clínica integral</span>
          <h2>{bundle.profile?.diabetesType || "Diabetes no especificada"}</h2>
          <p>
            {bundle.profile?.age ? `${bundle.profile.age} años` : "Edad pendiente"} · {bundle.profile?.sex || "Sexo pendiente"} · {today.length} registros de hoy
          </p>
        </div>
        <RiskSummary alerts={alerts} />
      </motion.section>

      {recommendation && <AiRecommendation source={recommendationSource} content={recommendation} />}

      <section className="clinical-summary-grid">
        <PatientProfileCard bundle={bundle} bmi={bmi} />
        <TodaySnapshot records={today} lastTimestamp={lastRecordTimestamp(records)} totalFoodCalories={totalFoodCalories} />
      </section>

      <section className="stat-grid">
        <StatCard
          icon={<Activity />}
          label="Glucosa reciente"
          value={latestGlucose?.value || "N/D"}
          status={latestGlucose?.status || "Sin registro"}
          tone="teal"
          details={[
            ["Promedio", glucoseStats.average ? `${glucoseStats.average} mg/dL` : "N/D"],
            ["Rango", glucoseStats.min !== undefined && glucoseStats.max !== undefined ? `${glucoseStats.min}-${glucoseStats.max}` : "N/D"],
            ["Cambio", formatDelta(glucoseStats.delta, "mg/dL")]
          ]}
        />
        <StatCard
          icon={<HeartPulse />}
          label="Presión"
          value={latestPressure?.value || "N/D"}
          status={latestPressure?.status || "Sin registro"}
          tone="red"
          details={[
            ["Promedio", pressure.averageSystolic ? `${pressure.averageSystolic}/${pressure.averageDiastolic}` : "N/D"],
            ["Sistólica", formatDelta(pressure.deltaSystolic, "mmHg")],
            ["Diastólica", formatDelta(pressure.deltaDiastolic, "mmHg")]
          ]}
        />
        <StatCard
          icon={<Weight />}
          label="Peso / IMC"
          value={latestWeight?.value || bundle.profile?.weightKg || "N/D"}
          status={bmi ? `${bmi.toFixed(1)} · ${bmiLabel(bmi)}` : "IMC pendiente"}
          tone="blue"
          details={[
            ["Promedio", weightStats.average ? `${weightStats.average} kg` : "N/D"],
            ["Rango", weightStats.min !== undefined && weightStats.max !== undefined ? `${weightStats.min}-${weightStats.max} kg` : "N/D"],
            ["Cambio", formatDelta(weightStats.delta, "kg")]
          ]}
        />
        <StatCard
          icon={<Stethoscope />}
          label="Pie diabético"
          value={bundle.footDetections[0]?.displayName || "Sin revisión"}
          status={bundle.footDetections[0]?.summary || "Pendiente"}
          tone="orange"
          details={[
            ["Riesgo", bundle.footDetections[0]?.riskLevel || "N/D"],
            ["Confianza", bundle.footDetections[0] ? `${Math.round(bundle.footDetections[0].confidence * 100)}%` : "N/D"],
            ["Revisiones", String(bundle.footDetections.length)]
          ]}
        />
      </section>

      <section className="insight-strip">
        <TrendMetric label="Glucosa" value={glucoseStats.average ? `${glucoseStats.average}` : "N/D"} unit="mg/dL prom." delta={glucoseStats.delta} />
        <TrendMetric label="Presión" value={pressure.averageSystolic ? `${pressure.averageSystolic}/${pressure.averageDiastolic}` : "N/D"} unit="mmHg prom." delta={pressure.deltaSystolic} />
        <TrendMetric label="Peso" value={weightStats.latest ? `${weightStats.latest}` : "N/D"} unit="kg último" delta={weightStats.delta} />
        <TrendMetric label="Actividad" value={`${records.length}`} unit="registros totales" delta={today.length} activity />
      </section>

      <section className="dashboard-grid">
        <ChartCard title="Glucosa" subtitle="Últimos registros mg/dL">
          <ResponsiveContainer width="100%" height={250}>
            <LineChart data={chartSeries(records, "Glucosa")}>
              <CartesianGrid strokeDasharray="4 4" stroke="#e6eef2" />
              <XAxis dataKey="name" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip />
              <ReferenceLine y={70} stroke="#ef4444" strokeDasharray="4 4" />
              <ReferenceLine y={180} stroke="#eab308" strokeDasharray="4 4" />
              <Line type="monotone" dataKey="valor" stroke="#18aaa7" strokeWidth={3} dot={{ r: 3 }} />
            </LineChart>
          </ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Presión arterial" subtitle="Sistólica y diastólica">
          <ResponsiveContainer width="100%" height={250}>
            <LineChart data={chartSeries(records, "Presión")}>
              <CartesianGrid strokeDasharray="4 4" stroke="#e6eef2" />
              <XAxis dataKey="name" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip />
              <Legend />
              <ReferenceLine y={140} stroke="#f97316" strokeDasharray="4 4" />
              <ReferenceLine y={90} stroke="#eab308" strokeDasharray="4 4" />
              <Line type="monotone" dataKey="valor" name="Sistólica" stroke="#ef4444" strokeWidth={3} dot={{ r: 3 }} />
              <Line type="monotone" dataKey="secundario" name="Diastólica" stroke="#f97316" strokeWidth={3} dot={{ r: 3 }} />
            </LineChart>
          </ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Peso" subtitle="Tendencia corporal">
          <ResponsiveContainer width="100%" height={250}>
            <AreaChart data={chartSeries(records, "Peso")}>
              <CartesianGrid strokeDasharray="4 4" stroke="#e6eef2" />
              <XAxis dataKey="name" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip />
              <Area type="monotone" dataKey="valor" stroke="#2563eb" strokeWidth={3} fill="#dbeafe" />
            </AreaChart>
          </ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Rangos de glucosa" subtitle="Clasificación de valores">
          <ResponsiveContainer width="100%" height={250}>
            <BarChart data={glucoseRangeMix(records)}>
              <CartesianGrid strokeDasharray="4 4" stroke="#e6eef2" />
              <XAxis dataKey="name" tick={{ fontSize: 11 }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
              <Tooltip />
              <Bar dataKey="value" radius={[8, 8, 0, 0]}>
                {glucoseRangeMix(records).map((item) => <Cell key={item.name} fill={item.color} />)}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Actividad por módulo" subtitle="Registros sincronizados">
          <ResponsiveContainer width="100%" height={250}>
            <BarChart data={recordMix(records)}>
              <CartesianGrid strokeDasharray="4 4" stroke="#e6eef2" />
              <XAxis dataKey="name" tick={{ fontSize: 11 }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
              <Tooltip />
              <Bar dataKey="value" radius={[8, 8, 0, 0]}>
                {recordMix(records).map((_item, index) => <Cell key={index} fill={palette[index % palette.length]} />)}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Estados" subtitle="Distribución de seguimiento">
          <ResponsiveContainer width="100%" height={250}>
            <PieChart>
              <Pie data={statusMix(records)} dataKey="value" nameKey="name" innerRadius={58} outerRadius={86} paddingAngle={3}>
                {statusMix(records).map((_item, index) => <Cell key={index} fill={palette[index % palette.length]} />)}
              </Pie>
              <Tooltip />
            </PieChart>
          </ResponsiveContainer>
        </ChartCard>
        <ChartCard title="Actividad por fecha" subtitle="Volumen de capturas recientes">
          <ResponsiveContainer width="100%" height={250}>
            <BarChart data={recordsByDate(records)}>
              <CartesianGrid strokeDasharray="4 4" stroke="#e6eef2" />
              <XAxis dataKey="date" tick={{ fontSize: 11 }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
              <Tooltip />
              <Legend />
              <Bar dataKey="glucosa" stackId="a" name="Glucosa" fill="#18aaa7" />
              <Bar dataKey="presion" stackId="a" name="Presión" fill="#ef4444" />
              <Bar dataKey="peso" stackId="a" name="Peso" fill="#2563eb" />
              <Bar dataKey="comida" stackId="a" name="Comida" fill="#f97316" radius={[8, 8, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </ChartCard>
      </section>

      <section className="lower-grid">
        <Timeline records={records} />
        <ClinicalPanel bundle={bundle} alerts={alerts} />
      </section>

      <section className="lower-grid">
        <FoodPanel bundle={bundle} />
        <FootAndMedicationPanel bundle={bundle} />
      </section>
    </div>
  );
}

function PatientProfileCard({ bundle, bmi }: { bundle: PatientBundle; bmi?: number }) {
  const profile = bundle.profile;
  return (
    <article className="panel-card profile-card">
      <div className="section-heading">
        <div>
          <h3>Ficha clínica</h3>
          <p>Datos declarados por el paciente</p>
        </div>
        <FileText size={22} />
      </div>
      <div className="profile-grid">
        <MiniInsight icon={<BookOpen />} label="Diabetes" value={profile?.diabetesType || "N/D"} />
        <MiniInsight icon={<CalendarClock />} label="Años con diabetes" value={profile?.yearsWithDiabetes || "N/D"} />
        <MiniInsight icon={<Syringe />} label="Insulina" value={profile?.usesInsulin ? "Sí" : "No"} />
        <MiniInsight icon={<Ruler />} label="Estatura" value={profile?.heightCm ? `${profile.heightCm} cm` : "N/D"} />
        <MiniInsight icon={<Weight />} label="Peso perfil" value={profile?.weightKg ? `${profile.weightKg} kg` : "N/D"} />
        <MiniInsight icon={<Gauge />} label="IMC" value={bmi ? `${bmi.toFixed(1)} · ${bmiLabel(bmi)}` : "N/D"} />
      </div>
      <div className="risk-tags">
        <span className={profile?.hadWounds ? "risk-on" : ""}>Heridas previas</span>
        <span className={profile?.lossOfSensitivity ? "risk-on" : ""}>Sensibilidad baja</span>
        <span className={profile?.burningPain ? "risk-on" : ""}>Ardor/dolor</span>
        <span className={profile?.circulationProblems ? "risk-on" : ""}>Circulación</span>
      </div>
    </article>
  );
}

function TodaySnapshot({ records, lastTimestamp, totalFoodCalories }: { records: HealthRecord[]; lastTimestamp: string; totalFoodCalories: number }) {
  return (
    <article className="panel-card today-card">
      <div className="section-heading">
        <div>
          <h3>Captura del día</h3>
          <p>Última sincronización: {lastTimestamp}</p>
        </div>
        <CheckCircle2 size={22} />
      </div>
      <div className="today-metrics">
        <strong>{records.length}</strong>
        <span>registros hoy</span>
      </div>
      <div className="today-pills">
        <span>Glucosa {records.filter((item) => item.type === "Glucosa").length}</span>
        <span>Presión {records.filter((item) => item.type === "Presión").length}</span>
        <span>Peso {records.filter((item) => item.type === "Peso").length}</span>
        <span>{Math.round(totalFoodCalories)} kcal alimentos</span>
      </div>
    </article>
  );
}

function StatCard({
  icon,
  label,
  value,
  status,
  tone,
  details
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
  status: string;
  tone: string;
  details?: [string, string][];
}) {
  return (
    <article className={`stat-card ${tone}`}>
      <div className="stat-card-top">
        <div className="stat-icon">{icon}</div>
        <span>{label}</span>
      </div>
      <strong>{value}</strong>
      <p>{status}</p>
      {details && (
        <div className="stat-detail-grid">
          {details.map(([detailLabel, detailValue]) => (
            <div key={detailLabel}>
              <span>{detailLabel}</span>
              <b>{detailValue}</b>
            </div>
          ))}
        </div>
      )}
    </article>
  );
}

function TrendMetric({ label, value, unit, delta, activity = false }: { label: string; value: string; unit: string; delta?: number; activity?: boolean }) {
  const hasDelta = delta !== undefined && Number.isFinite(delta);
  const isPositive = (delta || 0) > 0;
  const Icon = activity ? CheckCircle2 : isPositive ? TrendingUp : TrendingDown;
  return (
    <article className="trend-metric">
      <div>
        <span>{label}</span>
        <strong>{value}</strong>
        <small>{unit}</small>
      </div>
      <div className={`trend-chip ${activity ? "activity" : isPositive ? "up" : "down"}`}>
        <Icon size={16} />
        {activity ? `${delta || 0} hoy` : hasDelta ? formatDelta(delta) : "N/D"}
      </div>
    </article>
  );
}

function ChartCard({ title, subtitle, children }: { title: string; subtitle: string; children: React.ReactNode }) {
  return (
    <article className="chart-card">
      <div className="section-heading">
        <div>
          <h3>{title}</h3>
          <p>{subtitle}</p>
        </div>
      </div>
      {children}
    </article>
  );
}

function RiskSummary({ alerts }: { alerts: ClinicalAlert[] }) {
  const severe = alerts.find((item) => item.level === "critical" || item.level === "high");
  return (
    <div className={`risk-summary ${severe ? "attention" : "stable"}`}>
      {severe ? <AlertTriangle size={24} /> : <ShieldCheck size={24} />}
      <div>
        <strong>{severe ? severe.title : "Seguimiento estable"}</strong>
        <span>{severe ? severe.detail : "Sin alertas críticas automáticas"}</span>
      </div>
    </div>
  );
}

function Timeline({ records }: { records: PatientBundle["records"] }) {
  return (
    <article className="panel-card timeline-card">
      <div className="section-heading">
        <div>
          <h3>Línea de tiempo</h3>
          <p>Últimos registros del paciente</p>
        </div>
        <ClipboardList size={22} />
      </div>
      <div className="timeline">
        {records.slice(0, 14).map((record) => (
          <div className="timeline-row rich" key={record.id || `${record.type}-${record.timestamp}-${record.value}`}>
            <div className={`timeline-dot ${record.type.toLowerCase()}`} />
            <div className="timeline-content">
              <div className="timeline-main">
                <div>
                  <strong>{record.title || record.type}</strong>
                  <p>{record.detail || "Sin detalle"}</p>
                </div>
                <div className="timeline-value">
                  <b>{record.value}</b>
                  <span>{record.status}</span>
                </div>
              </div>
              <small>{record.timestamp}</small>
            </div>
          </div>
        ))}
        {records.length === 0 && <p className="muted">Aún no hay registros.</p>}
      </div>
    </article>
  );
}

function ClinicalPanel({ bundle, alerts }: { bundle: PatientBundle; alerts: ClinicalAlert[] }) {
  const glucoseAverage = average(bundle.records.filter((item) => item.type === "Glucosa").map((item) => numericValue(item.value)));
  return (
    <article className="panel-card">
      <div className="section-heading">
        <div>
          <h3>Centro clínico</h3>
          <p>Alertas, dieta y adherencia</p>
        </div>
        <CalendarClock size={22} />
      </div>
      <div className="alert-stack">
        {alerts.map((alert) => (
          <div key={`${alert.title}-${alert.detail}`} className={`alert-card ${alert.level}`}>
            <strong>{alert.title}</strong>
            <span>{alert.detail}</span>
          </div>
        ))}
      </div>
      <div className="mini-grid">
        <MiniInsight icon={<Pill />} label="Medicamentos" value={`${bundle.medications.filter((item) => item.taken).length}/${bundle.medications.length}`} />
        <MiniInsight icon={<Utensils />} label="Alimentos" value={`${bundle.foodDetections.length}`} />
        <MiniInsight icon={<Activity />} label="Prom. glucosa" value={glucoseAverage ? `${glucoseAverage} mg/dL` : "N/D"} />
      </div>
      <div className="diet-note">
        <strong>Objetivo de dieta</strong>
        <p>{bundle.dietPreferences?.notes || "Sin notas de dieta registradas."}</p>
      </div>
    </article>
  );
}

function FoodPanel({ bundle }: { bundle: PatientBundle }) {
  const foodRecords = bundle.records.filter((item) => item.type === "Comida").slice(0, 8);
  const kcal = foodCalories(bundle.records);
  return (
    <article className="panel-card">
      <div className="section-heading">
        <div>
          <h3>Alimentación</h3>
          <p>Alimentos detectados y calorías registradas</p>
        </div>
        <Utensils size={22} />
      </div>
      <div className="nutrition-summary">
        <MiniInsight icon={<Droplets />} label="Calorías registradas" value={`${Math.round(kcal)} kcal`} />
        <MiniInsight icon={<Gauge />} label="Detecciones" value={`${bundle.foodDetections.length}`} />
        <MiniInsight icon={<BookOpen />} label="Registros comida" value={`${foodRecords.length}`} />
      </div>
      <div className="data-list">
        {foodRecords.map((record) => (
          <div className="data-row" key={record.id || `${record.timestamp}-${record.value}`}>
            <div>
              <strong>{record.title}</strong>
              <span>{record.detail}</span>
            </div>
            <b>{record.value}</b>
          </div>
        ))}
        {foodRecords.length === 0 && <p className="muted">Sin alimentos registrados.</p>}
      </div>
    </article>
  );
}

function FootAndMedicationPanel({ bundle }: { bundle: PatientBundle }) {
  const foot = bundle.footDetections[0];
  return (
    <article className="panel-card">
      <div className="section-heading">
        <div>
          <h3>Pie y medicamentos</h3>
          <p>Seguimiento de riesgo y adherencia</p>
        </div>
        <Stethoscope size={22} />
      </div>
      <div className="foot-block">
        <strong>{foot?.displayName || "Sin revisión de pie"}</strong>
        <p>{foot?.summary || "Cuando el paciente use la cámara de pie diabético, el resultado aparecerá aquí."}</p>
        {foot && <span>{Math.round(foot.confidence * 100)}% confianza · riesgo {foot.riskLevel}</span>}
      </div>
      <div className="data-list compact-list">
        {bundle.medications.slice(0, 8).map((med) => (
          <div className="data-row" key={med.id || `${med.name}-${med.time}-${med.timestamp}`}>
            <div>
              <strong>{med.name}</strong>
              <span>{med.dose} · {med.time} · {med.timestamp}</span>
            </div>
            <b className={med.taken ? "ok-text" : "warn-text"}>{med.taken ? "Tomado" : "Pendiente"}</b>
          </div>
        ))}
        {bundle.medications.length === 0 && <p className="muted">Sin medicamentos registrados.</p>}
      </div>
    </article>
  );
}

function MiniInsight({ icon, label, value }: { icon: React.ReactNode; label: string; value: string }) {
  return (
    <div className="mini-insight">
      {icon}
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function AiRecommendation({ source, content }: { source: string; content: string }) {
  return (
    <motion.article className="ai-card full-width" initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }}>
      <div className="section-heading">
        <div>
          <h3>Recomendación clínica</h3>
          <p>{source === "groq" ? "Generada con Groq" : "Generada localmente"}</p>
        </div>
        <Bot size={22} />
      </div>
      <div className="recommendation-text">
        {content.split("\n").filter(Boolean).map((line, index) => {
          const clean = line.trim().replace(/^#{1,6}\s*/, "").replace(/^[-*]\s*/, "");
          const heading = /^(\d+[\).]|[A-ZÁÉÍÓÚÑ][^:]{0,42}:$)/.test(clean) || line.trim().startsWith("#");
          return heading ? <h4 key={`${clean}-${index}`}>{clean}</h4> : <p key={`${clean}-${index}`}>{clean}</p>;
        })}
      </div>
    </motion.article>
  );
}

function EmptyState() {
  return (
    <section className="empty-state">
      <Logo size={72} dark />
      <h2>Selecciona un paciente</h2>
      <p>El tablero mostrará registros, gráficas, alertas, recomendaciones y reportes PDF en cuanto haya datos.</p>
    </section>
  );
}

function average(values: number[]) {
  const clean = values.filter(Number.isFinite);
  if (!clean.length) return undefined;
  return Math.round(clean.reduce((sum, item) => sum + item, 0) / clean.length);
}
