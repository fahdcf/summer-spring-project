"use client";

import { useState, type FormEvent } from "react";
import { formatMoney } from "@/components/cart/CartLineItem";
import type { Locale } from "@/lib/i18n";
import { baseApi } from "@/src/redux/baseApi";
import { useMe } from "@/hooks/useMe";

type Report = {
  rate: number;
  from: string;
  through: string;
  rows: { supplierId: string; supplierName: string; status: string; currency: string; orderCount: number; amount: number }[];
};

const commissionApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    commissionReport: builder.query<Report, { from?: string; through?: string }>({
      query: (params) => ({ url: "/v1/admin/commission", params }),
      providesTags: ["Commission"],
    }),
    updateCommissionRate: builder.mutation<{ rate: number }, number>({
      query: (rate) => ({ url: "/v1/admin/commission/rate", method: "PUT", body: { rate } }),
      invalidatesTags: (_result, error) => error ? [] : ["Commission"],
    }),
  }),
});

const copy = {
  en: { title: "Platform commissions", denied: "This page is reserved for platform administrators.", from: "From", through: "Through", filter: "Apply",
    current: "Current rate", rate: "New rate (%)", save: "Save rate", saved: "Rate saved for future orders.", empty: "No commissions in this period.",
    failed: "Unable to complete this request.", loading: "Loading…", supplier: "Supplier", status: "Status", count: "Orders", amount: "Commission",
    PENDING: "Pending", EARNED: "Earned", CANCELLED: "Cancelled" },
  fr: { title: "Commissions de la plateforme", denied: "Cette page est réservée aux administrateurs de la plateforme.", from: "Du", through: "Au", filter: "Appliquer",
    current: "Taux actuel", rate: "Nouveau taux (%)", save: "Enregistrer le taux", saved: "Taux enregistré pour les prochaines commandes.", empty: "Aucune commission sur cette période.",
    failed: "Impossible de traiter cette demande.", loading: "Chargement…", supplier: "Fournisseur", status: "Statut", count: "Commandes", amount: "Commission",
    PENDING: "En attente", EARNED: "Acquise", CANCELLED: "Annulée" },
  ar: { title: "عمولات المنصة", denied: "هذه الصفحة مخصصة لمسؤولي المنصة.", from: "من", through: "إلى", filter: "تطبيق",
    current: "النسبة الحالية", rate: "النسبة الجديدة (%)", save: "حفظ النسبة", saved: "تم حفظ النسبة للطلبات المستقبلية.", empty: "لا توجد عمولات في هذه الفترة.",
    failed: "تعذر إتمام هذه العملية.", loading: "جاري التحميل…", supplier: "المورد", status: "الحالة", count: "الطلبات", amount: "العمولة",
    PENDING: "قيد الانتظار", EARNED: "مستحقة", CANCELLED: "ملغاة" },
} satisfies Record<Locale, Record<string, string>>;

export function CommissionPage({ locale }: { locale: Locale }) {
  const t = copy[locale];
  const me = useMe();
  const isAdmin = me.data?.role === "SUPERADMIN";
  const [period, setPeriod] = useState<{ from?: string; through?: string }>({});
  const report = commissionApi.useCommissionReportQuery(period, { skip: !isAdmin });
  const [save, saving] = commissionApi.useUpdateCommissionRateMutation();
  const input = "rounded-lg border border-slate-300 px-3 py-2";
  const button = "rounded-lg bg-[#b94114] px-4 py-2 font-bold text-white disabled:opacity-50";

  function applyPeriod(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    setPeriod({ from: String(fields.get("from")) || undefined, through: String(fields.get("through")) || undefined });
  }

  function updateRate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    void save(Number((Number(fields.get("rate")) / 100).toFixed(6)));
  }

  if (me.isLoading || me.isUninitialized) return <p role="status" className="p-6">{t.loading}</p>;
  if (!isAdmin) return <p role="alert" className="p-6">{t.denied}</p>;
  return (
    <main className="mx-auto my-6 max-w-5xl space-y-4 rounded-xl bg-white p-6 text-slate-900">
      <h1 className="text-3xl font-black">{t.title}</h1>
      {report.isFetching && <p role="status">{t.loading}</p>}
      {(report.isError || saving.isError) && <p role="alert" className="text-red-700">{t.failed}</p>}
      {report.data && <p>{t.current} · {new Intl.NumberFormat(locale, { style: "percent", maximumFractionDigits: 4 }).format(report.data.rate)}</p>}
      <form onSubmit={updateRate} className="flex flex-wrap items-end gap-3">
        <label className="grid gap-1">{t.rate}<input name="rate" type="number" min="0" max="100" step="0.0001" required className={input} /></label>
        <button type="submit" disabled={saving.isLoading} className={button}>{t.save}</button>
      </form>
      {saving.isSuccess && <p role="status">{t.saved}</p>}
      <form onSubmit={applyPeriod} className="flex flex-wrap items-end gap-3 border-t pt-4">
        <label className="grid gap-1">{t.from}<input name="from" type="date" defaultValue={report.data?.from} className={input} /></label>
        <label className="grid gap-1">{t.through}<input name="through" type="date" defaultValue={report.data?.through} className={input} /></label>
        <button type="submit" className={button}>{t.filter}</button>
      </form>
      {report.currentData?.rows.length === 0 && <p>{t.empty}</p>}
      {!!report.currentData?.rows.length && <div className="overflow-x-auto">
        <table className="w-full text-start">
          <thead><tr>{[t.supplier, t.status, t.count, t.amount].map((label) => <th key={label} scope="col" className="border-b p-2 text-start">{label}</th>)}</tr></thead>
          <tbody>{report.currentData.rows.map((row) => <tr key={`${row.supplierId}/${row.status}/${row.currency}`}>
            <td className="p-2">{row.supplierName}</td><td className="p-2">{t[row.status as "PENDING" | "EARNED" | "CANCELLED"] ?? row.status}</td>
            <td className="p-2">{row.orderCount}</td><td className="p-2">{formatMoney(String(row.amount), row.currency, locale)}</td>
          </tr>)}</tbody>
        </table>
      </div>}
    </main>
  );
}
