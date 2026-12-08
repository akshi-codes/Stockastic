const SAFE_PATH = /^\/(?:[a-z0-9-]+\/)*[a-z0-9:_-]+$/i;
export function safeReturnDestination(value, fallback = '/market/discovery') {
  if (typeof value !== 'string' || !value.startsWith('/') || value.startsWith('//') || value.includes('://')) return fallback;
  const path = value.split(/[?#]/)[0];
  return SAFE_PATH.test(path) && !path.startsWith('/api/') ? path : fallback;
}
export const demoAliases = Object.freeze({ '/demo/identity': '/sign-in', '/demo/market': '/market/discovery', '/demo/trading': '/trading/orders', '/demo/portfolio': '/portfolio' });
export const resolveDemoAlias = (path) => demoAliases[path] || null;
export function signInDestination(pathname, search = '') {
  const requested = new globalThis.URLSearchParams(search).get('returnTo');
  return safeReturnDestination(requested || pathname);
}

export function authenticatedDestination(user, search = '') {
  const requested = new globalThis.URLSearchParams(search).get('returnTo');
  const role = String(user?.role || '').toUpperCase();
  const fallback = role === 'ADMIN' ? '/admin/kyc' : '/market/discovery';
  const candidate = safeReturnDestination(requested, fallback);
  if (candidate === '/admin/kyc' && role !== 'ADMIN') return fallback;
  return candidate;
}
