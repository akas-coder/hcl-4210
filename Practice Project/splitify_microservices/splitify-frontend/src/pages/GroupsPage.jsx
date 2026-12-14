import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getGroups, getUsers, createGroup, getErrorMessage } from '../api/api.js';

function GroupsPage() {
  const [groups, setGroups] = useState([]);
  const [users, setUsers] = useState([]);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [createdBy, setCreatedBy] = useState('');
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
      setError('Add a user first on the Users page.');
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

  function creatorName(userId) {
    const user = users.find(u => u.id === userId);
    return user ? user.name : 'User #' + userId;
  }

  return (
    <div>
      <h2>Groups</h2>

      <form className="card form-row" onSubmit={handleSubmit}>
        <input
          placeholder="Group name"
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

      {users.length === 0 && <p className="muted">Add a user first (Users page), then create a group.</p>}
      {error && <p className="error">{error}</p>}

      <div className="grid">
        {groups.map(group => (
          <Link key={group.id} to={'/groups/' + group.id} className="card group-card">
            <h3>{group.name}</h3>
            <p className="muted">{group.description || 'No description'}</p>
            <p>{(group.memberIds || []).length} member(s) &middot; by {creatorName(group.createdBy)}</p>
          </Link>
        ))}
      </div>
      {groups.length === 0 && <p className="muted">No groups yet.</p>}
    </div>
  );
}

export default GroupsPage;
