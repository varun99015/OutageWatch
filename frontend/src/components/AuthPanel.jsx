import React, { useState } from 'react';
import {
  LogIn,
  UserPlus,
  ShieldCheck,
  LogOut,
  MapPin,
  Mail,
  KeyRound,
  AlertCircle,
  CheckCircle2,
  UserCheck,
} from 'lucide-react';
import { apiRequest, decodeJwt } from '../api/client';

const SAMPLE_AREAS = ['Koramangala', 'Indiranagar', 'Whitefield', 'Bellandur', 'HSR Layout'];

export default function AuthPanel({ session, onAuthSuccess, onLogout, onTelemetry }) {
  const [mode, setMode] = useState('login');
  const [email, setEmail] = useState('resident@example.com');
  const [password, setPassword] = useState('password123');
  const [area, setArea] = useState('Koramangala');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccessMsg('');
    setLoading(true);

    try {
      if (mode === 'register') {
        const { data: user } = await apiRequest('POST', '/auth/register', {
          body: { email, password, area },
          onTelemetry,
          label: 'Register Subscriber',
        });
        setSuccessMsg(`Registered ${user.email} (${user.area}). Signing in...`);

        const { data: auth } = await apiRequest('POST', '/auth/login', {
          body: { email, password },
          onTelemetry,
          label: 'Auto Login after Signup',
        });
        onAuthSuccess({
          token: auth.token,
          userId: auth.userId,
          expiresIn: auth.expiresIn,
          user,
        });
      } else {
        const { data: auth } = await apiRequest('POST', '/auth/login', {
          body: { email, password },
          onTelemetry,
          label: 'Login & Issue JWT',
        });

        let user = null;
        try {
          const profileRes = await apiRequest('GET', `/subscribers/${auth.userId}`, {
            token: auth.token,
            onTelemetry,
            label: 'Fetch Subscriber Profile (via Gateway JWT)',
          });
          user = profileRes.data;
        } catch {
          const decoded = decodeJwt(auth.token);
          user = {
            id: auth.userId,
            email: decoded?.payload?.email || email,
            area: decoded?.payload?.area || area,
          };
        }

        onAuthSuccess({
          token: auth.token,
          userId: auth.userId,
          expiresIn: auth.expiresIn,
          user,
        });
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  if (session) {
    const decoded = decodeJwt(session.token);
    return (
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              <UserCheck size={18} color="#10b981" />
              Authenticated Resident
            </h2>
            <p className="card-subtitle">JWT issued by subscriber-service · verified by api-gateway</p>
          </div>
          <span className="badge badge-emerald">JWT Active</span>
        </div>

        <div
          style={{
            background: 'var(--bg-input)',
            border: '1px solid var(--border)',
            borderRadius: '8px',
            padding: '12px',
            display: 'flex',
            flexDirection: 'column',
            gap: '8px',
            fontSize: '0.83rem',
          }}
        >
          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
            <span style={{ color: 'var(--text-muted)' }}>Email</span>
            <strong>{session.user?.email || decoded?.payload?.email}</strong>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
            <span style={{ color: 'var(--text-muted)' }}>Registered Area</span>
            <span className="badge badge-blue">
              <MapPin size={12} />
              {session.user?.area || decoded?.payload?.area}
            </span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
            <span style={{ color: 'var(--text-muted)' }}>User ID (X-User-Id)</span>
            <code className="mono" style={{ fontSize: '0.73rem', color: '#93c5fd' }}>
              {session.userId}
            </code>
          </div>
        </div>

        <div className="divider" />

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
          <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
            Expires in {Math.round((session.expiresIn || 86400) / 3600)}h
          </span>
          <button type="button" className="btn btn-secondary btn-sm" onClick={onLogout}>
            <LogOut size={14} />
            Sign Out
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">
            <ShieldCheck size={18} color="#38bdf8" />
            Subscriber Auth
          </h2>
          <p className="card-subtitle">Public routes: /auth/register &amp; /auth/login</p>
        </div>
      </div>

      <div className="tabs">
        <button
          type="button"
          className={`tab-btn ${mode === 'login' ? 'active' : ''}`}
          onClick={() => {
            setMode('login');
            setError('');
          }}
        >
          <LogIn size={15} />
          Sign In
        </button>
        <button
          type="button"
          className={`tab-btn ${mode === 'register' ? 'active' : ''}`}
          onClick={() => {
            setMode('register');
            setError('');
          }}
        >
          <UserPlus size={15} />
          Sign Up
        </button>
      </div>

      {error && (
        <div className="alert alert-error">
          <AlertCircle size={16} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>{error}</span>
        </div>
      )}

      {successMsg && (
        <div className="alert alert-success">
          <CheckCircle2 size={16} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>{successMsg}</span>
        </div>
      )}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label className="form-label">
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
              <Mail size={13} /> Email Address
            </span>
          </label>
          <input
            type="email"
            className="input"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="resident@example.com"
          />
        </div>

        <div className="form-group">
          <label className="form-label">
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
              <KeyRound size={13} /> Password
            </span>
            <span style={{ fontSize: '0.72rem', color: 'var(--text-dim)' }}>min 6 chars</span>
          </label>
          <input
            type="password"
            className="input"
            required
            minLength={6}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••"
          />
        </div>

        {mode === 'register' && (
          <div className="form-group">
            <label className="form-label">
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                <MapPin size={13} /> Neighbourhood Area
              </span>
            </label>
            <input
              type="text"
              className="input"
              required
              value={area}
              onChange={(e) => setArea(e.target.value)}
              placeholder="e.g. Koramangala"
            />
            <div className="chip-row">
              {SAMPLE_AREAS.map((item) => (
                <button
                  key={item}
                  type="button"
                  className={`chip ${area === item ? 'active' : ''}`}
                  onClick={() => setArea(item)}
                >
                  {item}
                </button>
              ))}
            </div>
          </div>
        )}

        <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
          {loading
            ? 'Authenticating...'
            : mode === 'register'
            ? 'Create Account & Sign In'
            : 'Sign In & Acquire JWT'}
        </button>
      </form>

      {mode === 'login' && (
        <div style={{ marginTop: 12, fontSize: '0.76rem', color: 'var(--text-muted)' }}>
          New here? Switch to <strong>Sign Up</strong> or use an existing account.
        </div>
      )}
    </div>
  );
}
