import { StockDetailScreen } from "./screens/StockDetailScreen";
import { WatchlistScreen } from "./screens/WatchlistScreen";
export const marketRoutes = Object.freeze([
  { path: "/market/stocks/:symbol", element: <StockDetailScreen /> },
  { path: "/market/watchlist", element: <WatchlistScreen /> },
]);
