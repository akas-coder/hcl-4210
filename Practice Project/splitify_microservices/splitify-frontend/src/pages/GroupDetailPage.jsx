import { useEffect, useState } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import {
  getGroup,
  deleteGroup,
  getUsers,
  getExpenses,
  getSettlements,
  getErrorMessage,
  money,
} from '../api/api.js';
import MembersTab from '../components/MembersTab.jsx';
import ExpensesTab from '../components/ExpensesTab.jsx';
import BalancesTab from '../components/BalancesTab.jsx';
import ActivityTab from '../components/ActivityTab.jsx';
import AnalyticsTab from '../components/AnalyticsTab.jsx';

function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map(p => p[0].toUpperCase())
    .join('');
}

function GroupDetailPage({ currentUser }) {
  const { id } = useParams();
  const navigate = useNavigate();
  const [group, setGroup] = useState(null);
  const [users, setUsers] = useState([]);
  const [expenses, setExpenses] = useState([]);
  const [settlements, setSettlements] = useState([]);
  const [tab, setTab] = useState('expenses');
  const [error, setError] = useState('');

  function loadGroup() {
    getGroup(id)
      .then(data => setGroup(data))
      .catch(err => setError(getErrorMessage(err)));
    getUsers()
      .then(data => setUsers(data))
      .catch(() => {});
  }

  function loadActivity() {
    getExpenses(id)
      .then(data => setExpenses(data))
      .catch(() => {});
    getSettlements(id)
      .then(data => setSettlements(data))
      .catch(() => {});
  }

  useEffect(() => {
    loadGroup();
    loadActivity();
    getUsers()
      .then(data => setUsers(data))
      .catch(err => setError(getErrorMessage(err)));
  }, [id]);

  function userName(userId) {
    const user = users.find(u => u.id === userId);
    if (user) {
      return user.name;
    }
    return 'User #' + userId;
  }

  if (error) {
    return <p className="error">{error}</p>;
  }
  if (group === null) {
    return <p className="muted">Loading...</p>;
  }

  const totalSpent = expenses
    .filter(e => !e.deleted)
    .reduce((sum, e) => sum + Number(e.totalAmount || 0), 0);
  const memberIds = group.memberIds || [];

  function handleDeleteGroup() {
    if (!window.confirm(`Delete group "${group.name}"?`)) {
      return;
    }
    deleteGroup(group.id)
      .then(() => navigate('/'))
      .catch(err => setError(getErrorMessage(err)));
  }

  return (
    <div>
      <Link to="/">&larr; All groups</Link>

      <div className="card" style={{ marginTop: '10px' }}>
        <div className="expense-head">
          <div>
            <h2 style={{ margin: '0 0 4px 0' }}>{group.name}</h2>
            <p className="muted" style={{ margin: 0 }}>{group.description || 'Shared expenses group'}</p>
          </div>
          <div className="right" style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
            <div>
              <div className="stat-label">Total Group Spend</div>
              <div className="stat-value" style={{ fontSize: '20px' }}>{money(totalSpent)}</div>
            </div>
            <button className="small danger" onClick={handleDeleteGroup}>Delete group</button>
          </div>
        </div>
        <div className="pill-list">
          {memberIds.map(uid => (
            <span key={uid} className="pill">
              <span className="avatar">{initials(userName(uid))}</span>
              {userName(uid)}
            </span>
          ))}
        </div>
      </div>

      <div className="tabs">
        <button className={tab === 'expenses' ? 'tab active' : 'tab'} onClick={() => setTab('expenses')}>
          Expenses ({expenses.length})
        </button>
        <button className={tab === 'balances' ? 'tab active' : 'tab'} onClick={() => setTab('balances')}>
          Balances &amp; Settle Up
        </button>
        <button className={tab === 'activity' ? 'tab active' : 'tab'} onClick={() => setTab('activity')}>
          Activity ({expenses.length + settlements.length})
        </button>
        <button className={tab === 'analytics' ? 'tab active' : 'tab'} onClick={() => setTab('analytics')}>
          Analytics
        </button>
        <button className={tab === 'members' ? 'tab active' : 'tab'} onClick={() => setTab('members')}>
          Members ({memberIds.length})
        </button>
      </div>

      {tab === 'expenses' && (
        <ExpensesTab group={group} currentUser={currentUser} userName={userName} onChanged={loadActivity} />
      )}
      {tab === 'balances' && (
        <BalancesTab group={group} userName={userName} onChanged={loadActivity} />
      )}
      {tab === 'activity' && (
        <ActivityTab expenses={expenses} settlements={settlements} userName={userName} money={money} />
      )}
      {tab === 'analytics' && (
        <AnalyticsTab
          group={group}
          expenses={expenses}
          settlements={settlements}
          userName={userName}
          money={money}
        />
      )}
      {tab === 'members' && (
        <MembersTab group={group} currentUser={currentUser} users={users} userName={userName} onChanged={loadGroup} />
      )}
    </div>
  );
}

export default GroupDetailPage;
