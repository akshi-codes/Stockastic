import { AsyncState } from '../../../components/feedback/AsyncState';
import { Confirmation } from '../../../components/ui/Confirmation';
import { useState } from 'react';
import { FormError } from '../../../components/accessibility/FormError';
import { FocusManager } from '../../../components/accessibility/FocusManager';
import { StatusAnnouncement } from '../../../components/accessibility/StatusAnnouncement';
import { tradingApi } from '../api';

const safePreviewMessage = (error) => error?.message || 'The preview could not be completed safely.';

export function OrderScreen({ state = 'success', order = {}, previewState = 'idle', previewError, onPreview, onRetry, onConfirm = () => {}, authoritativeResult }) {
  const [request, setRequest] = useState(order);
  const [localPreview, setLocalPreview] = useState({ status: 'idle', data: null, error: null });
  const effectivePreviewState = previewState === 'idle' ? localPreview.status : previewState;
  const effectivePreviewError = previewState === 'idle' ? localPreview.error : previewError;
  const isPreviewBlocked = ['loading', 'account-ineligible', 'stock-not-tradable', 'not-found', 'unavailable', 'failure'].includes(effectivePreviewState);
  const runPreview = async (value) => {
    if (onPreview) { onPreview(value); return; }
    setRequest(value);
    setLocalPreview({ status: 'loading', data: null, error: null });
    try {
      const data = await tradingApi.previewOrder(value);
      setLocalPreview({ status: 'success', data, error: null });
    } catch (error) {
      setLocalPreview({ status: error?.category === 'validation' ? 'validation' : error?.code === 'TRADING_ACCOUNT_INELIGIBLE' ? 'account-ineligible' : error?.code === 'STOCK_NOT_TRADABLE' ? 'stock-not-tradable' : error?.code === 'STOCK_NOT_FOUND' ? 'not-found' : error?.code === 'ELIGIBILITY_DEPENDENCY_UNAVAILABLE' ? 'unavailable' : 'failure', data: null, error });
    }
  };
  const submitPreview = (event) => { event.preventDefault(); if (!isPreviewBlocked) runPreview(request); };
  const retryPreview = () => onRetry ? onRetry() : runPreview(request);
  return <AsyncState state={state} onRetry={onRetry}>
    <article aria-labelledby="order-title">
      <h2 id="order-title">Order preview</h2>
      <p>Preview the order before deciding whether to submit it.</p>
      <form onSubmit={submitPreview} noValidate>
        <label htmlFor="preview-stock-id">Stock ID</label>
        <input id="preview-stock-id" name="stockId" value={request.stockId || ''} onChange={(event) => setRequest({ ...request, stockId: event.target.value })} aria-describedby="preview-stock-error" />
        <FormError id="preview-stock-error" message={effectivePreviewState === 'validation' ? safePreviewMessage(effectivePreviewError) : undefined} />
        <label htmlFor="preview-quantity">Quantity</label>
        <input id="preview-quantity" name="quantity" value={request.quantity || ''} onChange={(event) => setRequest({ ...request, quantity: event.target.value })} aria-describedby="preview-quantity-error" />
        <FormError id="preview-quantity-error" message={effectivePreviewState === 'validation' ? safePreviewMessage(effectivePreviewError) : undefined} />
        <button type="submit" disabled={state === 'pending' || effectivePreviewState === 'loading'} aria-disabled={isPreviewBlocked}>{effectivePreviewState === 'loading' ? 'Previewing…' : 'Preview order'}</button>
      </form>
      <FocusManager target={effectivePreviewState === 'validation' ? 'preview-stock-id' : undefined} />
      <StatusAnnouncement><span id="preview-status">{effectivePreviewState === 'loading' ? 'Checking eligibility…' : effectivePreviewState === 'success' ? 'Preview ready. No order has been submitted.' : isPreviewBlocked && effectivePreviewState !== 'validation' ? safePreviewMessage(effectivePreviewError) : ''}</span></StatusAnnouncement>
      {['unavailable', 'failure'].includes(effectivePreviewState) && <button type="button" onClick={retryPreview} aria-describedby="preview-status">Retry preview</button>}
      {effectivePreviewState === 'success' && (authoritativeResult || localPreview.data) && <p id="preview-result">Preview received. Submission remains a separate action.</p>}
      {previewState === 'review' && <Confirmation title="Confirm order" effect={`Submit ${order?.quantity || 0} shares.`} onCancel={() => {}} onConfirm={onConfirm} />}
    </article>
  </AsyncState>;
}
