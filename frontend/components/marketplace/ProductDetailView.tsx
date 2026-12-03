"use client";

import Image from "next/image";
import Link from "next/link";
import { ArrowLeft, CalendarDays, PackageOpen, Store } from "lucide-react";
import { useTranslations } from "next-intl";
import type { ReactNode } from "react";

import { getLocalizedPath, type Locale } from "@/lib/i18n";

export type MarketplaceProductDetail = {
  id: string;
  organizationId: string;
  organizationName: string;
  title: string;
  description: string | null;
  basePrice: string;
  currency: string;
  unit: string;
  imageUrl: string | null;
  categoryIds: string[];
  updatedAt: string;
  createdAt: string;
};

type ProductDetailViewProps = {
  locale: Locale;
  product: MarketplaceProductDetail;
  backPath: string;
  actionSlot?: ReactNode;
};

export function ProductDetailView({
  locale,
  product,
  backPath,
  actionSlot,
}: ProductDetailViewProps) {
  const t = useTranslations("marketplace");
  const cardT = useTranslations("ProductCard");

  return (
    <div className="mx-auto flex w-full max-w-7xl flex-col px-4 py-8 sm:px-6 lg:px-8">
      <Link
        className="inline-flex w-fit items-center gap-2 rounded-full border border-[#f2d7ca] bg-white/90 px-4 py-2 text-sm font-bold text-[#d84a15] shadow-sm transition hover:-translate-y-0.5 hover:border-[#ff9d73]"
        href={getLocalizedPath(locale, backPath)}
      >
        <ArrowLeft className={`size-4 ${locale === "ar" ? "rotate-180" : ""}`} />
        {t("backToMarketplace")}
      </Link>

      <section className="mt-6 grid gap-8 lg:grid-cols-[1.1fr_0.9fr]">
        <div className="overflow-hidden rounded-[2rem] border border-white/70 bg-white shadow-[0_24px_90px_rgba(88,48,22,0.12)]">
          <div className="relative aspect-[4/3] bg-gradient-to-br from-[#fff2e9] via-white to-[#f6efe7]">
            {product.imageUrl ? (
              <Image fill priority alt={product.title} className="object-cover" src={product.imageUrl} />
            ) : (
              <div className="flex h-full w-full items-center justify-center">
                <div className="rounded-full bg-white px-5 py-3 text-sm font-bold text-slate-500 shadow-sm">
                  {cardT("noImage")}
                </div>
              </div>
            )}
          </div>
        </div>

        <div className="rounded-[2rem] border border-white/70 bg-white/90 p-6 shadow-[0_24px_90px_rgba(88,48,22,0.10)] sm:p-8">
          <p className="text-xs font-black uppercase tracking-[0.28em] text-[#d84a15]">
            {product.organizationName}
          </p>
          <h1 className="mt-4 text-3xl font-black tracking-tight text-slate-950 sm:text-4xl">
            {product.title}
          </h1>

          {product.description ? (
            <p className="mt-5 max-w-2xl text-base leading-8 text-slate-600 sm:text-lg">
              {product.description}
            </p>
          ) : null}

          <div className="mt-8 grid gap-4 sm:grid-cols-2">
            <InfoTile
              icon={<PackageOpen className="size-4" />}
              label={cardT("price")}
              value={formatPrice(product.basePrice, product.currency, locale)}
            />
            <InfoTile
              icon={<Store className="size-4" />}
              label={cardT("supplier")}
              value={product.organizationName}
            />
            <InfoTile
              icon={<CalendarDays className="size-4" />}
              label={cardT("updatedAt")}
              value={formatDate(product.updatedAt, locale)}
            />
            <InfoTile
              icon={<PackageOpen className="size-4" />}
              label={cardT("unit")}
              value={product.unit}
            />
          </div>

          <div className="mt-8 rounded-[1.5rem] bg-[#fff7f1] p-5">
            <p className="text-sm font-bold text-slate-600">{cardT("price")}</p>
            <div className="mt-2 text-4xl font-black tracking-tight text-[#d84a15]">
              {formatPrice(product.basePrice, product.currency, locale)}
            </div>
            <p className="mt-2 text-sm text-slate-500">
              {cardT("perUnit", { unit: product.unit })}
            </p>
          </div>

          {actionSlot ? <div className="mt-6">{actionSlot}</div> : null}
        </div>
      </section>
    </div>
  );
}

function formatPrice(value: string, currency: string, locale: Locale) {
  const numeric = Number.parseFloat(value);

  return new Intl.NumberFormat(locale === "ar" ? "ar-MA" : locale === "fr" ? "fr-MA" : "en-MA", {
    style: "currency",
    currency,
    maximumFractionDigits: 2,
  }).format(Number.isFinite(numeric) ? numeric : 0);
}

function formatDate(value: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale === "ar" ? "ar-MA" : locale === "fr" ? "fr-MA" : "en-MA", {
    dateStyle: "medium",
  }).format(new Date(value));
}

function InfoTile({
  icon,
  label,
  value,
}: {
  icon: ReactNode;
  label: string;
  value: string;
}) {
  return (
    <div className="rounded-2xl border border-[#f3e1d8] bg-white px-4 py-4">
      <div className="flex items-center gap-2 text-xs font-black uppercase tracking-[0.22em] text-[#c55a2d]">
        {icon}
        <span>{label}</span>
      </div>
      <p className="mt-3 text-sm font-semibold text-slate-700">{value}</p>
    </div>
  );
}
