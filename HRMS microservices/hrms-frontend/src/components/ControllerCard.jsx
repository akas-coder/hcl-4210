import { useState } from 'react';
import { Play } from 'lucide-react';

export default function ControllerCard({
  name,
  service,
  basePath,
  endpoints,
  sharedEmpId,
  onEmpIdChange,
}) {
  const [selectedId, setSelectedId] = useState(endpoints[0].id);
  const [values, setValues] = useState(() => {
    const initial = {};
    endpoints.forEach((ep) => {
      initial[ep.id] = { ...(ep.defaults || {}) };
    });
    return initial;
  });
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  const activeEndpoint = endpoints.find((ep) => ep.id === selectedId) || endpoints[0];
  const formValues = values[activeEndpoint.id] || {};

  const handleFieldChange = (fieldName, val) => {
    setValues((prev) => ({
      ...prev,
      [activeEndpoint.id]: {
        ...(prev[activeEndpoint.id] || {}),
        [fieldName]: val,
      },
    }));
    if ((fieldName === 'empId' || fieldName === 'employeeId') && onEmpIdChange) {
      onEmpIdChange(val);
    }
  };

  const getFieldValue = (field) => {
    const localVal = formValues[field.name];
    if (localVal !== undefined) return localVal;
    if ((field.name === 'empId' || field.name === 'employeeId') && sharedEmpId) {
      return sharedEmpId;
    }
    return '';
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setResult(null);

    const payload = {};
    activeEndpoint.fields.forEach((f) => {
      payload[f.name] = getFieldValue(f);
    });

    try {
      const res = await activeEndpoint.run(payload);
      setResult(res);
    } catch (err) {
      setError(err.message || 'Request failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="card">
      <div className="card-top">
        <div className="controller-title">
          <h2>{name}</h2>
          <span className="badge mono">{service}</span>
        </div>
        <span className="base-path mono">{basePath}</span>
      </div>

      <div className="endpoint-tabs">
        {endpoints.map((ep) => (
          <button
            key={ep.id}
            type="button"
            className={`endpoint-tab ${ep.id === activeEndpoint.id ? 'active' : ''}`}
            onClick={() => {
              setSelectedId(ep.id);
              setResult(null);
              setError('');
            }}
          >
            <span className={`method method-${ep.method.toLowerCase()}`}>
              {ep.method}
            </span>
            <span>{ep.label}</span>
          </button>
        ))}
      </div>

      <form onSubmit={handleSubmit}>
        {activeEndpoint.fields.length > 0 && (
          <div className="form-grid">
            {activeEndpoint.fields.map((field) => (
              <div className="field" key={field.name}>
                <label htmlFor={`${activeEndpoint.id}-${field.name}`}>
                  {field.label}
                </label>
                <input
                  id={`${activeEndpoint.id}-${field.name}`}
                  type={field.type || 'text'}
                  placeholder={field.placeholder || ''}
                  required={field.required !== false}
                  value={getFieldValue(field)}
                  onChange={(e) => handleFieldChange(field.name, e.target.value)}
                />
              </div>
            ))}
          </div>
        )}

        <div className="actions-row">
          <span className="endpoint-path-preview mono">
            {activeEndpoint.method} {activeEndpoint.path}
          </span>
          <button type="submit" className="btn btn-primary" disabled={loading}>
            <Play size={14} />
            {loading ? 'Sending...' : 'Send Request'}
          </button>
        </div>
      </form>

      {error && (
        <div className="response-box error">
          <strong>Error:</strong> {error}
        </div>
      )}

      {result !== null && !error && (
        <div className="response-box success">
          <strong>Response:</strong>
          <pre>
            {typeof result === 'string' ? result : JSON.stringify(result, null, 2)}
          </pre>
        </div>
      )}
    </section>
  );
}
