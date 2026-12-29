import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  login,
  register,
  forgotPassword,
  verifyResetOtp,
  resetPassword,
  setAuth,
  getErrorMessage,
} from '../api/api.js';

function LoginPage({ onAuthSuccess }) {
  const [mode, setMode] = useState('login'); // 'login' | 'register' | 'forgot'
  const [forgotStep, setForgotStep] = useState('email'); // 'email' | 'otp' | 'newPassword'
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [success, setSuccess] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const redirectTo = searchParams.get('redirect') || '/';

  function switchMode(nextMode) {
    setMode(nextMode);
    setError('');
    setSuccess('');
    if (nextMode === 'forgot') {
      setForgotStep('email');
      setOtp('');
      setNewPassword('');
      setConfirmPassword('');
    }
  }

  function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setLoading(true);

    const action =
      mode === 'login'
        ? login({ email: email.trim(), password })
        : register({ name: name.trim(), email: email.trim(), phone: phone.trim(), password });

    action
      .then(data => {
        setAuth(data.token, data.user);
        if (onAuthSuccess) onAuthSuccess(data.user);
        navigate(redirectTo);
      })
      .catch(err => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }

  function handleSendOtp(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setLoading(true);

    forgotPassword(email.trim())
      .then(res => {
        setSuccess(res.message || 'OTP sent to your registered email.');
        setForgotStep('otp');
      })
      .catch(err => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }

  function handleVerifyOtp(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setLoading(true);

    verifyResetOtp(email.trim(), otp.trim())
      .then(() => {
        setSuccess('OTP verified! Enter your new password.');
        setForgotStep('newPassword');
      })
      .catch(err => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }

  function handleResetPassword(e) {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);
    resetPassword(email.trim(), otp.trim(), newPassword)
      .then(res => {
        setMode('login');
        setPassword('');
        setOtp('');
        setNewPassword('');
        setConfirmPassword('');
        setSuccess(res.message || 'Password updated successfully. You can now sign in.');
      })
      .catch(err => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }

  return (
    <div style={{ maxWidth: '420px', margin: '40px auto' }}>
      <div className="card">
        <h2 style={{ marginTop: 0 }}>
          {mode === 'login'
            ? 'Sign in to Splitify'
            : mode === 'register'
              ? 'Create your Splitify account'
              : 'Reset your password'}
        </h2>

        {mode !== 'forgot' && (
          <div className="tabs" style={{ marginTop: '8px' }}>
            <button
              type="button"
              className={mode === 'login' ? 'tab active' : 'tab'}
              onClick={() => switchMode('login')}
            >
              Login
            </button>
            <button
              type="button"
              className={mode === 'register' ? 'tab active' : 'tab'}
              onClick={() => switchMode('register')}
            >
              Register
            </button>
          </div>
        )}

        {success && <p className="success">{success}</p>}
        {error && <p className="error">{error}</p>}

        {mode !== 'forgot' ? (
          <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {mode === 'register' && (
              <>
                <input
                  placeholder="Full name"
                  value={name}
                  onChange={e => setName(e.target.value)}
                  required
                />
                <input
                  placeholder="Phone (optional)"
                  value={phone}
                  onChange={e => setPhone(e.target.value)}
                />
              </>
            )}
            <input
              type="email"
              placeholder="Email (e.g. you@gmail.com)"
              value={email}
              onChange={e => setEmail(e.target.value)}
              required
            />
            <input
              type="password"
              placeholder="Password (min 6 chars)"
              value={password}
              onChange={e => setPassword(e.target.value)}
              minLength={6}
              required
            />
            <button type="submit" disabled={loading}>
              {loading ? 'Please wait...' : mode === 'login' ? 'Sign in' : 'Create account'}
            </button>
            {mode === 'login' && (
              <button
                type="button"
                className="secondary"
                onClick={() => switchMode('forgot')}
                style={{ marginTop: '2px' }}
              >
                Forgot password?
              </button>
            )}
          </form>
        ) : forgotStep === 'email' ? (
          <form onSubmit={handleSendOtp} style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <p className="muted" style={{ margin: 0 }}>
              Enter your registered email address and we&apos;ll send a 6-digit OTP.
            </p>
            <input
              type="email"
              placeholder="Registered email (e.g. you@gmail.com)"
              value={email}
              onChange={e => setEmail(e.target.value)}
              required
            />
            <button type="submit" disabled={loading}>
              {loading ? 'Sending OTP...' : 'Send OTP'}
            </button>
            <button type="button" className="secondary" onClick={() => switchMode('login')}>
              Back to Login
            </button>
          </form>
        ) : forgotStep === 'otp' ? (
          <form onSubmit={handleVerifyOtp} style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <p className="muted" style={{ margin: 0 }}>
              Enter the 6-digit OTP sent to <strong>{email.trim()}</strong>.
            </p>
            <input
              type="text"
              placeholder="6-digit OTP"
              value={otp}
              onChange={e => setOtp(e.target.value)}
              maxLength={6}
              required
            />
            <button type="submit" disabled={loading}>
              {loading ? 'Verifying...' : 'Verify OTP'}
            </button>
            <div style={{ display: 'flex', gap: '8px' }}>
              <button
                type="button"
                className="secondary"
                style={{ flex: 1 }}
                onClick={handleSendOtp}
                disabled={loading}
              >
                Resend OTP
              </button>
              <button
                type="button"
                className="secondary"
                style={{ flex: 1 }}
                onClick={() => { setForgotStep('email'); setError(''); setSuccess(''); }}
              >
                Change email
              </button>
            </div>
          </form>
        ) : (
          <form onSubmit={handleResetPassword} style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            <p className="muted" style={{ margin: 0 }}>
              Set a new password for <strong>{email.trim()}</strong>.
            </p>
            <input
              type="password"
              placeholder="New password (min 6 chars)"
              value={newPassword}
              onChange={e => setNewPassword(e.target.value)}
              minLength={6}
              required
            />
            <input
              type="password"
              placeholder="Confirm new password"
              value={confirmPassword}
              onChange={e => setConfirmPassword(e.target.value)}
              minLength={6}
              required
            />
            <button type="submit" disabled={loading}>
              {loading ? 'Updating...' : 'Reset Password'}
            </button>
            <button type="button" className="secondary" onClick={() => switchMode('login')}>
              Cancel
            </button>
          </form>
        )}
      </div>
    </div>
  );
}

export default LoginPage;
