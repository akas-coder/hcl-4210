import { useEffect, useState } from 'react';
import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Tooltip,
  Legend,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  ReferenceLine,
  AreaChart,
  Area,
} from 'recharts';
import { getBalances, getSimplifiedDebts } from '../api/api.js';

const CATEGORY_COLORS = [
  '#1cc29f',
  '#3b82f6',
  '#f59e0b',
  '#8b5cf6',
  '#ec4899',
  '#06b6d4',
  '#ef4444',
  '#64748b',
];

function AnalyticsTab({ group, expenses, settlements, userName, money }) {
  const [balances, setBalances] = useState([]);
  const [debts, setDebts] = useState([]);

  useEffect(() => {
    getBalances(group.id)
      .then(data => setBalances(Array.isArray(data) ? data : []))
      .catch(() => setBalances([]));
    getSimplifiedDebts(group.id)
      .then(data => setDebts(Array.isArray(data) ? data : []))
      .catch(() => setDebts([]));
  }, [group.id, expenses.length, settlements.length]);

  const activeExpenses = expenses.filter(e => !e.deleted);
  const totalSpent = activeExpenses.reduce((sum, e) => sum + Number(e.totalAmount || 0), 0);
  const avgExpense = activeExpenses.length > 0 ? totalSpent / activeExpenses.length : 0;
  const totalPendingDebt = debts.reduce((sum, d) => sum + Number(d.amount || 0), 0);

  // Top spender
  let topSpender = null;
  for (const b of balances) {
    if (!topSpender || Number(b.totalPaid || 0) > Number(topSpender.totalPaid || 0)) {
      topSpender = b;
    }
  }

  // 1. Category breakdown
  const categoryMap = {};
  for (const exp of activeExpenses) {
    const cat = exp.category || 'General';
    categoryMap[cat] = (categoryMap[cat] || 0) + Number(exp.totalAmount || 0);
  }
  const categoryData = Object.entries(categoryMap)
    .map(([name, value]) => ({ name, value: Number(value.toFixed(2)) }))
    .sort((a, b) => b.value - a.value);

  // 2. Paid vs Share + 3. Net balance per member
  const memberChartData = balances.map(b => ({
    name: userName(b.userId),
    paid: Number(Number(b.totalPaid || 0).toFixed(2)),
    share: Number(Number(b.totalOwed || 0).toFixed(2)),
    net: Number(Number(b.netAmount || 0).toFixed(2)),
  }));

  // 4. Daily spending trend
  const dateMap = {};
  for (const exp of activeExpenses) {
    const dateKey =
      exp.expenseDate ||
      (exp.createdAt ? new Date(exp.createdAt).toISOString().slice(0, 10) : 'Unknown');
    dateMap[dateKey] = (dateMap[dateKey] || 0) + Number(exp.totalAmount || 0);
  }
  const trendData = Object.entries(dateMap)
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([date, amount]) => ({ date, amount: Number(amount.toFixed(2)) }));

  if (activeExpenses.length === 0) {
    return (
      <div className="card">
        <p className="muted" style={{ margin: 0 }}>
          Add at least one active expense to view group analytics and charts.
        </p>
      </div>
    );
  }

  return (
    <div>
      {/* KPI Summary Cards */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
          gap: '12px',
          marginBottom: '16px',
        }}
      >
        <div className="card" style={{ marginBottom: 0 }}>
          <div className="stat-label">Total Group Spend</div>
          <div className="stat-value" style={{ fontSize: '22px' }}>{money(totalSpent)}</div>
          <div className="muted" style={{ fontSize: '12px' }}>
            {activeExpenses.length} active expense{activeExpenses.length === 1 ? '' : 's'}
          </div>
        </div>
        <div className="card" style={{ marginBottom: 0 }}>
          <div className="stat-label">Average Expense</div>
          <div className="stat-value" style={{ fontSize: '22px' }}>{money(avgExpense)}</div>
          <div className="muted" style={{ fontSize: '12px' }}>Per transaction</div>
        </div>
        <div className="card" style={{ marginBottom: 0 }}>
          <div className="stat-label">Top Spender</div>
          <div className="stat-value" style={{ fontSize: '20px' }}>
            {topSpender && Number(topSpender.totalPaid) > 0 ? userName(topSpender.userId) : '—'}
          </div>
          <div className="muted" style={{ fontSize: '12px' }}>
            {topSpender && Number(topSpender.totalPaid) > 0
              ? `Paid ${money(topSpender.totalPaid)}`
              : 'No payments yet'}
          </div>
        </div>
        <div className="card" style={{ marginBottom: 0 }}>
          <div className="stat-label">Pending To Settle</div>
          <div className="stat-value" style={{ fontSize: '22px' }}>{money(totalPendingDebt)}</div>
          <div className="muted" style={{ fontSize: '12px' }}>
            {debts.length} open transfer{debts.length === 1 ? '' : 's'}
          </div>
        </div>
      </div>

      {/* Charts Grid */}
      <div className="two-col-grid">
        {/* Chart 1: Spending by Category */}
        <div className="card" style={{ marginBottom: 0 }}>
          <h3 style={{ marginTop: 0 }}>Spending by Category</h3>
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <PieChart>
                <Pie
                  data={categoryData}
                  dataKey="value"
                  nameKey="name"
                  cx="50%"
                  cy="50%"
                  innerRadius={55}
                  outerRadius={90}
                  paddingAngle={3}
                >
                  {categoryData.map((entry, idx) => (
                    <Cell key={entry.name} fill={CATEGORY_COLORS[idx % CATEGORY_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip formatter={val => money(val)} />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Chart 2: Paid vs Fair Share */}
        <div className="card" style={{ marginBottom: 0 }}>
          <h3 style={{ marginTop: 0 }}>Paid vs. Fair Share</h3>
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <BarChart data={memberChartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip formatter={val => money(val)} />
                <Legend />
                <Bar dataKey="paid" name="Paid" fill="#1cc29f" radius={[4, 4, 0, 0]} />
                <Bar dataKey="share" name="Fair Share" fill="#64748b" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Chart 3: Net Balance per Member */}
        <div className="card" style={{ marginBottom: 0 }}>
          <h3 style={{ marginTop: 0 }}>Net Balance Overview</h3>
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <BarChart data={memberChartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                <XAxis dataKey="name" />
                <YAxis />
                <Tooltip formatter={val => money(val)} />
                <ReferenceLine y={0} stroke="#94a3b8" />
                <Bar dataKey="net" name="Net Balance" radius={[4, 4, 0, 0]}>
                  {memberChartData.map(entry => (
                    <Cell
                      key={entry.name}
                      fill={entry.net >= 0 ? '#16a34a' : '#e11d48'}
                    />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Chart 4: Spending Trend */}
        <div className="card" style={{ marginBottom: 0 }}>
          <h3 style={{ marginTop: 0 }}>Spending Over Time</h3>
          <div style={{ width: '100%', height: 280 }}>
            <ResponsiveContainer>
              <AreaChart data={trendData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                <XAxis dataKey="date" />
                <YAxis />
                <Tooltip formatter={val => money(val)} />
                <Area
                  type="monotone"
                  dataKey="amount"
                  name="Spent"
                  stroke="#1cc29f"
                  fill="#1cc29f"
                  fillOpacity={0.22}
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>
    </div>
  );
}

export default AnalyticsTab;
