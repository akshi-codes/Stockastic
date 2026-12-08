import axios from 'axios';
import { runtimeConfig } from './config';
import { normalizeError, redact } from './errorHandling';
import { sessionCoordinator } from './sessionCoordinator';

const correlationId = () => globalThis.crypto?.randomUUID?.() || `corr-${Date.now()}-${Math.random().toString(16).slice(2)}`;
export const createIdempotencyKey = () => globalThis.crypto?.randomUUID?.() || `idem-${Date.now()}-${Math.random().toString(16).slice(2)}`;
const isGatewayPath = (url = '') => url.startsWith('/') && !url.startsWith('//') && /^\/api\/v\d+\//.test(url);
const safeMethods = new Set(['get', 'head', 'options']);
let sessionLifecycle = { onExpired: () => {}, onAccessToken: () => {}, onInvalidated: () => {} };
let accessToken = null;

export const setAccessToken = (value) => { accessToken = typeof value === 'string' && value ? value : null; };
export const getAccessToken = () => accessToken;

export const gatewayClient = axios.create({
  baseURL: runtimeConfig.gatewayBaseUrl,
  timeout: runtimeConfig.requestTimeoutMs,
  withCredentials: true,
  headers: { Accept: 'application/json' }
});

export const configureSessionLifecycle = (lifecycle = {}) => {
  sessionLifecycle = { ...sessionLifecycle, ...lifecycle };
  return () => { sessionLifecycle = { onExpired: () => {}, onAccessToken: () => {}, onInvalidated: () => {} }; };
};

export const refreshSession = async () => {
  try {
    const result = await sessionCoordinator.coordinate(async () => {
      const response = await gatewayClient.request({
        method: 'POST',
        url: '/api/v1/identity/auth/refresh',
        withCredentials: true,
        skipSessionRefresh: true,
      });
      return response.data;
    });
    setAccessToken(result.accessToken);
    sessionLifecycle.onAccessToken(result);
    return result;
  } catch (error) {
    setAccessToken(null);
    sessionLifecycle.onInvalidated(error);
    throw error;
  }
};

const withoutAuthorization = (request) => {
  const source = request?.headers?.toJSON?.() || request?.headers || {};
  const headers = { ...source };
  Object.keys(headers).forEach((key) => {
    if (key.toLowerCase() === 'authorization') delete headers[key];
    if (['common', 'get', 'head', 'options'].includes(key.toLowerCase()) && headers[key] && typeof headers[key] === 'object') {
      headers[key] = Object.fromEntries(Object.entries(headers[key]).filter(([nested]) => nested.toLowerCase() !== 'authorization'));
    }
  });
  return { ...request, headers, _sessionRetry: true };
};

gatewayClient.interceptors.request.use((config) => {
  const url = config.url || '';
  if (url && !isGatewayPath(url)) {
    return Promise.reject(new Error('Gateway requests must use a relative Gateway path.'));
  }
  config.headers = config.headers || {};
  config.headers[runtimeConfig.correlationHeader] = config.headers[runtimeConfig.correlationHeader] || correlationId();
  if (accessToken && !config.headers.Authorization) config.headers.Authorization = `Bearer ${accessToken}`;
  return config;
});

gatewayClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const original = error?.config;
    const status = error?.response?.status;
    const method = String(original?.method || 'get').toLowerCase();
    if (status === 401 && original && !original.skipSessionRefresh) {
      if (!original._sessionRetry && safeMethods.has(method)) {
        try {
          const recovered = await refreshSession();
          if (!recovered.leader && original.url !== '/api/v1/identity/me') {
            await gatewayClient.request({ method: 'GET', url: '/api/v1/identity/me', skipSessionRefresh: true, _sessionRetry: true });
          }
          return gatewayClient.request(withoutAuthorization(original));
        } catch {
          // The invalidation callback owns sign-out; expose only the safe error below.
        }
      }
      sessionLifecycle.onExpired();
    }
    const safe = redact(normalizeError(error));
    error.safe = safe;
    return Promise.reject(error);
  }
);

export async function gatewayRequest(config) {
  try {
    return (await gatewayClient.request({ ...config, withCredentials: true })).data;
  } catch (error) {
    throw error.safe || redact(normalizeError(error));
  }
}
