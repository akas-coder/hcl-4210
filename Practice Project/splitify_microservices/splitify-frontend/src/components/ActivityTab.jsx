function ActivityTab({ expenses, settlements, userName, money }) {
  const expenseItems = expenses.flatMap(exp => {
    const list = [
      {
        key: 'exp-' + exp.id,
        type: 'EXPENSE',
        createdAt: exp.createdAt,
        title: exp.description,
        actor: userName(exp.paidBy),
        amount: exp.totalAmount,
        splitType: exp.splitType,
        deleted: exp.deleted,
      },
    ];
    if (exp.deleted) {
      list.push({
        key: 'exp-del-' + exp.id,
        type: 'EXPENSE_DELETED',
        createdAt: exp.deletedAt || exp.updatedAt || exp.createdAt,
        title: `${userName(exp.deletedBy || exp.paidBy)} deleted "${exp.description}"`,
        actor: userName(exp.paidBy),
        amount: exp.totalAmount,
      });
    }
    return list;
  });

  const items = [
    ...expenseItems,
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
            <span
              className={`badge ${
                item.type === 'SETTLEMENT' ? 'badge-settlement' : 'badge-expense'
              }`}
            >
              {item.type === 'EXPENSE'
                ? 'Expense'
                : item.type === 'EXPENSE_DELETED'
                  ? 'Deleted'
                  : 'Payment'}
            </span>
            <strong style={item.deleted ? { textDecoration: 'line-through' } : undefined}>
              {item.title}
            </strong>
            <div className="muted" style={{ fontSize: '13px', marginTop: '4px' }}>
              {item.type === 'EXPENSE'
                ? `Paid by ${item.actor} (${item.splitType})${item.deleted ? ' · Later deleted' : ''}`
                : item.type === 'EXPENSE_DELETED'
                  ? `Deleted expense of ${money(item.amount)} (originally paid by ${item.actor})`
                  : 'Recorded settlement'}
              {item.createdAt ? ` · ${new Date(item.createdAt).toLocaleString()}` : ''}
            </div>
          </div>
          <strong
            className={
              item.type === 'EXPENSE'
                ? 'negative'
                : item.type === 'EXPENSE_DELETED'
                  ? 'muted'
                  : 'positive'
            }
            style={item.type === 'EXPENSE_DELETED' ? { textDecoration: 'line-through' } : undefined}
          >
            {money(item.amount)}
          </strong>
        </div>
      ))}
    </div>
  );
}

export default ActivityTab;
