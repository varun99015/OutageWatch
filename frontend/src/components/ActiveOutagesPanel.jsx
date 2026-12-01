import React, { useMemo } from 'react';
import { Flame, RefreshCw, MapPin, Clock, CheckCircle2, Activity, Zap, Droplets, Wifi } from 'lucide-react';

function TypeIcon({ type }) {
  if (type === 'POWER') return <Zap size={15} color="#f59e0b" />;
  if (type === 'WATER') return <Droplets size={15} color="#38bdf8" />;
  return <Wifi size={15} color="#a855f7" />;
}

export default function ActiveOutagesPanel({
  outages,
  reports,
  areaFilter,
  onAreaFilterChange,
  onRefresh,
  loading,
  authenticated,
}) {
  // Compute rolling 15-min progress per area + type from verified reports
  const pendingClusters = useMemo(() => {
    const now = Date.now();
    const fifteenMinAgo = now - 15 * 60 * 1000;
    const map = new Map();

    for (const r of reports) {
      if (!r.verified) continue;
      const t = new Date(r.reportedAt).getTime();
      if (Number.isNaN(t) || t < fifteenMinAgo) continue;
      if (areaFilter && !r.area.toLowerCase().includes(areaFilter.toLowerCase())) continue;

      const key = `${r.area}::${r.type}`;
      if (!map.has(key)) {
        map.set(key, { area: r.area, type: r.type, reporters: new Set() });
      }
      map.get(key).reporters.add(r.reporterId);
    }

    const activeKeys = new Set(outages.map((o) => `${o.area}::${o.type}`));
    return Array.from(map.entries())
      .filter(([key]) => !activeKeys.has(key))
      .map(([, v]) => ({ area: v.area, type: v.type, count: v.reporters.size }))
      .sort((a, b) => b.count - a.count);
  }, [reports, outages, areaFilter]);

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">
            <Flame size={18} color="#ef4444" />
            Active Outages &amp; Consensus Tracker
          </h2>
          <p className="card-subtitle">
            GET /outages/active · Confirms at N=5 distinct verified reporters in 15m window
          </p>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <input
            type="text"
            className="input"
            style={{ width: 150, padding: '6px 10px', fontSize: '0.8rem' }}
            placeholder="Filter by area..."
            value={areaFilter}
            onChange={(e) => onAreaFilterChange(e.target.value)}
          />
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={onRefresh}
            disabled={!authenticated || loading}
          >
            <RefreshCw size={14} className={loading ? 'spin' : ''} />
            Refresh
          </button>
        </div>
      </div>

      {!authenticated ? (
        <div className="empty-state">
          Sign in to query live active outages from <code className="mono">insights-service</code>.
        </div>
      ) : (
        <>
          {outages.length === 0 && pendingClusters.length === 0 ? (
            <div className="empty-state">
              <CheckCircle2 size={24} color="#10b981" style={{ marginBottom: 6 }} />
              <div>No active outages {areaFilter ? `in "${areaFilter}"` : 'currently reported'}.</div>
              <div style={{ fontSize: '0.76rem', color: 'var(--text-dim)', marginTop: 4 }}>
                Submit 5 independent verified reports (or use the 5-Neighbour Simulator) to confirm one.
              </div>
            </div>
          ) : (
            <div className="outage-grid">
              {outages.map((o) => (
                <div key={o.id} className="outage-card confirmed">
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 700 }}>
                      <TypeIcon type={o.type} />
                      {o.type} OUTAGE
                    </span>
                    <span className="badge badge-red">ACTIVE</span>
                  </div>

                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.85rem' }}>
                    <MapPin size={14} color="#94a3b8" />
                    <strong>{o.area}</strong>
                  </div>

                  <div>
                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        fontSize: '0.75rem',
                        marginBottom: 4,
                      }}
                    >
                      <span style={{ color: 'var(--text-muted)' }}>Verified Consensus</span>
                      <strong style={{ color: '#fca5a5' }}>{o.reportCount} / 5+ reports</strong>
                    </div>
                    <div className="progress-track">
                      <div className="progress-fill" style={{ width: '100%' }} />
                    </div>
                  </div>

                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      fontSize: '0.73rem',
                      color: 'var(--text-muted)',
                    }}
                  >
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                      <Clock size={12} />
                      Started {new Date(o.startedAt).toLocaleTimeString()}
                    </span>
                    <span>Auto-resolves in 30m idle</span>
                  </div>
                </div>
              ))}

              {pendingClusters.map((c) => {
                const pct = Math.min(100, Math.round((c.count / 5) * 100));
                return (
                  <div key={`${c.area}-${c.type}`} className="outage-card">
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontWeight: 600 }}>
                        <TypeIcon type={c.type} />
                        {c.type}
                      </span>
                      <span className="badge badge-amber">
                        <Activity size={12} />
                        BUILDING ({c.count}/5)
                      </span>
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.85rem' }}>
                      <MapPin size={14} color="#94a3b8" />
                      <strong>{c.area}</strong>
                    </div>

                    <div>
                      <div
                        style={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          fontSize: '0.75rem',
                          marginBottom: 4,
                        }}
                      >
                        <span style={{ color: 'var(--text-muted)' }}>15-Min Rolling Window</span>
                        <span>{5 - Math.min(5, c.count)} more needed</span>
                      </div>
                      <div className="progress-track">
                        <div className="progress-fill pending" style={{ width: `${pct}%` }} />
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </>
      )}
    </div>
  );
}
