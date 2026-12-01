import React, { useState, useEffect, useCallback } from 'react';
import { Activity, Server, Database, Radio, ShieldCheck, RefreshCw } from 'lucide-react';
import { apiRequest, getBaseUrl, setBaseUrl } from './api/client';
import AuthPanel from './components/AuthPanel';
import ReportSubmissionPanel from './components/ReportSubmissionPanel';
import ActiveOutagesPanel from './components/ActiveOutagesPanel';
import ReportsFeedPanel from './components/ReportsFeedPanel';
import SecurityAndTelemetryPanel from './components/SecurityAndTelemetryPanel';

const STORAGE_KEY = 'outagewatch_session';

export default function App() {
  const [session, setSession] = useState(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });

  const [gatewayStatus, setGatewayStatus] = useState('checking'); // checking | up | down
  const [apiBase, setApiBase] = useState(getBaseUrl());
  const [outages, setOutages] = useState([]);
  const [reports, setReports] = useState([]);
  const [areaFilter, setAreaFilter] = useState('');
  const [loadingData, setLoadingData] = useState(false);
  const [telemetry, setTelemetry] = useState([]);
  const [activeHop, setActiveHop] = useState('');

  const addTelemetry = useCallback((entry) => {
    setTelemetry((prev) => [entry, ...prev].slice(0, 40));
    if (entry.path.startsWith('/auth') || entry.path.startsWith('/subscribers')) {
      setActiveHop('subscriber');
    } else if (entry.path.startsWith('/reports')) {
      setActiveHop('report');
    } else if (entry.path.startsWith('/outages')) {
      setActiveHop('insights');
    } else {
      setActiveHop('gateway');
    }
  }, []);

  const checkGatewayHealth = useCallback(async () => {
    try {
      const { data } = await apiRequest('GET', '/actuator/health', {
        onTelemetry: addTelemetry,
        label: 'Gateway Health Check',
      });
      setGatewayStatus(data?.status === 'UP' ? 'up' : 'down');
    } catch {
      setGatewayStatus('down');
    }
  }, [addTelemetry]);

  const fetchLiveDashboardData = useCallback(async () => {
    if (!session?.token) return;
    setLoadingData(true);
    try {
      const areaParam = areaFilter ? `?area=${encodeURIComponent(areaFilter)}` : '';
      const [outagesRes, reportsRes] = await Promise.all([
        apiRequest('GET', `/outages/active${areaParam}`, {
          token: session.token,
          onTelemetry: addTelemetry,
          label: 'Fetch Active Outages',
        }),
        apiRequest('GET', `/reports${areaParam}`, {
          token: session.token,
          onTelemetry: addTelemetry,
          label: 'Fetch Reports Feed',
        }),
      ]);
      setOutages(Array.isArray(outagesRes.data) ? outagesRes.data : []);
      setReports(Array.isArray(reportsRes.data) ? reportsRes.data : []);
    } catch (err) {
      if (err.status === 401) {
        handleLogout();
      }
    } finally {
      setLoadingData(false);
    }
  }, [session?.token, areaFilter, addTelemetry]);

  useEffect(() => {
    checkGatewayHealth();
  }, [checkGatewayHealth]);

  useEffect(() => {
    if (session?.token) {
      fetchLiveDashboardData();
    } else {
      setOutages([]);
      setReports([]);
    }
  }, [session?.token, fetchLiveDashboardData]);

  const handleAuthSuccess = (newSession) => {
    setSession(newSession);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(newSession));
  };

  const handleLogout = () => {
    setSession(null);
    localStorage.removeItem(STORAGE_KEY);
    setOutages([]);
    setReports([]);
  };

  const handleApiBaseChange = (val) => {
    setApiBase(val);
    setBaseUrl(val);
  };

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand">
          <div className="brand-icon">
            <Activity size={22} />
          </div>
          <div>
            <h1>OutageWatch Control Center</h1>
            <p>Microservices Showcase · Spring Boot · Gateway JWT · OpenFeign + Resilience4j · RabbitMQ</p>
          </div>
        </div>

        <div className="topbar-actions">
          <span
            className={`badge ${
              gatewayStatus === 'up'
                ? 'badge-emerald'
                : gatewayStatus === 'down'
                ? 'badge-red'
                : 'badge-amber'
            }`}
          >
            <Server size={12} />
            {gatewayStatus === 'up'
              ? 'Gateway :8080 UP'
              : gatewayStatus === 'down'
              ? 'Gateway Unreachable'
              : 'Checking Gateway...'}
          </span>

          <select
            className="select"
            style={{ width: 205, padding: '6px 10px', fontSize: '0.78rem' }}
            value={apiBase}
            onChange={(e) => handleApiBaseChange(e.target.value)}
            title="API Gateway Target"
          >
            <option value="/api">Proxy (/api → :8080)</option>
            <option value="http://localhost:8080">Direct (http://localhost:8080)</option>
          </select>

          <button type="button" className="btn btn-secondary btn-sm" onClick={checkGatewayHealth}>
            <RefreshCw size={13} />
            Ping
          </button>
        </div>
      </header>

      {/* Microservice Topology Strip */}
      <section className="arch-strip">
        <div className={`arch-node ${activeHop === 'gateway' ? 'active' : ''}`}>
          <div className="arch-node-head">
            <span>api-gateway</span>
            <span className="badge badge-blue">:8080</span>
          </div>
          <div className="arch-node-meta">
            <ShieldCheck size={13} color="#38bdf8" />
            Global JWT Filter &amp; Routing
          </div>
        </div>

        <div className={`arch-node ${activeHop === 'subscriber' ? 'active' : ''}`}>
          <div className="arch-node-head">
            <span>subscriber-service</span>
            <span className="badge badge-emerald">:8081</span>
          </div>
          <div className="arch-node-meta">
            <Database size={13} color="#10b981" />
            Auth / JWT · DB: subscriber_db
          </div>
        </div>

        <div className={`arch-node ${activeHop === 'report' ? 'active' : ''}`}>
          <div className="arch-node-head">
            <span>report-service</span>
            <span className="badge badge-amber">:8082</span>
          </div>
          <div className="arch-node-meta">
            <Database size={13} color="#f59e0b" />
            Feign + CB · DB: report_db
          </div>
        </div>

        <div className={`arch-node ${activeHop === 'insights' ? 'active' : ''}`}>
          <div className="arch-node-head">
            <span>insights-service</span>
            <span className="badge badge-purple">:8083</span>
          </div>
          <div className="arch-node-meta">
            <Radio size={13} color="#a855f7" />
            RabbitMQ Consumer · DB: insights_db
          </div>
        </div>
      </section>

      <main className="main-grid">
        {/* Left Column: Auth + Report Submission */}
        <div className="stack-col">
          <AuthPanel
            session={session}
            onAuthSuccess={handleAuthSuccess}
            onLogout={handleLogout}
            onTelemetry={addTelemetry}
          />

          <ReportSubmissionPanel
            session={session}
            onReportCreated={fetchLiveDashboardData}
            onTelemetry={addTelemetry}
          />
        </div>

        {/* Right Column: Active Outages, Reports Feed, Security & Telemetry */}
        <div className="stack-col">
          <ActiveOutagesPanel
            outages={outages}
            reports={reports}
            areaFilter={areaFilter}
            onAreaFilterChange={setAreaFilter}
            onRefresh={fetchLiveDashboardData}
            loading={loadingData}
            authenticated={Boolean(session)}
          />

          <ReportsFeedPanel reports={reports} authenticated={Boolean(session)} />

          <SecurityAndTelemetryPanel
            session={session}
            telemetry={telemetry}
            onClearTelemetry={() => setTelemetry([])}
            onTelemetry={addTelemetry}
          />
        </div>
      </main>
    </div>
  );
}
