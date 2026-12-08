export const sessionTransitions = [['bootstrapping', 'anonymous'], ['bootstrapping', 'authenticated'], ['authenticated', 'expired'], ['expired', 'authenticated'], ['authenticated', 'revoked'], ['revoked', 'signed-out'], ['authenticated', 'signed-out']];
export const cookieSession = (status = 'authenticated') => ({ status, cookieBound: true, storage: 'httpOnly-cookie' });
export const transitionSession = (current, next) => sessionTransitions.some(([from, to]) => from === current && to === next);

export const investorCurrentUser = Object.freeze({
  userId: '11111111-1111-1111-1111-111111111111',
  role: 'INVESTOR',
  accountStatus: 'ACTIVE',
  kycStatus: 'APPROVED',
  tradingEligible: true,
  reviewRequired: false,
});

export const adminCurrentUser = Object.freeze({
  userId: '22222222-2222-2222-2222-222222222222',
  role: 'ADMIN',
  accountStatus: 'ACTIVE',
  kycStatus: null,
  tradingEligible: null,
  reviewRequired: null,
});

export const reviewerCurrentUser = Object.freeze({
  userId: '33333333-3333-3333-3333-333333333333',
  role: 'REVIEWER',
  accountStatus: 'ACTIVE',
  kycStatus: null,
  tradingEligible: null,
  reviewRequired: null,
});

export const refreshedSession = Object.freeze({
  accessToken: 'replacement-access-token',
  tokenType: 'Bearer',
  expiresIn: 900,
  user: Object.freeze({
    userId: investorCurrentUser.userId,
    role: investorCurrentUser.role,
    status: investorCurrentUser.accountStatus,
  }),
});

export const sessionError = (status, code) => ({
  response: {
    status,
    data: { code, message: 'Safe session error', fieldErrors: [] },
  },
  config: { headers: { 'X-Correlation-Id': 'test-correlation' } },
});
