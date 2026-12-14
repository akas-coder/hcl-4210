import { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { getInvite, acceptInvite, getToken, getErrorMessage } from '../api/api.js';

function JoinGroupPage() {
  const { token } = useParams();
  const navigate = useNavigate();
  const [invite, setInvite] = useState(null);
  const [error, setError] = useState('');
  const [joining, setJoining] = useState(false);
  const isLoggedIn = Boolean(getToken());

  useEffect(() => {
    getInvite(token)
      .then(data => setInvite(data))
      .catch(err => setError(getErrorMessage(err)));
  }, [token]);

  function handleAccept() {
    setError('');
    setJoining(true);
    acceptInvite(token)
      .then(group => navigate('/groups/' + group.id))
      .catch(err => setError(getErrorMessage(err)))
      .finally(() => setJoining(false));
  }

  return (
    <div style={{ maxWidth: '480px', margin: '40px auto' }}>
      <div className="card">
        <h2 style={{ marginTop: 0 }}>Group Invitation</h2>
        {error && <p className="error">{error}</p>}
        {!invite && !error && <p className="muted">Loading invite...</p>}

        {invite && (
          <div>
            <p>
              You&apos;ve been invited to join <strong>{invite.groupName}</strong> on Splitify!
            </p>
            <p className="muted" style={{ fontSize: '13px' }}>
              Invited email: {invite.email}
            </p>

            {isLoggedIn ? (
              <button onClick={handleAccept} disabled={joining}>
                {joining ? 'Joining...' : 'Accept & Join Group'}
              </button>
            ) : (
              <div>
                <p className="muted">Please sign in or register first to join this group.</p>
                <Link to={`/login?redirect=/invite/${token}`}>
                  <button type="button">Sign in / Register to Join</button>
                </Link>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}

export default JoinGroupPage;
