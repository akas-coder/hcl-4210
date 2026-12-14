import { useEffect, useState } from 'react';
import {
  getGroupMembers,
  getBalances,
  searchUsers,
  addMember,
  removeMember,
  isGroupMember,
  createGroupInvite,
  getErrorMessage,
  money,
} from '../api/api.js';

function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map(p => p[0].toUpperCase())
    .join('');
}

function MembersTab({ group, currentUser, users, userName, onChanged }) {
  const [memberIds, setMemberIds] = useState(group.memberIds || []);
  const [balances, setBalances] = useState([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState([]);
  const [selectedUserId, setSelectedUserId] = useState('');
  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteData, setInviteData] = useState(null);
  const [copied, setCopied] = useState(false);
  const [checkUserId, setCheckUserId] = useState('');
  const [checkResult, setCheckResult] = useState(null);
  const [success, setSuccess] = useState('');
  const [error, setError] = useState('');

  function loadMemberDetails() {
    getGroupMembers(group.id)
      .then(ids => setMemberIds(ids))
      .catch(() => {});
    getBalances(group.id)
      .then(data => setBalances(data))
      .catch(() => {});
  }

  useEffect(() => {
    setMemberIds(group.memberIds || []);
    loadMemberDetails();
  }, [group.id, group.memberIds]);

  const localAvailable = users.filter(u => {
    if (memberIds.includes(u.id)) return false;
    const q = searchQuery.trim().toLowerCase();
    if (!q) return true;
    return (
      (u.name || '').toLowerCase().includes(q) ||
      (u.email || '').toLowerCase().includes(q)
    );
  });

  useEffect(() => {
    if (!searchQuery.trim()) {
      setSearchResults(localAvailable);
      return;
    }
    searchUsers(searchQuery.trim())
      .then(data => setSearchResults(data.filter(u => !memberIds.includes(u.id))))
      .catch(() => setSearchResults(localAvailable));
  }, [searchQuery, memberIds, users]);

  function handleAddUser(userId) {
    if (!userId) return;
    setError('');
    setSuccess('');
    addMember(group.id, Number(userId))
      .then(() => {
        setSuccess('Member added to group.');
        setSearchQuery('');
        setSelectedUserId('');
        onChanged();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleQuickAdd(e) {
    e.preventDefault();
    const targetId = selectedUserId || (localAvailable.length > 0 ? localAvailable[0].id : '');
    if (!targetId) return;
    handleAddUser(targetId);
  }

  function handleRemove(userId) {
    setError('');
    setSuccess('');
    removeMember(group.id, userId)
      .then(() => {
        setSuccess('Member removed from group.');
        onChanged();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleCreateInvite(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setCopied(false);
    createGroupInvite(group.id, inviteEmail.trim(), currentUser ? currentUser.id : null)
      .then(res => {
        setInviteData(res);
        setInviteEmail('');
        setSuccess(`Invitation email & link created for ${res.email}.`);
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleCheckMembership(e) {
    e.preventDefault();
    setError('');
    let targetId = checkUserId;
    if (targetId === '' && users.length > 0) {
      targetId = users[0].id;
    }
    if (targetId === '') return;

    isGroupMember(group.id, Number(targetId))
      .then(res => setCheckResult({ userId: Number(targetId), isMember: Boolean(res) }))
      .catch(err => setError(getErrorMessage(err)));
  }

  const inviteUrl = inviteData ? `${window.location.origin}/invite/${inviteData.token}` : '';
  const gmailUrl = inviteData
    ? `https://mail.google.com/mail/?view=cm&fs=1&to=${encodeURIComponent(
        inviteData.email
      )}&su=${encodeURIComponent(
        `Join "${group.name}" on Splitify`
      )}&body=${encodeURIComponent(
        `Hi,\n\nYou've been invited to join the group "${group.name}" on Splitify to split expenses together.\n\nClick this link to join:\n${inviteUrl}\n`
      )}`
    : '';

  function copyLink() {
    if (!inviteUrl) return;
    navigator.clipboard.writeText(inviteUrl).then(() => setCopied(true));
  }

  const displayList = searchQuery.trim() ? searchResults : localAvailable;

  return (
    <div>
      {success && <p className="success">{success}</p>}
      {error && <p className="error">{error}</p>}

      <div className="two-col-grid">
        <div className="card" style={{ marginBottom: 0 }}>
          <h3 style={{ marginTop: 0 }}>Add existing registered user</h3>
        {localAvailable.length > 0 && (
          <form className="form-row" onSubmit={handleQuickAdd}>
            <select value={selectedUserId} onChange={e => setSelectedUserId(e.target.value)}>
              {localAvailable.map(u => (
                <option key={u.id} value={u.id}>{u.name} ({u.email})</option>
              ))}
            </select>
            <button type="submit">Add member</button>
          </form>
        )}

        <div className="form-row">
          <input
            placeholder="Search registered users by name or email..."
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            style={{ flex: 1, minWidth: '240px' }}
          />
        </div>
        {displayList.length === 0 ? (
          <p className="muted" style={{ marginBottom: 0 }}>No matching non-member users found.</p>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
            {displayList.slice(0, 6).map(u => (
              <div key={u.id} className="debt-row" style={{ padding: '6px 0', borderBottom: '1px solid #edf1f5' }}>
                <span>
                  <strong>{u.name}</strong> <span className="muted">({u.email})</span>
                </span>
                <button type="button" className="small" onClick={() => handleAddUser(u.id)}>
                  Add to group
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

        <div className="card" style={{ marginBottom: 0 }}>
          <h3 style={{ marginTop: 0 }}>Invite member by email / Gmail link</h3>
        <form className="form-row" onSubmit={handleCreateInvite}>
          <input
            type="email"
            placeholder="Friend's email (e.g. friend@gmail.com)"
            value={inviteEmail}
            onChange={e => setInviteEmail(e.target.value)}
            required
          />
          <button type="submit">Send invite</button>
        </form>
        {inviteData && (
          <div className="detail-box" style={{ marginBottom: 0 }}>
            <p style={{ marginTop: 0 }}>
              Invite created for <strong>{inviteData.email}</strong> (expires in 7 days):
            </p>
            <input
              readOnly
              value={inviteUrl}
              style={{ width: '100%', marginBottom: '10px' }}
              onClick={e => e.target.select()}
            />
            <div className="form-row" style={{ marginBottom: 0 }}>
              <a href={gmailUrl} target="_blank" rel="noreferrer">
                <button type="button">Open in Gmail</button>
              </a>
              <button type="button" className="secondary" onClick={copyLink}>
                {copied ? 'Copied!' : 'Copy link'}
              </button>
            </div>
          </div>
        )}
        </div>
      </div>

      <h3>Group members ({memberIds.length})</h3>
      <table>
        <thead>
          <tr>
            <th>Member</th>
            <th>Email</th>
            <th>Paid</th>
            <th>Owed</th>
            <th>Net Balance</th>
            <th>Expenses</th>
            <th className="right">Action</th>
          </tr>
        </thead>
        <tbody>
          {memberIds.map(userId => {
            const userObj = users.find(u => u.id === userId);
            const bal = balances.find(b => b.userId === userId);
            const net = Number(bal ? bal.netAmount : 0);
            return (
              <tr key={userId}>
                <td>
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: '8px' }}>
                    {userObj && userObj.profilePictureUrl ? (
                      <img
                        src={userObj.profilePictureUrl}
                        alt={userName(userId)}
                        className="avatar"
                        style={{ objectFit: 'cover' }}
                      />
                    ) : (
                      <span className="avatar">{initials(userName(userId))}</span>
                    )}
                    {userName(userId)}
                  </span>
                </td>
                <td className="muted">{userObj ? userObj.email : '—'}</td>
                <td>{money(bal ? bal.totalPaid : 0)}</td>
                <td>{money(bal ? bal.totalOwed : 0)}</td>
                <td>
                  <span className={net > 0 ? 'positive' : net < 0 ? 'negative' : 'muted'}>
                    {net > 0 ? `+${money(net)}` : net < 0 ? `-${money(-net)}` : money(0)}
                  </span>
                </td>
                <td>{bal ? bal.expenseCount : 0}</td>
                <td className="right">
                  <button className="small danger" onClick={() => handleRemove(userId)}>Remove</button>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>

      {users.length > 0 && (
        <form className="card form-row" onSubmit={handleCheckMembership}>
          <span>Verify membership:</span>
          <select value={checkUserId} onChange={e => setCheckUserId(e.target.value)}>
            {users.map(user => (
              <option key={user.id} value={user.id}>{user.name}</option>
            ))}
          </select>
          <button type="submit" className="secondary small">Check</button>
          {checkResult && (
            <span className={checkResult.isMember ? 'positive' : 'muted'}>
              {userName(checkResult.userId)} is {checkResult.isMember ? 'a member' : 'not a member'}
            </span>
          )}
        </form>
      )}
    </div>
  );
}

export default MembersTab;
