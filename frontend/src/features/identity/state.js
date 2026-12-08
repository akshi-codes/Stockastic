export const identityState = Object.freeze({ profile: 'not-yet-loaded', kyc: 'not-yet-loaded', validationErrors: {}, data: null });
export const identityStates = Object.freeze(['loading', 'success', 'empty', 'validation', 'denied', 'unavailable', 'failure']);
export const createIdentityState = (patch = {}) => ({ ...identityState, ...patch });
export const isIdentityMutationAllowed = (state) => state?.kyc !== 'validation' && state?.kyc !== 'denied' && state?.kyc !== 'loading';
