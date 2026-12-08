import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation, useParams } from "react-router-dom";
import { useSelector } from "react-redux";
import {
  Breadcrumb, BreadcrumbItem, BreadcrumbLink, BreadcrumbList,
  BreadcrumbPage, BreadcrumbSeparator,
} from "../../../components/ui/breadcrumb";
import { selectSessionStatus } from "../../../store/sessionSlice";
import { marketApi } from "../api";
import { OrderCard } from "../components/OrderCard";
import { QuotePresentation } from "../components/QuotePresentation";
import { quoteErrorStatus, quoteViewState } from "../state";

/** Loads and coordinates the one-time quote snapshot for the selected listing. */
export function StockDetailScreen() {
  const { symbol = "" } = useParams();
  const location = useLocation();
  const [quote, setQuote] = useState(null);
  const [status, setStatus] = useState("loading");
  const [error, setError] = useState(null);
  const requestId = useRef(0);
  const authenticated = useSelector(selectSessionStatus) === "authenticated";

  const load = useCallback(async () => {
    const activeRequest = ++requestId.current;
    setQuote(null);
    setStatus("loading");
    setError(null);
    try {
      const data = await marketApi.quote(symbol);
      if (activeRequest !== requestId.current) return;
      setQuote(data);
      setStatus(quoteViewState(data));
    } catch (requestError) {
      if (activeRequest !== requestId.current) return;
      setQuote(null);
      setError(requestError);
      setStatus(quoteErrorStatus(requestError));
    }
  }, [symbol]);

  useEffect(() => {
    load();
    return () => { requestId.current += 1; };
  }, [load]);

  const name = quote?.name || symbol.toUpperCase();
  return (
    <div className="market-page">
      <main className="market-content stock-detail-page" aria-labelledby="stock-detail-title"
        aria-busy={status === "loading"} data-quote-state={status}>
        <div className="detail-toolbar-row">
          <Breadcrumb className="detail-breadcrumb">
            <BreadcrumbList>
              <BreadcrumbItem><BreadcrumbLink href="/market/discovery">Market Discovery</BreadcrumbLink></BreadcrumbItem>
              <BreadcrumbSeparator />
              <BreadcrumbItem><BreadcrumbPage>{name}</BreadcrumbPage></BreadcrumbItem>
            </BreadcrumbList>
          </Breadcrumb>
          <div className="detail-actions" role="group" aria-label="Stock actions">
            <button type="button" disabled title="Not available yet" aria-label="Add to watchlist, not available yet">
              <img src="/assets/icons/star.svg" alt="" aria-hidden="true" />
              <span>Add to watchlist</span>
            </button>
            <button type="button" disabled title="Not available yet" aria-label="Compare, not available yet">
              <img src="/assets/icons/filter-by-group.svg" alt="" aria-hidden="true" />
              <span>Compare</span>
            </button>
          </div>
        </div>
        <div className="detail-layout">
          <div className="detail-main">
            <QuotePresentation symbol={symbol} quote={quote} stock={location.state?.stock} status={status} error={error} onRetry={load} />
          </div>
          <aside className="detail-sidebar" aria-label="Order entry">
            {quote && <OrderCard quote={quote} authenticated={authenticated} />}
          </aside>
        </div>
      </main>
    </div>
  );
}
