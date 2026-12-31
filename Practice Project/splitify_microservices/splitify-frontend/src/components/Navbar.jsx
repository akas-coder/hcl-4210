import { useEffect, useState } from 'react';
import { NavLink, useNavigate, useLocation } from 'react-router-dom';
import {
  clearAuth,
  getNotifications,
  getUnreadNotificationCount,
  markNotificationRead,
  markAllNotificationsRead,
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

function Navbar({ currentUser, onLogout }) {
  const navigate = useNavigate();
  const location = useLocation();
  const [unreadCount, setUnreadCount] = useState(0);
  const [open, setOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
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
    setProfileOpen(false);
    if (next) {
      getNotifications()
        .then(data => setRecent(data.slice(0, 6)))
        .catch(() => {});
    }
  }

  function toggleProfile() {
    setProfileOpen(!profileOpen);
    setOpen(false);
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
    setProfileOpen(false);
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

          <div style={{ position: 'relative' }}>
            <button
              type="button"
              className="small"
              onClick={toggleProfile}
              style={{
                background: 'rgba(255,255,255,0.2)',
                color: '#fff',
                display: 'flex',
                alignItems: 'center',
                gap: '6px',
              }}
              aria-label="Profile"
            >
              <span
                style={{
                  width: '22px',
                  height: '22px',
                  borderRadius: '50%',
                  background: '#fff',
                  color: '#1cc29f',
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  fontSize: '11px',
                  fontWeight: 800,
                }}
              >
                {initials(currentUser.name)}
              </span>
              <span>{currentUser.name}</span>
              <span style={{ fontSize: '10px' }}>&#9662;</span>
            </button>

            {profileOpen && (
              <div
                className="card"
                style={{
                  position: 'absolute',
                  right: 0,
                  top: '40px',
                  width: '260px',
                  zIndex: 1000,
                  boxShadow: '0 8px 24px rgba(0,0,0,0.15)',
                  color: '#1e293b',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginBottom: '10px' }}>
                  <span className="avatar" style={{ width: '36px', height: '36px', fontSize: '14px' }}>
                    {initials(currentUser.name)}
                  </span>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: '15px' }}>{currentUser.name}</div>
                    <div className="muted" style={{ fontSize: '12px' }}>User #{currentUser.id}</div>
                  </div>
                </div>
                <div style={{ fontSize: '13px', borderTop: '1px solid #e2e8f0', paddingTop: '8px', display: 'flex', flexDirection: 'column', gap: '4px' }}>
                  <div>
                    <strong>Email:</strong> {currentUser.email || '—'}
                  </div>
                  <div>
                    <strong>Phone:</strong> {currentUser.phone || 'Not provided'}
                  </div>
                </div>
                <button
                  type="button"
                  className="small danger"
                  onClick={handleLogout}
                  style={{ width: '100%', marginTop: '12px' }}
                >
                  Logout
                </button>
              </div>
            )}
          </div>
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
