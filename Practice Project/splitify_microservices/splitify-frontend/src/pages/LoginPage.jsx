import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { login, register, setAuth, getErrorMessage } from '../api/api.js';

function LoginPage({ onAuthSuccess }) {
  const [mode, setMode] = useState('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const redirectTo = searchParams.get('redirect') || '/';

  function handleSubmit(e) {
    e.preventDefault();
    setError('');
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

  return (
    <div style={{ maxWidth: '420px', margin: '40px auto' }}>
      <div className="card">
        <h2 style={{ marginTop: 0 }}>{mode === 'login' ? 'Sign in to Splitify' : 'Create your Splitify account'}</h2>
        <div className="tabs" style={{ marginTop: '8px' }}>
          <button
            type="button"
            className={mode === 'login' ? 'tab active' : 'tab'}
            onClick={() => { setMode('login'); setError(''); }}
          >
            Login
          </button>
          <button
            type="button"
            className={mode === 'register' ? 'tab active' : 'tab'}
            onClick={() => { setMode('register'); setError(''); }}
          >
            Register
          </button>
        </div>

        {error && <p className="error">{error}</p>}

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
        </form>
      </div>
    </div>
  );
}

export default LoginPage;
