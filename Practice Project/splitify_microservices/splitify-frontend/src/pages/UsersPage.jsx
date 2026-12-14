import { useEffect, useState } from 'react';
import {
  getUsers,
  getUser,
  createUser,
  updateUser,
  deleteUser,
  getErrorMessage,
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

function UsersPage() {
  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState('');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [editingId, setEditingId] = useState(null);
  const [editForm, setEditForm] = useState({ name: '', email: '', phone: '' });
  const [selectedUser, setSelectedUser] = useState(null);
  const [error, setError] = useState('');

  function loadUsers() {
    getUsers()
      .then(data => setUsers(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  useEffect(() => {
    loadUsers();
  }, []);

  function handleSubmit(e) {
    e.preventDefault();
    setError('');
    createUser({ name: name.trim(), email: email.trim(), phone: phone.trim() })
      .then(() => {
        setName('');
        setEmail('');
        setPhone('');
        loadUsers();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function startEdit(user) {
    setError('');
    setEditingId(user.id);
    setEditForm({ name: user.name || '', email: user.email || '', phone: user.phone || '' });
  }

  function handleUpdate(id) {
    setError('');
    updateUser(id, {
      name: editForm.name.trim(),
      email: editForm.email.trim(),
      phone: editForm.phone.trim(),
    })
      .then(() => {
        setEditingId(null);
        if (selectedUser && selectedUser.id === id) {
          handleView(id);
        }
        loadUsers();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleDelete(id) {
    setError('');
    deleteUser(id)
      .then(() => {
        if (selectedUser && selectedUser.id === id) {
          setSelectedUser(null);
        }
        loadUsers();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleView(id) {
    setError('');
    getUser(id)
      .then(data => setSelectedUser(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  const filteredUsers = users.filter(u => {
    const q = search.trim().toLowerCase();
    if (!q) return true;
    return (
      (u.name || '').toLowerCase().includes(q) ||
      (u.email || '').toLowerCase().includes(q) ||
      (u.phone || '').toLowerCase().includes(q)
    );
  });

  return (
    <div>
      <h2>Friends &amp; Users</h2>

      <form className="card form-row" onSubmit={handleSubmit}>
        <input
          placeholder="Name"
          value={name}
          onChange={e => setName(e.target.value)}
          required
        />
        <input
          type="email"
          placeholder="Email"
          value={email}
          onChange={e => setEmail(e.target.value)}
          required
        />
        <input
          placeholder="Phone"
          value={phone}
          onChange={e => setPhone(e.target.value)}
        />
        <button type="submit">Add friend</button>
      </form>

      {error && <p className="error">{error}</p>}

      {users.length > 0 && (
        <div className="form-row">
          <input
            placeholder="Search by name, email, or phone..."
            value={search}
            onChange={e => setSearch(e.target.value)}
            style={{ width: '100%', maxWidth: '320px' }}
          />
        </div>
      )}

      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>Name</th>
            <th>Email</th>
            <th>Phone</th>
            <th className="right">Actions</th>
          </tr>
        </thead>
        <tbody>
          {filteredUsers.map(user => (
            <tr key={user.id}>
              <td>{user.id}</td>
              <td>
                {editingId === user.id ? (
                  <input
                    value={editForm.name}
                    onChange={e => setEditForm({ ...editForm, name: e.target.value })}
                  />
                ) : (
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: '8px' }}>
                    <span className="avatar">{initials(user.name)}</span>
                    {user.name}
                  </span>
                )}
              </td>
              <td>
                {editingId === user.id ? (
                  <input
                    type="email"
                    value={editForm.email}
                    onChange={e => setEditForm({ ...editForm, email: e.target.value })}
                  />
                ) : (
                  user.email
                )}
              </td>
              <td>
                {editingId === user.id ? (
                  <input
                    value={editForm.phone}
                    onChange={e => setEditForm({ ...editForm, phone: e.target.value })}
                  />
                ) : (
                  user.phone
                )}
              </td>
              <td className="right">
                <div className="actions-cell">
                  {editingId === user.id ? (
                    <>
                      <button className="small" onClick={() => handleUpdate(user.id)}>Save</button>
                      <button className="small secondary" onClick={() => setEditingId(null)}>Cancel</button>
                    </>
                  ) : (
                    <>
                      <button className="small secondary" onClick={() => handleView(user.id)}>Details</button>
                      <button className="small" onClick={() => startEdit(user)}>Edit</button>
                      <button className="small danger" onClick={() => handleDelete(user.id)}>Delete</button>
                    </>
                  )}
                </div>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {filteredUsers.length === 0 && <p className="muted">No users found.</p>}

      {selectedUser && (
        <div className="detail-box">
          <div className="expense-head">
            <strong>User #{selectedUser.id} Details</strong>
            <button className="small secondary" onClick={() => setSelectedUser(null)}>Close</button>
          </div>
          <p><strong>Name:</strong> {selectedUser.name}</p>
          <p><strong>Email:</strong> {selectedUser.email}</p>
          <p><strong>Phone:</strong> {selectedUser.phone || '—'}</p>
        </div>
      )}
    </div>
  );
}

export default UsersPage;
