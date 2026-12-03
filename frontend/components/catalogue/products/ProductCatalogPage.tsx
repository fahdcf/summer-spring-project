"use client";

import { Plus, RefreshCcw } from "lucide-react";
import Link from "next/link";

import { isLocale, type Locale, portalTranslations } from "@/lib/locales";
import { type CategoryLocale } from "@/src/redux/api/categoryApi";
import { useListProductsQuery } from "@/src/redux/api/productApi";

import { ProductTable } from "./ProductTable";
import { SupplierPage, SupplierPageHero, SupplierPanel, supplierPrimaryButtonClass, supplierSecondaryButtonClass } from "@/components/portal/supplier/SupplierPageLayout";

type ProductCatalogPageProps = {
  locale: Locale;
};

export function ProductCatalogPage({ locale }: ProductCatalogPageProps) {
  const query = useListProductsQuery();
  const translations = portalTranslations[locale];
  const text = copy[locale];
  const activeLocale: CategoryLocale = isLocale(locale) ? locale : "fr";

  return (
    <SupplierPage>
      <SupplierPageHero
        actions={<Link className={supplierPrimaryButtonClass} href={`/${locale}/supplier/catalogue/new`}><Plus className="size-4" />{text.create}</Link>}
        compact
        description={text.description}
        eyebrow={translations.catalog}
        illustrationSrc="/images/supplier-catalogue-hero-transparent.png"
        title={text.title}
      />

      <SupplierPanel
        badge={<span className="rounded-full bg-[#fff0e8] px-3 py-1.5 text-xs font-extrabold text-[#f0521b]">{query.data?.totalElements ?? 0} {text.products}</span>}
        description={text.listDescription}
        title={text.listTitle}
      >
        <div className="mb-5 flex justify-end">
          <button className={supplierSecondaryButtonClass} onClick={() => query.refetch()} type="button"><RefreshCcw className={`size-4 ${query.isFetching ? 'animate-spin' : ''}`} />{text.refresh}</button>
        </div>
        <ProductTable
            errorMessage={getErrorMessage(query.error)}
            isLoading={query.isLoading || query.isFetching}
            locale={activeLocale}
            onRetry={() => query.refetch()}
            products={query.data?.items ?? []}
        />
      </SupplierPanel>
    </SupplierPage>
  );
}

const copy = {
  fr: { title: 'Votre catalogue produits', description: 'Créez vos produits, associez-les aux bonnes catégories et pilotez votre offre depuis un espace clair.', create: 'Créer un produit', refresh: 'Actualiser', listTitle: 'Produits du catalogue', listDescription: 'Gérez les informations, images et statuts de vos produits.', products: 'produits' },
  en: { title: 'Your product catalogue', description: 'Create products, assign the right categories, and manage your offer from one clear workspace.', create: 'Create a product', refresh: 'Refresh', listTitle: 'Catalogue products', listDescription: 'Manage product information, images, and publication status.', products: 'products' },
  ar: { title: 'كتالوج المنتجات', description: 'أنشئ منتجاتك واربطها بالفئات المناسبة وأدر عرضك من مساحة واضحة.', create: 'إنشاء منتج', refresh: 'تحديث', listTitle: 'منتجات الكتالوج', listDescription: 'أدر معلومات المنتجات وصورها وحالة نشرها.', products: 'منتجات' },
} as const;

function getErrorMessage(error: unknown) {
  if (!error || typeof error !== "object") {
    return null;
  }

  const response = error as {
    status?: number;
    data?: { message?: string; code?: string };
    error?: string;
  };

  return (
    response.data?.message ??
    response.data?.code ??
    response.error ??
    null
  );
}
