import { useCallback, useEffect, useState } from 'react';
import { api, getToken, getSavedUsername, clearSession } from './api.js';
import AuthPage from './components/AuthPage.jsx';
import Header from './components/Header.jsx';
import MarketBoard from './components/MarketBoard.jsx';
import PortfolioPanel from './components/PortfolioPanel.jsx';
import HistoryPanel from './components/HistoryPanel.jsx';
import ChatPanel from './components/ChatPanel.jsx';
import TradeModal from './components/TradeModal.jsx';

/**
 * Root component: owns the session, the user's portfolio, and global
 * notifications. Renders the auth screen when logged out and the trading
 * dashboard when a session token is present.
 */
export default function App() {
  // Restore a previous session from localStorage on first render.
  const [session, setSession] = useState(() =>
    getToken() ? { username: getSavedUsername() } : null
  );
  const [portfolio, setPortfolio] = useState(null);
  const [toast, setToast] = useState(null); // { type: 'error' | 'success', text }
  const [tradeModal, setTradeModal] = useState(null); // { symbol, price } while open
  const [rightTab, setRightTab] = useState('chat'); // 'chat' | 'history'
  const [historyVersion, setHistoryVersion] = useState(0); // bump to re-fetch history

  /** Shows a self-dismissing notification banner. */
  const notify = useCallback((type, text) => {
    setToast({ type, text });
    setTimeout(() => setToast(null), 4000);
  }, []);

  // Stable error callback: children use it inside useEffect dependencies,
  // so its identity must not change between renders (avoids re-fetch loops).
  const handleChildError = useCallback((msg) => notify('error', msg), [notify]);

  // Opens the trade modal; ignored until the portfolio has loaded because the
  // buy/sell eligibility rules depend on balance and holdings being known.
  const openTradeModal = (symbol, price) => {
    if (portfolio) setTradeModal({ symbol, price });
  };

  /** Re-fetches balance + holdings; called after login and after every trade. */
  const refreshPortfolio = useCallback(async () => {
    try {
      setPortfolio(await api.getPortfolio());
    } catch (err) {
      // A 401 here means the stored token expired; api.js already cleared it.
      if (!getToken()) {
        setSession(null);
      } else {
        notify('error', err.message);
      }
    }
  }, [notify]);

  // Load the portfolio as soon as we have a session.
  useEffect(() => {
    if (session) {
      refreshPortfolio();
    }
  }, [session, refreshPortfolio]);

  const handleAuthenticated = (username) => {
    setSession({ username });
  };

  const handleLogout = async () => {
    try {
      await api.logout();
    } catch {
      // Ignore network errors on logout; the local session is cleared anyway.
    }
    clearSession();
    setSession(null);
    setPortfolio(null);
  };

  /** Executes a buy or sell order coming from the trade modal. */
  const handleTrade = async (side, symbol, amount) => {
    const result = side === 'buy' ? await api.buy(symbol, amount) : await api.sell(symbol, amount);
    notify('success', result.message + ` (${result.amount} ${result.symbol} @ $${result.price})`);
    setTradeModal(null);
    // Keep balance, holdings, and the history tab in sync with the backend.
    await refreshPortfolio();
    setHistoryVersion((v) => v + 1);
  };

  if (!session) {
    return (
      <>
        {toast && <div className={`toast toast-${toast.type}`}>{toast.text}</div>}
        <AuthPage onAuthenticated={handleAuthenticated} />
      </>
    );
  }

  return (
    <div className="app">
      {toast && <div className={`toast toast-${toast.type}`}>{toast.text}</div>}

      <Header username={session.username} balance={portfolio?.balance} onLogout={handleLogout} />

      <main className="dashboard">
        {/* Left column: live market prices; clicking a coin opens the trade modal */}
        <MarketBoard onSelectCoin={openTradeModal} onError={handleChildError} />

        {/* Right column: wallet summary plus tabbed AI chat / trade history */}
        <div className="side-column">
          <PortfolioPanel portfolio={portfolio} onSelectCoin={openTradeModal} />

          <section className="panel tabbed-panel">
            <div className="tabs">
              <button
                className={rightTab === 'chat' ? 'tab active' : 'tab'}
                onClick={() => setRightTab('chat')}
              >
                🤖 AI Assistant
              </button>
              <button
                className={rightTab === 'history' ? 'tab active' : 'tab'}
                onClick={() => setRightTab('history')}
              >
                📜 History
              </button>
            </div>
            {rightTab === 'chat' ? (
              <ChatPanel />
            ) : (
              <HistoryPanel refreshKey={historyVersion} onError={handleChildError} />
            )}
          </section>
        </div>
      </main>

      {tradeModal && (
        <TradeModal
          symbol={tradeModal.symbol}
          initialPrice={tradeModal.price}
          portfolio={portfolio}
          onTrade={handleTrade}
          onClose={() => setTradeModal(null)}
        />
      )}
    </div>
  );
}
