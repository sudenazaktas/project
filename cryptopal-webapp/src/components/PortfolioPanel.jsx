import { formatAmount, formatMoney, formatPrice } from '../format.js';

/**
 * Wallet summary card: fiat balance, every crypto holding valued at the
 * latest market price, and the combined portfolio worth. Holdings are
 * clickable so users can jump straight into selling.
 */
export default function PortfolioPanel({ portfolio, onSelectCoin }) {
  return (
    <section className="panel">
      <div className="panel-header">
        <h2>💼 Portfolio</h2>
        {portfolio && (
          <span className="total-value">Total: {formatMoney(portfolio.totalValue)}</span>
        )}
      </div>

      {!portfolio ? (
        // Skeleton while the first portfolio fetch is in flight
        <div className="skeleton-list">
          <div className="skeleton-row" />
          <div className="skeleton-row" />
        </div>
      ) : portfolio.holdings.length === 0 ? (
        <p className="muted empty-note">
          No crypto holdings yet — pick a coin on the market board to make your first trade.
        </p>
      ) : (
        <table className="holdings-table">
          <thead>
            <tr>
              <th>Asset</th>
              <th className="right">Amount</th>
              <th className="right">Value</th>
            </tr>
          </thead>
          <tbody>
            {portfolio.holdings.map((h) => (
              <tr
                key={h.symbol}
                className="market-row"
                onClick={() => onSelectCoin(h.symbol, h.currentPrice)}
                title={`Trade ${h.symbol}`}
              >
                <td>
                  <span className="coin-symbol">{h.symbol}</span>
                  {h.currentPrice != null && (
                    <span className="coin-name">@ {formatPrice(h.currentPrice)}</span>
                  )}
                </td>
                <td className="right">{formatAmount(h.amount)}</td>
                <td className="right">{h.value != null ? formatMoney(h.value) : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
