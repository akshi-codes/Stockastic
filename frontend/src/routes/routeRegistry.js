export const routeRegistry = Object.freeze([
  { route: '/sign-in', path: '/sign-in', owner: 'Identity', visibility: 'public', authorization: 'public', deepLinkOutcome: 'success' },
  { route: '/identity/register', path: '/identity/register', owner: 'Identity', visibility: 'public', authorization: 'public', deepLinkOutcome: 'success' },
  { route: '/market/discovery', path: '/market/discovery', owner: 'Market Data', visibility: 'public', authorization: 'public', deepLinkOutcome: 'success' },
  { route: '/market/stocks/:symbol', path: '/market/stocks/:symbol', owner: 'Market Data', visibility: 'public', authorization: 'public', deepLinkOutcome: 'success' },
  { route: '/market/stocks/:symbol/history', path: '/market/stocks/:symbol/history', owner: 'Market Data', visibility: 'public', authorization: 'public', deepLinkOutcome: 'success' },
  { route: '/identity/profile', path: '/identity/profile', owner: 'Identity', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in', unauthorizedOutcome: 'sign-in', forbiddenOutcome: 'denied', unavailableOutcome: 'unavailable', notFoundOutcome: 'not-found' },
  { route: '/identity/kyc', path: '/identity/kyc', owner: 'Identity', visibility: 'protected', authorization: 'kyc', deepLinkOutcome: 'denied' },
  { route: '/admin/kyc', path: '/admin/kyc', owner: 'Identity', visibility: 'protected', authorization: 'admin', deepLinkOutcome: 'denied' },
  { route: '/trading/orders', path: '/trading/orders', owner: 'Trading', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in' },
  { route: '/trading/activity', path: '/trading/activity', owner: 'Trading', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in' },
  { route: '/portfolio', path: '/portfolio', owner: 'Portfolio', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in' },
  { route: '/portfolio/holdings', path: '/portfolio/holdings', owner: 'Portfolio', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in' },
  { route: '/portfolio/wallet', path: '/portfolio/wallet', owner: 'Portfolio', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in' },
  { route: '/demo/identity', path: '/demo/identity', owner: 'Identity', visibility: 'public', authorization: 'public', deepLinkOutcome: 'success', alias: '/sign-in', removalCriteria: 'Remove after Identity handoff migration window.' },
  { route: '/demo/market', path: '/demo/market', owner: 'Market Data', visibility: 'public', authorization: 'public', deepLinkOutcome: 'success', alias: '/market/discovery', removalCriteria: 'Remove after Market Data handoff migration window.' },
  { route: '/demo/trading', path: '/demo/trading', owner: 'Trading', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in', alias: '/trading/orders', removalCriteria: 'Remove after Trading handoff migration window.' },
  { route: '/demo/portfolio', path: '/demo/portfolio', owner: 'Portfolio', visibility: 'protected', authorization: 'authenticated', deepLinkOutcome: 'sign-in', alias: '/portfolio', removalCriteria: 'Remove after Portfolio handoff migration window.' }
].map((route) => Object.freeze({
  ...route,
  unauthorizedOutcome: route.unauthorizedOutcome || (route.visibility === 'protected' ? 'sign-in' : 'success'),
  forbiddenOutcome: route.forbiddenOutcome || (route.authorization === 'public' ? 'not-found' : 'denied'),
  unavailableOutcome: route.unavailableOutcome || 'unavailable',
  notFoundOutcome: route.notFoundOutcome || 'not-found',
})));
const matches = (pattern, path) => {
  const patternParts = pattern.split('/');
  const pathParts = path.split('/');
  return patternParts.length === pathParts.length && patternParts.every((part, index) => part.startsWith(':') || part === pathParts[index]);
};
export const findRoute = (path) => routeRegistry.find((route) => matches(route.path, path) || route.alias === path);
