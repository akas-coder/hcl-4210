import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getGroups, getUsers, createGroup, getErrorMessage } from '../api/api.js';

function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map(p => p[0].toUpperCase())
    .join('');
}

function GroupsPage({ currentUser }) {
  const [groups, setGroups] = useState([]);
  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState('');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [createdBy, setCreatedBy] = useState(currentUser ? String(currentUser.id) : '');
  const [error, setError] = useState('');

  function loadGroups() {
    getGroups()
      .then(data => setGroups(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  useEffect(() => {
    loadGroups();
    getUsers()
      .then(data => setUsers(data))
      .catch(err => setError(getErrorMessage(err)));
  }, []);

  function handleSubmit(e) {
    e.preventDefault();
    setError('');

    if (users.length === 0) {
      setError('Add a friend/user first on the Friends & Users page.');
      return;
    }

    let creatorId = createdBy;
    if (creatorId === '' && users.length > 0) {
      creatorId = users[0].id;
    }

    createGroup({
      name: name.trim(),
      description: description.trim(),
      createdBy: Number(creatorId),
    })
      .then(() => {
        setName('');
        setDescription('');
        loadGroups();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function userName(userId) {
    const user = users.find(u => u.id === userId);
    return user ? user.name : 'User #' + userId;
  }

  const filteredGroups = groups.filter(g => {
    const q = search.trim().toLowerCase();
    if (!q) return true;
    return (
      (g.name || '').toLowerCase().includes(q) ||
      (g.description || '').toLowerCase().includes(q)
    );
  });

  return (
    <div>
      <h2>Groups</h2>

      <div className="summary-bar">
        <div className="stat-card">
          <div className="stat-label">Total Groups</div>
          <div className="stat-value">{groups.length}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Friends &amp; Users</div>
          <div className="stat-value">{users.length}</div>
        </div>
      </div>

      <form className="card form-row" onSubmit={handleSubmit}>
        <input
          placeholder="Group name (e.g. Goa Trip)"
          value={name}
          onChange={e => setName(e.target.value)}
          required
        />
        <input
          placeholder="Description"
          value={description}
          onChange={e => setDescription(e.target.value)}
        />
        <select value={createdBy} onChange={e => setCreatedBy(e.target.value)}>
          {users.map(user => (
            <option key={user.id} value={user.id}>{user.name}</option>
          ))}
        </select>
        <button type="submit" disabled={users.length === 0}>Create group</button>
      </form>

      {users.length === 0 && (
        <p className="muted">Add a user first (Friends &amp; Users page), then create a group.</p>
      )}
      {error && <p className="error">{error}</p>}

      {groups.length > 0 && (
        <div className="form-row">
          <input
            placeholder="Search groups..."
            value={search}
            onChange={e => setSearch(e.target.value)}
            style={{ width: '100%', maxWidth: '320px' }}
          />
        </div>
      )}

      <div className="grid">
        {filteredGroups.map(group => {
          const memberIds = group.memberIds || [];
          return (
            <Link key={group.id} to={'/groups/' + group.id} className="card group-card">
              <h3>{group.name}</h3>
              <p className="muted">{group.description || 'No description'}</p>
              <div className="pill-list">
                {memberIds.slice(0, 4).map(uid => (
                  <span key={uid} className="pill">
                    <span className="avatar">{initials(userName(uid))}</span>
                    {userName(uid)}
                  </span>
                ))}
                {memberIds.length > 4 && (
                  <span className="muted" style={{ alignSelf: 'center', fontSize: '13px' }}>
                    +{memberIds.length - 4} more
                  </span>
                )}
              </div>
              <p className="muted" style={{ fontSize: '12px', marginBottom: 0 }}>
                {memberIds.length} member(s) &middot; Created by {userName(group.createdBy)}
              </p>
            </Link>
          );
        })}
      </div>
      {filteredGroups.length === 0 && <p className="muted">No groups found.</p>}
    </div>
  );
}

export default GroupsPage;
