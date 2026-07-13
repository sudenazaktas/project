import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../api.js';
import { formatPrice } from '../format.js';

/** How often the board silently re-polls the backend (matches the 15s ticker). */
const POLL_INTERVAL_MS = 15000;

/** Human-friendly names for the supported symbols. */
const COIN_NAMES = {
  BTC: 'Bitcoin',
  ETH: 'Ethereum',
  BNB: 'BNB',
  SOL: 'Solana',
  ADA: 'Cardano',
  XRP: 'XRP',
  DOGE: 'Dogecoin',
  DOT: 'Polkadot',
  AVAX: 'Avalanche',
  MATIC: 'Polygon',
};

/**
 * Live market price board. Prices refresh automatically every 15 seconds and
 * on demand via the refresh button; each update re-renders in place without
 * blocking the UI. Rows are clickable to open the trade modal.
 */
export default function MarketBoard({ onSelectCoin, onError }) {
  const [prices, setPrices] = useState(null); // { BTC: 67500.12, ... }
  const [direction, setDirection] = useState({}); // { BTC: 'up' | 'down' } vs previous poll
  const [refreshing, setRefreshing] = useState(false);
  const [lastUpdated, setLastUpdated] = useState(null);
  // Keep the previous snapshot in a ref so polling doesn't need it as a dependency.
  const previousPrices = useRef({});

  const fetchPrices = useCallback(async () => {
    setRefreshing(true);
    try {
      const data = await api.getPrices();

      // Compare with the previous snapshot to color each row green/red.
      const dirs = {};
      Object.entries(data).forEach(([symbol, price]) => {
        const prev = previousPrices.current[symbol];
        if (prev != null && Number(price) !== Number(prev)) {
          dirs[symbol] = Number(price) > Number(prev) ? 'up' : 'down';
        }
      });

      previousPrices.current = data;
      setPrices(data);
      setDirection(dirs);
      setLastUpdated(new Date());
    } catch (err) {
      onError(err.message);
    } finally {
      setRefreshing(false);
    }
  }, [onError]);

  // Initial load + automatic periodic polling.
  useEffect(() => {
    fetchPrices();
    const timer = setInterval(fetchPrices, POLL_INTERVAL_MS);
    return () => clearInterval(timer); // stop polling when unmounted
  }, [fetchPrices]);

  return (
    <section className="panel market-board">
      <div className="panel-header">
        <h2>📈 Market</h2>
        <div className="market-meta">
          {lastUpdated && (
            <span className="muted">Updated {lastUpdated.toLocaleTimeString()}</span>
          )}
          <button
            className="btn btn-ghost"
            onClick={fetchPrices}
            disabled={refreshing}
            title="Refresh prices now"
          >
            {refreshing ? <span className="spinner" /> : '⟳ Refresh'}
          </button>
        </div>
      </div>

      {/* Skeleton rows while the first load is in flight */}
      {!prices ? (
        <div className="skeleton-list">
          {Array.from({ length: 10 }).map((_, i) => (
            <div key={i} className="skeleton-row" />
          ))}
        </div>
      ) : (
        <table className="market-table">
          <thead>
            <tr>
              <th>Asset</th>
              <th className="right">Price</th>
              <th className="right"></th>
            </tr>
          </thead>
          <tbody>
            {Object.entries(prices).map(([symbol, price]) => (
              <tr
                key={symbol}
                className="market-row"
                onClick={() => onSelectCoin(symbol, price)}
                title={`Trade ${symbol}`}
              >
                <td>
                  <span className="coin-symbol">{symbol}</span>
                  <span className="coin-name">{COIN_NAMES[symbol] || ''}</span>
                </td>
                <td className={`right price price-${direction[symbol] || 'flat'}`}>
                  {formatPrice(price)}
                  {direction[symbol] === 'up' && ' ▲'}
                  {direction[symbol] === 'down' && ' ▼'}
                </td>
                <td className="right">
                  <span className="trade-hint">Trade →</span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
