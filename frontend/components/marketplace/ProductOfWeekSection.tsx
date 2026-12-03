"use client";

import { useTranslations } from "next-intl";
import { useGetMarketplaceProductsOfWeekQuery } from "@/src/redux/api/marketplaceApi";
import { ProductCard } from "@/components/marketplace/ProductCard";
import { type Locale } from "@/lib/i18n";

export function ProductOfWeekSection({ locale, basePath = "/marketplace" }: { locale: Locale; basePath?: string }) {
  const t = useTranslations("marketplace");
  const { data, isLoading, isError } = useGetMarketplaceProductsOfWeekQuery(locale);
  const items = data?.items ?? [];

  if (isLoading) {
    return <SectionSkeleton />;
  }

  if (isError) {
    return <EmptyState message={t("weekError")} />;
  }

  if (items.length === 0) {
    return <EmptyState message={t("weekEmpty")} />;
  }

  return (
    <div className="overflow-x-auto pb-2">
      <div className="grid grid-flow-col auto-cols-[minmax(17rem,19rem)] gap-4">
        {items.slice(0, 8).map((product) => (
          <ProductCard
            compact
            className="min-h-full"
            detailBasePath={basePath}
            key={product.id}
            locale={locale}
            product={product}
          />
        ))}
      </div>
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
    <div className="overflow-x-auto pb-2">
      <div className="grid grid-flow-col auto-cols-[minmax(17rem,19rem)] gap-4">
        {Array.from({ length: 4 }).map((_, index) => (
          <div
            key={index}
            className="h-[23rem] animate-pulse rounded-[1.75rem] bg-white/80 shadow-[0_18px_60px_rgba(88,48,22,0.05)]"
          />
        ))}
      </div>
    </div>
  );
}
