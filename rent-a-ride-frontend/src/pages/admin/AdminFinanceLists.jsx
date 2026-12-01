import { useState } from 'react';
import { financeApi } from '../../api/endpoints';
import { useVendorOptions, usePaged } from '../../lib/hooks';
import { fmtDateTime, label } from '../../lib/format';
import { FormAlert, PageHeader, PagedTable, SelectField } from '../../components/ui';
import { BookingFinancialsTable, PayoutsTable } from '../../components/FinanceTables';

function VendorFilter({ value, onChange }) {
  const vendors = useVendorOptions();
  return (
    <SelectField label="Vendor" value={value} onChange={(e) => onChange(e.target.value)}>
      <option value="">All vendors</option>
      {(vendors.data?.content || []).map((v) => (
        <option key={v.id} value={v.id}>
          {v.businessName}
        </option>
      ))}
    </SelectField>
  );
}

export function AdminFinanceBookings() {
  const [vendorId, setVendorId] = useState('');
  const [status, setStatus] = useState('');
  return (
    <>
      <PageHeader title="Commission records" subtitle="How each paid booking was split between the platform and the vendor." />
      <div className="filter-bar">
        <VendorFilter value={vendorId} onChange={setVendorId} />
        <SelectField label="Record status" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All records</option>
          <option value="RECORDED">Recorded</option>
          <option value="REFUNDED">Refunded</option>
        </SelectField>
      </div>
      <BookingFinancialsTable vendorId={vendorId || undefined} status={status || undefined} />
    </>
  );
}

export function AdminFinancePayouts() {
  const [vendorId, setVendorId] = useState('');
  const [status, setStatus] = useState('');
  return (
    <>
      <PageHeader title="Payouts" subtitle="Money sent to vendors." />
      <FormAlert tone="info">Payouts are simulated and recorded by hand: this system makes no bank transfer. Mark a payout as paid after you send the money yourself.</FormAlert>
      <div className="filter-bar">
        <VendorFilter value={vendorId} onChange={setVendorId} />
        <SelectField label="Status" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All statuses</option>
          <option value="INITIATED">In progress</option>
          <option value="PAID">Paid</option>
          <option value="FAILED">Failed</option>
        </SelectField>
      </div>
      <PayoutsTable vendorId={vendorId || undefined} status={status || undefined} />
    </>
  );
}

export function AdminAuditLog() {
  const q = usePaged((p) => financeApi.auditLog(p), [], 15);
  const columns = [
    { header: 'When', render: (l) => fmtDateTime(l.createdAt) },
    { header: 'Action', render: (l) => label(l.action) },
    { header: 'By (user id)', render: (l) => l.actorUserId ?? 'System' },
    { header: 'Record', render: (l) => `${l.entityType} ${l.entityId ?? ''}` },
    { header: 'Details', render: (l) => l.details || '—' },
  ];
  return (
    <>
      <PageHeader title="Audit log" subtitle="Every financial change, newest first. Entries cannot be edited." />
      <PagedTable q={q} columns={columns} caption="Financial audit log" emptyTitle="No entries yet" />
    </>
  );
}
