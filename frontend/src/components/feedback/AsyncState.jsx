import { StateMessage } from './StateMessage';
import { EmptyState } from './EmptyState';
import { ErrorState } from './ErrorState';
import { LoadingState } from './LoadingState';

const labels = {
  loading: ['Loading', 'Please wait.'],
  success: ['Ready', ''],
  empty: ['No data', 'There are no records to show.'],
  validation: ['Check your input', 'Correct the highlighted fields.'],
  denied: ['Access denied', 'You do not have permission to view this content.'],
  unavailable: ['Temporarily unavailable', 'Please retry later or contact support.'],
  uncertain: ['Status unknown', 'Check the authoritative result before retrying.'],
  rateLimited: ['Too many attempts', 'Wait before trying again.'],
  failure: ['Something went wrong', 'Please retry or contact support.'],
  delayed: ['Delayed', 'The latest information has not arrived yet.'],
  stale: ['Possibly stale', 'The displayed information may need an approved refresh.'],
  'not-yet-loaded': ['Not yet loaded', 'Wallet information has not loaded yet.'],
  zero: ['Zero balance', 'The authoritative balance is zero.'],
};

export function AsyncState({ state, children, onRetry, retryLabel = 'Retry', affectedRegion = 'content' }) {
  if (state === 'success') return typeof children === 'function' ? children() : children;

  const [title, message] = labels[state] || labels.failure;
  const canRetry = ['unavailable', 'uncertain', 'failure'].includes(state) && typeof onRetry === 'function';
  if (state === 'loading') return <LoadingState label={title} description={message} />;
  if (state === 'empty') return <EmptyState title={title} description={message} />;
  if (state === 'failure' && canRetry) return <ErrorState title={title} description={message} onRetry={onRetry} retryLabel={retryLabel} />;
  return (
    <StateMessage
      title={title}
      message={message}
      action={canRetry ? retryLabel : undefined}
      onAction={onRetry}
      affectedRegion={affectedRegion}
      role={state === 'failure' || state === 'validation' || state === 'uncertain' ? 'alert' : 'status'}
      tone={state === 'zero' ? 'success' : 'info'}
    />
  );
}
