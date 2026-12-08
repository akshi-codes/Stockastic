import { Card } from "../../../components/ui/card";
import { Skeleton } from "../../../components/ui/skeleton";
import { QUOTE_ANNOUNCEMENTS, QUOTE_STATISTICS, QUOTE_TEXT } from "../quoteConstants";
import {
  formatQuoteNumber, formatQuotePrice, formatQuoteTimestamp,
  isRetryableQuoteError, quoteErrorMessage, quoteFreshnessText,
} from "../state";
const publicTicker = (symbol) => symbol?.split(".")[0] || symbol;
const marketStatusText = (status) => ({ OPEN: "Market open", CLOSED: "Market closed", PRE_MARKET: "Pre-market", POST_MARKET: "Post-market" })[status] || "Market status unavailable";
/** Presents the selected stock's one-time Gateway quote snapshot and its unavailable chart state. */
export function QuotePresentation({
  symbol = "",
  quote = null,
  stock = null,
  status = "loading",
  error = null,
  onRetry,
}) {
  const name = quote?.name || symbol.toUpperCase();
  const currency = quote?.currency || "INR";
  const change = quote?.changeAmount;
  const changePercent = quote?.changePercent;
  const changeText =
    change == null
      ? QUOTE_TEXT.missingValue
      : `${change >= 0 ? "+" : "-"}${formatQuoteNumber(Math.abs(change), { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  const percentText =
    changePercent == null
      ? null
      : `${changePercent >= 0 ? "+" : ""}${formatQuoteNumber(changePercent, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}%`;
  const exchange = quote?.market;
  const canRetry = isRetryableQuoteError(error) && status !== "loading";
  const announcement =
    status === "loading"
      ? QUOTE_ANNOUNCEMENTS.loading
      : quote?.freshness === "DELAYED" || status === "stale"
        ? `${QUOTE_ANNOUNCEMENTS.delayedPrefix} ${formatQuoteTimestamp(quote.providerTimestampUtc)}`
        : status === "success"
          ? QUOTE_ANNOUNCEMENTS.loaded
          : status === "unavailable" && quote
            ? QUOTE_ANNOUNCEMENTS.unavailable
            : canRetry
              ? QUOTE_ANNOUNCEMENTS.retryAvailable
              : ["failure", "unavailable", "denied", "rateLimited"].includes(
                    status,
                  )
                ? quoteErrorMessage(error)
                : "";

  return (
    <>
      <p
        className="sr-only"
        role="status"
        aria-live="polite"
        aria-atomic="true"
      >
        {announcement}
      </p>
      {status === "loading" && (
        <h1 id="stock-detail-title" className="sr-only">{name}</h1>
      )}
      {status === "loading" && <p className="quote-loading">{QUOTE_TEXT.loading}</p>}
      {status === "loading" && (
        <div className="detail-loading" aria-hidden="true">
          <Card className="detail-loading-hero">
            <div className="detail-loading-identity">
              <Skeleton className="detail-loading-monogram" />
              <div className="detail-loading-company">
                <Skeleton className="detail-loading-overline" />
                <Skeleton className="detail-loading-name" />
                <div className="detail-loading-badges">
                  <Skeleton />
                  <Skeleton />
                  <Skeleton />
                </div>
              </div>
            </div>
            <div className="detail-loading-price">
              <Skeleton className="detail-loading-label" />
              <Skeleton className="detail-loading-value" />
              <Skeleton className="detail-loading-change" />
              <Skeleton className="detail-loading-meta" />
            </div>
          </Card>
          <Card className="detail-loading-summary">
            {QUOTE_STATISTICS.map(([field]) => (
              <div key={field}>
                <Skeleton className="detail-loading-label" />
                <Skeleton className="detail-loading-stat" />
              </div>
            ))}
          </Card>
          <Card className="detail-loading-chart">
            <div className="detail-loading-chart-heading">
              <Skeleton className="detail-loading-chart-title" />
              <Skeleton className="detail-loading-chart-filter" />
            </div>
            <div className="detail-loading-chart-area" />
          </Card>
        </div>
      )}
      {["failure", "unavailable", "denied", "rateLimited"].includes(status) &&
        !quote && (
          <Card className="detail-error" role="alert">
            <h1 id="stock-detail-title">Quote unavailable</h1>
            <p>{quoteErrorMessage(error)}</p>
            {canRetry && (
              <button type="button" onClick={onRetry}>
                {QUOTE_TEXT.retry}
              </button>
            )}
          </Card>
        )}
      {quote && (
        <>
          <Card className={`detail-hero quote-state-${status}`}>
            <div className="detail-identity">
              <div className="detail-identity-copy">
                <h1 id="stock-detail-title">{name}</h1>
                <div className="detail-listing">
                  <strong>{publicTicker(quote.symbol)}</strong>
                  {exchange && <span>{exchange}</span>}
                  {stock?.sector && <span>{stock.sector}</span>}
                  {stock?.instrumentType && <span>{stock.instrumentType}</span>}
                </div>
              </div>
            </div>
            <div className="detail-quote">
              <span className="detail-field-label">Latest price</span>
              <strong
                aria-label={
                  quote.lastPrice == null ? "Price unavailable" : undefined
                }
              >
                {formatQuotePrice(quote.lastPrice, currency)}
              </strong>
              <div
                className={`detail-change ${change == null ? "quote-missing" : change >= 0 ? "market-up" : "market-down"}`}
                aria-label={change == null ? "Price change unavailable" : `Price change ${changeText}${percentText ? `, ${percentText}` : ""}`}
              >
                {change != null && <span className={`detail-change-arrow ${change >= 0 ? "is-up" : "is-down"}`} aria-hidden="true" />}
                <span>{changeText}</span>
                {percentText && <span>{percentText}</span>}
              </div>
              <div className="detail-snapshot-meta">
                <span className={`detail-freshness detail-freshness-${quote.freshness?.toLowerCase() || "unavailable"}`}>
                  {quote.freshness === "LIVE"
                    ? "Current"
                    : quoteFreshnessText(quote.freshness)}{" "}
                  snapshot
                </span>
                <span className="detail-market-status">{marketStatusText(quote.marketStatus)}</span>
              </div>
              <small>
                {QUOTE_TEXT.timestamp}:{" "}
                <time dateTime={quote.providerTimestampUtc || undefined}>
                  {formatQuoteTimestamp(quote.providerTimestampUtc)}
                </time>
              </small>
            </div>
            {(status === "stale" || status === "unavailable") && (
              <p className="detail-quote-notice" role="note">
                <img src={`/assets/icons/${status === "stale" ? "warning" : "info"}.svg`} alt="" aria-hidden="true" />
                {status === "stale" ? QUOTE_TEXT.stale : QUOTE_TEXT.unavailable}
              </p>
            )}
          </Card>
          <Card className="stats-panel" aria-label="Quote details">
            <h2>Market statistics</h2>
            <dl className="stats-grid">
              {QUOTE_STATISTICS.map(([field, label]) => (
                <div key={field}>
                  <dt>{label}</dt>
                  <dd>
                    {field === "volume"
                      ? formatQuoteNumber(quote[field])
                      : formatQuotePrice(quote[field], currency)}
                  </dd>
                </div>
              ))}
            </dl>
          </Card>
          <Card
            className="detail-chart-panel"
            aria-labelledby="detail-chart-title"
          >
            <div className="detail-section-heading">
              <h2 id="detail-chart-title">Price chart</h2>
              <span className="detail-chart-availability">Unavailable</span>
            </div>
            <div className="detail-chart-empty">
              <div className="detail-chart-icon" aria-hidden="true">
                <img src="/assets/icons/chart-bar-x.svg" alt="" />
              </div>
              <h3>Chart history unavailable</h3>
              <p>
                Chart and historical prices are unavailable in this view. The
                quote above is a single snapshot at the source time shown.
              </p>
            </div>
          </Card>
        </>
      )}
    </>
  );
}

