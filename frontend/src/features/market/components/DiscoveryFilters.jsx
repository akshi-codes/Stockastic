import {
  DISCOVERY_FILTER_VALUES,
  DISCOVERY_SORT_FIELDS,
} from "../discoveryConstants";

export function DiscoveryFilters({
  query,
  filters,
  sort,
  activeFilterCount,
  queryError,
  onQueryChange,
  onFilterChange,
  onSortChange,
  onClear,
}) {
  return (
    <>
      <div className="discovery-control discovery-search-control">
        <label htmlFor="discovery-search">Search stocks</label>
        <input
          id="discovery-search"
          type="search"
          value={query}
          onChange={(event) => onQueryChange(event.target.value)}
          placeholder="Symbol or company name"
        />
      </div>
      <form
        className="discovery-controls"
        aria-label="Stock discovery filters"
        onSubmit={(event) => event.preventDefault()}
      >
        <div className="discovery-filter-heading">
          <span>
            <img src="/assets/icons/filter-by-list.svg" alt="" aria-hidden="true" />
            Refine results
          </span>
          {activeFilterCount > 0 && (
            <button type="button" className="discovery-clear-action" onClick={onClear}>
              Clear search and filters
            </button>
          )}
        </div>
        <div className="discovery-filter-row">
          {Object.entries(DISCOVERY_FILTER_VALUES).map(([name, values]) => (
            <div className="discovery-control" key={name}>
              <label htmlFor={`discovery-${name}`}>
                {name[0].toUpperCase() + name.slice(1)}
              </label>
              <select
                id={`discovery-${name}`}
                value={filters[name]}
                onChange={(event) => onFilterChange(name, event.target.value)}
              >
                <option value="">All {name}s</option>
                {values.map((value) => <option value={value} key={value}>{value}</option>)}
              </select>
            </div>
          ))}
          <div className="discovery-control">
            <label htmlFor="discovery-sort">
              <img src="/assets/icons/sort-alpha-down.svg" alt="" aria-hidden="true" />
              Sort by
            </label>
            <select id="discovery-sort" value={sort} onChange={(event) => onSortChange(event.target.value)}>
              {DISCOVERY_SORT_FIELDS.flatMap((field) => [
                <option value={field} key={field}>{field} ascending</option>,
                <option value={`${field}:desc`} key={`${field}:desc`}>{field} descending</option>,
              ])}
            </select>
          </div>
        </div>
        {queryError && <p id="discovery-q-error" className="discovery-field-error" role="alert">{queryError.message}</p>}
      </form>
    </>
  );
}
