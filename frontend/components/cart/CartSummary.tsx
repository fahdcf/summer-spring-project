"use client";

import Link from "next/link";
import { ArrowRight, ShoppingBag } from "lucide-react";

import { formatMoney } from "@/components/cart/CartLineItem";
import { getLocalizedPath, type Locale } from "@/lib/i18n";

type CartSummaryProps = {
  locale: Locale;
  totalAmount: string;
  currency: string;
  totalItems: number;
  mixedCurrencies: boolean;
};

export function CartSummary({ locale, totalAmount, currency, totalItems, mixedCurrencies }: CartSummaryProps) {
  const t = copy(locale);

  return (
    <aside className="h-fit rounded-lg border border-[#eaded5] bg-white p-6 shadow-[0_14px_45px_rgba(68,42,28,0.06)] lg:sticky lg:top-[106px]">
      <div className="flex items-center gap-3">
        <span className="grid size-10 place-items-center rounded-lg bg-[#ffe7da] text-[#d84a15]">
          <ShoppingBag className="size-5" />
        </span>
        <h2 className="text-xl font-black text-slate-950">{t.summary}</h2>
      </div>
      {!mixedCurrencies && <div className="mt-6 space-y-4 border-y border-[#eee3db] py-5 text-sm">
        <div className="flex items-center justify-between gap-4 text-slate-600">
          <span>{t.items}</span>
          <span className="font-bold tabular-nums text-slate-950">{totalItems}</span>
        </div>
        <div className="flex items-center justify-between gap-4">
          <span className="font-bold text-slate-800">{t.total}</span>
          <span className="text-xl font-black text-[#d84a15]">
            {formatMoney(totalAmount, currency, locale)}
          </span>
        </div>
      </div>}
      {mixedCurrencies ? <p role="alert" className="mt-5 text-sm text-red-800">{t.currencyWarning}</p> : <Link
        className="mt-6 flex h-12 w-full items-center justify-center gap-2 rounded-lg bg-[#ff5b16] px-4 text-sm font-extrabold text-white transition hover:bg-[#e94d0d]"
        href={getLocalizedPath(locale, "/establishment/checkout")}
      >
        {t.checkout}
        <ArrowRight className="size-4 rtl:rotate-180" />
      </Link>}
    </aside>
  );
}

function copy(locale: Locale) {
  if (locale === "fr") return { summary: "Récapitulatif", items: "Articles", total: "Total", checkout: "Passer commande", currencyWarning: "Retirez les articles d’une autre devise avant de commander." };
  if (locale === "ar") return { summary: "ملخص الطلب", items: "المنتجات", total: "المجموع", checkout: "متابعة الطلب", currencyWarning: "أزل المنتجات ذات العملة المختلفة قبل تأكيد الطلب." };
  return { summary: "Order summary", items: "Items", total: "Total", checkout: "Proceed to checkout", currencyWarning: "Remove items in a different currency before placing an order." };
}
