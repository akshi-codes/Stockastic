import { AsyncState } from "../../../components/feedback/AsyncState";
export function ActivityScreen({ state = "loading", orders = [] }) {
  return (
    <AsyncState state={state}>
      <article aria-labelledby="activity-title">
        <h2 id="activity-title">Order activity</h2>
        {orders.length ? (
          <ul>
            {orders.map((order) => (
              <li key={order.id || order.symbol}>
                {order.symbol}: {order.status}
              </li>
            ))}
          </ul>
        ) : (
          <p>No orders yet. Place an order to see authoritative results.</p>
        )}
      </article>
    </AsyncState>
  );
}
