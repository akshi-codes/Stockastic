import { gatewayRequest } from '../../api/gatewayClient';

export const identityApi = Object.freeze({
  login: (payload) => gatewayRequest({ method: 'POST', url: '/api/v1/identity/auth/login', data: payload, skipSessionRefresh: true }),
  register: (payload) => gatewayRequest({ method: 'POST', url: '/api/v1/identity/auth/register', data: payload }),
  registrationPolicy: () => gatewayRequest({ method: 'GET', url: '/api/v1/identity/auth/registration-policy' }),
  registrationStatus: (email, mobile) => gatewayRequest({ method: 'GET', url: `/api/v1/identity/auth/registration-status?email=${encodeURIComponent(email)}&mobile=${encodeURIComponent(mobile)}` }),
  session: () => gatewayRequest({ method: 'GET', url: '/api/v1/identity/me' }),
  profile: () => gatewayRequest({ method: 'GET', url: '/api/v1/identity/profile' }),
  verifyPan: (payload) => gatewayRequest({ method: 'POST', url: '/api/v1/identity/kyc/pan/verify', data: payload }),
  submitKyc: (payload) => gatewayRequest({ method: 'POST', url: '/api/v1/identity/kyc/application/submit', data: payload }),
});

export const identityPresentation = (response) => ({
  profile: response?.profile ?? response ?? null,
  state: response ? (response.profile || response.displayName ? 'success' : 'empty') : 'empty',
});
