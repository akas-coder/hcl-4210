import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { getGroup, getUsers, getErrorMessage } from '../api/api.js';
import MembersTab from '../components/MembersTab.jsx';
import ExpensesTab from '../components/ExpensesTab.jsx';
import BalancesTab from '../components/BalancesTab.jsx';

function GroupDetailPage() {
  const { id } = useParams();
  const [group, setGroup] = useState(null);
  const [users, setUsers] = useState([]);
  const [tab, setTab] = useState('expenses');
  const [error, setError] = useState('');

  function loadGroup() {
    getGroup(id)
      .then(data => setGroup(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  useEffect(() => {
    loadGroup();
    getUsers()
      .then(data => setUsers(data))
      .catch(err => setError(getErrorMessage(err)));
  }, [id]);

  // turns a user id into a name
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

  return (
    <div>
      <Link to="/">&larr; All groups</Link>
      <h2>{group.name}</h2>
      <p className="muted">{group.description}</p>

      <div className="tabs">
        <button className={tab === 'expenses' ? 'tab active' : 'tab'} onClick={() => setTab('expenses')}>Expenses</button>
        <button className={tab === 'balances' ? 'tab active' : 'tab'} onClick={() => setTab('balances')}>Balances</button>
        <button className={tab === 'members' ? 'tab active' : 'tab'} onClick={() => setTab('members')}>Members</button>
      </div>

      {tab === 'expenses' && <ExpensesTab group={group} userName={userName} />}
      {tab === 'balances' && <BalancesTab group={group} userName={userName} />}
      {tab === 'members' && (
        <MembersTab group={group} users={users} userName={userName} onChanged={loadGroup} />
      )}
    </div>
  );
}

export default GroupDetailPage;
