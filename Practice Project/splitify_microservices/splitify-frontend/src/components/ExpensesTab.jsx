import { useEffect, useState } from 'react';
import {
  getExpenses,
  getExpense,
  createExpense,
  deleteExpense,
  getErrorMessage,
  money,
} from '../api/api.js';

function ExpensesTab({ group, userName }) {
  const [expenses, setExpenses] = useState([]);
  const [selectedExpense, setSelectedExpense] = useState(null);
  const [description, setDescription] = useState('');
  const [totalAmount, setTotalAmount] = useState('');
  const [paidBy, setPaidBy] = useState('');
  const [splitType, setSplitType] = useState('EQUAL');
  const [unchecked, setUnchecked] = useState([]);   // members NOT sharing this expense
  const [values, setValues] = useState({});         // amount or percent per member
  const [error, setError] = useState('');

  const memberIds = group.memberIds || [];

  function loadExpenses() {
    getExpenses(group.id)
      .then(data => setExpenses(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  useEffect(() => {
    loadExpenses();
    setSelectedExpense(null);
  }, [group.id]);

  function isChecked(userId) {
    return !unchecked.includes(userId);
  }

  function toggleMember(userId) {
    if (unchecked.includes(userId)) {
      setUnchecked(unchecked.filter(id => id !== userId));
    } else {
      setUnchecked([...unchecked, userId]);
    }
  }

  function changeValue(userId, text) {
    setValues({ ...values, [userId]: text });
  }

  function handleSubmit(e) {
    e.preventDefault();
    setError('');

    if (memberIds.length === 0) {
      setError('Add at least one member to the group first.');
      return;
    }

    let payerId = paidBy;
    if (payerId === '') {
      payerId = memberIds[0];
    }

    const splits = [];
    for (const userId of memberIds) {
      if (isChecked(userId)) {
        let value = null;
        if (splitType !== 'EQUAL') {
          value = Number(values[userId]);
        }
        splits.push({ userId: userId, value: value });
      }
    }

    if (splits.length === 0) {
      setError('Select at least one participant to share the expense.');
      return;
    }

    createExpense({
      groupId: group.id,
      paidBy: Number(payerId),
      description: description.trim(),
      totalAmount: Number(totalAmount),
      splitType: splitType,
      splits: splits,
    })
      .then(() => {
        setDescription('');
        setTotalAmount('');
        setValues({});
        loadExpenses();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleViewDetails(id) {
    setError('');
    getExpense(id)
      .then(data => setSelectedExpense(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleDelete(id) {
    setError('');
    deleteExpense(id)
      .then(() => {
        if (selectedExpense && selectedExpense.id === id) {
          setSelectedExpense(null);
        }
        loadExpenses();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  return (
    <div>
      <form className="card" onSubmit={handleSubmit}>
        <div className="form-row">
          <input
            placeholder="Description (e.g. Dinner)"
            value={description}
            onChange={e => setDescription(e.target.value)}
            required
          />
          <input
            type="number"
            step="0.01"
            min="0.01"
            placeholder="Total amount"
            value={totalAmount}
            onChange={e => setTotalAmount(e.target.value)}
            required
          />
        </div>

        <div className="form-row">
          <label>
            Paid by{' '}
            <select value={paidBy} onChange={e => setPaidBy(e.target.value)}>
              {memberIds.map(userId => (
                <option key={userId} value={userId}>{userName(userId)}</option>
              ))}
            </select>
          </label>
          <label>
            Split{' '}
            <select value={splitType} onChange={e => setSplitType(e.target.value)}>
              <option value="EQUAL">Equally</option>
              <option value="EXACT">By exact amounts</option>
              <option value="PERCENTAGE">By percentages</option>
            </select>
          </label>
        </div>

        <p className="muted">Who shares this expense?</p>
        {memberIds.map(userId => (
          <div key={userId} className="split-row">
            <label>
              <input type="checkbox" checked={isChecked(userId)} onChange={() => toggleMember(userId)} />{' '}
              {userName(userId)}
            </label>
            {splitType !== 'EQUAL' && isChecked(userId) && (
              <input
                type="number"
                step="0.01"
                placeholder={splitType === 'EXACT' ? 'Amount' : 'Percent'}
                value={values[userId] || ''}
                onChange={e => changeValue(userId, e.target.value)}
              />
            )}
          </div>
        ))}

        <button type="submit" disabled={memberIds.length === 0}>Add expense</button>
      </form>

      {error && <p className="error">{error}</p>}

      {selectedExpense && (
        <div className="detail-box">
          <div className="expense-head">
            <strong>Expense #{selectedExpense.id}: {selectedExpense.description}</strong>
            <button className="small secondary" onClick={() => setSelectedExpense(null)}>Close</button>
          </div>
          <p>
            <strong>Total:</strong> {money(selectedExpense.totalAmount)} &middot;{' '}
            <strong>Paid by:</strong> {userName(selectedExpense.paidBy)} &middot;{' '}
            <strong>Type:</strong> {selectedExpense.splitType}
          </p>
          {selectedExpense.createdAt && (
            <p className="muted">Created: {new Date(selectedExpense.createdAt).toLocaleString()}</p>
          )}
          <ul>
            {(selectedExpense.splits || []).map(split => (
              <li key={split.userId}>{userName(split.userId)}: {money(split.amount)}</li>
            ))}
          </ul>
        </div>
      )}

      {expenses.map(expense => (
        <div key={expense.id} className="card">
          <div className="expense-head">
            <strong>{expense.description}</strong>
            <span>{money(expense.totalAmount)}</span>
          </div>
          <p className="muted">
            Paid by {userName(expense.paidBy)} &middot; {expense.splitType}
          </p>
          <ul>
            {(expense.splits || []).map(split => (
              <li key={split.userId}>{userName(split.userId)} owes {money(split.amount)}</li>
            ))}
          </ul>
          <div className="form-row">
            <button className="small secondary" onClick={() => handleViewDetails(expense.id)}>Details</button>
            <button className="small danger" onClick={() => handleDelete(expense.id)}>Delete</button>
          </div>
        </div>
      ))}
      {expenses.length === 0 && <p className="muted">No expenses yet.</p>}
    </div>
  );
}

export default ExpensesTab;
