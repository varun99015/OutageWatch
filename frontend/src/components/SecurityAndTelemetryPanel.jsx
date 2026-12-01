import React, { useState } from 'react';
import {
  Shield,
  Terminal,
  Lock,
  Unlock,
  Key,
  Trash2,
  ExternalLink,
  CheckCircle2,
  XCircle,
} from 'lucide-react';
import { apiRequest, decodeJwt } from '../api/client';

export default function SecurityAndTelemetryPanel({ session, telemetry, onClearTelemetry, onTelemetry }) {
  const [activeTab, setActiveTab] = useState('telemetry'); // telemetry | security
  const [secTestResult, setSecTestResult] = useState(null);
  const [testingSec, setTestingSec] = useState(false);

  const decoded = session ? decodeJwt(session.token) : null;

  const runSecurityProbe = async (kind) => {
    setTestingSec(true);
    setSecTestResult(null);
    try {
      if (kind === 'no-token') {
        await apiRequest('GET', '/reports', {
          onTelemetry,
          label: 'Security Probe: Missing JWT',
        });
      } else if (kind === 'bad-token') {
        await apiRequest('GET', '/reports', {
          token: 'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJmYWtlIn0.tampered_signature',
          onTelemetry,
          label: 'Security Probe: Tampered JWT',
        });
      } else if (kind === 'valid-token' && session) {
        const { data } = await apiRequest('GET', `/subscribers/${session.userId}`, {
          token: session.token,
          onTelemetry,
          label: 'Security Probe: Valid JWT + Header Injection',
        });
        setSecTestResult({
          ok: true,
          status: 200,
          message: `Gateway verified JWT signature & injected X-User-Id=${data.id}, X-User-Area=${data.area}`,
        });
      }
    } catch (err) {
      setSecTestResult({
        ok: false,
        status: err.status || 401,
        message: `Gateway rejected request with HTTP ${err.status || 401} Unauthorized as expected!`,
      });
    } finally {
      setTestingSec(false);
    }
  };

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">
            <Terminal size={18} color="#38bdf8" />
            Gateway Security &amp; Live Microservice Telemetry
          </h2>
          <p className="card-subtitle">
            Inspect JWT claims, test 401 gateway enforcement, and trace cross-service calls
          </p>
        </div>

        <div className="tabs" style={{ marginBottom: 0, width: 320 }}>
          <button
            type="button"
            className={`tab-btn ${activeTab === 'telemetry' ? 'active' : ''}`}
            onClick={() => setActiveTab('telemetry')}
          >
            <Terminal size={14} />
            Live Trace ({telemetry.length})
          </button>
          <button
            type="button"
            className={`tab-btn ${activeTab === 'security' ? 'active' : ''}`}
            onClick={() => setActiveTab('security')}
          >
            <Shield size={14} />
            JWT &amp; Security
          </button>
        </div>
      </div>

      {activeTab === 'telemetry' ? (
        <>
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              marginBottom: 10,
              fontSize: '0.78rem',
              color: 'var(--text-muted)',
            }}
          >
            <span>Every UI action traces the real API Gateway &amp; microservice pipeline.</span>
            <div style={{ display: 'flex', gap: 8 }}>
              <a
                href="http://localhost:15672"
                target="_blank"
                rel="noreferrer"
                className="btn btn-secondary btn-sm"
                style={{ textDecoration: 'none' }}
              >
                <ExternalLink size={13} />
                RabbitMQ UI
              </a>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={onClearTelemetry}
                disabled={telemetry.length === 0}
              >
                <Trash2 size={13} />
                Clear
              </button>
            </div>
          </div>

          {telemetry.length === 0 ? (
            <div className="empty-state">
              No requests captured yet. Sign in, submit a report, or run a security probe!
            </div>
          ) : (
            <div className="telemetry-list">
              {telemetry.map((item) => (
                <div key={item.id} className="telemetry-item">
                  <div className="telemetry-head">
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                      <span className={`badge ${item.ok ? 'badge-emerald' : 'badge-red'}`}>
                        {item.status || 'ERR'}
                      </span>
                      <strong className="mono">
                        {item.method} {item.path}
                      </strong>
                      <span style={{ color: 'var(--text-muted)' }}>· {item.label}</span>
                    </div>
                    <span className="mono" style={{ color: 'var(--text-dim)', fontSize: '0.72rem' }}>
                      {item.durationMs} ms · {new Date(item.timestamp).toLocaleTimeString()}
                    </span>
                  </div>
                  <div className="telemetry-pipeline mono">{item.pipeline}</div>
                </div>
              ))}
            </div>
          )}
        </>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            <button
              type="button"
              className="btn btn-danger btn-sm"
              disabled={testingSec}
              onClick={() => runSecurityProbe('no-token')}
            >
              <Lock size={14} />
              Test Missing Token (Expect 401)
            </button>
            <button
              type="button"
              className="btn btn-warning btn-sm"
              disabled={testingSec}
              onClick={() => runSecurityProbe('bad-token')}
            >
              <XCircle size={14} />
              Test Invalid Signature (Expect 401)
            </button>
            <button
              type="button"
              className="btn btn-primary btn-sm"
              disabled={!session || testingSec}
              onClick={() => runSecurityProbe('valid-token')}
            >
              <Unlock size={14} />
              Test Valid JWT Header Injection (200 OK)
            </button>
          </div>

          {secTestResult && (
            <div className={`alert ${secTestResult.ok ? 'alert-success' : 'alert-warning'}`} style={{ marginBottom: 0 }}>
              {secTestResult.ok ? <CheckCircle2 size={16} /> : <Shield size={16} />}
              <span>
                <strong>HTTP {secTestResult.status}:</strong> {secTestResult.message}
              </span>
            </div>
          )}

          <div>
            <div
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 6,
                fontSize: '0.8rem',
                fontWeight: 600,
                marginBottom: 6,
                color: 'var(--text-muted)',
              }}
            >
              <Key size={14} color="#38bdf8" />
              Decoded JWT Claims (Forwarded by api-gateway as X-User-Id &amp; X-User-Area)
            </div>
            {decoded ? (
              <pre className="jwt-box mono">
                {JSON.stringify(
                  {
                    header: decoded.header,
                    payload: decoded.payload,
                  },
                  null,
                  2
                )}
              </pre>
            ) : (
              <div className="empty-state">Sign in to inspect your live signed JWT claims.</div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
