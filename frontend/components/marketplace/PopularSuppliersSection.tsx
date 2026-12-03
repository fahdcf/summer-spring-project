"use client";

import Link from "next/link";
import { useTranslations } from "next-intl";
import { BadgeCheck, ChevronLeft, ChevronRight } from "lucide-react";
import { useGetMarketplacePopularSuppliersQuery } from "@/src/redux/api/marketplaceApi";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { cn } from "@/lib/utils";

export function PopularSuppliersSection({ locale, basePath = "/marketplace" }: { locale: Locale; basePath?: string }) {
  const t = useTranslations("marketplace");
  const { data, isLoading, isError } = useGetMarketplacePopularSuppliersQuery();
  const items = data?.items ?? [];

  if (isLoading) {
    return <SectionSkeleton />;
  }

  if (isError) {
    return <EmptyState message={t("suppliersError")} />;
  }

  if (items.length === 0) {
    return <EmptyState message={t("suppliersEmpty")} />;
  }

  return (
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
      {items.map((supplier) => (
        <article
          className="group rounded-[1.75rem] border border-[#f1dfd4] bg-white p-5 shadow-[0_18px_60px_rgba(88,48,22,0.07)] transition hover:-translate-y-1 hover:border-[#ffb38f]"
          key={supplier.id}
        >
          <div className="flex items-start gap-4">
            <div className="flex size-14 shrink-0 items-center justify-center rounded-2xl bg-[linear-gradient(135deg,_#ffb48f,_#ff6b2c)] text-lg font-black text-white shadow-lg">
              {supplier.name.slice(0, 1).toUpperCase()}
            </div>

            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-2">
                <h3 className="truncate text-lg font-black text-slate-950">{supplier.name}</h3>
                <BadgeCheck className="size-4 shrink-0 text-[#d84a15]" />
              </div>
              <p className="mt-1 text-sm font-medium text-slate-500">
                {t("supplierProductCount", { count: supplier.productCount })}
              </p>
            </div>
          </div>

          <div className="mt-5">
            <Link
              className={cn(
                "inline-flex items-center gap-2 rounded-full bg-[#fff2ea] px-4 py-2 text-sm font-bold text-[#d84a15] transition hover:bg-[#ffe5d7]",
                locale === "ar" ? "flex-row-reverse" : "",
              )}
              href={{
                pathname: getLocalizedPath(locale, basePath),
                query: { supplierId: supplier.id, page: 1 },
              }}
            >
              {t("viewSupplierProducts")}
              {locale === "ar" ? <ChevronLeft className="size-4" /> : <ChevronRight className="size-4" />}
            </Link>
          </div>
        </article>
      ))}
    </div>
  );
}

function EmptyState({ message }: { message: string }) {
  return (
    <div className="rounded-[1.5rem] border border-dashed border-[#f1d3c4] bg-white/80 px-5 py-8 text-sm font-semibold text-slate-500">
      {message}
    </div>
  );
}

function SectionSkeleton() {
  return (
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
      {Array.from({ length: 3 }).map((_, index) => (
        <div
          key={index}
          className="h-40 animate-pulse rounded-[1.75rem] border border-[#f1dfd4] bg-white/80"
        />
      ))}
    </div>
  );
}
