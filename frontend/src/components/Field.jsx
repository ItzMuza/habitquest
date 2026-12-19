/** Label + input + hint/error, matching the input states of the UI kit. */
export default function Field({ label, error, hint, optional, children }) {
  return (
    <div className={`field ${error ? 'field-error' : ''}`}>
      {label && <label>{label}{optional && <span className="muted small"> (optional)</span>}</label>}
      {children}
      {error ? <div className="error">{error}</div> : hint ? <div className="muted small hint">{hint}</div> : null}
    </div>
  );
}
