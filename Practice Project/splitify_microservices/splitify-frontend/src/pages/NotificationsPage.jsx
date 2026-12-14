import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  getNotifications,
  markNotificationRead,
  markAllNotificationsRead,
  getErrorMessage,
} from '../api/api.js';

function NotificationsPage() {
  const [notifications, setNotifications] = useState([]);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  function load() {
    getNotifications()
      .then(data => setNotifications(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  useEffect(() => {
    load();
  }, []);

  function handleOpen(n) {
    const go = () => {
      if (n.groupId) {
        navigate('/groups/' + n.groupId);
      }
    };
    if (!n.read) {
      markNotificationRead(n.id)
        .then(() => {
          load();
          go();
        })
        .catch(() => go());
    } else {
      go();
    }
  }

  function handleMarkRead(e, id) {
    e.stopPropagation();
    markNotificationRead(id)
      .then(() => load())
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleMarkAll() {
    markAllNotificationsRead()
      .then(() => load())
      .catch(err => setError(getErrorMessage(err)));
  }

  const unreadCount = notifications.filter(n => !n.read).length;

  return (
    <div>
      <div className="expense-head">
        <h2>Notifications ({unreadCount} unread)</h2>
        {unreadCount > 0 && (
          <button className="small secondary" onClick={handleMarkAll}>Mark all as read</button>
        )}
      </div>

      {error && <p className="error">{error}</p>}

      {notifications.length === 0 && <p className="muted">No notifications yet.</p>}

      {notifications.map(n => (
        <div
          key={n.id}
          className="card"
          style={{
            cursor: n.groupId ? 'pointer' : 'default',
            borderLeft: n.read ? '4px solid #cbd5e1' : '4px solid #1cc29f',
            background: n.read ? '#fff' : '#f2fbf8',
          }}
          onClick={() => handleOpen(n)}
        >
          <div className="expense-head">
            <strong>{n.title}</strong>
            <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
              {!n.read && (
                <button className="small secondary" onClick={e => handleMarkRead(e, n.id)}>
                  Mark read
                </button>
              )}
              <span className="muted" style={{ fontSize: '12px' }}>
                {n.createdAt ? new Date(n.createdAt).toLocaleString() : ''}
              </span>
            </div>
          </div>
          <p style={{ margin: '6px 0 0 0' }}>{n.message}</p>
        </div>
      ))}
    </div>
  );
}

export default NotificationsPage;
