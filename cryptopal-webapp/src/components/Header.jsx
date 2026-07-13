import { formatMoney } from '../format.js';

/** Top bar: brand, current fiat balance, and logout. */
export default function Header({ username, balance, onLogout }) {
  return (
    <header className="header">
      <h1 className="logo">
        🪙 Crypto<span>Pal</span>
      </h1>
      <div className="header-right">
        <div className="balance-chip">
          <span className="balance-label">Balance</span>
          <span className="balance-value">
            {balance != null ? formatMoney(balance) : '…'}
          </span>
        </div>
        <span className="username">👤 {username}</span>
        <button className="btn btn-ghost" onClick={onLogout}>
          Logout
        </button>
      </div>
    </header>
  );
}
