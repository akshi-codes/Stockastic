/** Builds the public route for a canonical market listing code. */
export const quoteDetailPath = (listingCode) => `/market/stocks/${encodeURIComponent(listingCode)}`;
