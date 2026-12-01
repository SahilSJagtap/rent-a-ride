import { useEffect, useId, useRef } from 'react';
import { CloseIcon } from './Icons';
import { label as enumLabel } from '../lib/format';

// ---------- buttons ----------
export function btnClass(variant = 'primary', size) {
  return `btn btn-${variant}${size === 'sm' ? ' btn-sm' : ''}`;
}

export function Button({ variant = 'primary', size, loading, disabled, children, className = '', type = 'button', ...rest }) {
  return (
    <button type={type} className={`${btnClass(variant, size)} ${className}`} disabled={disabled || loading} {...rest}>
      {loading && <span className="spinner" aria-hidden="true" />}
      {children}
    </button>
  );
}

// ---------- form fields ----------
export function fieldError(error, name) {
  return error?.fieldErrors?.[name] || null;
}

export function TextField({ label, error, hint, className = '', ...input }) {
  const id = useId();
  return (
    <div className={`field ${className}`}>
      <label htmlFor={id}>{label}</label>
      <input id={id} aria-invalid={Boolean(error)} {...input} />
      {hint && !error && <p className="hint">{hint}</p>}
      {error && <p className="field-error">{error}</p>}
    </div>
  );
}

export function SelectField({ label, error, hint, className = '', children, ...select }) {
  const id = useId();
  return (
    <div className={`field ${className}`}>
      <label htmlFor={id}>{label}</label>
      <select id={id} aria-invalid={Boolean(error)} {...select}>
        {children}
      </select>
      {hint && !error && <p className="hint">{hint}</p>}
      {error && <p className="field-error">{error}</p>}
    </div>
  );
}

export function TextAreaField({ label, error, hint, className = '', ...area }) {
  const id = useId();
  return (
    <div className={`field ${className}`}>
      <label htmlFor={id}>{label}</label>
      <textarea id={id} rows={3} aria-invalid={Boolean(error)} {...area} />
      {hint && !error && <p className="hint">{hint}</p>}
      {error && <p className="field-error">{error}</p>}
    </div>
  );
}

export function CheckField({ label, hint, ...input }) {
  return (
    <label className="check">
      <input type="checkbox" {...input} />
      <span>
        {label}
        {hint && <small>{hint}</small>}
      </span>
    </label>
  );
}

// ---------- feedback ----------
export function FormAlert({ error, tone = 'error', children }) {
  const text = children || (error?.fieldErrors ? 'Please fix the highlighted fields.' : error?.message);
  if (!text) return null;
  return (
    <div className={`alert alert-${tone}`} role={tone === 'error' ? 'alert' : 'status'}>
      {text}
    </div>
  );
}

export function Loading({ text = 'Loading…' }) {
  return (
    <div className="loading" role="status">
      <span className="spinner" aria-hidden="true" />
      {text}
    </div>
  );
}

export function ErrorNote({ error, onRetry }) {
  if (!error) return null;
  return (
    <div className="alert alert-error" role="alert">
      <span>{error.message || 'Something went wrong.'}</span>
      {onRetry && (
        <Button variant="secondary" size="sm" onClick={onRetry}>
          Try again
        </Button>
      )}
    </div>
  );
}

export function Empty({ title, children }) {
  return (
    <div className="empty">
      <strong>{title}</strong>
      {children && <p>{children}</p>}
    </div>
  );
}

// ---------- badges ----------
const TONES = {
  ok: ['ACTIVE', 'APPROVED', 'CONFIRMED', 'COMPLETED', 'SUCCESS', 'PAID', 'RECORDED'],
  warn: ['PENDING', 'PENDING_PAYMENT', 'INITIATED', 'DRAFT'],
  bad: ['REJECTED', 'FAILED', 'PAYMENT_FAILED', 'SUSPENDED'],
};

export function Badge({ tone = 'neutral', children }) {
  return <span className={`badge badge-${tone}`}>{children}</span>;
}

export function StatusBadge({ status }) {
  const tone = Object.keys(TONES).find((t) => TONES[t].includes(status)) || 'neutral';
  return <Badge tone={tone}>{enumLabel(status)}</Badge>;
}

// ---------- layout pieces ----------
export function PageHeader({ title, subtitle, actions }) {
  return (
    <div className="page-head">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  );
}

export function Panel({ title, actions, children, className = '' }) {
  return (
    <section className={`panel ${className}`}>
      {(title || actions) && (
        <div className="panel-head">
          {title && <h2>{title}</h2>}
          {actions && <div className="page-actions">{actions}</div>}
        </div>
      )}
      {children}
    </section>
  );
}

/** Row of headline figures: [{ label, value, hint, strong }] */
export function Stats({ items }) {
  return (
    <dl className="stats">
      {items.map((it) => (
        <div key={it.label} className={it.strong ? 'stat stat-strong' : 'stat'}>
          <dt>{it.label}</dt>
          <dd>{it.value}</dd>
          {it.hint && <small>{it.hint}</small>}
        </div>
      ))}
    </dl>
  );
}

/** Label / value pairs: [{ label, value }] */
export function Facts({ items }) {
  return (
    <dl className="facts">
      {items.map((it) => (
        <div key={it.label}>
          <dt>{it.label}</dt>
          <dd>{it.value ?? '—'}</dd>
        </div>
      ))}
    </dl>
  );
}

export function Tabs({ tabs, value, onChange }) {
  return (
    <div className="tabs" role="tablist">
      {tabs.map((t) => (
        <button
          key={t.id}
          type="button"
          role="tab"
          aria-selected={value === t.id}
          className={value === t.id ? 'tab is-active' : 'tab'}
          onClick={() => onChange(t.id)}
        >
          {t.label}
        </button>
      ))}
    </div>
  );
}

// ---------- modal (native <dialog>: focus trap and Escape come for free) ----------
export function Modal({ title, onClose, children, footer, wide }) {
  const ref = useRef(null);
  useEffect(() => {
    const d = ref.current;
    if (d && !d.open) d.showModal();
    return () => {
      if (d && d.open) d.close();
    };
  }, []);
  return (
    <dialog
      ref={ref}
      className={`modal${wide ? ' modal-wide' : ''}`}
      onCancel={(e) => {
        e.preventDefault();
        onClose();
      }}
      onClick={(e) => {
        if (e.target === ref.current) onClose();
      }}
    >
      <div className="modal-head">
        <h2>{title}</h2>
        <button type="button" className="icon-btn" onClick={onClose} aria-label="Close">
          <CloseIcon />
        </button>
      </div>
      <div className="modal-body">{children}</div>
      {footer && <div className="modal-foot">{footer}</div>}
    </dialog>
  );
}

export function ConfirmDialog({ title, children, confirmLabel = 'Confirm', danger, busy, error, onConfirm, onClose }) {
  return (
    <Modal
      title={title}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <Button variant="ghost" onClick={onClose} disabled={busy}>
            Go back
          </Button>
          <Button variant={danger ? 'danger' : 'primary'} loading={busy} onClick={onConfirm}>
            {confirmLabel}
          </Button>
        </>
      }
    >
      <div className="stack">
        {children}
        <FormAlert error={error} />
      </div>
    </Modal>
  );
}

// ---------- tables ----------
export function DataTable({ columns, rows, rowKey = 'id', caption }) {
  return (
    <div className="table-wrap">
      <table className="table">
        {caption && <caption className="sr-only">{caption}</caption>}
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c.key || c.header} className={c.align === 'right' ? 'num' : undefined}>
                {c.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r[rowKey]}>
              {columns.map((c) => (
                <td key={c.key || c.header} className={c.align === 'right' ? 'num' : undefined}>
                  {c.render ? c.render(r) : r[c.key]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function Pager({ page, totalPages, totalElements, onPage }) {
  if (!totalPages || totalPages <= 1) {
    return totalElements ? <p className="pager-count">{totalElements} in total</p> : null;
  }
  return (
    <nav className="pager" aria-label="Pagination">
      <span>
        Page {page + 1} of {totalPages} ({totalElements} in total)
      </span>
      <div className="row-actions">
        <Button variant="secondary" size="sm" disabled={page <= 0} onClick={() => onPage(page - 1)}>
          Previous
        </Button>
        <Button variant="secondary" size="sm" disabled={page >= totalPages - 1} onClick={() => onPage(page + 1)}>
          Next
        </Button>
      </div>
    </nav>
  );
}

/** Table + loading/error/empty states + pager, driven by the result of usePaged(). */
export function PagedTable({ q, columns, emptyTitle = 'Nothing here yet', emptyText, rowKey, caption }) {
  if (q.loading && !q.data) return <Loading />;
  if (q.error && !q.data) return <ErrorNote error={q.error} onRetry={q.reload} />;
  const d = q.data;
  return (
    <div className={q.loading ? 'is-refreshing' : undefined}>
      {q.error && <ErrorNote error={q.error} onRetry={q.reload} />}
      {d.content.length === 0 ? (
        <Empty title={emptyTitle}>{emptyText}</Empty>
      ) : (
        <DataTable columns={columns} rows={d.content} rowKey={rowKey} caption={caption} />
      )}
      <Pager page={d.page} totalPages={d.totalPages} totalElements={d.totalElements} onPage={q.setPage} />
    </div>
  );
}
