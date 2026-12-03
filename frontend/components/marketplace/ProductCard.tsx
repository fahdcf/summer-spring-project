"use client";

import Image from "next/image";
import Link from "next/link";
import { ArrowUpRight, Store } from "lucide-react";
import { useTranslations } from "next-intl";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { cn } from "@/lib/utils";

export type MarketplaceProduct = {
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

type ProductCardProps = {
  product: MarketplaceProduct;
  locale: Locale;
  className?: string;
  compact?: boolean;
  detailBasePath?: string;
};

export function ProductCard({
  product,
  locale,
  className,
  compact = false,
  detailBasePath = "/marketplace",
}: ProductCardProps) {
  const t = useTranslations("ProductCard");

  return (
    <Link
      className={cn(
        "group flex h-full flex-col overflow-hidden rounded-[1.75rem] border border-[#f1dfd4] bg-white shadow-[0_18px_60px_rgba(88,48,22,0.08)] transition hover:-translate-y-1 hover:border-[#ffb38f] hover:shadow-[0_24px_70px_rgba(255,91,22,0.12)]",
        className,
      )}
      href={getLocalizedPath(locale, `${detailBasePath}/products/${product.id}`)}
    >
      <div className={cn("relative bg-[#faf5f0]", compact ? "aspect-[4/3]" : "aspect-[4/3]")}>
        {product.imageUrl ? (
          <Image
            fill
            alt={product.title}
            className="object-cover transition duration-500 group-hover:scale-105"
            src={product.imageUrl}
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center bg-[linear-gradient(135deg,_#fff1e6,_#f7efe7)]">
            <div className="flex items-center gap-2 rounded-full bg-white px-4 py-2 text-xs font-black uppercase tracking-[0.2em] text-slate-500 shadow-sm">
              <Store className="size-4" />
              <span>{t("noImage")}</span>
            </div>
          </div>
        )}
      </div>

      <div className={cn("flex flex-1 flex-col", compact ? "p-4" : "p-5")}>
        <p className="text-xs font-black uppercase tracking-[0.24em] text-[#c85e2f]">
          {product.organizationName}
        </p>
        <h3 className={cn("mt-2 font-black tracking-tight text-slate-950", compact ? "text-lg" : "text-xl")}>
          {product.title}
        </h3>
        {product.description ? (
          <p className={cn("mt-2 text-sm leading-6 text-slate-600", compact ? "text-[13px]" : "text-sm")}>
            {product.description}
          </p>
        ) : null}

        <div className="mt-auto pt-4">
          <div className="flex items-end justify-between gap-3">
            <div>
              <p className="text-xs font-bold uppercase tracking-[0.22em] text-slate-400">
                {t("price")}
              </p>
              <div className="mt-1 text-2xl font-black tracking-tight text-[#d84a15]">
                {formatPrice(product.basePrice, product.currency, locale)}
              </div>
            </div>
            <div className="flex items-center gap-2 text-xs font-bold text-slate-500">
              <span>{t("perUnit", { unit: product.unit })}</span>
              <ArrowUpRight className="size-4 transition group-hover:-translate-y-0.5 group-hover:translate-x-0.5" />
            </div>
          </div>
        </div>
      </div>
    </Link>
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
