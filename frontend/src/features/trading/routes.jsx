import { OrderScreen } from './screens/OrderScreen';
import { ActivityScreen } from './screens/ActivityScreen';
export const tradingRoutes = Object.freeze([{ path: '/trading/orders', element: <OrderScreen state="success" /> }, { path: '/trading/activity', element: <ActivityScreen state="success" /> }]);
