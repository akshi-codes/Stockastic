const asDate = (value) => value instanceof Date ? value : new Date(value);
export const isValidDate = (value) => !Number.isNaN(asDate(value).getTime());
export const formatDate = (value, options = { dateStyle: 'medium' }) => isValidDate(value) ? new Intl.DateTimeFormat('en-IN', options).format(asDate(value)) : '—';
export const formatDateTime = (value, options = { dateStyle: 'medium', timeStyle: 'short' }) => formatDate(value, options);
export const formatRelativeDate = (value, now = new Date()) => {
  if (!isValidDate(value)) return '—';
  const days = Math.round((asDate(value).getTime() - now.getTime()) / 86_400_000);
  return new Intl.RelativeTimeFormat('en', { numeric: 'auto' }).format(days, 'day');
};
