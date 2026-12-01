import React, { useState, useMemo } from 'react';
import { FileText, Search, CheckCircle2, AlertTriangle, Zap, Droplets, Wifi } from 'lucide-react';

function TypeBadge({ type }) {
  if (type === 'POWER') {
    return (
      <span className="badge badge-amber">
        <Zap size={12} /> POWER
      </span>
    );
  }
  if (type === 'WATER') {
    return (
      <span className="badge badge-blue">
        <Droplets size={12} /> WATER
      </span>
    );
  }
  return (
    <span className="badge badge-purple">
      <Wifi size={12} /> INTERNET
    </span>
  );
}

export default function ReportsFeedPanel({ reports, authenticated }) {
  const [search, setSearch] = useState('');
  const [filterVerified, setFilterVerified] = useState('all'); // all | verified | fallback

  const filtered = useMemo(() => {
    return [...reports]
      .sort((a, b) => new Date(b.reportedAt) - new Date(a.reportedAt))
      .filter((r) => {
        if (filterVerified === 'verified' && !r.verified) return false;
        if (filterVerified === 'fallback' && r.verified) return false;
        if (search) {
          const q = search.toLowerCase();
          return (
            r.area?.toLowerCase().includes(q) ||
            r.type?.toLowerCase().includes(q) ||
            r.reporterId?.toLowerCase().includes(q)
          );
        }
        return true;
      });
  }, [reports, search, filterVerified]);

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">
            <FileText size={18} color="#a855f7" />
            Submitted Reports Feed
          </h2>
          <p className="card-subtitle">
            GET /reports · Stored in report_db · Shows OpenFeign verified vs Fallback unverified
          </p>
        </div>

        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          <div style={{ position: 'relative' }}>
            <Search
              size={13}
              color="#64748b"
              style={{ position: 'absolute', left: 9, top: '50%', transform: 'translateY(-50%)' }}
            />
            <input
              type="text"
              className="input"
              style={{ width: 160, padding: '6px 10px 6px 28px', fontSize: '0.8rem' }}
              placeholder="Search area / id..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <select
            className="select"
            style={{ width: 140, padding: '6px 10px', fontSize: '0.8rem' }}
            value={filterVerified}
            onChange={(e) => setFilterVerified(e.target.value)}
          >
            <option value="all">All Reports ({reports.length})</option>
            <option value="verified">Verified Only</option>
            <option value="fallback">Fallback (Unverified)</option>
          </select>
        </div>
      </div>

      {!authenticated ? (
        <div className="empty-state">
          Sign in to inspect submitted reports in <code className="mono">report_db</code>.
        </div>
      ) : filtered.length === 0 ? (
        <div className="empty-state">No matching reports found.</div>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Type</th>
                <th>Area</th>
                <th>Verification</th>
                <th>Reporter ID</th>
                <th>Reported At</th>
              </tr>
            </thead>
            <tbody>
              {filtered.slice(0, 25).map((r) => (
                <tr key={r.id}>
                  <td>
                    <TypeBadge type={r.type} />
                  </td>
                  <td>
                    <strong>{r.area}</strong>
                  </td>
                  <td>
                    {r.verified ? (
                      <span className="badge badge-emerald">
                        <CheckCircle2 size={12} /> verified=true
                      </span>
                    ) : (
                      <span className="badge badge-amber">
                        <AlertTriangle size={12} /> verified=false (Fallback)
                      </span>
                    )}
                  </td>
                  <td className="mono" style={{ fontSize: '0.74rem', color: 'var(--text-muted)' }}>
                    {r.reporterId?.slice(0, 8)}...
                  </td>
                  <td style={{ fontSize: '0.76rem', color: 'var(--text-muted)' }}>
                    {new Date(r.reportedAt).toLocaleString()}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
