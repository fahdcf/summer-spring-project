"use client";

import { Store } from "lucide-react";

import { CartLineItem, formatMoney } from "@/components/cart/CartLineItem";
import type { Locale } from "@/lib/i18n";
import type { CartSupplierGroup as CartSupplierGroupType } from "@/src/redux/api/cartApi";

type CartSupplierGroupProps = {
  group: CartSupplierGroupType;
  locale: Locale;
  pendingItemId: string | null;
  onQuantityChange: (itemId: string, quantity: number) => void;
  onRemove: (itemId: string) => void;
};

export function CartSupplierGroup({
  group,
  locale,
  pendingItemId,
  onQuantityChange,
  onRemove,
}: CartSupplierGroupProps) {
  return (
    <section className="overflow-hidden rounded-lg border border-[#eaded5] bg-white shadow-[0_14px_45px_rgba(68,42,28,0.06)]">
      <header className="flex flex-wrap items-center justify-between gap-3 border-b border-[#eaded5] bg-[#fffaf7] px-5 py-4 sm:px-6">
        <div className="flex min-w-0 items-center gap-3">
          <span className="grid size-10 shrink-0 place-items-center rounded-lg bg-[#ffe7da] text-[#d84a15]">
            <Store className="size-5" />
          </span>
          <div className="min-w-0">
            <p className="text-xs font-bold uppercase text-slate-400">Supplier</p>
            <h2 className="truncate text-lg font-black text-slate-950">{group.supplierName}</h2>
          </div>
        </div>
        <p className="text-sm font-bold text-slate-700">
          {group.lines.every((line) => line.currency === group.currency) && formatMoney(group.subtotal, group.currency, locale)}
        </p>
      </header>
      <div className="px-5 sm:px-6">
        {group.lines.map((line) => (
          <CartLineItem
            key={line.id}
            line={line}
            locale={locale}
            onQuantityChange={(quantity) => onQuantityChange(line.id, quantity)}
            onRemove={() => onRemove(line.id)}
            pending={pendingItemId === line.id}
          />
        ))}
      </div>
    </section>
  );
}
