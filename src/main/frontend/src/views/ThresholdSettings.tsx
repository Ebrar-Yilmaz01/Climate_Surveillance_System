import React, { useState, useEffect } from "react";
import { Room, Thresholds, getAllRooms, getThresholds, saveThresholds } from "../utilities/climateApi";
import { useNavigate } from "react-router-dom";
import NavbarComponent from "../components/NavbarComponent";
import {FooterComponent} from "../components/FooterComponent";


// ── Mock data ─────────────────────────────────────────────────────────────────

const MOCK_ROOMS: Pick<Room, "id" | "name">[] = [
  { id: 1, name: "Büro 1.01" },
  { id: 2, name: "Konferenz 2.A" },
  { id: 3, name: "Büro 1.02" },
  { id: 4, name: "Serverraum" },
  { id: 5, name: "Kantine" },
  { id: 6, name: "Besprechung 3.B" },
];

const DEFAULT_THRESHOLDS: Thresholds = {
  temperature: { min: 18, max: 26 },
  humidity:    { min: 40, max: 70 },
  airQuality:  { min: 0,  max: 800 },
};

// ── RangeRow ──────────────────────────────────────────────────────────────────

type ThresholdField = keyof Thresholds;
type BoundKey       = "min" | "max";

interface RangeRowProps {
  label:     string;
  icon:      string;
  unit:      string;
  fieldKey:  ThresholdField;
  values:    { min: number; max: number };
  onChange:  (field: ThresholdField, bound: BoundKey, value: number) => void;
  color:     string;
}

const RangeRow: React.FC<RangeRowProps> = ({ label, icon, unit, fieldKey, values, onChange, color }) => (
  <div style={{ background: "#080f1e", borderRadius: 10, padding: "16px 20px", marginBottom: 12 }}>
    <div style={{ display: "flex", justifyContent: "space-between", marginBottom: 12 }}>
      <span style={{ fontSize: 14, color: "#94a3b8", fontWeight: 600 }}>{icon} {label}</span>
      <span style={{ fontFamily: "'JetBrains Mono', monospace", fontSize: 13, color }}>
        {values.min}{unit} – {values.max}{unit}
      </span>
    </div>
    <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 16 }}>
      {(["min", "max"] as BoundKey[]).map(bound => (
        <label key={bound} style={{ display: "flex", flexDirection: "column", gap: 6 }}>
          <span style={{ fontSize: 11, color: "#475569", textTransform: "uppercase", letterSpacing: ".06em" }}>
            {bound === "min" ? "Minimum" : "Maximum"}
          </span>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <input
              type="number"
              value={values[bound]}
              onChange={e => onChange(fieldKey, bound, Number(e.target.value))}
              style={{ width: "20%", padding: "8px 12px", background: "#0f172a",
                border: "1px solid #1e293b", borderRadius: 8, color: "#f1f5f9",
                fontFamily: "'JetBrains Mono', monospace", fontSize: 14, outline: "none" }}
            />
            <span style={{ fontSize: 13, color: "#475569", whiteSpace: "nowrap" }}>{unit}</span>
          </div>
        </label>
      ))}
    </div>
  </div>
);

// ── ThresholdSettings ─────────────────────────────────────────────────────────

interface ThresholdSettingsProps { onBack: () => void; }

const ThresholdSettings: React.FC<ThresholdSettingsProps> = ({ onBack }) => {
  const [rooms,        setRooms]        = useState<Pick<Room, "id" | "name">[]>(MOCK_ROOMS);
  const [selectedRoom, setSelectedRoom] = useState<Pick<Room, "id" | "name">>(MOCK_ROOMS[0]);
  const [thresholds,   setThresholds]   = useState<Thresholds>(DEFAULT_THRESHOLDS);
  const [saved,        setSaved]        = useState(false);
  const [saving,       setSaving]       = useState(false);

  useEffect(() => {
    // Real call: getAllRooms().then(r => setRooms(r.data));
  }, []);

  useEffect(() => {
    // Real call: getThresholds(selectedRoom.id).then(r => setThresholds(r.data));
    setThresholds({ ...DEFAULT_THRESHOLDS });
    setSaved(false);
  }, [selectedRoom]);

  const handleChange = (field: ThresholdField, bound: BoundKey, value: number): void => {
    setThresholds(prev => ({
      ...prev,
      [field]: { ...prev[field], [bound]: value },
    }));
    setSaved(false);
  };

  const navigate = useNavigate();

  const handleSave = async (): Promise<void> => {
    setSaving(true);
    // Real call: await saveThresholds(selectedRoom.id, thresholds);
    await new Promise<void>(resolve => setTimeout(resolve, 600));
    setSaving(false);
    setSaved(true);
    setTimeout(() => setSaved(false), 3000);
  };

  return (
    <div style={{ minHeight: "100vh", background: "#020817", color: "#f1f5f9",
      fontFamily: "'IBM Plex Sans', 'Segoe UI', sans-serif", padding: "28px 32px" }}>
      <NavbarComponent/>

      <div style={{display: "flex", alignItems: "center", gap: 16, marginBottom: 28}}>


        <button
            onClick={() => navigate("/")}
            style={{
              background: "#0f172a",
              border: "1px solid #1e293b",
              color: "#94a3b8",
              borderRadius: 8,
              padding: "8px 16px",
              cursor: "pointer",
              fontSize: 14
            }}
        >
          ← Zurück
        </button>

        <div>
          <h1 style={{margin: 0, fontSize: 24, fontWeight: 800}}>Grenzwerte konfigurieren</h1>
          <p style={{margin: "4px 0 0", fontSize: 13, color: "#475569"}}>
            Individuelle Alarm-Schwellenwerte je Raum
          </p>
        </div>
      </div>

      <div style={{display: "grid", gridTemplateColumns: "240px 1fr", gap: 24, alignItems: "start"}}>

        {/* Room list */}
        <div style={{background: "#0f172a", border: "1px solid #1e293b", borderRadius: 12, overflow: "hidden"}}>
          <div style={{
            padding: "12px 16px", fontSize: 11, color: "#475569",
            textTransform: "uppercase", letterSpacing: ".08em", borderBottom: "1px solid #1e293b" }}>
            Räume
          </div>
          {rooms.map(room => (
            <div key={room.id} onClick={() => setSelectedRoom(room)} style={{
              padding: "12px 16px", cursor: "pointer", fontSize: 14,
              color:       selectedRoom.id === room.id ? "#f1f5f9" : "#64748b",
              background:  selectedRoom.id === room.id ? "#1e293b" : "transparent",
              borderLeft:  selectedRoom.id === room.id ? "3px solid #60a5fa" : "3px solid transparent",
              transition: "all .1s",
            }} role="button">
              {room.name}
            </div>
          ))}
        </div>

        {/* Threshold editor */}
        <div style={{ background: "#0f172a", border: "1px solid #1e293b", borderRadius: 12, padding: "24px" }}>
          <h2 style={{ margin: "0 0 20px", fontSize: 18, fontWeight: 700 }}>{selectedRoom.name}</h2>

          <RangeRow label="Temperatur"         icon="🌡️" unit="°C"   fieldKey="temperature" values={thresholds.temperature} onChange={handleChange} color="#f97316" />
          <RangeRow label="Luftfeuchtigkeit"   icon="💧"  unit="%"    fieldKey="humidity"    values={thresholds.humidity}    onChange={handleChange} color="#38bdf8" />
          <RangeRow label="Luftqualität (CO₂)" icon="🌬️" unit=" ppm" fieldKey="airQuality"  values={thresholds.airQuality}  onChange={handleChange} color="#a78bfa" />

          <div style={{ display: "flex", justifyContent: "flex-end", alignItems: "center", gap: 14, marginTop: 24 }}>
            {saved && <span style={{ color: "#22c55e", fontSize: 14, fontWeight: 600 }}>✓ Gespeichert</span>}
            <button onClick={handleSave} disabled={saving} style={{
              background: saving ? "#1e293b" : "linear-gradient(135deg, #3b82f6, #6366f1)",
              border: "none", borderRadius: 8, color: "#fff", padding: "10px 28px",
              fontSize: 14, fontWeight: 700, cursor: saving ? "not-allowed" : "pointer",
              opacity: saving ? 0.7 : 1,
            }}>
              {saving ? "Speichern…" : "Grenzwerte speichern"}
            </button>
          </div>
        </div>
      </div>

      <FooterComponent/>
    </div>
  );
};

export default ThresholdSettings;