import { useState } from 'react';

const money = (value) => new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', maximumFractionDigits: 2
}).format(Number(value ?? 0));

async function api(path, auth, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      Authorization: auth,
      ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...(options.headers ?? {})
    }
  });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) {
    if (response.status === 401) throw new Error('Invalid username or password.');
    if (response.status === 403) throw new Error('Your account does not have permission for this page.');
    const details = body.fieldErrors ? Object.values(body.fieldErrors).join(' ') : body.message;
    throw new Error(details || `Request failed (${response.status}).`);
  }
  return body;
}

function Login({ onLogin, busy, error }) {
  const [username, setUsername] = useState('customer');
  const [password, setPassword] = useState('Customer@12345');
  const [role, setRole] = useState('CUSTOMER');

  function chooseRole(nextRole) {
    setRole(nextRole);
    if (nextRole === 'ADMIN') {
      setUsername('admin');
      setPassword('Admin@12345');
    } else {
      setUsername('customer');
      setPassword('Customer@12345');
    }
  }

  function submit(event) {
    event.preventDefault();
    onLogin(username.trim(), password, role);
  }

  return (
    <main className="login-shell">
      <section className="login-card">
        <div className="brand-mark">P</div>
        <p className="eyebrow login-eyebrow">PAYTABS · BANKING POC</p>
        <h1>Banking, made clear.</h1>
        <p className="muted">A secure demonstration of gateway routing and core banking operations.</p>
        <div className="role-switch">
          <button className={role === 'CUSTOMER' ? 'selected' : ''} onClick={() => chooseRole('CUSTOMER')} type="button">Customer</button>
          <button className={role === 'ADMIN' ? 'selected' : ''} onClick={() => chooseRole('ADMIN')} type="button">Super Admin</button>
        </div>
        <form onSubmit={submit} className="login-form">
          <label>Username<input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" required /></label>
          <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required /></label>
          {error && <div className="alert error">{error}</div>}
          <button className="primary-button" disabled={busy}>{busy ? 'Signing in…' : 'Sign in securely'}</button>
        </form>
        <p className="demo-note">Demo accounts and cards are documented in the project README.</p>
      </section>
      <aside className="login-aside">
        <div className="orbit orbit-one" /><div className="orbit orbit-two" />
        <span className="aside-tag">TWO-SYSTEM TRANSACTION FLOW</span>
        <h2>From transaction request to trusted processing.</h2>
        <div className="flow-card"><span>01</span><div><b>Transaction Gateway</b><small>Request validation · Card-range routing</small></div><i>→</i></div>
        <div className="flow-card"><span>02</span><div><b>Core Banking</b><small>PIN verification · Balance updates</small></div><i>→</i></div>
        <div className="flow-card"><span>03</span><div><b>Transaction Ledger</b><small>Approved and declined audit records</small></div><i>✓</i></div>
      </aside>
    </main>
  );
}

function StatusPill({ value }) {
  return <span className={`status-pill ${String(value).toLowerCase()}`}>{value}</span>;
}

function TransactionTable({ transactions, emptyText }) {
  if (!transactions?.length) return <div className="empty-state">{emptyText}</div>;
  return (
    <div className="table-wrap">
      <table>
        <thead><tr><th>Transaction</th><th>Card</th><th>Type</th><th>Amount</th><th>Status</th><th>Time</th></tr></thead>
        <tbody>{transactions.map((tx) => (
          <tr key={tx.transactionId}>
            <td><b>{tx.transactionId}</b><small>{tx.responseCode} · {tx.message}</small></td>
            <td>•••• {String(tx.cardNumber).slice(-4)}</td>
            <td className="capitalize">{tx.type}</td>
            <td className="amount-cell">{money(tx.amount)}</td>
            <td><StatusPill value={tx.status} /></td>
            <td>{new Date(tx.createdAt).toLocaleString()}</td>
          </tr>
        ))}</tbody>
      </table>
    </div>
  );
}

function Metric({ label, value, hint, tone = '' }) {
  return <div className={`metric-card ${tone}`}><span>{label}</span><strong>{value}</strong><small>{hint}</small></div>;
}

function DashboardFrame({ title, subtitle, children, onLogout, onRefresh, busy }) {
  return (
    <main className="app-shell">
      <header className="topbar">
        <div className="brand"><div className="brand-mark small">P</div><div><b>PayTabs</b><small>Banking POC</small></div></div>
        <div className="top-actions"><span className="live-dot">● LIVE DEMO</span><button className="ghost-button" onClick={onRefresh} disabled={busy}>↻ Refresh</button><button className="logout-button" onClick={onLogout}>Sign out</button></div>
      </header>
      <div className="content">
        <div className="page-title"><div><p className="eyebrow">OVERVIEW</p><h1>{title}</h1><p className="muted">{subtitle}</p></div><div className="secure-badge">⌑ Secure session</div></div>
        {children}
      </div>
    </main>
  );
}

function AdminDashboard({ transactions, onRefresh, onLogout, busy }) {
  const approved = transactions.filter((tx) => tx.status === 'APPROVED').length;
  const declined = transactions.length - approved;
  const volume = transactions.filter((tx) => tx.status === 'APPROVED')
    .reduce((sum, tx) => sum + Number(tx.amount), 0);
  return (
    <DashboardFrame title="Super Admin" subtitle="System-wide transaction monitoring"
      onLogout={onLogout} onRefresh={onRefresh} busy={busy}>
      <div className="metric-grid">
        <Metric label="Total transactions" value={transactions.length} hint="All gateway attempts" />
        <Metric label="Approved" value={approved} hint="Successfully processed" tone="green" />
        <Metric label="Declined" value={declined} hint="Validation and balance failures" tone="red" />
        <Metric label="Approved volume" value={money(volume)} hint="Successful transaction value" />
      </div>
      <section className="panel">
        <div className="panel-heading"><div><p className="eyebrow">AUDIT LEDGER</p><h2>All transactions</h2></div><span className="subtle-count">{transactions.length} records</span></div>
        <TransactionTable transactions={transactions} emptyText="No transactions yet. Submit a test transaction to populate the ledger." />
      </section>
      <p className="footer-note">Super Admin can inspect all card transaction attempts. PIN values and PIN hashes are never exposed.</p>
    </DashboardFrame>
  );
}

function CustomerDashboard({ auth, dashboard, onRefresh, onLogout, busy, setDashboard }) {
  const [amount, setAmount] = useState('100.00');
  const [pin, setPin] = useState('');
  const [notice, setNotice] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const history = dashboard.transactions ?? [];
  const lastFour = dashboard.cardNumber.slice(-4);

  async function submitTopup(event) {
    event.preventDefault();
    setSubmitting(true);
    setNotice(null);
    try {
      const result = await api('/api/customer/topup', auth, {
        method: 'POST', body: JSON.stringify({ amount: Number(amount), pin })
      });
      setNotice({ kind: result.success ? 'success' : 'error', text: `${result.message} · ${result.responseCode}` });
      setPin('');
      setDashboard(await api('/api/customer/dashboard', auth));
    } catch (error) {
      setNotice({ kind: 'error', text: error.message });
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <DashboardFrame title="Customer overview" subtitle={`Welcome, ${dashboard.cardHolder}`}
      onLogout={onLogout} onRefresh={onRefresh} busy={busy}>
      <section className="balance-banner">
        <div><p className="eyebrow">AVAILABLE BALANCE</p><div className="balance-value">{money(dashboard.balance)}</div><p className="balance-card">Visa demo card · •••• {lastFour} · {dashboard.status}</p></div>
        <div className="balance-symbol">₹</div>
      </section>
      <div className="customer-grid">
        <section className="panel topup-panel">
          <div className="panel-heading"><div><p className="eyebrow">ADD FUNDS</p><h2>Top up your card</h2></div><span className="icon-chip">＋</span></div>
          <form onSubmit={submitTopup} className="topup-form">
            <label>Amount (INR)<input type="number" min="0.01" step="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} required /></label>
            <label>Card PIN<input type="password" inputMode="numeric" maxLength="12" value={pin} onChange={(e) => setPin(e.target.value)} placeholder="Enter your 4-digit demo PIN" required /></label>
            {notice && <div className={`alert ${notice.kind}`}>{notice.text}</div>}
            <button className="primary-button" disabled={submitting}>{submitting ? 'Processing…' : 'Confirm top-up'}</button>
          </form>
          <p className="secure-note">Your PIN is sent only for verification and is never stored in the transaction ledger.</p>
        </section>
        <section className="panel account-panel">
          <p className="eyebrow">ACCOUNT DETAILS</p><h2>{dashboard.cardHolder}</h2>
          <div className="detail-row"><span>Card number</span><b>•••• •••• •••• {lastFour}</b></div>
          <div className="detail-row"><span>Account status</span><StatusPill value={dashboard.status} /></div>
          <div className="detail-row"><span>Card network</span><b>Visa range demo</b></div>
        </section>
      </div>
      <section className="panel">
        <div className="panel-heading"><div><p className="eyebrow">YOUR ACTIVITY</p><h2>Transaction history</h2></div><span className="subtle-count">{history.length} records</span></div>
        <TransactionTable transactions={history} emptyText="Your transactions will appear here." />
      </section>
    </DashboardFrame>
  );
}

export default function App() {
  const [auth, setAuth] = useState('');
  const [role, setRole] = useState('');
  const [dashboard, setDashboard] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function loadData(nextRole, nextAuth = auth) {
    setBusy(true);
    try {
      if (nextRole === 'ADMIN') setTransactions(await api('/api/admin/transactions', nextAuth));
      else setDashboard(await api('/api/customer/dashboard', nextAuth));
    } finally {
      setBusy(false);
    }
  }

  async function login(username, password, selectedRole) {
    const basic = `Basic ${btoa(`${username}:${password}`)}`;
    setBusy(true);
    setError('');
    try {
      await loadData(selectedRole, basic);
      setAuth(basic);
      setRole(selectedRole);
    } catch (err) {
      setAuth('');
      setRole('');
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  function logout() {
    setAuth(''); setRole(''); setDashboard(null); setTransactions([]); setError('');
  }

  async function refresh() {
    try { await loadData(role); } catch (err) { setError(err.message); }
  }

  if (!auth || !role) return <Login onLogin={login} busy={busy} error={error} />;
  if (role === 'ADMIN') return <AdminDashboard transactions={transactions} onRefresh={refresh} onLogout={logout} busy={busy} />;
  return <CustomerDashboard auth={auth} dashboard={dashboard} onRefresh={refresh}
    onLogout={logout} busy={busy} setDashboard={setDashboard} />;
}
