import { Fragment, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { AsyncState } from "../../../components/feedback/AsyncState";
import { DataTable } from "../../../components/data-display/DataTable";
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationLink,
  PaginationNext,
  PaginationPrevious,
} from "../../../components/ui/pagination";
import {
  DISCOVERY_DEFAULT_PAGE_SIZE,
  DISCOVERY_MESSAGES,
} from "../discoveryConstants";
import { quoteDetailPath } from "../routePaths";

export function DiscoveryResults({
  result,
  state,
  load,
  query,
  filters,
  sort,
  page,
  onPageChange,
}) {
  const navigate = useNavigate();
  const [pageInput, setPageInput] = useState(String(page));

  useEffect(() => setPageInput(String(page)), [page]);

  const columns = useMemo(
    () => [
      {
        accessor: "symbol",
        header: "Symbol",
        cellClassName: "discovery-symbol",
        cell: (row) => (
          <button
            type="button"
            className="discovery-stock-link"
            onClick={() => navigate(quoteDetailPath(row.listingCode), { state: { stock: row } })}
          >
            {row.symbol}
          </button>
        ),
      },
      {
        accessor: "name",
        header: "Company",
        cellClassName: "discovery-company",
      },
      { accessor: "exchange", header: "Exchange" },
      { accessor: "market", header: "Market" },
      { accessor: "sector", header: "Sector" },
      { accessor: "currency", header: "Currency" },
      { accessor: "instrumentType", header: "Type" },
      {
        accessor: "status",
        header: "Status",
        cell: (row) => (
          <span className="discovery-status">
            <span aria-hidden="true" className="discovery-status-dot" />
            {row.status}
          </span>
        ),
      },
    ],
    [navigate],
  );

  const totalPages = result?.page?.totalPages || 0;
  const totalItems = result?.page?.totalItems || 0;
  const firstItem =
    totalItems === 0 ? 0 : (page - 1) * DISCOVERY_DEFAULT_PAGE_SIZE + 1;
  const lastItem = Math.min(page * DISCOVERY_DEFAULT_PAGE_SIZE, totalItems);
  const criteriaLabel = [
    query.trim()
      ? `stocks matching “${query.trim()}”`
      : "active stocks",
    ...Object.entries(filters)
      .filter(([, value]) => value)
      .map(([key, value]) => `${key} ${value}`),
    sort !== "symbol" && `sort ${sort}`,
  ]
    .filter(Boolean)
    .join(", ");

  const jumpToPage = () => {
    const requestedPage = Number.parseInt(pageInput, 10);
    if (Number.isNaN(requestedPage)) {
      setPageInput(String(page));
      return;
    }
    onPageChange(Math.min(Math.max(requestedPage, 1), totalPages));
  };

  const paginationNumbers =
    totalPages <= 7
      ? Array.from({ length: totalPages }, (_, index) => index + 1)
      : [1, 2, page > 3 ? page : null, totalPages].filter(
          (number, index, numbers) =>
            number && numbers.indexOf(number) === index,
        );

  return (
    <>
      <div className="discovery-results-heading">
        <p className="discovery-criteria" role="status" aria-live="polite">
          {state === "loading"
            ? `Searching ${criteriaLabel}…`
            : `Showing ${criteriaLabel}.`}
        </p>
        {state === "success" && (
          <p className="discovery-result-count">
            <strong>
              {firstItem}–{lastItem}
            </strong>{" "}
            of <strong>{totalItems}</strong> stocks{" "}
            <span aria-hidden="true">·</span> Page <strong>{page}</strong> of{" "}
            <strong>{totalPages}</strong>{" "}
            <label htmlFor="discovery-page-number" className="sr-only">
              Go to page
            </label>
            <input
              id="discovery-page-number"
              type="number"
              min="1"
              max={totalPages}
              value={pageInput}
              onChange={(event) => setPageInput(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === "Enter") jumpToPage();
              }}
              onBlur={jumpToPage}
              aria-label={`Page number, between 1 and ${totalPages}`}
              className="ml-2 h-9 w-16 rounded-[var(--radius-md)] border border-[var(--color-border-subtle)] px-2 text-center text-sm"
            />
          </p>
        )}
      </div>
      <div className="discovery-results" aria-live="polite">
        {state === "empty" ? (
          <p className="discovery-empty" role="status">
            <strong>No active stocks found</strong>
            <span>{DISCOVERY_MESSAGES.empty}</span>
          </p>
        ) : (
          <AsyncState state={state} onRetry={load}>
            <>
              <div className="discovery-table-scroll">
                <DataTable
                  columns={columns}
                  rows={result?.items || []}
                  getRowId={(row) => row.stockId}
                  className="discovery-results-table"
                  caption="Active stock search results"
                />
              </div>
              {totalPages > 0 && (
                <Pagination className="discovery-pagination">
                  <PaginationContent>
                    <PaginationItem>
                      <PaginationPrevious
                        href="#discovery-results"
                        aria-disabled={page === 1}
                        onClick={(event) => {
                          event.preventDefault();
                          if (page > 1) onPageChange(page - 1);
                        }}
                      />
                    </PaginationItem>
                    {paginationNumbers.map((number, index) => (
                      <Fragment key={number}>
                        {index > 0 &&
                          number - paginationNumbers[index - 1] > 1 && (
                            <PaginationItem>
                              <PaginationEllipsis />
                            </PaginationItem>
                          )}
                        <PaginationItem>
                          <PaginationLink
                            href="#discovery-results"
                            isActive={number === page}
                            onClick={(event) => {
                              event.preventDefault();
                              onPageChange(number);
                            }}
                          >
                            {number}
                          </PaginationLink>
                        </PaginationItem>
                      </Fragment>
                    ))}
                    <PaginationItem>
                      <PaginationNext
                        href="#discovery-results"
                        aria-disabled={page === totalPages}
                        onClick={(event) => {
                          event.preventDefault();
                          if (page < totalPages) onPageChange(page + 1);
                        }}
                      />
                    </PaginationItem>
                  </PaginationContent>
                </Pagination>
              )}
            </>
          </AsyncState>
        )}
      </div>
    </>
  );
}
