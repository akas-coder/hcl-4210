import { useEffect, useState } from 'react';
import {
  getGroupMembers,
  getBalances,
  searchUsers,
  addMember,
  removeMember,
  isGroupMember,
  createGroupInvite,
  getGroupInvites,
  resendGroupInvite,
  getErrorMessage,
  money,
} from '../api/api.js';

const SHARE_BASE_URL_KEY = 'splitify_share_base_url';

function getDefaultShareBaseUrl() {
  const envUrl = (import.meta.env.VITE_PUBLIC_URL || '').trim().replace(/\/+$/, '');
  if (envUrl) return envUrl;
  const host = window.location.hostname;
  const lanOrigin = typeof __LAN_ORIGIN__ !== 'undefined' ? __LAN_ORIGIN__ : '';
  if ((host === 'localhost' || host === '127.0.0.1') && lanOrigin) {
    return lanOrigin;
  }
  return window.location.origin;
}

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
  const [pendingInvites, setPendingInvites] = useState([]);
  const [resendingToken, setResendingToken] = useState('');
  const [shareBaseUrl, setShareBaseUrl] = useState(
    () => localStorage.getItem(SHARE_BASE_URL_KEY) || getDefaultShareBaseUrl()
  );
  const [copied, setCopied] = useState(false);
  const [copiedToken, setCopiedToken] = useState('');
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
    getGroupInvites(group.id)
      .then(data => setPendingInvites(Array.isArray(data) ? data : []))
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

  const defaultShareBaseUrl = getDefaultShareBaseUrl();
  const normalizedShareBaseUrl = (shareBaseUrl || defaultShareBaseUrl).trim().replace(/\/+$/, '');

  function handleShareBaseUrlChange(val) {
    setShareBaseUrl(val);
    if (val.trim()) {
      localStorage.setItem(SHARE_BASE_URL_KEY, val.trim().replace(/\/+$/, ''));
    } else {
      localStorage.removeItem(SHARE_BASE_URL_KEY);
    }
  }

  function resetShareBaseUrl() {
    localStorage.removeItem(SHARE_BASE_URL_KEY);
    setShareBaseUrl(defaultShareBaseUrl);
  }

  function buildInviteUrl(token) {
    return `${normalizedShareBaseUrl}/invite/${token}`;
  }

  function buildGmailUrl(email, token) {
    const url = buildInviteUrl(token);
    return `https://mail.google.com/mail/?view=cm&fs=1&to=${encodeURIComponent(
      email
    )}&su=${encodeURIComponent(
      `Join "${group.name}" on Splitify`
    )}&body=${encodeURIComponent(
      `Hi,\n\nYou've been invited to join the group "${group.name}" on Splitify to split expenses together.\n\nClick this link to join:\n${url}\n`
    )}`;
  }

  function handleCreateInvite(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setCopied(false);
    createGroupInvite(group.id, inviteEmail.trim(), currentUser ? currentUser.id : null, normalizedShareBaseUrl)
      .then(res => {
        setInviteData(res);
        setInviteEmail('');
        setSuccess(`Invitation email & link created for ${res.email}.`);
        loadMemberDetails();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleResendInvite(token) {
    setError('');
    setSuccess('');
    setResendingToken(token);
    resendGroupInvite(group.id, token, normalizedShareBaseUrl)
      .then(res => {
        setInviteData(res);
        setSuccess(`Invitation email resent to ${res.email}.`);
        loadMemberDetails();
      })
      .catch(err => setError(getErrorMessage(err)))
      .finally(() => setResendingToken(''));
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

  const inviteUrl = inviteData ? buildInviteUrl(inviteData.token) : '';
  const gmailUrl = inviteData ? buildGmailUrl(inviteData.email, inviteData.token) : '';

  function copyLink() {
    if (!inviteUrl) return;
    navigator.clipboard.writeText(inviteUrl).then(() => setCopied(true));
  }

  function copyTokenLink(token) {
    navigator.clipboard.writeText(buildInviteUrl(token)).then(() => {
      setCopiedToken(token);
      setTimeout(() => setCopiedToken(''), 2000);
    });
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
        <div className="form-row" style={{ marginBottom: '10px', alignItems: 'center' }}>
          <label className="muted" style={{ fontSize: '12px', minWidth: '130px' }}>
            Shareable base URL:
          </label>
          <input
            type="text"
            value={shareBaseUrl}
            onChange={e => handleShareBaseUrlChange(e.target.value)}
            placeholder="http://192.168.x.x:5173"
            style={{ flex: 1, fontSize: '13px' }}
          />
          {shareBaseUrl !== defaultShareBaseUrl && (
            <button type="button" className="small secondary" onClick={resetShareBaseUrl}>
              Reset
            </button>
          )}
        </div>
        {inviteData && (
          <div className="detail-box" style={{ marginBottom: '12px' }}>
            <p style={{ marginTop: 0 }}>
              Invite ready for <strong>{inviteData.email}</strong> (expires in 7 days):
            </p>
            <input
              readOnly
              value={inviteUrl}
              style={{ width: '100%', marginBottom: '10px' }}
              onClick={e => e.target.select()}
            />
            <div className="form-row" style={{ marginBottom: 0 }}>
              <button
                type="button"
                onClick={() => handleResendInvite(inviteData.token)}
                disabled={resendingToken === inviteData.token}
              >
                {resendingToken === inviteData.token ? 'Resending...' : 'Resend email'}
              </button>
              <a href={gmailUrl} target="_blank" rel="noreferrer">
                <button type="button" className="secondary">Open in Gmail</button>
              </a>
              <button type="button" className="secondary" onClick={copyLink}>
                {copied ? 'Copied!' : 'Copy link'}
              </button>
            </div>
          </div>
        )}
        {pendingInvites.length > 0 && (
          <div style={{ marginTop: '10px' }}>
            <div className="muted" style={{ fontSize: '13px', marginBottom: '6px' }}>
              Pending invitations ({pendingInvites.length})
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '6px' }}>
              {pendingInvites.map(inv => {
                const isExpired = inv.expiresAt && new Date(inv.expiresAt) < new Date();
                return (
                  <div
                    key={inv.token}
                    className="debt-row"
                    style={{ padding: '6px 0', borderBottom: '1px solid #edf1f5', gap: '8px', flexWrap: 'wrap' }}
                  >
                    <span>
                      <strong>{inv.email}</strong>{' '}
                      <span className="muted" style={{ fontSize: '12px' }}>
                        ({isExpired ? 'Expired' : 'Active'})
                      </span>
                    </span>
                    <span style={{ display: 'flex', gap: '6px' }}>
                      <button
                        type="button"
                        className="small"
                        onClick={() => handleResendInvite(inv.token)}
                        disabled={resendingToken === inv.token}
                      >
                        {resendingToken === inv.token ? 'Resending...' : 'Resend'}
                      </button>
                      <button
                        type="button"
                        className="small secondary"
                        onClick={() => copyTokenLink(inv.token)}
                      >
                        {copiedToken === inv.token ? 'Copied!' : 'Copy link'}
                      </button>
                      <a href={buildGmailUrl(inv.email, inv.token)} target="_blank" rel="noreferrer">
                        <button type="button" className="small secondary">Gmail</button>
                      </a>
                    </span>
                  </div>
                );
              })}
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
