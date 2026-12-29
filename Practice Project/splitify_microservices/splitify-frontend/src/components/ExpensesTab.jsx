import { useEffect, useState } from 'react';
import {
  getExpenses,
  getExpense,
  createExpense,
  updateExpense,
  deleteExpense,
  getErrorMessage,
  money,
} from '../api/api.js';

const CATEGORIES = ['General', 'Hotel', 'Food', 'Travel', 'Utilities', 'Shopping', 'Entertainment'];

function compressReceiptImage(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Could not read the selected image.'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Invalid image file.'));
      img.onload = () => {
        const maxDim = 1000;
        let { width, height } = img;
        if (width > maxDim || height > maxDim) {
          if (width > height) {
            height = Math.round((height * maxDim) / width);
            width = maxDim;
          } else {
            width = Math.round((width * maxDim) / height);
            height = maxDim;
          }
        }
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, width, height);
        resolve(canvas.toDataURL('image/jpeg', 0.75));
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

function ExpensesTab({ group, currentUser, userName, onChanged }) {
  const memberIds = group.memberIds || [];
  const defaultPayer =
    currentUser && memberIds.includes(currentUser.id) ? String(currentUser.id) : '';
  const today = new Date().toISOString().slice(0, 10);

  const [expenses, setExpenses] = useState([]);
  const [selectedExpense, setSelectedExpense] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const [description, setDescription] = useState('');
  const [totalAmount, setTotalAmount] = useState('');
  const [paidBy, setPaidBy] = useState(defaultPayer);
  const [category, setCategory] = useState('General');
  const [expenseDate, setExpenseDate] = useState(today);
  const [notes, setNotes] = useState('');
  const [receiptImage, setReceiptImage] = useState('');
  const [splitType, setSplitType] = useState('EQUAL');
  const [unchecked, setUnchecked] = useState([]);
  const [values, setValues] = useState({});
  const [success, setSuccess] = useState('');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  function loadExpenses() {
    getExpenses(group.id)
      .then(data => setExpenses(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  useEffect(() => {
    loadExpenses();
    setSelectedExpense(null);
    resetForm();
  }, [group.id]);

  function resetForm() {
    setEditingId(null);
    setDescription('');
    setTotalAmount('');
    setPaidBy(currentUser && memberIds.includes(currentUser.id) ? String(currentUser.id) : '');
    setCategory('General');
    setExpenseDate(today);
    setNotes('');
    setReceiptImage('');
    setSplitType('EQUAL');
    setUnchecked([]);
    setValues({});
  }

  function startEdit(exp) {
    setError('');
    setSuccess('');
    setEditingId(exp.id);
    setDescription(exp.description || '');
    setTotalAmount(String(exp.totalAmount || ''));
    setPaidBy(String(exp.paidBy || ''));
    setCategory(exp.category || 'General');
    setExpenseDate(exp.expenseDate || today);
    setNotes(exp.notes || '');
    setReceiptImage(exp.receiptImage || '');
    setSplitType(exp.splitType || 'EQUAL');

    const included = (exp.splits || []).map(s => s.userId);
    setUnchecked(memberIds.filter(uid => !included.includes(uid)));

    const nextVals = {};
    if (exp.splitType === 'EXACT') {
      (exp.splits || []).forEach(s => {
        nextVals[s.userId] = String(s.amount);
      });
    }
    setValues(nextVals);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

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

  function handleReceiptChange(e) {
    const file = e.target.files && e.target.files[0];
    if (!file) return;
    setError('');
    compressReceiptImage(file)
      .then(dataUrl => setReceiptImage(dataUrl))
      .catch(err => setError(err.message));
    e.target.value = '';
  }

  function changeValue(userId, text) {
    setValues({ ...values, [userId]: text });
  }

  const selectedIds = memberIds.filter(isChecked);
  const numericTotal = Number(totalAmount) || 0;

  function renderSplitPreview() {
    if (selectedIds.length === 0) {
      return <span className="negative">Select at least one participant.</span>;
    }
    if (splitType === 'EQUAL') {
      const perPerson = numericTotal / selectedIds.length;
      return (
        <span>
          Split equally between {selectedIds.length} member(s):{' '}
          <strong>{money(perPerson)} / person</strong>
        </span>
      );
    }
    if (splitType === 'EXACT') {
      const entered = selectedIds.reduce((sum, uid) => sum + (Number(values[uid]) || 0), 0);
      const remaining = numericTotal - entered;
      return (
        <span>
          Entered: <strong>{money(entered)}</strong> of {money(numericTotal)} &middot;{' '}
          <strong className={Math.abs(remaining) < 0.01 ? 'positive' : 'negative'}>
            Remaining: {money(remaining)}
          </strong>
        </span>
      );
    }
    if (splitType === 'PERCENTAGE') {
      const percentSum = selectedIds.reduce((sum, uid) => sum + (Number(values[uid]) || 0), 0);
      return (
        <span>
          Total percentage:{' '}
          <strong className={Math.abs(percentSum - 100) < 0.01 ? 'positive' : 'negative'}>
            {percentSum.toFixed(2)}% / 100%
          </strong>
        </span>
      );
    }
    const shareSum = selectedIds.reduce((sum, uid) => sum + (Number(values[uid]) || 0), 0);
    return (
      <span>
        Total shares: <strong>{shareSum}</strong>
        {shareSum > 0 && numericTotal > 0 ? ` (${money(numericTotal / shareSum)} / share)` : ''}
      </span>
    );
  }

  function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (memberIds.length === 0) {
      setError('Add at least one member to the group first.');
      return;
    }

    let payerId = paidBy;
    if (payerId === '') {
      payerId = memberIds[0];
    }

    const splits = [];
    for (const userId of selectedIds) {
      let value = null;
      if (splitType !== 'EQUAL') {
        value = Number(values[userId]);
      }
      splits.push({ userId: userId, value: value });
    }

    if (splits.length === 0) {
      setError('Select at least one participant to share the expense.');
      return;
    }

    const payload = {
      groupId: group.id,
      paidBy: Number(payerId),
      description: description.trim(),
      category,
      expenseDate: expenseDate || today,
      notes: notes.trim(),
      receiptImage: receiptImage || null,
      totalAmount: Number(totalAmount),
      splitType: splitType,
      splits: splits,
    };

    setSaving(true);
    const request = editingId ? updateExpense(editingId, payload) : createExpense(payload);
    request
      .then(() => {
        setSuccess(editingId ? 'Expense updated!' : 'Expense added & notifications sent!');
        resetForm();
        loadExpenses();
        if (onChanged) onChanged();
      })
      .catch(err => setError(getErrorMessage(err)))
      .finally(() => setSaving(false));
  }

  function handleViewDetails(id) {
    setError('');
    getExpense(id)
      .then(data => setSelectedExpense(data))
      .catch(err => setError(getErrorMessage(err)));
  }

  function handleDelete(id) {
    setError('');
    setSuccess('');
    deleteExpense(id)
      .then(() => {
        setSuccess('Expense deleted.');
        if (selectedExpense && selectedExpense.id === id) {
          setSelectedExpense(null);
        }
        loadExpenses();
        if (onChanged) onChanged();
      })
      .catch(err => setError(getErrorMessage(err)));
  }

  return (
    <div>
      <form className="card" onSubmit={handleSubmit}>
        <h3 style={{ marginTop: 0 }}>{editingId ? `Edit Expense #${editingId}` : 'Add an expense'}</h3>
        <div className="form-row">
          <input
            placeholder="Description (e.g. Hotel, Dinner)"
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
          <select value={category} onChange={e => setCategory(e.target.value)}>
            {CATEGORIES.map(c => (
              <option key={c} value={c}>{c}</option>
            ))}
          </select>
          <input
            type="date"
            value={expenseDate}
            onChange={e => setExpenseDate(e.target.value)}
          />
        </div>

        <div className="form-row">
          <label>
            Paid by{' '}
            <select value={paidBy} onChange={e => setPaidBy(e.target.value)}>
              {memberIds.map(userId => (
                <option key={userId} value={userId}>
                  {userName(userId)}{currentUser && currentUser.id === userId ? ' (You)' : ''}
                </option>
              ))}
            </select>
          </label>
          <label>
            Split{' '}
            <select value={splitType} onChange={e => setSplitType(e.target.value)}>
              <option value="EQUAL">Equally</option>
              <option value="EXACT">By exact amounts</option>
              <option value="PERCENTAGE">By percentages</option>
              <option value="SHARES">By shares</option>
            </select>
          </label>
        </div>

        <div className="form-row">
          <input
            placeholder="Optional notes..."
            value={notes}
            onChange={e => setNotes(e.target.value)}
            style={{ width: '100%' }}
          />
        </div>

        <p className="muted" style={{ marginBottom: '6px' }}>Who shares this expense?</p>
        {memberIds.map(userId => (
          <div key={userId} className="split-row">
            <label>
              <input type="checkbox" checked={isChecked(userId)} onChange={() => toggleMember(userId)} />{' '}
              {userName(userId)}{currentUser && currentUser.id === userId ? ' (You)' : ''}
            </label>
            {splitType !== 'EQUAL' && isChecked(userId) && (
              <input
                type="number"
                step="0.01"
                placeholder={
                  splitType === 'EXACT' ? 'Amount' : splitType === 'PERCENTAGE' ? 'Percent' : 'Shares (e.g. 2)'
                }
                value={values[userId] || ''}
                onChange={e => changeValue(userId, e.target.value)}
              />
            )}
          </div>
        ))}

        <div className="split-preview">{renderSplitPreview()}</div>

        <div className="form-row" style={{ alignItems: 'center', marginTop: '10px' }}>
          <label className="muted" style={{ fontSize: '13px' }}>
            Receipt / Bill Photo (optional):{' '}
            <input type="file" accept="image/*" onChange={handleReceiptChange} />
          </label>
          {receiptImage && (
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
              <img
                src={receiptImage}
                alt="Receipt preview"
                style={{ width: '48px', height: '48px', objectFit: 'cover', borderRadius: '6px', border: '1px solid #d1d5db' }}
              />
              <button type="button" className="small secondary" onClick={() => setReceiptImage('')}>
                Remove photo
              </button>
            </div>
          )}
        </div>

        <div className="form-row" style={{ marginBottom: 0 }}>
          <button type="submit" disabled={memberIds.length === 0 || saving}>
            {saving ? 'Saving...' : editingId ? 'Save changes' : 'Add expense'}
          </button>
          {editingId && (
            <button type="button" className="secondary" onClick={resetForm}>Cancel edit</button>
          )}
        </div>
      </form>

      {success && <p className="success">{success}</p>}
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
            <strong>Category:</strong> {selectedExpense.category || 'General'} &middot;{' '}
            <strong>Split:</strong> {selectedExpense.splitType}
          </p>
          {selectedExpense.notes && <p><strong>Notes:</strong> {selectedExpense.notes}</p>}
          {selectedExpense.deleted && (
            <p className="error" style={{ marginBottom: '8px' }}>
              Deleted by <strong>{userName(selectedExpense.deletedBy || selectedExpense.paidBy)}</strong>
              {selectedExpense.deletedAt ? ` on ${new Date(selectedExpense.deletedAt).toLocaleString()}` : ''}
            </p>
          )}
          <p className="muted">
            Date: {selectedExpense.expenseDate || (selectedExpense.createdAt ? new Date(selectedExpense.createdAt).toLocaleDateString() : '—')}
          </p>
          <ul>
            {(selectedExpense.splits || []).map(split => (
              <li key={split.userId}>{userName(split.userId)}: {money(split.amount)}</li>
            ))}
          </ul>
          {selectedExpense.receiptImage && (
            <div style={{ marginTop: '10px' }}>
              <strong>Receipt / Bill:</strong>
              <div style={{ marginTop: '6px' }}>
                <img
                  src={selectedExpense.receiptImage}
                  alt="Expense receipt"
                  style={{ maxWidth: '100%', maxHeight: '360px', borderRadius: '8px', border: '1px solid #e5e7eb' }}
                />
              </div>
            </div>
          )}
        </div>
      )}

      {expenses.map(expense => (
        <div
          key={expense.id}
          className="card"
          style={expense.deleted ? { opacity: 0.78, borderLeft: '4px solid #e11d48' } : undefined}
        >
          <div className="expense-head">
            <div>
              <strong style={expense.deleted ? { textDecoration: 'line-through' } : undefined}>
                {expense.description}
              </strong>{' '}
              <span className="badge badge-settlement">{expense.category || 'General'}</span>
              {expense.receiptImage && (
                <>
                  {' '}
                  <span className="badge badge-settlement">Receipt</span>
                </>
              )}
              {expense.deleted && (
                <>
                  {' '}
                  <span className="badge badge-expense">Deleted</span>
                </>
              )}
            </div>
            <strong style={expense.deleted ? { textDecoration: 'line-through', color: '#888' } : undefined}>
              {money(expense.totalAmount)}
            </strong>
          </div>
          {expense.deleted && (
            <p style={{ color: '#be123c', fontSize: '13px', margin: '4px 0' }}>
              <strong>{userName(expense.deletedBy || expense.paidBy)}</strong> deleted this expense of{' '}
              <strong>{money(expense.totalAmount)}</strong>
              {expense.deletedAt ? ` on ${new Date(expense.deletedAt).toLocaleString()}` : ''}
            </p>
          )}
          <p className="muted">
            Paid by <strong>{userName(expense.paidBy)}</strong> &middot; {expense.splitType}
            {expense.expenseDate ? ` · ${expense.expenseDate}` : ''}
          </p>
          {expense.notes && <p className="muted" style={{ fontSize: '13px' }}>{expense.notes}</p>}
          <ul>
            {(expense.splits || []).map(split => (
              <li key={split.userId}>
                {userName(split.userId)} owes {money(split.amount)}
              </li>
            ))}
          </ul>
          <div className="form-row" style={{ marginBottom: 0 }}>
            <button className="small secondary" onClick={() => handleViewDetails(expense.id)}>Details</button>
            {!expense.deleted && (
              <>
                <button className="small" onClick={() => startEdit(expense)}>Edit</button>
                <button className="small danger" onClick={() => handleDelete(expense.id)}>Delete</button>
              </>
            )}
          </div>
        </div>
      ))}
      {expenses.length === 0 && <p className="muted">No expenses yet.</p>}
    </div>
  );
}

export default ExpensesTab;
