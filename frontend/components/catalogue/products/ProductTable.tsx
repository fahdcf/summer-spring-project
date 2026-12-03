"use client";

import { Package, Pencil, RefreshCcw } from "lucide-react";
import Link from "next/link";

import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { getCategoryLabel, type CategoryLocale } from "@/src/redux/api/categoryApi";
import { type ProductResponse } from "@/src/redux/api/productApi";

import { ProductActions } from "./ProductActions";
import { ProductImageUpload } from "./ProductImageUpload";

type ProductTableProps = { products: ProductResponse[]; locale: CategoryLocale; isLoading?: boolean; errorMessage?: string | null; onRetry?: () => void };

export function ProductTable({ products, locale, isLoading = false, errorMessage, onRetry }: ProductTableProps) {
  const text = copy[locale];
  if (isLoading) return <EmptyState title={text.loading} description={text.loadingDescription} icon={<Package className="size-5 animate-pulse" />} />;
  if (errorMessage) return <EmptyState action={onRetry ? <Button className="border-[#e5dcd6] bg-white text-[#514b47] hover:bg-[#fff3ed] hover:text-[#e95019]" onClick={onRetry} size="sm" type="button" variant="outline"><RefreshCcw className="size-3.5" />{text.retry}</Button> : null} description={errorMessage} icon={<Package className="size-5" />} title={text.errorTitle} />;
  if (!products.length) return <EmptyState description={text.emptyDescription} icon={<Package className="size-5" />} title={text.emptyTitle} />;

  return (
    <div className="space-y-3">
      {products.map((product) => (
        <article className="rounded-[18px] border border-[#ebe2dc] bg-white px-4 py-4 shadow-[0_5px_18px_rgba(56,37,26,0.04)] transition hover:border-[#f0c3af] hover:shadow-[0_8px_24px_rgba(56,37,26,0.065)] sm:px-5" key={product.id}>
          <div className="grid gap-4 lg:grid-cols-[auto_minmax(210px,1fr)_auto] lg:items-center">
            <ProductImageUpload compact imageUrl={product.imageUrl} locale={locale} productId={product.id} />

            <div className="min-w-0">
              <div className="flex min-w-0 flex-wrap items-center gap-x-3 gap-y-2">
                <Link className="truncate text-lg font-extrabold text-[#292522] transition hover:text-[#f0521b]" href={`/${locale}/supplier/catalogue/${product.id}/edit`}>{product.translations[locale]?.title || product.name}</Link>
                <span className="text-xs text-[#918984]">{product.sku ? `SKU ${product.sku}` : text.noSku}</span>
              </div>
              <div className="mt-2"><CategoryChips categories={product.categories} emptyLabel={text.noCategories} locale={locale} /></div>
            </div>

            <div className="flex flex-wrap items-center gap-3 border-t border-[#f0e9e4] pt-4 lg:border-s lg:border-t-0 lg:ps-5 lg:pt-0">
              <Meta label={text.price} value={formatPrice(product.basePrice, product.currency, locale)} />
              <span className="hidden h-8 w-px bg-[#ece4de] sm:block" />
              <Meta label={text.unit} value={product.unit} />
              <span className="hidden h-8 w-px bg-[#ece4de] xl:block" />
              <StatusPill status={product.publicationStatus} />
              <Link aria-label={text.edit} className="grid size-8 place-items-center rounded-lg border border-[#e4dad4] bg-white text-[#5b544f] transition hover:border-[#f2b69d] hover:text-[#e95019]" href={`/${locale}/supplier/catalogue/${product.id}/edit`} title={text.edit}><Pencil className="size-3.5" /></Link>
              <ProductActions compact active={product.active} locale={locale} productId={product.id} />
            </div>
          </div>
        </article>
      ))}
    </div>
  );
}

function Meta({ label, value }: { label: string; value: string }) {
  return <div className="min-w-20"><p className="text-[9px] font-extrabold uppercase tracking-[0.14em] text-[#a09791]">{label}</p><p className="mt-1 whitespace-nowrap text-sm font-extrabold text-[#3c3734]">{value}</p></div>;
}

function CategoryChips({ categories, locale, emptyLabel }: { categories: ProductResponse["categories"]; locale: CategoryLocale; emptyLabel: string }) {
  if (!categories.length) return <p className="text-xs text-[#99918c]">{emptyLabel}</p>;
  const visible = categories.slice(0, 3);
  return <div className="flex flex-wrap gap-1.5">{visible.map((category) => <span className="rounded-full border border-[#ffd5c3] bg-[#fff0e8] px-2.5 py-1 text-[11px] font-bold text-[#e95019]" key={category.id}>{getCategoryLabel(category, locale)}</span>)}{categories.length > visible.length ? <span className="rounded-full bg-[#f5f1ef] px-2.5 py-1 text-[11px] font-bold text-[#77706c]">+{categories.length - visible.length}</span> : null}</div>;
}

function StatusPill({ status }: { status: string }) {
  const variant = status === "PUBLISHED" || status === "ACTIVE" ? "border-emerald-200 bg-emerald-50 text-emerald-700" : status === "DRAFT" ? "border-amber-200 bg-amber-50 text-amber-700" : "border-[#e7dfda] bg-[#f8f5f3] text-[#6d6763]";
  return <span className={cn("rounded-full border px-2.5 py-1 text-[11px] font-bold", variant)}>{status}</span>;
}

function EmptyState({ title, description, icon, action }: { title: string; description: string; icon: React.ReactNode; action?: React.ReactNode }) {
  return <div className="grid min-h-64 place-items-center rounded-2xl border border-dashed border-[#eadbd2] bg-[#fffaf6] px-6 py-10 text-center"><div className="space-y-4"><div className="mx-auto flex size-12 items-center justify-center rounded-full bg-[#ffe7da] text-[#f0521b]">{icon}</div><div><h3 className="text-lg font-extrabold text-[#2d2927]">{title}</h3><p className="mt-1 max-w-md text-sm text-[#77706c]">{description}</p></div>{action ? <div className="flex justify-center">{action}</div> : null}</div></div>;
}

function formatPrice(value: string, currency: string, locale: CategoryLocale) {
  const numeric = Number.parseFloat(value);
  if (Number.isNaN(numeric)) return `${value} ${currency}`;
  return new Intl.NumberFormat(locale === "ar" ? "ar-MA" : locale === "fr" ? "fr-MA" : "en-MA", { style: "currency", currency, maximumFractionDigits: 2 }).format(numeric);
}

const copy = {
  fr: { loading: "Chargement des produits", loadingDescription: "Récupération des dernières entrées du catalogue.", retry: "Réessayer", errorTitle: "Impossible de charger les produits", emptyTitle: "Aucun produit", emptyDescription: "Créez votre premier produit pour alimenter le catalogue.", noSku: "Aucun SKU", edit: "Modifier", price: "Prix", unit: "Unité", noCategories: "Aucune catégorie" },
  en: { loading: "Loading products", loadingDescription: "Fetching the latest catalogue entries.", retry: "Retry", errorTitle: "Unable to load products", emptyTitle: "No products yet", emptyDescription: "Create your first product to populate the catalogue.", noSku: "No SKU", edit: "Edit", price: "Price", unit: "Unit", noCategories: "No categories" },
  ar: { loading: "جارٍ تحميل المنتجات", loadingDescription: "جارٍ جلب أحدث عناصر الكتالوج.", retry: "إعادة المحاولة", errorTitle: "تعذر تحميل المنتجات", emptyTitle: "لا توجد منتجات", emptyDescription: "أنشئ منتجك الأول لإضافته إلى الكتالوج.", noSku: "لا يوجد SKU", edit: "تعديل", price: "السعر", unit: "الوحدة", noCategories: "لا توجد فئات" },
} as const;
