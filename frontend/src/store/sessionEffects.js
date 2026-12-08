import {
  configureSessionLifecycle,
  gatewayRequest,
  setAccessToken,
} from '../api/gatewayClient';
import { sessionCoordinator } from '../api/sessionCoordinator';
import { normalizeCurrentUser } from './sessionModel';
import {
  anonymous,
  authenticated,
  expired,
  revoked,
  signedOut,
  unavailable,
} from './sessionSlice';

let bootstrapPromise = null;
const currentGeneration = () => sessionCoordinator.generation();

export const hydrateCurrentUser = async (
  dispatch,
  request = () => gatewayRequest({ method: 'GET', url: '/api/v1/identity/me' }),
  generation = currentGeneration(),
) => {
  const normalized = normalizeCurrentUser(await request());
  if (generation !== currentGeneration()) return null;
  dispatch(authenticated({ ...normalized, generation, lastCheckedAt: new Date().toISOString() }));
  return normalized.user;
};

export const recoverSession = async (dispatch, accessResponse, request) => {
  setAccessToken(accessResponse?.accessToken);
  if (!accessResponse?.accessToken) {
    dispatch(anonymous({ generation: currentGeneration() }));
    return null;
  }
  return hydrateCurrentUser(dispatch, request);
};

export const bootstrapSession = (
  dispatch,
  request = () => gatewayRequest({ method: 'GET', url: '/api/v1/identity/me' }),
) => {
  if (bootstrapPromise) return bootstrapPromise;
  const generation = currentGeneration();
  bootstrapPromise = (async () => {
    try {
      return await hydrateCurrentUser(dispatch, request, generation);
    } catch (error) {
      if (generation !== currentGeneration()) return null;
      if (error?.status === 401) dispatch(expired({ generation }));
      else if (error?.status === 403) dispatch(revoked({ generation }));
      else dispatch(unavailable({ generation }));
      return null;
    }
  })();
  return bootstrapPromise;
};

export const resetSessionBootstrapForTests = () => { bootstrapPromise = null; };

export const handleSessionStatus = (dispatch, status) =>
  status === 401
    ? dispatch(expired({ generation: currentGeneration() }))
    : status === 403
      ? dispatch(revoked({ generation: currentGeneration() }))
      : status >= 500
        ? dispatch(unavailable({ generation: currentGeneration() }))
        : null;

export const clearSession = (dispatch, { broadcast = true } = {}) => {
  const generation = broadcast ? sessionCoordinator.invalidate() : currentGeneration();
  setAccessToken(null);
  return dispatch(signedOut({ generation }));
};

export const logoutSession = async (
  dispatch,
  request = () => gatewayRequest({ method: 'POST', url: '/api/v1/identity/auth/logout' }),
) => {
  try {
    await request();
  } finally {
    clearSession(dispatch);
  }
};

export const configureSessionEffects = (dispatch) => configureSessionLifecycle({
  onExpired: () => dispatch(expired({ generation: currentGeneration() })),
  onInvalidated: () => clearSession(dispatch),
  onAccessToken: () => {},
});

export const listenForSessionInvalidation = (dispatch) => {
  try {
    return sessionCoordinator.subscribe((message) => {
      if (message.type === 'session-invalidated' || message.type === 'refresh-failed') {
        setAccessToken(null);
        dispatch(signedOut({ generation: message.generation }));
      }
    });
  } catch {
    return () => {};
  }
};
