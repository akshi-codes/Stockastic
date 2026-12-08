const ROLES = new Set(['INVESTOR', 'ADMIN', 'REVIEWER']);
const KYC = new Set(['APPROVED', 'PENDING', 'NOT_SUBMITTED', 'REJECTED']);
const REQUIRED_FIELDS = ['userId', 'role', 'accountStatus', 'kycStatus', 'tradingEligible', 'reviewRequired'];

export function normalizeCurrentUser(value) {
  if (!value || typeof value !== 'object' || !REQUIRED_FIELDS.every((field) => Object.hasOwn(value, field))) {
    throw new TypeError('Invalid current-user response');
  }
  const role = String(value.role || '').toUpperCase();
  if (!value.userId || !ROLES.has(role) || value.accountStatus !== 'ACTIVE') throw new TypeError('Unsupported current-user identity');
  if (role === 'INVESTOR') {
    if (!KYC.has(value.kycStatus) || typeof value.tradingEligible !== 'boolean' || typeof value.reviewRequired !== 'boolean') {
      throw new TypeError('Invalid investor session context');
    }
  } else if (value.kycStatus !== null || value.tradingEligible !== null || value.reviewRequired !== null) {
    throw new TypeError('Invalid privileged session context');
  }
  const user = {
    userId: value.userId,
    role,
    accountStatus: value.accountStatus,
    kycStatus: value.kycStatus,
    tradingEligible: value.tradingEligible,
    reviewRequired: value.reviewRequired,
  };
  const claims = [role === 'ADMIN' ? 'admin' : null, role === 'INVESTOR' && value.tradingEligible ? 'kyc' : null].filter(Boolean);
  return { user, claims };
}

export function accessTokenFrom(value) {
  if (!value || typeof value.accessToken !== 'string' || !value.accessToken || value.tokenType !== 'Bearer') {
    throw new TypeError('Invalid access-token response');
  }
  return value.accessToken;
}
