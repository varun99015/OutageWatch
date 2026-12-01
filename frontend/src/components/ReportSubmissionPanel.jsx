import React, { useState, useEffect } from 'react';
import {
  Zap,
  Droplets,
  Wifi,
  Send,
  Users,
  ShieldAlert,
  CheckCircle2,
  AlertTriangle,
  Sparkles,
} from 'lucide-react';
import { apiRequest } from '../api/client';

const REPORT_TYPES = [
  { id: 'POWER', label: 'Power', icon: Zap, cls: 'power' },
  { id: 'WATER', label: 'Water', icon: Droplets, cls: 'water' },
  { id: 'INTERNET', label: 'Internet', icon: Wifi, cls: 'internet' },
];

export default function ReportSubmissionPanel({ session, onReportCreated, onTelemetry }) {
  const [type, setType] = useState('POWER');
  const [area, setArea] = useState(session?.user?.area || 'Koramangala');
  const [reporterMode, setReporterMode] = useState('self'); // self | unverified_uuid
  const [customReporterId, setCustomReporterId] = useState('00000000-0000-0000-0000-000000000099');
  const [submitting, setSubmitting] = useState(false);
  const [simulating, setSimulating] = useState(false);
  const [simProgress, setSimProgress] = useState('');
  const [lastResult, setLastResult] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (session?.user?.area) {
      setArea(session.user.area);
    }
  }, [session?.user?.area]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!session) return;
    setError('');
    setLastResult(null);
    setSubmitting(true);

    const reporterId = reporterMode === 'self' ? session.userId : customReporterId;

    try {
      const { data } = await apiRequest('POST', '/reports', {
        token: session.token,
        body: {
          reporterId,
          type,
          area,
          timestamp: new Date().toISOString(),
        },
        onTelemetry,
        label: `Submit ${type} Report`,
      });
      setLastResult(data);
      onReportCreated?.();
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleSimulateConsensus = async () => {
    if (!session) return;
    setError('');
    setLastResult(null);
    setSimulating(true);

    try {
      const batchId = Math.floor(1000 + Math.random() * 9000);
      for (let i = 1; i <= 5; i++) {
        setSimProgress(`Registering & submitting neighbour ${i}/5 in ${area}...`);
        const email = `sim_${batchId}_${i}@example.com`;
        const { data: regUser } = await apiRequest('POST', '/auth/register', {
          body: { email, password: 'password123', area },
          onTelemetry,
          label: `Sim Neighbour ${i}/5 Register`,
        });

        const { data: rep } = await apiRequest('POST', '/reports', {
          token: session.token,
          body: {
            reporterId: regUser.id,
            type,
            area,
            timestamp: new Date().toISOString(),
          },
          onTelemetry,
          label: `Sim Neighbour ${i}/5 Submit ${type}`,
        });
        setLastResult(rep);
        onReportCreated?.();
      }
      setSimProgress('5 independent verified reports sent! Outage should now be ACTIVE.');
    } catch (err) {
      setError(err.message);
    } finally {
      setSimulating(false);
    }
  };

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">
            <Send size={18} color="#38bdf8" />
            Submit Outage Report
          </h2>
          <p className="card-subtitle">
            POST /reports → Feign verify → RabbitMQ ReportSubmittedEvent
          </p>
        </div>
      </div>

      {!session && (
        <div className="alert alert-warning">
          <ShieldAlert size={16} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>Sign in first to acquire a JWT token for protected endpoints.</span>
        </div>
      )}

      {error && (
        <div className="alert alert-error">
          <AlertTriangle size={16} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>{error}</span>
        </div>
      )}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label className="form-label">Outage Utility Type</label>
          <div className="type-grid">
            {REPORT_TYPES.map((item) => {
              const Icon = item.icon;
              return (
                <button
                  key={item.id}
                  type="button"
                  className={`type-card ${item.cls} ${type === item.id ? 'selected' : ''}`}
                  onClick={() => setType(item.id)}
                >
                  <Icon size={20} />
                  {item.label}
                </button>
              );
            })}
          </div>
        </div>

        <div className="form-group">
          <label className="form-label">
            <span>Area (Request Body)</span>
            <span style={{ fontSize: '0.7rem', color: 'var(--text-dim)' }}>
              Overridden by registered area if verified
            </span>
          </label>
          <input
            type="text"
            className="input"
            required
            value={area}
            onChange={(e) => setArea(e.target.value)}
            placeholder="Koramangala"
          />
        </div>

        <div className="form-group">
          <label className="form-label">Reporter Verification Mode</label>
          <div className="tabs" style={{ marginBottom: 8 }}>
            <button
              type="button"
              className={`tab-btn ${reporterMode === 'self' ? 'active' : ''}`}
              onClick={() => setReporterMode('self')}
            >
              My Verified Account
            </button>
            <button
              type="button"
              className={`tab-btn ${reporterMode === 'unverified_uuid' ? 'active' : ''}`}
              onClick={() => setReporterMode('unverified_uuid')}
            >
              Custom UUID (Test Fallback)
            </button>
          </div>
          {reporterMode === 'unverified_uuid' && (
            <input
              type="text"
              className="input mono"
              style={{ fontSize: '0.78rem' }}
              value={customReporterId}
              onChange={(e) => setCustomReporterId(e.target.value)}
              placeholder="UUID"
            />
          )}
        </div>

        <button
          type="submit"
          className="btn btn-primary btn-full"
          disabled={!session || submitting || simulating}
        >
          <Send size={15} />
          {submitting ? 'Submitting to Gateway...' : `Submit ${type} Report`}
        </button>
      </form>

      <div className="divider" />

      <div>
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            marginBottom: 8,
            fontSize: '0.78rem',
            color: 'var(--text-muted)',
          }}
        >
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
            <Sparkles size={14} color="#f59e0b" />
            Consensus Demo (N=5 Threshold)
          </span>
        </div>
        <button
          type="button"
          className="btn btn-warning btn-full btn-sm"
          disabled={!session || submitting || simulating}
          onClick={handleSimulateConsensus}
        >
          <Users size={14} />
          {simulating ? simProgress : `Simulate 5 Neighbours (${type} in ${area || 'Area'})`}
        </button>
      </div>

      {lastResult && (
        <div
          className={`alert ${lastResult.verified ? 'alert-success' : 'alert-warning'}`}
          style={{ marginTop: 14, marginBottom: 0 }}
        >
          {lastResult.verified ? (
            <CheckCircle2 size={16} style={{ flexShrink: 0, marginTop: 2 }} />
          ) : (
            <AlertTriangle size={16} style={{ flexShrink: 0, marginTop: 2 }} />
          )}
          <div style={{ fontSize: '0.79rem' }}>
            <div>
              <strong>Report Accepted:</strong>{' '}
              <code>{lastResult.id?.slice(0, 8)}...</code> ({lastResult.type} · {lastResult.area})
            </div>
            <div style={{ marginTop: 3 }}>
              Verification:{' '}
              <strong>
                {lastResult.verified
                  ? 'verified=true (Subscriber verified via OpenFeign)'
                  : 'verified=false (Resilience4j Fallback path triggered)'}
              </strong>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
