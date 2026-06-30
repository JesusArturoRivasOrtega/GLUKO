import { useEffect, useMemo, useState } from "react";
import {
  collection,
  doc,
  onSnapshot,
  type DocumentData,
  type QueryDocumentSnapshot
} from "firebase/firestore";
import { db } from "../firebase";
import type {
  DietPreferences,
  FoodDetectionResult,
  FootDetectionResult,
  HealthRecord,
  MedicationEntry,
  Patient,
  PatientBundle,
  UserProfile
} from "../types";
import { sortByAppTimestamp } from "../utils/metrics";

const fromDoc = <T extends Record<string, unknown>>(snapshot: QueryDocumentSnapshot<DocumentData>): T => ({
  id: snapshot.id,
  ...snapshot.data()
}) as unknown as T;

export function usePatients(active: boolean) {
  const [patients, setPatients] = useState<Patient[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!active) {
      setPatients([]);
      setLoading(false);
      return;
    }

    setLoading(true);
    const unsubscribe = onSnapshot(
      collection(db, "users"),
      (snapshot) => {
        const next = snapshot.docs
          .map((item) => {
            const data = item.data();
            return {
              id: item.id,
              email: String(data.email || data.uid || item.id),
              createdAt: typeof data.createdAt === "string" ? data.createdAt : undefined,
              updatedAt: data.updatedAt
            };
          })
          .sort((a, b) => a.email.localeCompare(b.email));
        setPatients(next);
        setLoading(false);
        setError(null);
      },
      (reason) => {
        setError(reason.message);
        setLoading(false);
      }
    );

    return unsubscribe;
  }, [active]);

  return { patients, loading, error };
}

export function usePatientBundle(patient?: Patient) {
  const [profile, setProfile] = useState<UserProfile | undefined>();
  const [records, setRecords] = useState<HealthRecord[]>([]);
  const [medications, setMedications] = useState<MedicationEntry[]>([]);
  const [footDetections, setFootDetections] = useState<FootDetectionResult[]>([]);
  const [foodDetections, setFoodDetections] = useState<FoodDetectionResult[]>([]);
  const [dietPreferences, setDietPreferences] = useState<DietPreferences | undefined>();
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    setProfile(undefined);
    setRecords([]);
    setMedications([]);
    setFootDetections([]);
    setFoodDetections([]);
    setDietPreferences(undefined);
    setError(null);

    if (!patient) return;

    const refs = [
      onSnapshot(
        doc(db, "users", patient.id, "profile", "current"),
        (snapshot) => setProfile(snapshot.exists() ? (snapshot.data() as UserProfile) : undefined),
        (reason) => setError(reason.message)
      ),
      onSnapshot(
        collection(db, "users", patient.id, "records"),
        (snapshot) => setRecords(snapshot.docs.map((item) => fromDoc<HealthRecord>(item)).sort(sortByAppTimestamp)),
        (reason) => setError(reason.message)
      ),
      onSnapshot(
        collection(db, "users", patient.id, "medications"),
        (snapshot) => setMedications(snapshot.docs.map((item) => fromDoc<MedicationEntry>(item)).sort(sortByAppTimestamp)),
        (reason) => setError(reason.message)
      ),
      onSnapshot(
        collection(db, "users", patient.id, "footDetections"),
        (snapshot) => setFootDetections(snapshot.docs.map((item) => fromDoc<FootDetectionResult>(item)).sort(sortByAppTimestamp)),
        (reason) => setError(reason.message)
      ),
      onSnapshot(
        collection(db, "users", patient.id, "foodDetections"),
        (snapshot) => setFoodDetections(snapshot.docs.map((item) => fromDoc<FoodDetectionResult>(item)).sort(sortByAppTimestamp)),
        (reason) => setError(reason.message)
      ),
      onSnapshot(
        doc(db, "users", patient.id, "dietPreferences", "current"),
        (snapshot) => setDietPreferences(snapshot.exists() ? (snapshot.data() as DietPreferences) : undefined),
        (reason) => setError(reason.message)
      )
    ];

    return () => refs.forEach((unsubscribe) => unsubscribe());
  }, [patient]);

  const bundle = useMemo<PatientBundle | undefined>(() => {
    if (!patient) return undefined;
    return { patient, profile, records, medications, footDetections, foodDetections, dietPreferences };
  }, [dietPreferences, foodDetections, footDetections, medications, patient, profile, records]);

  return { bundle, error };
}
