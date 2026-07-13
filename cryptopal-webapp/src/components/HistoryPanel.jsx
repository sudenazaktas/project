import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { formatAmount, formatMoney, formatPrice } from '../format.js';

/**
 * Transaction history tab. Re-fetches whenever `refreshKey` changes, which
 * the parent bumps after every executed trade so the ledger stays current.
 */
export default function HistoryPanel({ refreshKey, onError }) {
  const [transactions, setTransactions] = useState(null);

  useEffect(() => {
    let cancelled = false;
    api
      .getHistory()
      .then((data) => {
        if (!cancelled) setTransactions(data);
      })
      .catch((err) => onError(err.message));
    return () => {
      cancelled = true; // avoid state updates if the tab was switched away
    };
  }, [refreshKey, onError]);

  if (!transactions) {
    return (
      <div className="skeleton-list">
        <div className="skeleton-row" />
        <div className="skeleton-row" />
        <div className="skeleton-row" />
      </div>
    );
  }

  if (transactions.length === 0) {
    return <p className="muted empty-note">No transactions yet.</p>;
  }

  return (
    <div className="history-scroll">
      <table className="history-table">
        <thead>
          <tr>
            <th>Type</th>
            <th>Asset</th>
            <th className="right">Amount</th>
            <th className="right">Price</th>
            <th className="right">Total</th>
            <th className="right">Date</th>
          </tr>
        </thead>
        <tbody>
          {transactions.map((tx) => (
            <tr key={tx.id}>
              <td>
                <span className={`type-badge ${tx.type.toLowerCase()}`}>{tx.type}</span>
              </td>
              <td className="coin-symbol">{tx.symbol}</td>
              <td className="right">{formatAmount(tx.amount)}</td>
              <td className="right">{formatPrice(tx.price)}</td>
              <td className="right">{formatMoney(tx.total)}</td>
              <td className="right muted">
                {new Date(tx.createdAt).toLocaleString()}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
