import { useEffect, useState } from 'react';
import {
  getGroupMembers,
  addMember,
  removeMember,
  isGroupMember,
  getErrorMessage,
} from '../api/api.js';

function MembersTab({ group, users, userName, onChanged }) {
  const [memberIds, setMemberIds] = useState(group.memberIds || []);
  const [selectedUser, setSelectedUser] = useState('');
  const [checkUserId, setCheckUserId] = useState('');
  const [checkResult, setCheckResult] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    setMemberIds(group.memberIds || []);
    getGroupMembers(group.id)
      .then(ids => setMemberIds(ids))
      .catch(() => {});
  }, [group.id, group.memberIds]);

  // only users who are not already in the group
  const availableUsers = users.filter(user => !memberIds.includes(user.id));

  function handleAdd(e) {
    e.preventDefault();
    setError('');

    let userId = selectedUser;
    if (userId === '' && availableUsers.length > 0) {
      userId = availableUsers[0].id;
    }
    if (userId === '') {
      return;
    }

    addMember(group.id, Number(userId))
      .then(() => {
        setSelectedUser('');
        setCheckResult(null);
        onChanged();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleRemove(userId) {
    setError('');
    removeMember(group.id, userId)
      .then(() => {
        setCheckResult(null);
        onChanged();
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
    if (targetId === '') {
      return;
    }
    isGroupMember(group.id, Number(targetId))
      .then(res => setCheckResult({ userId: Number(targetId), isMember: Boolean(res) }))
      .catch(err => setError(getErrorMessage(err)));
  }

  return (
    <div>
      <form className="card form-row" onSubmit={handleAdd}>
        <select value={selectedUser} onChange={e => setSelectedUser(e.target.value)}>
          {availableUsers.map(user => (
            <option key={user.id} value={user.id}>{user.name}</option>
          ))}
        </select>
        <button type="submit" disabled={availableUsers.length === 0}>Add member</button>
      </form>
      {availableUsers.length === 0 && <p className="muted">Everyone is already in this group.</p>}
      {error && <p className="error">{error}</p>}

      <table>
        <thead>
          <tr>
            <th>Member</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {memberIds.map(userId => (
            <tr key={userId}>
              <td>{userName(userId)}</td>
              <td className="right">
                <button className="small danger" onClick={() => handleRemove(userId)}>Remove</button>
              </td>
            </tr>
          ))}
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
