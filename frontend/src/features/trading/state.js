export const PREVIEW_STATES = Object.freeze(['idle', 'loading', 'success', 'validation', 'account-ineligible', 'stock-not-tradable', 'not-found', 'unavailable', 'failure']);
export const tradingState = Object.freeze({ status: 'not-yet-loaded', preview: { status: 'idle', data: null, error: null, correlationId: null }, mutation: { status: 'idle', submitted: false, authoritativeResult: null, error: null }, data: null });
export const beginPreview = (state) => ({ ...state, preview: { ...state.preview, status: 'loading', error: null } });
export const completePreview = (state, data) => ({ ...state, preview: { status: 'success', data, error: null, correlationId: data?.correlationId || null } });
export const rejectPreview = (state, error) => ({ ...state, preview: { ...state.preview, status: previewStateForError(error), error, correlationId: error?.correlationId || null } });
export const previewStateForError = (error = {}) => {
  if (error.code === 'TRADING_ACCOUNT_INELIGIBLE') return 'account-ineligible';
  if (error.code === 'STOCK_NOT_TRADABLE') return 'stock-not-tradable';
  if (error.code === 'STOCK_NOT_FOUND') return 'not-found';
  if (error.code === 'ELIGIBILITY_DEPENDENCY_UNAVAILABLE' || error.status >= 500 || !error.status) return 'unavailable';
  if (error.status === 400) return 'validation';
  return 'failure';
};
export const canSubmit = (state) => state.mutation.status === 'idle' && !state.mutation.submitted;
export const beginMutation = (state) => canSubmit(state) ? { ...state, mutation: { ...state.mutation, status: 'pending', submitted: true } } : state;
export const completeMutation = (state, authoritativeResult) => ({ ...state, mutation: { ...state.mutation, status: 'success', authoritativeResult } });
export const rejectMutation = (state, error) => ({ ...state, mutation: { ...state.mutation, status: 'failure', error } });
