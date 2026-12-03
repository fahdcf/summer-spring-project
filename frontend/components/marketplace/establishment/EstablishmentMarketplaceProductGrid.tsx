"use client";

import { useTranslations } from "next-intl";
import { useListMarketplaceProductsQuery } from "@/src/redux/api/marketplaceApi";
import { EstablishmentProductCard } from "@/components/marketplace/establishment/EstablishmentProductCard";
import { MarketplacePagination } from "@/components/marketplace/MarketplacePagination";
import { type Locale } from "@/lib/i18n";

type EstablishmentMarketplaceProductGridProps = {
  locale: Locale;
  initialPage: number;
  supplierId?: string;
};

export function EstablishmentMarketplaceProductGrid({
  locale,
  initialPage,
  supplierId,
}: EstablishmentMarketplaceProductGridProps) {
  const t = useTranslations("ProductGrid");
  const page = Math.max(initialPage, 1);
  const query = useListMarketplaceProductsQuery({
    page: page - 1,
    size: 16,
    locale,
    supplierId,
  });

  const items = query.data?.items ?? [];
  const totalPages = query.data?.totalPages ?? 0;
  const currentPage = query.data?.page ?? page - 1;

  if (query.isLoading) {
    return <GridSkeleton />;
  }

  if (query.isError) {
    return <EmptyState message={t("loadError")} />;
  }

  if (items.length === 0) {
    return <EmptyState message={t("empty")} />;
  }

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {items.slice(0, 16).map((product) => (
          <EstablishmentProductCard key={product.id} locale={locale} product={product} />
        ))}
      </div>

      <MarketplacePagination
        currentPage={currentPage + 1}
        basePath="/establishment/marketplace"
        locale={locale}
        supplierId={supplierId}
        totalPages={totalPages}
      />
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

function GridSkeleton() {
  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {Array.from({ length: 16 }).map((_, index) => (
          <div
            key={index}
            className="h-[24rem] animate-pulse rounded-[1.75rem] border border-[#f1dfd4] bg-white/80"
          />
        ))}
      </div>
      <div className="h-16 animate-pulse rounded-[1.5rem] border border-[#f1dfd4] bg-white/80" />
    </div>
  );
}
