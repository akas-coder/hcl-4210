import { useState } from 'react';
import { Settings } from 'lucide-react';
import {
  attendanceApi,
  employeeApi,
  getApiBaseUrl,
  payrollApi,
  setApiBaseUrl,
} from './api/hrmsApi';
import ControllerCard from './components/ControllerCard';

const SERVICES = [
  { name: 'Eureka Server', port: ':8761' },
  { name: 'API Gateway', port: ':8080' },
  { name: 'attendance-service', port: ':8081' },
  { name: 'payroll-service', port: ':8082' },
];

export default function App() {
  const [sharedEmpId, setSharedEmpId] = useState('101');
  const [showGateway, setShowGateway] = useState(false);
  const [gatewayUrl, setGatewayUrl] = useState(getApiBaseUrl());

  const now = new Date();
  const today = now.toISOString().slice(0, 10);
  const currentMonth = String(now.getMonth() + 1);
  const currentYear = String(now.getFullYear());

  const controllers = [
    {
      name: 'EmployeeController',
      service: 'attendance-service :8081',
      basePath: '/v1/user/api',
      endpoints: [
        {
          id: 'emp-ping',
          method: 'GET',
          label: 'Health / Welcome',
          path: '/v1/user/api/',
          fields: [],
          run: () => employeeApi.getWelcomeMessage(),
        },
        {
          id: 'emp-add',
          method: 'POST',
          label: 'Add Employee',
          path: '/v1/user/api/addemp',
          fields: [
            { name: 'empId', label: 'Employee ID', type: 'number', placeholder: '101' },
            { name: 'empName', label: 'Name', placeholder: 'Akash Sharma' },
            { name: 'designation', label: 'Designation', placeholder: 'Software Engineer' },
            { name: 'stack', label: 'Tech Stack', placeholder: 'Java / Spring Boot' },
            { name: 'email', label: 'Email', type: 'email', placeholder: 'akash@company.com' },
            { name: 'password', label: 'Password', type: 'password', placeholder: '••••••' },
          ],
          run: (data) => employeeApi.addEmployee(data),
        },
        {
          id: 'emp-find',
          method: 'GET',
          label: 'Find By ID',
          path: '/v1/user/api/findbyid/{empid}',
          fields: [{ name: 'empId', label: 'Employee ID', type: 'number', placeholder: '101' }],
          run: (data) => employeeApi.getEmployeeById(data.empId),
        },
      ],
    },
    {
      name: 'AttendanceController',
      service: 'attendance-service :8081',
      basePath: '/v1/user/api/attendance',
      endpoints: [
        {
          id: 'att-mark',
          method: 'POST',
          label: 'Mark Attendance',
          path: '/v1/user/api/attendance/markattendance',
          defaults: {
            attendancedate: today,
            inTime: `${today}T09:30:00`,
            outTime: `${today}T18:30:00`,
            comment: 'Present',
          },
          fields: [
            { name: 'empId', label: 'Employee ID', type: 'number', placeholder: '101' },
            { name: 'attendancedate', label: 'Date', type: 'date' },
            { name: 'inTime', label: 'In Time (ISO)', placeholder: `${today}T09:30:00`, required: false },
            { name: 'outTime', label: 'Out Time (ISO)', placeholder: `${today}T18:30:00`, required: false },
            { name: 'comment', label: 'Comment', placeholder: 'Present', required: false },
          ],
          run: (data) => attendanceApi.markAttendance(data),
        },
        {
          id: 'att-monthly',
          method: 'GET',
          label: 'Monthly Attendance',
          path: '/v1/user/api/attendance/employee/{empId}/monthly',
          defaults: { month: currentMonth, year: currentYear },
          fields: [
            { name: 'empId', label: 'Employee ID', type: 'number', placeholder: '101' },
            { name: 'month', label: 'Month (1-12)', type: 'number', placeholder: currentMonth },
            { name: 'year', label: 'Year', type: 'number', placeholder: currentYear },
          ],
          run: (data) => attendanceApi.getMonthlyAttendance(data.empId, data.month, data.year),
        },
      ],
    },
    {
      name: 'PayrollController',
      service: 'payroll-service :8082',
      basePath: '/api/payroll',
      endpoints: [
        {
          id: 'pay-add-structure',
          method: 'POST',
          label: 'Add Salary Structure',
          path: '/api/payroll/structure',
          defaults: { hra: '10000', otherAllowance: '5000', pf: '1800', esi: '0' },
          fields: [
            { name: 'employeeId', label: 'Employee ID', type: 'number', placeholder: '101' },
            { name: 'basicSalary', label: 'Basic Salary', type: 'number', placeholder: '40000' },
            { name: 'hra', label: 'HRA', type: 'number', placeholder: '10000', required: false },
            {
              name: 'otherAllowance',
              label: 'Other Allowance',
              type: 'number',
              placeholder: '5000',
              required: false,
            },
            { name: 'pf', label: 'PF', type: 'number', placeholder: '1800', required: false },
            { name: 'esi', label: 'ESI', type: 'number', placeholder: '0', required: false },
          ],
          run: (data) => payrollApi.addSalaryStructure(data),
        },
        {
          id: 'pay-get-structure',
          method: 'GET',
          label: 'Get Salary Structure',
          path: '/api/payroll/structure/{employeeId}',
          fields: [{ name: 'employeeId', label: 'Employee ID', type: 'number', placeholder: '101' }],
          run: (data) => payrollApi.getSalaryStructure(data.employeeId),
        },
        {
          id: 'pay-calc-att',
          method: 'POST',
          label: 'Calculate From Attendance',
          path: '/api/payroll/calculate-from-attendance',
          defaults: { month: currentMonth, year: currentYear, totalWorkingDays: '22' },
          fields: [
            { name: 'empId', label: 'Employee ID', type: 'number', placeholder: '101' },
            { name: 'month', label: 'Month', type: 'number', placeholder: currentMonth },
            { name: 'year', label: 'Year', type: 'number', placeholder: currentYear },
            { name: 'totalWorkingDays', label: 'Working Days', type: 'number', placeholder: '22' },
          ],
          run: (data) => payrollApi.calculateFromAttendance(data),
        },
        {
          id: 'pay-history',
          method: 'GET',
          label: 'Payroll History',
          path: '/api/payroll/history/{employeeId}',
          fields: [{ name: 'employeeId', label: 'Employee ID', type: 'number', placeholder: '101' }],
          run: (data) => payrollApi.getPayrollHistory(data.employeeId),
        },
      ],
    },
  ];

  const handleSaveGateway = (e) => {
    e.preventDefault();
    const saved = setApiBaseUrl(gatewayUrl);
    setGatewayUrl(saved);
    setShowGateway(false);
  };

  return (
    <div className="page">
      <header className="header">
        <div>
          <h1>HRMS Microservices Controllers</h1>
          <p>
            Simple console for <span className="mono">EmployeeController</span>,{' '}
            <span className="mono">AttendanceController</span>, and{' '}
            <span className="mono">PayrollController</span> via API Gateway.
          </p>
        </div>

        <div className="header-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => setShowGateway((v) => !v)}
          >
            <Settings size={15} />
            {gatewayUrl ? `Gateway: ${gatewayUrl}` : 'Gateway: Proxy (:8080)'}
          </button>
        </div>
      </header>

      {showGateway && (
        <form className="gateway-bar" onSubmit={handleSaveGateway}>
          <input
            type="text"
            placeholder="Blank for Vite proxy (:8080), or http://localhost:8080"
            value={gatewayUrl}
            onChange={(e) => setGatewayUrl(e.target.value)}
            style={{ flex: 1, minWidth: 240 }}
          />
          <button type="submit" className="btn btn-primary">
            Save
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => {
              setGatewayUrl('');
              setApiBaseUrl('');
              setShowGateway(false);
            }}
          >
            Reset
          </button>
        </form>
      )}

      <div className="service-strip">
        {SERVICES.map((svc) => (
          <div className="service-pill" key={svc.name}>
            <strong>{svc.name}</strong>
            <span className="mono">{svc.port}</span>
          </div>
        ))}
      </div>

      <main className="controllers-list">
        {controllers.map((ctrl) => (
          <ControllerCard
            key={ctrl.name}
            {...ctrl}
            sharedEmpId={sharedEmpId}
            onEmpIdChange={setSharedEmpId}
          />
        ))}
      </main>
    </div>
  );
}
