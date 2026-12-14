function ActivityTab({ expenses, settlements, userName, money }) {
  const items = [
    ...expenses.map(exp => ({
      key: 'exp-' + exp.id,
      type: 'EXPENSE',
      createdAt: exp.createdAt,
      title: exp.description,
      actor: userName(exp.paidBy),
      amount: exp.totalAmount,
      splitType: exp.splitType,
    })),
    ...settlements.map(st => ({
      key: 'set-' + st.id,
      type: 'SETTLEMENT',
      createdAt: st.createdAt,
      title: `${userName(st.paidBy)} paid ${userName(st.paidTo)}`,
      actor: userName(st.paidBy),
      amount: st.amount,
    })),
  ].sort((a, b) => {
    const tA = a.createdAt ? new Date(a.createdAt).getTime() : 0;
    const tB = b.createdAt ? new Date(b.createdAt).getTime() : 0;
    return tB - tA;
  });

  if (items.length === 0) {
    return <p className="muted">No activity in this group yet.</p>;
  }

  return (
    <div>
      <h3>Recent activity</h3>
      {items.map(item => (
        <div key={item.key} className="card activity-item">
          <div>
            <span className={`badge ${item.type === 'EXPENSE' ? 'badge-expense' : 'badge-settlement'}`}>
              {item.type === 'EXPENSE' ? 'Expense' : 'Payment'}
            </span>
            <strong>{item.title}</strong>
            <div className="muted" style={{ fontSize: '13px', marginTop: '4px' }}>
              {item.type === 'EXPENSE'
                ? `Paid by ${item.actor} (${item.splitType})`
                : 'Recorded settlement'}
              {item.createdAt ? ` · ${new Date(item.createdAt).toLocaleString()}` : ''}
            </div>
          </div>
          <strong className={item.type === 'EXPENSE' ? 'negative' : 'positive'}>
            {money(item.amount)}
          </strong>
        </div>
      ))}
    </div>
  );
}

export default ActivityTab;
