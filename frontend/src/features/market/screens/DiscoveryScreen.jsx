import { useCallback, useEffect, useRef, useState } from "react";
import { useLocation } from "react-router-dom";
import { marketApi } from "../api";
import { DiscoveryFilters } from "../components/DiscoveryFilters";
import { DiscoveryResults } from "../components/DiscoveryResults";
import { DISCOVERY_DEFAULT_PAGE_SIZE } from "../discoveryConstants";
import { discoveryErrorStatus } from "../state";

/** Coordinates search, filters, and pagination for the Market Discovery view. */
export function DiscoveryScreen() {
  const location = useLocation();
  const [submittedQuery, setSubmittedQuery] = useState(() =>
    typeof location.state?.searchQuery === "string" ? location.state.searchQuery : "",
  );
  const [filters, setFilters] = useState({ exchange: "", market: "", sector: "" });
  const [sort, setSort] = useState("symbol");
  const [page, setPage] = useState(1);
  const [result, setResult] = useState(null);
  const [errorDetails, setErrorDetails] = useState(null);
  const [state, setState] = useState("loading");
  const requestId = useRef(0);

  useEffect(() => {
    const nextQuery = location.state?.searchQuery;
    if (typeof nextQuery === "string") {
      setSubmittedQuery(nextQuery);
      setPage(1);
    }
  }, [location.state?.searchQuery]);

  const load = useCallback(async () => {
    const currentRequest = ++requestId.current;
    setState("loading");
    setErrorDetails(null);
    try {
      const data = await marketApi.stocks({
        q: submittedQuery.trim() || undefined,
        ...filters,
        sort,
        page,
        pageSize: DISCOVERY_DEFAULT_PAGE_SIZE,
      });
      if (currentRequest !== requestId.current) return;
      setResult(data);
      setState(data?.items?.length ? "success" : "empty");
    } catch (error) {
      if (currentRequest !== requestId.current) return;
      setResult(null);
      setErrorDetails(error);
      setState(discoveryErrorStatus(error));
    }
  }, [filters, page, sort, submittedQuery]);

  useEffect(() => {
    load();
    return () => { requestId.current += 1; };
  }, [load]);

  const updateFilter = (name, value) => {
    setPage(1);
    setFilters((current) => ({ ...current, [name]: value }));
  };
  const updateQuery = (value) => {
    setSubmittedQuery(value);
    setPage(1);
  };
  const clearSearchAndFilters = () => {
    setSubmittedQuery("");
    setFilters({ exchange: "", market: "", sector: "" });
    setSort("symbol");
    setPage(1);
  };
  const activeFilterCount = Object.values(filters).filter(Boolean).length +
    (sort !== "symbol" ? 1 : 0) + (submittedQuery.trim() ? 1 : 0);
  const queryError = errorDetails?.fieldErrors?.find((item) => item.field === "q");

  return (
    <section className="discovery-surface" data-discovery-state={state} aria-labelledby="discovery-title">
      <div className="discovery-heading"><h2 id="discovery-title">Active stocks</h2></div>
      <DiscoveryFilters
        query={submittedQuery}
        filters={filters}
        sort={sort}
        activeFilterCount={activeFilterCount}
        queryError={queryError}
        onQueryChange={updateQuery}
        onFilterChange={updateFilter}
        onSortChange={(value) => { setSort(value); setPage(1); }}
        onClear={clearSearchAndFilters}
      />
      <DiscoveryResults
        result={result}
        state={state}
        load={load}
        query={submittedQuery}
        filters={filters}
        sort={sort}
        page={page}
        onPageChange={setPage}
      />
    </section>
  );
}
