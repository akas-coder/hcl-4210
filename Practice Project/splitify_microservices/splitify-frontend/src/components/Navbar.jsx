import { useEffect, useState } from 'react';
import { NavLink, useNavigate, useLocation } from 'react-router-dom';
import {
  clearAuth,
  getNotifications,
  getUnreadNotificationCount,
  markNotificationRead,
  markAllNotificationsRead,
} from '../api/api.js';

function Navbar({ currentUser, onLogout }) {
  const navigate = useNavigate();
  const location = useLocation();
  const [unreadCount, setUnreadCount] = useState(0);
  const [open, setOpen] = useState(false);
  const [recent, setRecent] = useState([]);

  function refreshUnread() {
    if (!currentUser) return;
    getUnreadNotificationCount()
      .then(res => setUnreadCount(res.count || 0))
      .catch(() => {});
  }

  useEffect(() => {
    refreshUnread();
    if (!currentUser) return;
    const timer = setInterval(refreshUnread, 20000);
    return () => clearInterval(timer);
  }, [currentUser, location.pathname]);

  function toggleDropdown() {
    const next = !open;
    setOpen(next);
    if (next) {
      getNotifications()
        .then(data => setRecent(data.slice(0, 6)))
        .catch(() => {});
    }
  }

  function handleClickNotification(n) {
    setOpen(false);
    if (!n.read) {
      markNotificationRead(n.id)
        .then(() => refreshUnread())
        .catch(() => {});
    }
    if (n.groupId) {
      navigate('/groups/' + n.groupId);
    }
  }

  function handleMarkAll() {
    markAllNotificationsRead()
      .then(() => {
        setUnreadCount(0);
        setRecent(recent.map(r => ({ ...r, read: true })));
      })
      .catch(() => {});
  }

  function handleLogout() {
    clearAuth();
    setOpen(false);
    if (onLogout) onLogout();
    navigate('/login');
  }

  return (
    <div className="navbar" style={{ position: 'relative' }}>
      <span className="brand">
        <span className="brand-badge">S</span>
        Splitify
      </span>
      {currentUser ? (
        <>
          <NavLink to="/" end>Groups</NavLink>
          <NavLink to="/users">Friends &amp; Users</NavLink>

          <div style={{ position: 'relative' }}>
            <button
              type="button"
              className="small"
              style={{ background: 'rgba(255,255,255,0.2)', color: '#fff', position: 'relative' }}
              onClick={toggleDropdown}
              aria-label="Notifications"
            >
              &#128276;
              {unreadCount > 0 && (
                <span
                  style={{
                    marginLeft: '6px',
                    background: '#ff652f',
                    color: '#fff',
                    borderRadius: '999px',
                    padding: '1px 6px',
                    fontSize: '11px',
                    fontWeight: 700,
                  }}
                >
                  {unreadCount}
                </span>
              )}
            </button>

            {open && (
              <div
                className="card"
                style={{
                  position: 'absolute',
                  right: 0,
                  top: '40px',
                  width: '320px',
                  zIndex: 1000,
                  boxShadow: '0 8px 24px rgba(0,0,0,0.15)',
                }}
              >
                <div className="expense-head" style={{ marginBottom: '8px' }}>
                  <strong>Notifications</strong>
                  <div style={{ display: 'flex', gap: '6px' }}>
                    {unreadCount > 0 && (
                      <button type="button" className="small secondary" onClick={handleMarkAll}>
                        Mark all read
                      </button>
                    )}
                    <button
                      type="button"
                      className="small"
                      onClick={() => { setOpen(false); navigate('/notifications'); }}
                    >
                      All
                    </button>
                  </div>
                </div>
                {recent.length === 0 && <p className="muted" style={{ margin: 0 }}>No notifications yet.</p>}
                {recent.map(n => (
                  <div
                    key={n.id}
                    onClick={() => handleClickNotification(n)}
                    style={{
                      padding: '8px',
                      borderRadius: '6px',
                      marginBottom: '6px',
                      cursor: 'pointer',
                      background: n.read ? '#f8fafc' : '#e8f9f4',
                      borderLeft: n.read ? '3px solid #cbd5e1' : '3px solid #1cc29f',
                    }}
                  >
                    <div style={{ fontSize: '13px', fontWeight: 700 }}>{n.title}</div>
                    <div style={{ fontSize: '12px', color: '#475569' }}>{n.message}</div>
                  </div>
                ))}
              </div>
            )}
          </div>

          <span style={{ color: '#fff', fontSize: '14px', fontWeight: 600 }}>
            {currentUser.name}
          </span>
          <button
            type="button"
            className="small"
            style={{ background: 'rgba(255,255,255,0.2)', color: '#fff' }}
            onClick={handleLogout}
          >
            Logout
          </button>
        </>
      ) : (
        <NavLink to="/login">Sign in</NavLink>
      )}
    </div>
  );
}

export default Navbar;
