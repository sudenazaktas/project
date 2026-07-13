import { useMemo, useState } from 'react';
import { formatAmount, formatMoney, formatPrice } from '../format.js';

/**
 * Buy/Sell dialog opened by clicking a coin.
 *
 * Implements the conditional access rules from the spec:
 *  - the Buy option is only enabled when the fiat balance can afford any amount,
 *  - the Sell option is only enabled when the user already holds this coin.
 * The user enters a crypto quantity, sees the computed fiat total live, and
 * confirms with the "Execute Order" button.
 */
export default function TradeModal({ symbol, initialPrice, portfolio, onTrade, onClose }) {
  const balance = Number(portfolio?.balance ?? 0);
  const holding = useMemo(() => {
    const h = portfolio?.holdings?.find((x) => x.symbol === symbol);
    return h ? Number(h.amount) : 0;
  }, [portfolio, symbol]);

  const price = Number(initialPrice);
  const canBuy = balance >= 0.01; // needs at least one cent of buying power
  const canSell = holding > 0;

  // Default to whichever side is actually available.
  const [side, setSide] = useState(canBuy ? 'buy' : 'sell');
  const [amountStr, setAmountStr] = useState('');
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const amount = parseFloat(amountStr) || 0;
  const total = amount * price;

  /** Fills the input with the maximum tradable quantity for the active side. */
  const fillMax = () => {
    if (side === 'buy') {
      // Truncate to 6 decimals so rounding never exceeds the balance.
      setAmountStr((Math.floor((balance / price) * 1e6) / 1e6).toString());
    } else {
      setAmountStr(holding.toString());
    }
  };

  const validate = () => {
    if (amount <= 0) return 'Please enter a valid amount greater than zero.';
    if (side === 'buy' && total > balance) return 'Insufficient funds to complete this trade.';
    if (side === 'sell' && amount > holding) return `You only hold ${formatAmount(holding)} ${symbol}.`;
    return null;
  };

  const handleExecute = async () => {
    const validationError = validate();
    if (validationError) {
      setError(validationError);
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      await onTrade(side, symbol, amount);
    } catch (err) {
      // Show backend business errors (e.g. price moved, insufficient funds) inline.
      setError(err.message);
      setSubmitting(false);
    }
  };

  return (
    // Clicking the dark backdrop closes the modal; clicks inside are stopped.
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>
            Trade <span className="coin-symbol">{symbol}</span>
          </h3>
          <button className="close-button" onClick={onClose} aria-label="Close">
            ✕
          </button>
        </div>

        <div className="modal-price muted">Current price: {formatPrice(price)}</div>

        {/* Side selector — options are disabled per the eligibility rules */}
        <div className="side-tabs">
          <button
            className={`side-tab buy ${side === 'buy' ? 'active' : ''}`}
            disabled={!canBuy}
            title={canBuy ? '' : 'Insufficient balance to buy'}
            onClick={() => { setSide('buy'); setError(null); }}
          >
            Buy
          </button>
          <button
            className={`side-tab sell ${side === 'sell' ? 'active' : ''}`}
            disabled={!canSell}
            title={canSell ? '' : `You don't hold any ${symbol}`}
            onClick={() => { setSide('sell'); setError(null); }}
          >
            Sell
          </button>
        </div>

        <div className="modal-info">
          <span className="muted">
            {side === 'buy'
              ? `Available balance: ${formatMoney(balance)}`
              : `You hold: ${formatAmount(holding)} ${symbol}`}
          </span>
        </div>

        <label className="amount-label">
          Amount ({symbol})
          <div className="amount-row">
            <input
              type="number"
              min="0"
              step="any"
              placeholder="0.00"
              value={amountStr}
              onChange={(e) => { setAmountStr(e.target.value); setError(null); }}
              autoFocus
            />
            <button className="btn btn-ghost" onClick={fillMax}>
              Max
            </button>
          </div>
        </label>

        <div className="modal-total">
          <span>Total</span>
          <strong>{formatMoney(total || 0)}</strong>
        </div>

        {error && <div className="form-error">{error}</div>}

        <button
          className={`btn btn-execute ${side}`}
          onClick={handleExecute}
          disabled={submitting}
        >
          {submitting ? <span className="spinner" /> : `Execute Order — ${side === 'buy' ? 'Buy' : 'Sell'} ${symbol}`}
        </button>
      </div>
    </div>
  );
}
