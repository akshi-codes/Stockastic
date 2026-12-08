const environment = typeof import.meta !== 'undefined' && import.meta.env ? import.meta.env : {};
const read = (key, fallback) => environment[key] || fallback;

// Capability paths already include the canonical `/api/v1` Gateway namespace.
// Keep the default base empty so Axios does not turn them into `/api/api/v1/...`.
// API paths already include /api/v1. Accept an origin or a legacy /api value,
// but never produce /api/api/v1 URLs.
const gatewayBaseUrl = read('VITE_GATEWAY_BASE_URL', '')
  .replace(/\/$/, '')
  .replace(/\/api$/i, '');
if (gatewayBaseUrl && !gatewayBaseUrl.startsWith('/') && !/^https?:\/\//i.test(gatewayBaseUrl)) {
  throw new Error('VITE_GATEWAY_BASE_URL must be a relative Gateway path or an HTTP(S) URL.');
}

export const runtimeConfig = Object.freeze({
  gatewayBaseUrl,
  contractNamespace: read('VITE_CONTRACT_NAMESPACE', 'v1').replace(/^v/, ''),
  environment: read('MODE', 'development'),
  requestTimeoutMs: Number(read('VITE_GATEWAY_TIMEOUT_MS', '15000')) || 15000,
  correlationHeader: 'X-Correlation-Id'
});
