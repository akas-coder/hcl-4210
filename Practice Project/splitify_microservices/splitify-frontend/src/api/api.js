import axios from 'axios';
const TOKEN_KEY = 'splitify_token';
const USER_KEY = 'splitify_user';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function getStoredUser() {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function setAuth(token, user) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

// All calls go to /api by default. In development Vite forwards them to the gateway,
// in Docker nginx forwards them to the gateway, or VITE_API_BASE_URL can point to an AWS ALB/API Gateway.
const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
});

client.interceptors.request.use(config => {
  const token = getToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

client.interceptors.response.use(
  res => res,
  err => {
    if (err.response && err.response.status === 401) {
      const path = window.location.pathname;
      if (!path.startsWith('/login') && !path.startsWith('/invite/')) {
        clearAuth();
        window.location.href = '/login';
      }
    }
    return Promise.reject(err);
  }
);

// Shows the "message" sent by the backend, or a clear fallback text.
export function getErrorMessage(err) {
  if (err.response && err.response.data) {
    if (err.response.data.message) {
      return err.response.data.message;
    }
    if (err.response.data.error) {
      return `${err.response.data.error} (status ${err.response.status})`;
    }
  }
  if (err.response) {
    if (err.response.status === 503) {
      return 'Service unavailable (503). Make sure service-registry, api-gateway, and user-service are running and registered in Eureka.';
    }
    return 'Request failed (status ' + err.response.status + ')';
  }
  return 'Cannot reach the server';
}

export function money(value) {
  return '\u20B9' + Number(value || 0).toFixed(2);
}

// ---------- auth (user-service) ----------
export function login(credentials) {
  return client.post('/auth/login', credentials).then(res => res.data);
}

export function register(data) {
  return client.post('/auth/register', data).then(res => res.data);
}

export function getMe() {
  return client.get('/auth/me').then(res => res.data);
}

export function forgotPassword(email) {
  return client.post('/auth/forgot-password', { email }).then(res => res.data);
}

export function verifyResetOtp(email, otp) {
  return client.post('/auth/verify-otp', { email, otp }).then(res => res.data);
}

export function resetPassword(email, otp, newPassword) {
  return client.post('/auth/reset-password', { email, otp, newPassword }).then(res => res.data);
}

// ---------- users (user-service) ----------
export function getUsers() {
  return client.get('/users').then(res => res.data);
}

export function getUser(id) {
  return client.get('/users/' + id).then(res => res.data);
}

export function searchUsers(query) {
  return client.get('/users/search', { params: { query } }).then(res => res.data);
}

export function createUser(user) {
  return client.post('/users', user).then(res => res.data);
}

export function updateUser(id, user) {
  return client.put('/users/' + id, user).then(res => res.data);
}

export function deleteUser(id) {
  return client.delete('/users/' + id).then(res => res.data);
}

// ---------- groups (group-service) ----------
export function getGroups() {
  return client.get('/groups').then(res => res.data);
}

export function getGroup(id) {
  return client.get('/groups/' + id).then(res => res.data);
}

export function createGroup(group) {
  return client.post('/groups', group).then(res => res.data);
}

export function deleteGroup(id) {
  return client.delete('/groups/' + id).then(res => res.data);
}

export function getGroupMembers(groupId) {
  return client.get('/groups/' + groupId + '/members').then(res => res.data);
}

export function addMember(groupId, userId) {
  return client.post('/groups/' + groupId + '/members', { userId: userId }).then(res => res.data);
}

export function removeMember(groupId, userId) {
  return client.delete('/groups/' + groupId + '/members/' + userId).then(res => res.data);
}

export function isGroupMember(groupId, userId) {
  return client.get('/groups/' + groupId + '/members/' + userId).then(res => res.data);
}

// ---------- group invites (group-service) ----------
export function createGroupInvite(groupId, email, invitedBy, frontendUrl) {
  return client.post('/groups/' + groupId + '/invites', { email, invitedBy, frontendUrl }).then(res => res.data);
}

export function getGroupInvites(groupId) {
  return client.get('/groups/' + groupId + '/invites').then(res => res.data);
}

export function resendGroupInvite(groupId, token, frontendUrl) {
  return client.post('/groups/' + groupId + '/invites/' + token + '/resend', { frontendUrl }).then(res => res.data);
}

export function getInvite(token) {
  return client.get('/groups/invites/' + token).then(res => res.data);
}

export function acceptInvite(token) {
  return client.post('/groups/invites/' + token + '/accept').then(res => res.data);
}

// ---------- expenses (expense-service) ----------
export function getExpenses(groupId) {
  return client.get('/expenses/group/' + groupId).then(res => res.data);
}

export function getExpense(id) {
  return client.get('/expenses/' + id).then(res => res.data);
}

function getShareBaseUrl() {
  const saved = (localStorage.getItem('splitify_share_base_url') || '').trim().replace(/\/+$/, '');
  if (saved) return saved;
  const envUrl = (import.meta.env.VITE_PUBLIC_URL || '').trim().replace(/\/+$/, '');
  if (envUrl) return envUrl;
  const host = window.location.hostname;
  const lanOrigin = typeof __LAN_ORIGIN__ !== 'undefined' ? __LAN_ORIGIN__ : '';
  if ((host === 'localhost' || host === '127.0.0.1') && lanOrigin) {
    return lanOrigin;
  }
  return window.location.origin;
}

export function createExpense(expense) {
  return client.post('/expenses', { ...expense, frontendUrl: expense.frontendUrl || getShareBaseUrl() }).then(res => res.data);
}

export function updateExpense(id, expense) {
  return client.put('/expenses/' + id, { ...expense, frontendUrl: expense.frontendUrl || getShareBaseUrl() }).then(res => res.data);
}

export function deleteExpense(id) {
  return client.delete('/expenses/' + id).then(res => res.data);
}

// ---------- settlements (settlement-service) ----------
export function getSettlements(groupId) {
  return client.get('/settlements/group/' + groupId).then(res => res.data);
}

export function getSettlement(id) {
  return client.get('/settlements/' + id).then(res => res.data);
}

export function createSettlement(settlement) {
  return client.post('/settlements', settlement).then(res => res.data);
}

export function createRazorpayOrder(data) {
  return client.post('/settlements/razorpay/order', data).then(res => res.data);
}

export function verifyRazorpaySettlement(data) {
  return client.post('/settlements/razorpay/verify', data).then(res => res.data);
}

export function sendPaymentReminder(groupId, toUserId, amount) {
  return client.post('/settlements/remind', { groupId, toUserId, amount }).then(res => res.data);
}

// ---------- balances (balance-service) ----------
export function getBalances(groupId) {
  return client.get('/balances/group/' + groupId).then(res => res.data);
}

export function getSimplifiedDebts(groupId) {
  return client.get('/balances/group/' + groupId + '/simplified').then(res => res.data);
}

export function getUserBalance(groupId, userId) {
  return client.get('/balances/group/' + groupId + '/user/' + userId).then(res => res.data);
}

// ---------- notifications (notification-service) ----------
export function getNotifications() {
  return client.get('/notifications').then(res => res.data);
}

export function getUnreadNotificationCount() {
  return client.get('/notifications/unread-count').then(res => res.data);
}

export function markNotificationRead(id) {
  return client.put('/notifications/' + id + '/read').then(res => res.data);
}

export function markAllNotificationsRead() {
  return client.put('/notifications/read-all').then(res => res.data);
}
