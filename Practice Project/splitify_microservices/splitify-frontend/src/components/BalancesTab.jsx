import { useEffect, useState } from 'react';
import {
  getBalances,
  getSimplifiedDebts,
  getUserBalance,
  getSettlements,
  getSettlement,
  createSettlement,
  sendPaymentReminder,
  getErrorMessage,
  money,
} from '../api/api.js';

function BalancesTab({ group, userName, onChanged }) {
  const [balances, setBalances] = useState([]);
  const [debts, setDebts] = useState([]);
  const [settlements, setSettlements] = useState([]);
  const [selectedSettlement, setSelectedSettlement] = useState(null);
  const [lookupUserId, setLookupUserId] = useState('');
  const [singleBalance, setSingleBalance] = useState(null);
  const [paidBy, setPaidBy] = useState('');
  const [paidTo, setPaidTo] = useState('');
  const [amount, setAmount] = useState('');
  const [success, setSuccess] = useState('');
  const [error, setError] = useState('');

  const memberIds = group.memberIds || [];

  function loadAll() {
    setError('');
    getBalances(group.id)
      .then(data => setBalances(data))
      .catch(err => setError(getErrorMessage(err)));
    getSimplifiedDebts(group.id)
      .then(data => setDebts(data))
      .catch(err => setError(getErrorMessage(err)));
    getSettlements(group.id)
      .then(data => setSettlements(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  useEffect(() => {
    loadAll();
    setSelectedSettlement(null);
    setSingleBalance(null);
  }, [group.id]);

  function handleSettle(debt) {
    setError('');
    setSuccess('');
    createSettlement({
      groupId: group.id,
      paidBy: debt.fromUserId,
      paidTo: debt.toUserId,
      amount: debt.amount,
    })
      .then(() => {
        setSuccess('Settlement recorded!');
        loadAll();
        if (onChanged) onChanged();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleRemind(debt) {
    setError('');
    setSuccess('');
    sendPaymentReminder(group.id, debt.fromUserId, debt.amount)
      .then(() => setSuccess(`Payment reminder sent to ${userName(debt.fromUserId)}!`))
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleManualSettlement(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    if (memberIds.length < 2) {
      setError('Need at least 2 members in the group to record a settlement.');
      return;
    }
    const fromId = paidBy === '' ? memberIds[0] : Number(paidBy);
    const toId = paidTo === '' ? memberIds[1] : Number(paidTo);

    createSettlement({
      groupId: group.id,
      paidBy: fromId,
      paidTo: toId,
      amount: Number(amount),
    })
      .then(() => {
        setAmount('');
        setSuccess('Payment recorded!');
        loadAll();
        if (onChanged) onChanged();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleViewSettlement(id) {
    setError('');
    getSettlement(id)
      .then(data => setSelectedSettlement(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleCheckUserBalance(e) {
    e.preventDefault();
    setError('');
    if (memberIds.length === 0) return;
    const uid = lookupUserId === '' ? memberIds[0] : Number(lookupUserId);
    getUserBalance(group.id, uid)
      .then(data => setSingleBalance(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  function describeBalance(amountValue) {
    const number = Number(amountValue);
    if (number > 0) {
      return <span className="positive">gets back {money(number)}</span>;
    }
    if (number < 0) {
      return <span className="negative">owes {money(-number)}</span>;
    }
    return <span className="muted">settled up</span>;
  }

  return (
    <div>
      {success && <p className="success">{success}</p>}
      {error && <p className="error">{error}</p>}

      <h3>Who owes whom</h3>
      {debts.length === 0 && <p className="muted">Everyone is settled up.</p>}
      {debts.map((debt, index) => (
        <div key={index} className="card debt-row">
          <span>
            <strong>{userName(debt.fromUserId)}</strong> pays <strong>{userName(debt.toUserId)}</strong>{' '}
            {money(debt.amount)}
          </span>
          <div style={{ display: 'flex', gap: '6px' }}>
            <button className="small secondary" onClick={() => handleRemind(debt)}>Remind</button>
            <button className="small" onClick={() => handleSettle(debt)}>Settle</button>
          </div>
        </div>
      ))}

      <h3>Net balances</h3>
      <table>
        <thead>
          <tr>
            <th>Member</th>
            <th>Total Paid</th>
            <th>Total Share</th>
            <th>Net Balance</th>
            <th>Expenses</th>
          </tr>
        </thead>
        <tbody>
          {balances.map(balance => (
            <tr key={balance.userId}>
              <td>{userName(balance.userId)}</td>
              <td>{money(balance.totalPaid)}</td>
              <td>{money(balance.totalOwed)}</td>
              <td>{describeBalance(balance.netAmount)}</td>
              <td>{balance.expenseCount || 0}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {balances.length === 0 && <p className="muted">No expenses yet.</p>}

      {memberIds.length > 0 && (
        <form className="card form-row" onSubmit={handleCheckUserBalance}>
          <span>Check member balance:</span>
          <select value={lookupUserId} onChange={e => setLookupUserId(e.target.value)}>
            {memberIds.map(uid => (
              <option key={uid} value={uid}>{userName(uid)}</option>
            ))}
          </select>
          <button type="submit" className="small secondary">Check</button>
          {singleBalance && (
            <span>
              <strong>{userName(singleBalance.userId)}:</strong> {describeBalance(singleBalance.netAmount)}
            </span>
          )}
        </form>
      )}

      <h3>Record payment</h3>
      <form className="card form-row" onSubmit={handleManualSettlement}>
        <select value={paidBy} onChange={e => setPaidBy(e.target.value)}>
          {memberIds.map(uid => (
            <option key={uid} value={uid}>{userName(uid)} (payer)</option>
          ))}
        </select>
        <span>pays</span>
        <select value={paidTo === '' && memberIds.length > 1 ? memberIds[1] : paidTo} onChange={e => setPaidTo(e.target.value)}>
          {memberIds.map(uid => (
            <option key={uid} value={uid}>{userName(uid)} (receiver)</option>
          ))}
        </select>
        <input
          type="number"
          step="0.01"
          min="0.01"
          placeholder="Amount"
          value={amount}
          onChange={e => setAmount(e.target.value)}
          required
        />
        <button type="submit" disabled={memberIds.length < 2}>Record payment</button>
      </form>

      <h3>Payments made</h3>
      <ul>
        {settlements.map(settlement => (
          <li key={settlement.id} style={{ marginBottom: '6px' }}>
            {userName(settlement.paidBy)} paid {userName(settlement.paidTo)} {money(settlement.amount)}{' '}
            <button className="small secondary" onClick={() => handleViewSettlement(settlement.id)}>Details</button>
          </li>
        ))}
      </ul>
      {settlements.length === 0 && <p className="muted">No payments yet.</p>}

      {selectedSettlement && (
        <div className="detail-box">
          <div className="expense-head">
            <strong>Settlement #{selectedSettlement.id}</strong>
            <button className="small secondary" onClick={() => setSelectedSettlement(null)}>Close</button>
          </div>
          <p>
            <strong>From:</strong> {userName(selectedSettlement.paidBy)} &rarr;{' '}
            <strong>To:</strong> {userName(selectedSettlement.paidTo)}
          </p>
          <p><strong>Amount:</strong> {money(selectedSettlement.amount)}</p>
          {selectedSettlement.createdAt && (
            <p className="muted">Recorded: {new Date(selectedSettlement.createdAt).toLocaleString()}</p>
          )}
        </div>
      )}
    </div>
  );
}

export default BalancesTab;
