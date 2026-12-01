// Pieces shared by the vendor earnings page and the admin finance pages.
import { Facts, Stats } from './ui';
import { money } from '../lib/format';

export function VendorSummaryView({ s }) {
  return (
    <div className="stack-lg">
      <Stats
        items={[
          { label: 'Balance to be paid out', value: money(s.outstandingPayable), strong: true, hint: 'Eligible earnings plus adjustments, minus paid and reserved amounts.' },
          { label: 'Ready for payout', value: money(s.eligibleEarnings), hint: 'Earnings from completed bookings.' },
          { label: 'Paid out', value: money(s.totalPaidOut) },
          { label: 'Payout in progress', value: money(s.reservedInProgress) },
        ]}
      />
      <Facts
        items={[
          { label: 'Paid by customers', value: money(s.grossSuccessfulPayments) },
          { label: 'Refunded to customers', value: money(s.refundedGrossAmount) },
          { label: 'Platform commission', value: money(s.totalPlatformCommission) },
          { label: 'Net earnings', value: money(s.netVendorEarnings) },
          { label: 'Waiting for completion', value: money(s.pendingEarnings) },
          { label: 'On hold (cancelled bookings)', value: money(s.heldCancelledEarnings) },
          { label: 'Adjustments', value: money(s.adjustmentsTotal) },
          { label: 'Failed payouts (released)', value: money(s.failedPayoutsAmount) },
        ]}
      />
    </div>
  );
}
