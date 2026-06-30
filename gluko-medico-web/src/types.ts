export type HealthRecord = {
  id?: string;
  type: string;
  title: string;
  value: string;
  detail: string;
  status: string;
  timestamp: string;
  clientQueuedAt?: string;
  syncedAt?: unknown;
};

export type UserProfile = {
  email?: string;
  name?: string;
  age?: string;
  sex?: string;
  weightKg?: string;
  heightCm?: string;
  diabetesType?: string;
  yearsWithDiabetes?: string;
  usesInsulin?: boolean;
  hadWounds?: boolean;
  lossOfSensitivity?: boolean;
  burningPain?: boolean;
  circulationProblems?: boolean;
  emergencyContact?: string;
  doctor?: string;
  shareWithDoctor?: boolean;
};

export type MedicationEntry = {
  id?: string;
  name: string;
  dose: string;
  time: string;
  taken: boolean;
  timestamp: string;
};

export type FootDetectionResult = {
  id?: string;
  label: string;
  displayName: string;
  riskLevel: string;
  confidence: number;
  summary: string;
  advice: string[];
  timestamp: string;
};

export type FoodDetectionResult = {
  id?: string;
  label: string;
  displayName: string;
  confidence: number;
  description: string;
  caloriesPer100: number;
  carbsPer100: number;
  proteinPer100: number;
  fatPer100: number;
  recommendation: string;
  defaultUnit: string;
  timestamp: string;
};

export type DietPreferences = {
  notes?: string;
  updatedAt?: string;
};

export type Patient = {
  id: string;
  email: string;
  createdAt?: string;
  updatedAt?: unknown;
};

export type PatientBundle = {
  patient: Patient;
  profile?: UserProfile;
  records: HealthRecord[];
  medications: MedicationEntry[];
  footDetections: FootDetectionResult[];
  foodDetections: FoodDetectionResult[];
  dietPreferences?: DietPreferences;
};

export type ClinicalAlert = {
  level: "stable" | "watch" | "high" | "critical";
  title: string;
  detail: string;
};
