import React, { useEffect, useState } from "react";


// ── Types ────────────────────────────────────────────────────────────────────

type SensorDataPoint = {
  time: string;
  value: number;
};

type Thresholds = {
  temperature: { min?: number; max: number };
  humidity: { min?: number; max: number };
  airQuality: { min?: number; max: number };
};

type Room = {
  id: number;
  name: string;
  floor: number;
  capacity: number;
  status: "ok" | "warning" | "critical";
  sensors: {
    temperature: number;
    humidity: number;
    airQuality: number;
  };
  thresholds?: Thresholds;
};

// ── Mock history ──────────────────────────────────────────────────────────────

function generateHistory(base: number, variance: number, points = 24): SensorDataPoint[] {
  return Array.from({ length: points }, (_, i) => ({
    time: `${String(i).padStart(2, "0")}:00`,
    value: parseFloat((base + (Math.random() - 0.5) * variance * 2).toFixed(1)),
  }));
}

interface SensorHistory {
  temperature: SensorDataPoint[];
  humidity: SensorDataPoint[];
  airQuality: SensorDataPoint[];
}

const MOCK_HISTORY: SensorHistory = {
  temperature: generateHistory(23, 3),
  humidity: generateHistory(58, 15),
  airQuality: generateHistory(500, 300),
};

// ── Sparkline ─────────────────────────────────────────────────────────────────

interface SparklineProps {
  data: SensorDataPoint[];
  color: string;
  thresholdMax?: number;
  thresholdMin?: number;
  height?: number;
}

const Sparkline: React.FC<SparklineProps> = ({
                                               data,
                                               color,
                                               thresholdMax,
                                               thresholdMin,
                                               height = 80,
                                             }) => {
  if (!data || data.length === 0) return null;

  const vals = data.map((d) => d.value);
  const min = Math.min(...vals) * 0.95;
  const max = Math.max(...vals) * 1.05;
  const W = 500;
  const scaleY = (v: number): number => height - ((v - min) / (max - min)) * height;
  const points = data.map((d, i) => `${(i / (data.length - 1)) * W},${scaleY(d.value)}`).join(" ");

  return (
      <svg viewBox={`0 0 ${W} ${height}`} style={{ width: "100%", height }} preserveAspectRatio="none">
        {thresholdMax !== undefined && thresholdMax < max && (
            <line
                x1={0}
                x2={W}
                y1={scaleY(thresholdMax)}
                y2={scaleY(thresholdMax)}
                stroke="#ef4444"
                strokeWidth={1}
                strokeDasharray="6,4"
                opacity={0.6}
            />
        )}
        {thresholdMin !== undefined && thresholdMin > min && (
            <line
                x1={0}
                x2={W}
                y1={scaleY(thresholdMin)}
                y2={scaleY(thresholdMin)}
                stroke="#3b82f6"
                strokeWidth={1}
                strokeDasharray="6,4"
                opacity={0.6}
            />
        )}
        <polyline points={`0,${height} ${points} ${W},${height}`} fill={`${color}15`} stroke="none" />
        <polyline
            points={points}
            fill="none"
            stroke={color}
            strokeWidth={2}
            strokeLinejoin="round"
            strokeLinecap="round"
        />
      </svg>
  );
};

// ── MetricPanel ───────────────────────────────────────────────────────────────

interface MetricPanelProps {
  label: string;
  icon: string;
  current: number;
  unit: string;
  history: SensorDataPoint[];
  color: string;
  thresholdMax?: number;
  thresholdMin?: number;
  description: string;
}

const MetricPanel: React.FC<MetricPanelProps> = ({
                                                   label,
                                                   icon,
                                                   current,
                                                   unit,
                                                   history,
                                                   color,
                                                   thresholdMax,
                                                   thresholdMin,
                                                   description,
                                                 }) => {
  const last = history[history.length - 1]?.value ?? current;
  const prev = history[history.length - 2]?.value ?? current;
  const delta = (last - prev).toFixed(1);
  const isUp = parseFloat(delta) >= 0;
  const isWarn =
      (thresholdMax !== undefined && current > thresholdMax) ||
      (thresholdMin !== undefined && current < thresholdMin);

  return (
      <div
          style={{
            background: "#0f172a",
            border: `1px solid ${isWarn ? color + "55" : "#1e293b"}`,
            borderRadius: 12,
            padding: "20px 22px",
            flex: 1,
            minWidth: 200,
          }}
      >
        <div style={{ display: "flex", justifyContent: "space-between", marginBottom: 12 }}>
          <div>
            <div
                style={{
                  fontSize: 11,
                  color: "#475569",
                  textTransform: "uppercase",
                  letterSpacing: ".08em",
                  marginBottom: 4,
                }}
            >
              {icon} {label}
            </div>
            <div
                style={{
                  fontFamily: "'JetBrains Mono', monospace",
                  fontSize: 32,
                  fontWeight: 800,
                  color: isWarn ? color : "#f1f5f9",
                  lineHeight: 1,
                }}
            >
              {current}
              <span style={{ fontSize: 16, color: "#64748b", fontWeight: 400 }}>{unit}</span>
            </div>
          </div>
          <div style={{ textAlign: "right" }}>
          <span style={{ fontSize: 13, color: isUp ? "#22c55e" : "#ef4444" }}>
            {isUp ? "▲" : "▼"} {Math.abs(parseFloat(delta))}
            {unit}
          </span>
            <div style={{ fontSize: 11, color: "#334155", marginTop: 4 }}>vs. letzte Stunde</div>
          </div>
        </div>

        <Sparkline data={history} color={color} thresholdMax={thresholdMax} thresholdMin={thresholdMin} />

        <div style={{ fontSize: 11, color: "#334155", marginTop: 10 }}>{description}</div>

        {isWarn && (
            <div
                style={{
                  marginTop: 10,
                  fontSize: 12,
                  color,
                  background: `${color}15`,
                  padding: "6px 10px",
                  borderRadius: 6,
                  fontWeight: 600,
                }}
            >
              ⚠ Grenzwert{" "}
              {current > (thresholdMax ?? Infinity)
                  ? `überschritten (max ${thresholdMax}${unit})`
                  : `unterschritten (min ${thresholdMin}${unit})`}
            </div>
        )}
      </div>
  );
};

// ── RoomDetail ────────────────────────────────────────────────────────────────

type TimeRange = "1h" | "6h" | "24h" | "7d";

interface RoomDetailProps {
  room: Room | null;
  onBack: () => void;
}

const RoomDetail: React.FC<RoomDetailProps> = ({ room, onBack }) => {
  const [history, setHistory] = useState<SensorHistory>(MOCK_HISTORY);
  const [range, setRange] = useState<TimeRange>("24h");

  useEffect(() => {
    if (!room) return;

    // Wenn ihr später echte Daten anbinden wollt, dann hier:
    // getSensorHistory(room.id, { from, to }).then(r => setHistory(r.data));
  }, [room, range]);

  if (!room) return null;

  const thresholds: Thresholds = room.thresholds ?? {
    temperature: { min: 18, max: 26 },
    humidity: { min: 40, max: 70 },
    airQuality: { min: 0, max: 800 },
  };

  const TIME_RANGES: TimeRange[] = ["1h", "6h", "24h", "7d"];

  return (
      <div
          style={{
            minHeight: "100vh",
            background: "#020817",
            color: "#f1f5f9",
            fontFamily: "'IBM Plex Sans', 'Segoe UI', sans-serif",
            padding: "28px 32px",
          }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 16, marginBottom: 28 }}>
          <button
              onClick={onBack}
              style={{
                background: "#0f172a",
                border: "1px solid #1e293b",
                color: "#94a3b8",
                borderRadius: 8,
                padding: "8px 16px",
                cursor: "pointer",
                fontSize: 14,
              }}
          >
            ← Zurück
          </button>
          <div>
            <h1 style={{ margin: 0, fontSize: 24, fontWeight: 800 }}>{room.name}</h1>
            <div style={{ fontSize: 13, color: "#475569" }}>
              Etage {room.floor} · max. {room.capacity} Personen
            </div>
          </div>
        </div>

        <div style={{ display: "flex", gap: 8, marginBottom: 24 }}>
          {TIME_RANGES.map((r) => (
              <button
                  key={r}
                  onClick={() => setRange(r)}
                  style={{
                    padding: "5px 14px",
                    borderRadius: 20,
                    fontSize: 12,
                    fontWeight: 600,
                    cursor: "pointer",
                    border: range === r ? "1px solid #334155" : "1px solid transparent",
                    background: range === r ? "#1e293b" : "transparent",
                    color: range === r ? "#f1f5f9" : "#475569",
                  }}
              >
                {r}
              </button>
          ))}
        </div>

        <div style={{ display: "flex", gap: 16, flexWrap: "wrap", marginBottom: 24 }}>
          <MetricPanel
              label="Temperatur"
              icon="🌡️"
              current={room.sensors.temperature}
              unit="°C"
              history={history.temperature}
              color="#f97316"
              thresholdMax={thresholds.temperature.max}
              thresholdMin={thresholds.temperature.min}
              description="Komfortbereich: 18–26 °C (gestrichelte Linien = Grenzwerte)"
          />
          <MetricPanel
              label="Luftfeuchtigkeit"
              icon="💧"
              current={room.sensors.humidity}
              unit="%"
              history={history.humidity}
              color="#38bdf8"
              thresholdMax={thresholds.humidity.max}
              thresholdMin={thresholds.humidity.min}
              description="Optimaler Bereich: 40–60 %"
          />
          <MetricPanel
              label="Luftqualität (CO₂)"
              icon="🌬️"
              current={room.sensors.airQuality}
              unit=" ppm"
              history={history.airQuality}
              color="#a78bfa"
              thresholdMax={thresholds.airQuality.max}
              description="Unter 800 ppm: gut · 800–1000: mittel · >1000: schlecht"
          />
        </div>

        <div
            style={{
              background: "#0f172a",
              border: "1px solid #1e293b",
              borderRadius: 12,
              padding: "16px 20px",
              display: "flex",
              gap: 32,
              flexWrap: "wrap",
            }}
        >
          <div>
            <div style={{ fontSize: 11, color: "#475569", marginBottom: 4 }}>LETZTES UPDATE</div>
            <div style={{ fontSize: 14, color: "#94a3b8" }}>{new Date().toLocaleTimeString("de-AT")}</div>
          </div>
          <div>
            <div style={{ fontSize: 11, color: "#475569", marginBottom: 4 }}>SENSOR-ID</div>
            <div style={{ fontFamily: "monospace", fontSize: 14, color: "#94a3b8" }}>
              SENS-{String(room.id).padStart(4, "0")}
            </div>
          </div>
          <div>
            <div style={{ fontSize: 11, color: "#475569", marginBottom: 4 }}>STATUS</div>
            <div
                style={{
                  fontSize: 14,
                  fontWeight: 700,
                  color:
                      room.status === "ok" ? "#22c55e" : room.status === "warning" ? "#f59e0b" : "#ef4444",
                }}
            >
              {room.status === "ok" ? "Normal" : room.status === "warning" ? "Warnung" : "Kritisch"}
            </div>
          </div>
        </div>
      </div>
  );
};

export default RoomDetail;