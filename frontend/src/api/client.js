const DEFAULT_BASE_URL = '/api';

export function getBaseUrl() {
  return localStorage.getItem('outagewatch_api_base') || DEFAULT_BASE_URL;
}

export function setBaseUrl(url) {
  if (!url || url === DEFAULT_BASE_URL) {
    localStorage.removeItem('outagewatch_api_base');
  } else {
    localStorage.setItem('outagewatch_api_base', url.replace(/\/$/, ''));
  }
}

export function decodeJwt(token) {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) return null;
    const decodePart = (str) => {
      const base64 = str.replace(/-/g, '+').replace(/_/g, '/');
      const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
      return JSON.parse(atob(padded));
    };
    return {
      header: decodePart(parts[0]),
      payload: decodePart(parts[1]),
      signature: parts[2],
    };
  } catch {
    return null;
  }
}

function inferPipelineTrace(method, path, status, data) {
  if (path.startsWith('/actuator')) {
    return 'api-gateway (:8080) → Actuator Health';
  }
  if (path.startsWith('/auth/register')) {
    return status >= 200 && status < 300
      ? 'api-gateway → subscriber-service (:8081) → PostgreSQL [subscriber_db.users]'
      : 'api-gateway → subscriber-service (:8081) [Validation/Error]';
  }
  if (path.startsWith('/auth/login')) {
    return status >= 200 && status < 300
      ? 'api-gateway → subscriber-service (:8081) → BCrypt Verify → JJWT Signed'
      : 'api-gateway → subscriber-service (:8081) [401 Invalid Credentials]';
  }
  if (status === 401) {
    return 'api-gateway JwtAuthenticationFilter → REJECTED 401 (Blocked before reaching downstream)';
  }
  if (path.startsWith('/subscribers')) {
    return 'api-gateway (JWT Valid, X-User headers injected) → subscriber-service (:8081) → subscriber_db';
  }
  if (method === 'POST' && path === '/reports') {
    const verified = data?.verified;
    if (verified === false) {
      return 'api-gateway → report-service (:8082) → Resilience4j FALLBACK (verified=false) → report_db → RabbitMQ [report.submitted]';
    }
    return 'api-gateway → report-service (:8082) → Feign GET /subscribers → report_db → RabbitMQ [report.submitted] → insights-service';
  }
  if (path.startsWith('/reports')) {
    return 'api-gateway (JWT Valid) → report-service (:8082) → PostgreSQL [report_db.reports]';
  }
  if (path.startsWith('/outages')) {
    return 'api-gateway (JWT Valid) → insights-service (:8083) → PostgreSQL [insights_db.outages]';
  }
  return 'api-gateway (:8080)';
}

export async function apiRequest(method, path, { body, token, onTelemetry, label } = {}) {
  const baseUrl = getBaseUrl();
  const url = `${baseUrl}${path}`;
  const headers = {
    'Content-Type': 'application/json',
  };
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const start = performance.now();
  let status = 0;
  let data = null;
  let errorMessage = null;

  try {
    const res = await fetch(url, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
    status = res.status;
    const text = await res.text();
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = text;
    }
    if (!res.ok) {
      errorMessage =
        (data && typeof data === 'object' && (data.error || data.message)) ||
        `HTTP ${res.status} ${res.statusText}`;
    }
  } catch (err) {
    status = 0;
    errorMessage = err.message || 'Network error — ensure api-gateway is reachable on :8080';
  }

  const durationMs = Math.round(performance.now() - start);
  const entry = {
    id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    timestamp: new Date().toISOString(),
    method,
    path,
    label: label || `${method} ${path}`,
    status,
    durationMs,
    pipeline: inferPipelineTrace(method, path, status, data),
    ok: status >= 200 && status < 300,
    responsePreview: data,
    error: errorMessage,
  };

  if (onTelemetry) {
    onTelemetry(entry);
  }

  if (errorMessage) {
    const err = new Error(errorMessage);
    err.status = status;
    err.data = data;
    err.telemetry = entry;
    throw err;
  }

  return { data, status, telemetry: entry };
}
