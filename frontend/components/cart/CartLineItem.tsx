"use client";

import Image from "next/image";
import { Minus, Plus, Trash2 } from "lucide-react";

import type { Locale } from "@/lib/i18n";
import type { CartLine } from "@/src/redux/api/cartApi";

type CartLineItemProps = {
  line: CartLine;
  locale: Locale;
  pending: boolean;
  onQuantityChange: (quantity: number) => void;
  onRemove: () => void;
};

export function CartLineItem({
  line,
  locale,
  pending,
  onQuantityChange,
  onRemove,
}: CartLineItemProps) {
  return (
    <div className="grid gap-4 border-t border-[#efe4dc] py-5 first:border-t-0 sm:grid-cols-[88px_minmax(0,1fr)_auto] sm:items-center">
      <div className="relative aspect-square w-[88px] overflow-hidden rounded-lg bg-[#f7f1ec]">
        {line.imageUrl ? (
          <Image alt={line.title} className="object-cover" fill sizes="88px" src={line.imageUrl} />
        ) : (
          <div className="grid h-full place-items-center text-xs font-bold text-slate-400">B2B</div>
        )}
      </div>

      <div className="min-w-0">
        <h3 className="truncate text-base font-extrabold text-slate-950">{line.title}</h3>
        <p className="mt-1 text-sm text-slate-500">
          {formatMoney(line.unitPrice, line.currency, locale)} / {line.unit}
        </p>
        <div className="mt-3 inline-grid h-10 grid-cols-[40px_52px_40px] overflow-hidden rounded-lg border border-[#e7d9cf] bg-white">
          <button
            aria-label="Decrease quantity"
            className="grid place-items-center text-slate-600 hover:bg-[#fff3ed] disabled:opacity-40"
            disabled={pending || line.quantity <= 1}
            onClick={() => onQuantityChange(line.quantity - 1)}
            type="button"
          >
            <Minus className="size-4" />
          </button>
          <span className="grid place-items-center border-x border-[#e7d9cf] text-sm font-bold tabular-nums">
            {line.quantity}
          </span>
          <button
            aria-label="Increase quantity"
            className="grid place-items-center text-slate-600 hover:bg-[#fff3ed] disabled:opacity-40"
            disabled={pending}
            onClick={() => onQuantityChange(line.quantity + 1)}
            type="button"
          >
            <Plus className="size-4" />
          </button>
        </div>
      </div>

      <div className="flex items-center justify-between gap-4 sm:flex-col sm:items-end">
        <p className="text-lg font-black text-[#d84a15]">
          {formatMoney(line.lineTotal, line.currency, locale)}
        </p>
        <button
          aria-label="Remove item"
          className="grid size-10 place-items-center rounded-lg border border-red-100 text-red-600 transition hover:bg-red-50 disabled:opacity-40"
          disabled={pending}
          onClick={onRemove}
          title="Remove item"
          type="button"
        >
          <Trash2 className="size-4" />
        </button>
      </div>
    </div>
  );
}

export function formatMoney(value: string, currency: string, locale: Locale) {
  const amount = Number.parseFloat(value);
  return new Intl.NumberFormat(locale === "ar" ? "ar-MA" : locale === "fr" ? "fr-MA" : "en-MA", {
    style: "currency",
    currency,
    maximumFractionDigits: 2,
  }).format(Number.isFinite(amount) ? amount : 0);
}
