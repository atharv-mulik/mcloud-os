import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { AppShell } from '../components/AppShell';
import { useProjectStore } from '../stores/projectStore';
import { useAuthStore } from '../stores/authStore';
import { apiFetch, ApiError } from '../lib/api';

export const PlaceOrderPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const { user } = useAuthStore();
  const navigate = useNavigate();

  const { data: ws } = useQuery({
    queryKey: ['quote-workspace', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () =>
      apiFetch<{
        quote: { id: string; quoteNumber: string; paymentTerms: string; dutiesTaxesShipping: number };
        lines: { id: string; designName: string; partNumber: string; customerToolPrice: number; qtyBreaks: { qty: number; unitPrice: number }[] }[];
        purchasableStatus: string;
      }>(`/api/v1/quotes/by-project/${activeProject!.id}`),
  });

  const { data: dfmState } = useQuery({
    queryKey: ['dfm-state', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () => apiFetch<{ finalDfm: { accepted: boolean } }>(`/api/v1/projects/${activeProject!.id}/dfm/state`),
  });

  const [selectedLineIds, setSelectedLineIds] = useState<string[]>([]);
  const [paymentMethod, setPaymentMethod] = useState<'PURCHASE_ORDER' | 'CREDIT_CARD'>('PURCHASE_ORDER');
  const [poNumber, setPoNumber] = useState('');
  const [cardAuthToken, setCardAuthToken] = useState('');
  const [billCompany, setBillCompany] = useState(user?.companyName || '');
  const [billStreet, setBillStreet] = useState('');
  const [shipStreet, setShipStreet] = useState('');
  const [invoiceEmail, setInvoiceEmail] = useState(user?.email || '');
  const [termsAccepted, setTermsAccepted] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (ws?.lines && selectedLineIds.length === 0) {
      setSelectedLineIds(ws.lines.map((l) => l.id));
    }
  }, [ws?.lines]);

  const selectedLines = (ws?.lines || []).filter((l) => selectedLineIds.includes(l.id));
  const toolingTotal = selectedLines.reduce((acc, l) => acc + l.customerToolPrice, 0);
  const prodTotal = selectedLines.reduce((acc, l) => {
    const b = l.qtyBreaks[0];
    return acc + (b ? b.qty * b.unitPrice : 0);
  }, 0);
  const grandTotal = toolingTotal + prodTotal + (ws?.quote.dutiesTaxesShipping || 0);

  const canSubmit =
    ws?.purchasableStatus === 'Purchasable' &&
    !!dfmState?.finalDfm?.accepted &&
    termsAccepted &&
    selectedLineIds.length > 0 &&
    (paymentMethod === 'PURCHASE_ORDER' ? poNumber.trim().length > 0 : cardAuthToken.trim().length > 0);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeProject) return;
    setSubmitting(true);
    setError(null);
    try {
      await apiFetch(`/api/v1/projects/${activeProject.id}/orders`, {
        method: 'POST',
        body: JSON.stringify({
          selectedQuoteLineIds: selectedLineIds,
          paymentMethod,
          poNumber,
          paymentAuthToken: cardAuthToken,
          billTo: { company: billCompany, street: billStreet },
          shipTo: { company: billCompany, street: shipStreet },
          invoiceEmail,
          shippingMethod: 'UPS Worldwide Express',
          deliveryTerms: 'DDP',
          termsAccepted,
        }),
      });
      navigate('/customer/order-receipt');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to submit order.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppShell
      moduleName="Customer PUP"
      locationLabel="Place Order"
      rfqOrigin={activeProject?.rfqOrigin}
      purchasableStatus={ws?.purchasableStatus || 'Non-purchasable'}
    >
      <form onSubmit={handleSubmit} className="max-w-4xl space-y-5 text-xs">
        {(!dfmState?.finalDfm?.accepted || ws?.purchasableStatus !== 'Purchasable') && (
          <div className="p-4 rounded-lg bg-amber-50 border border-amber-200 text-amber-800">
            Order submission requires Quote Finalization and Final DFM Acceptance.
          </div>
        )}
        {error && <div className="p-3 rounded bg-red-50 border border-red-200 text-red-700">{error}</div>}

        {/* Approved Lines (FR-CHK-02: all stay visible) */}
        <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-2">
          <h2 className="font-bold text-sm text-slate-900">Select Order Lines</h2>
          {(ws?.lines || []).map((l) => (
            <label key={l.id} className="flex items-center justify-between border rounded p-2.5 cursor-pointer">
              <span className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={selectedLineIds.includes(l.id)}
                  onChange={() =>
                    setSelectedLineIds((prev) => (prev.includes(l.id) ? prev.filter((id) => id !== l.id) : [...prev, l.id]))
                  }
                />
                <strong>{l.designName}</strong> ({l.partNumber})
              </span>
              <span>Tooling: ${l.customerToolPrice.toLocaleString()}</span>
            </label>
          ))}
        </div>

        {/* Bill To / Ship To */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 bg-white border border-slate-200 rounded-xl p-5">
          <div className="space-y-2">
            <h3 className="font-bold text-sm">Bill To</h3>
            <input required value={billCompany} onChange={(e) => setBillCompany(e.target.value)} placeholder="Company" className="w-full rounded border px-3 py-2" />
            <input required value={billStreet} onChange={(e) => setBillStreet(e.target.value)} placeholder="Billing Street Address" className="w-full rounded border px-3 py-2" />
            <input required type="email" value={invoiceEmail} onChange={(e) => setInvoiceEmail(e.target.value)} placeholder="Invoice Email" className="w-full rounded border px-3 py-2" />
          </div>
          <div className="space-y-2">
            <h3 className="font-bold text-sm">Ship To (DDP)</h3>
            <input required value={shipStreet} onChange={(e) => setShipStreet(e.target.value)} placeholder="Shipping Street Address" className="w-full rounded border px-3 py-2" />
          </div>
        </div>

        {/* Payment & Totals */}
        <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-3">
          <h3 className="font-bold text-sm">Payment &amp; Totals ({ws?.quote.paymentTerms})</h3>
          <div className="flex gap-4">
            <label className="flex items-center gap-1.5">
              <input type="radio" checked={paymentMethod === 'PURCHASE_ORDER'} onChange={() => setPaymentMethod('PURCHASE_ORDER')} />
              Purchase Order
            </label>
            <label className="flex items-center gap-1.5">
              <input type="radio" checked={paymentMethod === 'CREDIT_CARD'} onChange={() => setPaymentMethod('CREDIT_CARD')} />
              Credit Card (Tokenized)
            </label>
          </div>
          {paymentMethod === 'PURCHASE_ORDER' ? (
            <input required value={poNumber} onChange={(e) => setPoNumber(e.target.value)} placeholder="PO Reference Number *" className="w-full rounded border px-3 py-2" />
          ) : (
            <input required value={cardAuthToken} onChange={(e) => setCardAuthToken(e.target.value)} placeholder="Payment Gateway Authorization Token *" className="w-full rounded border px-3 py-2" />
          )}

          <div className="pt-2 border-t space-y-1">
            <div>Tooling Total: <strong>${toolingTotal.toLocaleString()}</strong></div>
            <div>Production Total (First Break): <strong>${prodTotal.toLocaleString()}</strong></div>
            <div className="text-base font-bold text-blue-700">Grand Total: ${grandTotal.toLocaleString()}</div>
          </div>

          <label className="flex items-center gap-2 pt-2">
            <input type="checkbox" checked={termsAccepted} onChange={(e) => setTermsAccepted(e.target.checked)} />
            <span>I accept the PrintForm / MCLOUD Terms &amp; Conditions</span>
          </label>

          <button
            type="submit"
            disabled={!canSubmit || submitting}
            className="px-6 py-2.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 disabled:opacity-40 text-white text-sm font-semibold"
          >
            {submitting ? 'Submitting Order...' : 'Submit Order'}
          </button>
        </div>
      </form>
    </AppShell>
  );
};

export const OrderReceiptPage: React.FC = () => {
  const { activeProject } = useProjectStore();
  const { data } = useQuery({
    queryKey: ['order-receipt', activeProject?.id],
    enabled: !!activeProject?.id,
    queryFn: () =>
      apiFetch<{
        order: { receiptNumber: string; orderStatus: string; paymentMethod: string; poNumber: string; grandTotal: number };
        lines: { id: string; partNumber: string; toolingPrice: number; productionPrice: number; orderedQty: number }[];
        quoteRevision: number;
        quoteLocked: boolean;
        finalDfmStatus: string;
      }>(`/api/v1/projects/${activeProject!.id}/orders/receipt`),
  });

  return (
    <AppShell moduleName="Customer PUP" locationLabel="Order Receipt" rfqOrigin={activeProject?.rfqOrigin} statusLabel="Order Submitted">
      {data && (
        <div className="max-w-3xl bg-white border border-slate-200 rounded-xl p-6 shadow-sm space-y-4 text-xs">
          <div className="flex items-center justify-between border-b pb-3">
            <div>
              <div className="text-slate-500">Order Receipt</div>
              <h1 className="text-xl font-bold text-slate-900">{data.order.receiptNumber}</h1>
            </div>
            <span className="px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 font-semibold">
              {data.order.orderStatus} · Rev {data.quoteRevision} {data.quoteLocked ? 'Locked' : ''}
            </span>
          </div>
          <div>Payment: <strong>{data.order.paymentMethod}</strong> {data.order.poNumber ? `(PO: ${data.order.poNumber})` : ''}</div>
          <div>Final DFM: <strong>{data.finalDfmStatus}</strong></div>
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="border-b text-slate-500">
                <th className="py-1.5">Part #</th><th className="py-1.5">Qty</th><th className="py-1.5">Tooling</th><th className="py-1.5">Production</th>
              </tr>
            </thead>
            <tbody>
              {data.lines.map((l) => (
                <tr key={l.id} className="border-b border-slate-100">
                  <td className="py-1.5">{l.partNumber}</td>
                  <td className="py-1.5">{l.orderedQty}</td>
                  <td className="py-1.5">${l.toolingPrice.toLocaleString()}</td>
                  <td className="py-1.5">${l.productionPrice.toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="text-base font-bold text-slate-900">Final Total: ${data.order.grandTotal.toLocaleString()}</div>
        </div>
      )}
    </AppShell>
  );
};
