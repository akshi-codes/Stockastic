export function normalizeClientError(error) {
  const status = error?.response?.status ?? error?.status;
  const code = error?.response?.data?.code ?? error?.code;
  const message = error?.response?.data?.message ?? error?.message ?? 'Something went wrong.';
  const retryable = !status || status >= 500 || status === 408 || status === 429;
  return { status, code, message, retryable };
}
