import { useState } from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import Navbar from './components/Navbar.jsx';
import GroupsPage from './pages/GroupsPage.jsx';
import GroupDetailPage from './pages/GroupDetailPage.jsx';
import UsersPage from './pages/UsersPage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import JoinGroupPage from './pages/JoinGroupPage.jsx';
import NotificationsPage from './pages/NotificationsPage.jsx';
import { getStoredUser, getToken } from './api/api.js';

function RequireAuth({ children }) {
  if (!getToken()) {
    return <Navigate to="/login" replace />;
  }
  return children;
}

function App() {
  const [currentUser, setCurrentUser] = useState(() => getStoredUser());

  return (
    <div>
      <Navbar currentUser={currentUser} onLogout={() => setCurrentUser(null)} />
      <div className="container">
        <Routes>
          <Route path="/login" element={<LoginPage onAuthSuccess={user => setCurrentUser(user)} />} />
          <Route path="/invite/:token" element={<JoinGroupPage />} />
          <Route
            path="/"
            element={
              <RequireAuth>
                <GroupsPage currentUser={currentUser} />
              </RequireAuth>
            }
          />
          <Route
            path="/groups/:id"
            element={
              <RequireAuth>
                <GroupDetailPage currentUser={currentUser} />
              </RequireAuth>
            }
          />
          <Route
            path="/users"
            element={
              <RequireAuth>
                <UsersPage />
              </RequireAuth>
            }
          />
          <Route
            path="/notifications"
            element={
              <RequireAuth>
                <NotificationsPage />
              </RequireAuth>
            }
          />
        </Routes>
      </div>
    </div>
  );
}

export default App;
