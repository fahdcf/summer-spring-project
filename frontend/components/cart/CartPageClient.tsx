"use client";

import Link from "next/link";
import { LoaderCircle, RefreshCw, ShoppingCart } from "lucide-react";
import { useState } from "react";

import { CartSummary } from "@/components/cart/CartSummary";
import { CartSupplierGroup } from "@/components/cart/CartSupplierGroup";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import {
  useGetCartQuery,
  useRemoveCartItemMutation,
  useUpdateCartItemMutation,
} from "@/src/redux/api/cartApi";

export function CartPageClient({ locale }: { locale: Locale }) {
  const t = copy(locale);
  const { data: cart, isLoading, isError, refetch } = useGetCartQuery();
  const [updateItem] = useUpdateCartItemMutation();
  const [removeItem] = useRemoveCartItemMutation();
  const [pendingItemId, setPendingItemId] = useState<string | null>(null);
  const [mutationError, setMutationError] = useState(false);

  const mutate = async (itemId: string, action: () => Promise<unknown>) => {
    setPendingItemId(itemId);
    setMutationError(false);
    try {
      await action();
    } catch {
      setMutationError(true);
    } finally {
      setPendingItemId(null);
    }
  };

  if (isLoading) {
    return <div className="grid min-h-[45vh] place-items-center"><LoaderCircle className="size-7 animate-spin text-[#ff5b16]" /></div>;
  }

  if (isError) {
    return (
      <div className="mx-auto max-w-xl rounded-lg border border-red-100 bg-white p-8 text-center shadow-sm">
        <p className="font-bold text-red-700">{t.loadError}</p>
        <button className="mx-auto mt-5 inline-flex items-center gap-2 rounded-lg border px-4 py-2 text-sm font-bold" onClick={() => refetch()} type="button">
          <RefreshCw className="size-4" /> {t.retry}
        </button>
      </div>
    );
  }

  if (!cart || cart.suppliers.length === 0) {
    return (
      <div className="mx-auto grid min-h-[52vh] max-w-2xl place-items-center text-center">
        <div>
          <span className="mx-auto grid size-16 place-items-center rounded-lg bg-[#ffe7da] text-[#d84a15]">
            <ShoppingCart className="size-7" />
          </span>
          <h1 className="mt-5 text-3xl font-black text-slate-950">{t.emptyTitle}</h1>
          <p className="mx-auto mt-3 max-w-lg leading-7 text-slate-600">{t.emptyDescription}</p>
          <Link className="mt-6 inline-flex h-11 items-center rounded-lg bg-[#ff5b16] px-5 text-sm font-extrabold text-white" href={getLocalizedPath(locale, "/establishment/marketplace")}>
            {t.browseMarketplace}
          </Link>
        </div>
      </div>
    );
  }

  const isMixedCurrency = new Set(cart.suppliers.flatMap((supplier) => supplier.lines.map((line) => line.currency))).size > 1;
  return (
    <div className="mx-auto w-full max-w-7xl py-6">
      <div className="mb-7">
        <p className="text-xs font-black uppercase text-[#d84a15]">B2B VISTA</p>
        <h1 className="mt-2 text-3xl font-black text-slate-950 sm:text-4xl">{t.title}</h1>
        <p className="mt-2 max-w-2xl text-slate-600">{t.description}</p>
      </div>
      {mutationError ? (
        <div className="mb-5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm font-semibold text-red-700">
          {t.mutationError}
        </div>
      ) : null}
      <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_340px] lg:items-start">
        <div className="space-y-5">
          {cart.suppliers.map((group) => (
            <CartSupplierGroup
              key={group.supplierOrgId}
              group={group}
              locale={locale}
              onQuantityChange={(itemId, quantity) => mutate(itemId, () => updateItem({ itemId, quantity }).unwrap())}
              onRemove={(itemId) => mutate(itemId, () => removeItem(itemId).unwrap())}
              pendingItemId={pendingItemId}
            />
          ))}
        </div>
        <CartSummary currency={cart.currency} locale={locale} totalAmount={cart.totalAmount} totalItems={cart.totalItems} mixedCurrencies={isMixedCurrency} />
      </div>
    </div>
  );
}

function copy(locale: Locale) {
  if (locale === "fr") return {
    title: "Votre panier", description: "Vérifiez votre achat multi-fournisseur avant le checkout.", emptyTitle: "Votre panier est vide", emptyDescription: "Parcourez la marketplace et ajoutez des produits d'un ou plusieurs fournisseurs.", browseMarketplace: "Parcourir la marketplace", loadError: "Impossible de charger votre panier.", retry: "Réessayer", mutationError: "Le panier n'a pas pu être mis à jour. Réessayez.",
  };
  if (locale === "ar") return {
    title: "سلتك", description: "راجع شراءك من الموردين قبل الدفع.", emptyTitle: "سلتك فارغة", emptyDescription: "تصفح السوق وأضف منتجات من مورد واحد أو أكثر.", browseMarketplace: "تصفح السوق", loadError: "تعذر تحميل السلة.", retry: "إعادة المحاولة", mutationError: "تعذر تحديث السلة. حاول مرة أخرى.",
  };
  return {
    title: "Your cart", description: "Review your multi-supplier purchase before checkout.", emptyTitle: "Your cart is empty", emptyDescription: "Browse the marketplace and add products from one or more suppliers.", browseMarketplace: "Browse marketplace", loadError: "Unable to load your cart.", retry: "Retry", mutationError: "The cart could not be updated. Please try again.",
  };
}
