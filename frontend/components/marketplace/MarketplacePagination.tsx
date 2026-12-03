"use client";

import type { ReactNode } from "react";
import Link from "next/link";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { useTranslations } from "next-intl";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { cn } from "@/lib/utils";

type MarketplacePaginationProps = {
  locale: Locale;
  currentPage: number;
  totalPages: number;
  supplierId?: string;
  basePath?: string;
};

export function MarketplacePagination({
  locale,
  currentPage,
  totalPages,
  supplierId,
  basePath = "/marketplace",
}: MarketplacePaginationProps) {
  const t = useTranslations("ProductGrid");
  const page = Math.max(currentPage, 1);
  const previousPage = Math.max(page - 1, 1);
  const nextPage = Math.min(page + 1, Math.max(totalPages, 1));
  const hasPrevious = page > 1;
  const hasNext = page < totalPages;

  const previousHref = buildMarketplaceHref(locale, previousPage, supplierId, basePath);
  const nextHref = buildMarketplaceHref(locale, nextPage, supplierId, basePath);

  return (
    <div className="flex flex-col gap-3 rounded-[1.5rem] border border-[#f1dfd4] bg-white/90 p-4 shadow-[0_18px_60px_rgba(88,48,22,0.05)] sm:flex-row sm:items-center sm:justify-between">
      <p className="text-sm font-semibold text-slate-600">
        {t("pageIndicator", { current: page, total: Math.max(totalPages, 1) })}
      </p>

      <div className="flex items-center gap-2">
        <PaginationLink
          href={previousHref}
          disabled={!hasPrevious}
          icon={<ChevronLeft className="size-4" />}
          label={t("previous")}
          locale={locale}
        />
        <PaginationLink
          href={nextHref}
          disabled={!hasNext}
          icon={<ChevronRight className="size-4" />}
          label={t("next")}
          locale={locale}
          reverseIcon
        />
      </div>
    </div>
  );
}

function PaginationLink({
  href,
  disabled,
  icon,
  label,
  locale,
  reverseIcon = false,
}: {
  href: string;
  disabled: boolean;
  icon: ReactNode;
  label: string;
  locale: Locale;
  reverseIcon?: boolean;
}) {
  const className = cn(
    "inline-flex items-center gap-2 rounded-full border px-4 py-2 text-sm font-bold transition",
    disabled
      ? "pointer-events-none border-[#f2e7e0] bg-[#faf7f4] text-slate-400"
      : "border-[#f2d7ca] bg-white text-[#d84a15] hover:border-[#ffb38f] hover:bg-[#fff3eb]",
    locale === "ar" || reverseIcon ? "flex-row-reverse" : "",
  );

  if (disabled) {
    return (
      <span className={className} aria-disabled="true">
        {icon}
        {label}
      </span>
    );
  }

  return (
    <Link className={className} href={href}>
      {icon}
      {label}
    </Link>
  );
}

function buildMarketplaceHref(locale: Locale, page: number, supplierId?: string, basePath = "/marketplace") {
  const url = new URL(getLocalizedPath(locale, basePath), "http://localhost");
  url.searchParams.set("page", String(page));

  if (supplierId) {
    url.searchParams.set("supplierId", supplierId);
  }

  return `${url.pathname}${url.search}`;
}
