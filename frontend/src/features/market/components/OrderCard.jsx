import { useCallback, useEffect, useRef, useState } from "react";
import { Card } from "../../../components/ui/card";
import { Button } from "../../../components/ui/button";
import { tradingApi } from "../../trading/api";
import { formatQuotePrice } from "../state";
const listingExchange = (symbol) =>
  symbol?.toUpperCase().endsWith(".NS")
    ? "NSE"
    : symbol?.toUpperCase().endsWith(".BO")
      ? "BSE"
      : null;
/** Keeps order intent local until the protected Trading preview supplies authoritative amounts. */
export function OrderCard({ quote, authenticated = false }) {
  const [side, setSide] = useState("BUY");
  const [orderType, setOrderType] = useState("MARKET");
  const [quantity, setQuantity] = useState("1");
  const [limitPrice, setLimitPrice] = useState("");
  const [preview, setPreview] = useState({
    status: "idle",
    data: null,
    error: null,
  });
  const previewRequestId = useRef(0);
  useEffect(() => {
    previewRequestId.current += 1;
    setSide("BUY");
    setOrderType("MARKET");
    setQuantity("1");
    setLimitPrice("");
    setPreview({ status: "idle", data: null, error: null });
    return () => {
      previewRequestId.current += 1;
    };
  }, [quote?.stockId]);

  const updateDraft = (setter, value) => {
    previewRequestId.current += 1;
    setter(value);
    setPreview({ status: "idle", data: null, error: null });
  };
  const stepQuantity = (step) => {
    const current = Number(quantity);
    const next = Math.max(1, (Number.isSafeInteger(current) ? current : 1) + step);
    updateDraft(setQuantity, String(next));
  };
  const loadPreview = useCallback(async () => {
    if (!authenticated || !quote?.stockId) return;
    const activeRequest = ++previewRequestId.current;
    setPreview({ status: "loading", data: null, error: null });
    try {
      const data = await tradingApi.previewOrder({
        stockId: quote.stockId,
        side,
        orderType,
        quantity: Number(quantity),
        limitPrice: orderType === "LIMIT" ? Number(limitPrice) : null,
      });
      if (activeRequest !== previewRequestId.current) return;
      setPreview({ status: "success", data, error: null });
    } catch (error) {
      if (activeRequest !== previewRequestId.current) return;
      setPreview({
        status: "failure",
        data: null,
        error: error?.message || "Order preview is temporarily unavailable.",
      });
    }
  }, [authenticated, limitPrice, orderType, quantity, quote?.stockId, side]);

  useEffect(() => {
    const numericQuantity = Number(quantity);
    const numericLimitPrice = Number(limitPrice);
    if (
      !authenticated ||
      !quote?.stockId ||
      !Number.isSafeInteger(numericQuantity) ||
      numericQuantity < 1 ||
      (orderType === "LIMIT" &&
        (!Number.isFinite(numericLimitPrice) || numericLimitPrice <= 0))
    )
      return undefined;

    const timer = window.setTimeout(loadPreview, 300);
    return () => {
      window.clearTimeout(timer);
      previewRequestId.current += 1;
    };
  }, [
    authenticated,
    limitPrice,
    loadPreview,
    orderType,
    quantity,
    quote?.stockId,
  ]);

  const requestPreview = (event) => {
    event.preventDefault();
    loadPreview();
  };
  const signInUrl = `/sign-in?returnTo=${encodeURIComponent(`/market/stocks/${encodeURIComponent(quote?.symbol || "")}`)}`;
  const currency = preview.data?.currency || quote?.currency || "INR";
  const estimateValue = (value) =>
    preview.status === "success"
      ? formatQuotePrice(value, currency)
      : preview.status === "loading"
        ? "Calculating…"
        : authenticated
          ? "Not available"
          : "Sign in to preview";

  return (
    <Card className={`detail-order-card order-side-${side.toLowerCase()}`} aria-labelledby="detail-order-title">
      <div className="detail-order-heading">
        <h2 id="detail-order-title">Order preview</h2>
        <p className="detail-order-instrument">
          <strong>{quote?.name || "Selected stock"}</strong>
          {listingExchange(quote?.symbol) && (
            <span>({listingExchange(quote.symbol)})</span>
          )}
        </p>
      </div>
      <form onSubmit={requestPreview}>
        <div
          className="detail-order-toggle"
          role="group"
          aria-label="Order side"
        >
          {["BUY", "SELL"].map((value) => (
            <button
              key={value}
              type="button"
              className={side === value ? "is-selected" : ""}
              aria-pressed={side === value}
              onClick={() => updateDraft(setSide, value)}
            >
              {value === "BUY" ? "Buy" : "Sell"}
            </button>
          ))}
        </div>
        <fieldset className="detail-order-type">
          <legend>Order type</legend>
          {["MARKET", "LIMIT"].map((value) => (
            <label key={value}>
              <input
                type="radio"
                name="detail-order-type"
                value={value}
                checked={orderType === value}
                onChange={() => updateDraft(setOrderType, value)}
              />
              {value === "MARKET" ? "Market" : "Limit"}
            </label>
          ))}
        </fieldset>
        <div className="detail-order-field">
          <label htmlFor="detail-order-quantity">Quantity</label>
          <div className="detail-quantity-control">
            <button type="button" aria-label="Decrease quantity" disabled={Number(quantity) <= 1} onClick={() => stepQuantity(-1)}><img src="/assets/icons/minus.svg" alt="" /></button>
            <input
              id="detail-order-quantity"
              type="number"
              inputMode="numeric"
              min="1"
              step="1"
              required
              value={quantity}
              onChange={(event) => updateDraft(setQuantity, event.target.value)}
            />
            <button type="button" aria-label="Increase quantity" onClick={() => stepQuantity(1)}><img src="/assets/icons/plus.svg" alt="" /></button>
          </div>
        </div>
        {orderType === "LIMIT" && (
          <div className="detail-limit-reveal">
          <label className="detail-order-field" htmlFor="detail-order-limit">
            <span>Limit price ({quote?.currency || "INR"})</span>
            <input
              id="detail-order-limit"
              type="number"
              inputMode="decimal"
              min="0.01"
              step="0.01"
              required
              value={limitPrice}
              onChange={(event) =>
                updateDraft(setLimitPrice, event.target.value)
              }
            />
          </label>
          </div>
        )}
        <dl
          className="detail-order-preview"
          aria-label="Indicative order estimate"
        >
          <div>
            <dt>Latest quote price</dt>
            <dd>
              {formatQuotePrice(
                preview.data?.indicativePrice ?? quote?.lastPrice,
                currency,
              )}
            </dd>
          </div>
          <div>
            <dt>Estimated value</dt>
            <dd>{estimateValue(preview.data?.estimatedAmount)}</dd>
          </div>
          <div>
            <dt>Charges (est.)</dt>
            <dd>{estimateValue(preview.data?.charges)}</dd>
          </div>
          <div className="detail-order-total">
            <dt>Approximate total</dt>
            <dd>{estimateValue(preview.data?.totalDebitOrCredit)}</dd>
          </div>
        </dl>
        <p className="detail-order-explainer">
          Trading supplies the estimate after checking order eligibility. No
          order is placed.
        </p>
        <p className="detail-order-status" role="status" aria-live="polite">
          {preview.status === "loading"
            ? "Checking order preview…"
            : preview.status === "success"
              ? "Preview ready. No order has been placed."
              : preview.status === "failure"
                ? preview.error
                : ""}
        </p>
        {authenticated ? (
          <Button
            type="submit"
            disabled={!quote?.stockId || preview.status === "loading"}
          >
            {preview.status === "loading"
              ? "Updating estimate…"
              : preview.status === "success"
                ? "Refresh estimate"
                : `Preview ${side.toLowerCase()} order`}
          </Button>
        ) : (
          <a className="detail-order-signin" href={signInUrl}>
            Sign in to preview order
          </a>
        )}
        {!quote?.stockId && (
          <p className="detail-order-explainer">
            Order preview is unavailable for this listing.
          </p>
        )}
      </form>
    </Card>
  );
}
