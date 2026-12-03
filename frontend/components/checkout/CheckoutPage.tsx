"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useRef, useState } from "react";

import { formatMoney } from "@/components/cart/CartLineItem";
import { DeliveryAddressForm } from "@/components/checkout/DeliveryAddressForm";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { useGetCartQuery, useGetEstablishmentOrganizationQuery } from "@/src/redux/api/cartApi";
import { useCheckoutMutation } from "@/src/redux/api/orderApi";
import { useMeQuery } from "@/src/redux/baseApi";

const copy = {
  en: {
    title: "Review your order", cart: "Back to cart", loading: "Loading your checkout…",
    loadError: "Checkout could not load.", retry: "Retry", empty: "Your cart is empty.",
    orders: "View your orders", address: "Delivery address", edit: "Edit address", close: "Close",
    needAddress: "A delivery address is required.", askManager: "Ask an owner or manager to add your delivery address.",
    notes: "Notes for your suppliers (optional)", confirm: "Confirm order", confirming: "Confirming…",
    subtotal: "Total", payment: "Pay each supplier directly. The platform commission is recorded separately.",
    unavailable: "An item is no longer available. Return to the cart and remove it.",
    changed: "Your cart has changed. Review the updated items before confirming.",
    currency: "Items in an order must use the same currency. Review your cart.",
    failed: "The order could not be confirmed. Please try again.",
  },
  fr: {
    title: "Vérifier votre commande", cart: "Retour au panier", loading: "Chargement de votre commande…",
    loadError: "Impossible de charger la commande.", retry: "Réessayer", empty: "Votre panier est vide.",
    orders: "Voir vos commandes", address: "Adresse de livraison", edit: "Modifier l’adresse", close: "Fermer",
    needAddress: "Une adresse de livraison est requise.", askManager: "Demandez à un responsable d’ajouter votre adresse de livraison.",
    notes: "Instructions aux fournisseurs (facultatif)", confirm: "Confirmer la commande", confirming: "Confirmation…",
    subtotal: "Total", payment: "Réglez chaque fournisseur directement. La commission est enregistrée séparément.",
    unavailable: "Un article est indisponible. Revenez au panier pour le retirer.",
    changed: "Votre panier a changé. Vérifiez les articles avant de confirmer.",
    currency: "Les articles doivent utiliser la même devise. Vérifiez votre panier.",
    failed: "Impossible de confirmer la commande. Réessayez.",
  },
  ar: {
    title: "مراجعة طلبك", cart: "العودة إلى السلة", loading: "جاري تحميل الطلب…",
    loadError: "تعذر تحميل الطلب.", retry: "إعادة المحاولة", empty: "سلتك فارغة.",
    orders: "عرض طلباتك", address: "عنوان التوصيل", edit: "تعديل العنوان", close: "إغلاق",
    needAddress: "عنوان التوصيل مطلوب.", askManager: "اطلب من المالك أو المدير إضافة عنوان التوصيل.",
    notes: "ملاحظات للموردين (اختياري)", confirm: "تأكيد الطلب", confirming: "جاري التأكيد…",
    subtotal: "المجموع", payment: "ادفع لكل مورد مباشرة. تُسجل عمولة المنصة بصورة منفصلة.",
    unavailable: "أحد المنتجات غير متاح. عُد إلى السلة لإزالته.",
    changed: "تغيرت سلتك. راجع المنتجات قبل تأكيد الطلب.",
    currency: "يجب أن تكون عملة المنتجات موحدة. راجع سلتك.",
    failed: "تعذر تأكيد الطلب. أعد المحاولة.",
  },
} satisfies Record<Locale, Record<string, string>>;

function getCheckoutKey(cartId: string, version: string | null) {
  const storageKey = `b2b-vista:checkout:${cartId}`;
  const prefix = `${version ?? ""}|`;
  const generated = window.crypto.randomUUID();
  try {
    const existing = window.sessionStorage.getItem(storageKey);
    if (existing?.startsWith(prefix)) return existing.slice(prefix.length);
    window.sessionStorage.setItem(storageKey, prefix + generated);
  } catch {
    // The in-memory attempt still supports retries when session storage is unavailable.
  }
  return generated;
}

export function CheckoutPage({ locale }: { locale: Locale }) {
  const text = copy[locale];
  const router = useRouter();
  const cart = useGetCartQuery();
  const organization = useGetEstablishmentOrganizationQuery();
  const me = useMeQuery();
  const [checkout, { isLoading: submitting }] = useCheckoutMutation();
  const [editing, setEditing] = useState(false);
  const [notes, setNotes] = useState("");
  const [errorMessage, setErrorMessage] = useState("");
  const inFlight = useRef(false);
  const attempt = useRef<{ cartVersion: string | null; key: string } | null>(null);
  const address = organization.data?.address?.trim();
  const mixedCurrencies = new Set(cart.data?.suppliers.flatMap((supplier) => supplier.lines.map((line) => line.currency))).size > 1;
  const canEdit = me.data?.role === "OWNER" || me.data?.role === "MANAGER";
  const cartPath = getLocalizedPath(locale, "/establishment/cart");
  const ordersPath = getLocalizedPath(locale, "/establishment/orders");

  async function confirmOrder() {
    if (inFlight.current || !cart.data?.id || !address || editing || mixedCurrencies) return;
    inFlight.current = true;
    setErrorMessage("");
    const cartVersion = cart.data.updatedAt;
    if (!attempt.current || attempt.current.cartVersion !== cartVersion) {
      attempt.current = { cartVersion, key: getCheckoutKey(cart.data.id, cartVersion) };
    }
    try {
      await checkout({ key: attempt.current.key, cartUpdatedAt: cartVersion, notes }).unwrap();
      router.replace(ordersPath);
    } catch (error) {
      const code = (error as { data?: { code?: string } }).data?.code;
      if (code === "ADDRESS_REQUIRED") {
        setErrorMessage(text.needAddress);
        void organization.refetch();
      } else if (code === "CART_CHANGED" || code === "CART_EMPTY") {
        setErrorMessage(text.changed);
        void cart.refetch();
      } else if (code === "PRODUCT_UNAVAILABLE") {
        setErrorMessage(text.unavailable);
      } else if (code === "CURRENCY_MISMATCH") {
        setErrorMessage(text.currency);
      } else {
        setErrorMessage(text.failed);
      }
    } finally {
      inFlight.current = false;
    }
  }

  if (cart.isLoading || organization.isLoading || me.isLoading) return <p role="status">{text.loading}</p>;
  if (cart.isError || organization.isError || me.isError) {
    return <div role="alert"><p>{text.loadError}</p><button type="button" onClick={() => {
      void cart.refetch(); void organization.refetch(); void me.refetch();
    }} className="mt-2 underline">{text.retry}</button></div>;
  }

  return (
    <section className="mx-auto max-w-5xl space-y-5 py-6 text-slate-900">
      <Link href={cartPath} className="text-sm font-semibold text-[#ae3b15] hover:underline">{text.cart}</Link>
      <h1 className="text-3xl font-black">{text.title}</h1>
      {errorMessage && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 p-4 text-red-800">{errorMessage}</p>}
      {!cart.data?.suppliers.length ? (
        <div className="rounded-xl border bg-white p-5">
          <p>{text.empty}</p>
          <Link href={ordersPath} className="mt-3 inline-block font-bold text-[#ae3b15] underline">{text.orders}</Link>
        </div>
      ) : (
        <div className="grid gap-5 lg:grid-cols-[1fr_1fr]">
          <div className="space-y-4 rounded-xl border border-[#eaded5] bg-white p-5">
            <h2 className="text-lg font-bold">{text.address}</h2>
            {address && !editing && <p className="whitespace-pre-line">{address}</p>}
            {!address && !canEdit && <p>{text.askManager}</p>}
            {address && canEdit && <button className="text-sm font-semibold text-[#ae3b15] underline"
              type="button" onClick={() => setEditing(!editing)}>{editing ? text.close : text.edit}</button>}
            {canEdit && (editing || !address) && (
              <DeliveryAddressForm locale={locale} onSaved={() => { void organization.refetch(); setEditing(false); }} />
            )}
            <label className="block text-sm font-semibold" htmlFor="order-notes">{text.notes}</label>
            <textarea className="w-full rounded-lg border p-3" id="order-notes" maxLength={1000}
              value={notes} disabled={submitting} onChange={(event) => setNotes(event.target.value)} />
          </div>
          <div className="space-y-4 rounded-xl border border-[#eaded5] bg-white p-5">
            {cart.data.suppliers.map((supplier) => (
              <section key={supplier.supplierOrgId} className="space-y-2 border-b pb-3">
                <h2 className="font-bold">{supplier.supplierName}</h2>
                <ul className="space-y-2 text-sm">
                  {supplier.lines.map((line) => <li key={line.id} className="flex justify-between gap-2">
                    <span>{line.title} × {line.quantity} · {formatMoney(line.unitPrice, line.currency, locale)}</span>
                    <span className="shrink-0">{formatMoney(line.lineTotal, line.currency, locale)}</span>
                  </li>)}
                </ul>
                {supplier.lines.every((line) => line.currency === supplier.currency) &&
                  <p className="text-end font-semibold">{formatMoney(supplier.subtotal, supplier.currency, locale)}</p>}
              </section>
            ))}
            {mixedCurrencies ? <p role="alert" className="text-red-800">{text.currency}</p> : <div className="flex justify-between gap-4 font-black">
              <span>{text.subtotal}</span><span>{formatMoney(cart.data.totalAmount, cart.data.currency, locale)}</span>
            </div>}
            <p className="text-sm text-slate-600">{text.payment}</p>
            <button type="button" onClick={confirmOrder} disabled={!address || editing || submitting || mixedCurrencies}
              className="w-full rounded-lg bg-[#d84a15] px-4 py-3 font-bold text-white disabled:opacity-50">
              {submitting ? text.confirming : text.confirm}
            </button>
          </div>
        </div>
      )}
    </section>
  );
}
