"use client";

import Link from "next/link";
import { useState } from "react";

import { formatMoney } from "@/components/cart/CartLineItem";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { useMeQuery } from "@/src/redux/baseApi";
import {
  type OrderPortal, type OrderStatus, useCancelOrderMutation, useFulfillOrderMutation,
  useGetOrderQuery, useGetOrdersQuery,
} from "@/src/redux/api/orderApi";

const copy = {
  en: {
    buyer: "Your orders", supplier: "Incoming orders", empty: "No orders yet.",
    load: "Loading orders…", error: "Could not load the order information.", retry: "Retry",
    previous: "Previous", next: "Next", back: "Back to orders", address: "Delivery address",
    notes: "Order notes", history: "Status history", products: "Products", total: "Order subtotal",
    commission: "Platform commission", cancel: "Cancel order", reject: "Decline order",
    accept: "Confirm order", prepare: "Start preparing", ship: "Mark as shipped", deliver: "Mark as delivered",
    confirmCancel: "Cancel this order?", updateFailed: "Could not update the order. Reload its current status and try again.",
    PENDING: "Pending", CONFIRMED: "Confirmed", IN_PREPARATION: "In preparation", SHIPPED: "Shipped",
    DELIVERED: "Delivered", COMPLETED: "Completed", CANCELLED: "Cancelled",
  },
  fr: {
    buyer: "Vos commandes", supplier: "Commandes reçues", empty: "Aucune commande pour le moment.",
    load: "Chargement des commandes…", error: "Impossible de charger les commandes.", retry: "Réessayer",
    previous: "Précédent", next: "Suivant", back: "Retour aux commandes", address: "Adresse de livraison",
    notes: "Instructions", history: "Historique des statuts", products: "Produits", total: "Sous-total",
    commission: "Commission de la plateforme", cancel: "Annuler la commande", reject: "Refuser la commande",
    accept: "Confirmer la commande", prepare: "Commencer la préparation", ship: "Marquer comme expédiée", deliver: "Marquer comme livrée",
    confirmCancel: "Annuler cette commande ?", updateFailed: "Impossible de modifier la commande. Rechargez son statut puis réessayez.",
    PENDING: "En attente", CONFIRMED: "Confirmée", IN_PREPARATION: "En préparation", SHIPPED: "Expédiée",
    DELIVERED: "Livrée", COMPLETED: "Terminée", CANCELLED: "Annulée",
  },
  ar: {
    buyer: "طلباتك", supplier: "الطلبات الواردة", empty: "لا توجد طلبات بعد.",
    load: "جاري تحميل الطلبات…", error: "تعذر تحميل معلومات الطلب.", retry: "إعادة المحاولة",
    previous: "السابق", next: "التالي", back: "العودة إلى الطلبات", address: "عنوان التوصيل",
    notes: "ملاحظات الطلب", history: "سجل الحالات", products: "المنتجات", total: "المجموع الفرعي",
    commission: "عمولة المنصة", cancel: "إلغاء الطلب", reject: "رفض الطلب",
    accept: "تأكيد الطلب", prepare: "بدء التحضير", ship: "تسجيل الشحن", deliver: "تسجيل التسليم",
    confirmCancel: "هل تريد إلغاء الطلب؟", updateFailed: "تعذر تحديث الطلب. حدّث حالته وأعد المحاولة.",
    PENDING: "قيد الانتظار", CONFIRMED: "مؤكد", IN_PREPARATION: "قيد التحضير", SHIPPED: "تم الشحن",
    DELIVERED: "تم التسليم", COMPLETED: "مكتمل", CANCELLED: "ملغى",
  },
} satisfies Record<Locale, Record<string, string>>;

const panel = "rounded-xl border border-[#eaded5] bg-white p-5";
const button = "rounded-lg border border-[#eaded5] px-4 py-2 font-semibold text-[#a43b15] disabled:opacity-50";

function date(value: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));
}

function Status({ status, locale }: { status: OrderStatus; locale: Locale }) {
  const color = status === "CANCELLED" ? "bg-red-50 text-red-800"
    : status === "DELIVERED" || status === "COMPLETED" ? "bg-green-50 text-green-800"
    : status === "PENDING" ? "bg-amber-50 text-amber-900" : "bg-blue-50 text-blue-800";
  return <span className={`w-fit rounded-full px-3 py-1 text-sm font-semibold ${color}`}>{copy[locale][status] ?? status}</span>;
}

export function OrderList({ portal, locale }: { portal: OrderPortal; locale: Locale }) {
  const text = copy[locale];
  const [page, setPage] = useState(0);
  const orders = useGetOrdersQuery({ portal, page });
  const basePath = getLocalizedPath(locale, `/${portal}/orders`);

  return (
    <section className="mx-auto max-w-5xl space-y-4 py-6 text-slate-900">
      <h1 className="text-3xl font-black">{portal === "supplier" ? text.supplier : text.buyer}</h1>
      {orders.isFetching && <p role="status">{text.load}</p>}
      {orders.isError && <div role="alert" className={panel}>{text.error} <button type="button" className={button}
        onClick={() => orders.refetch()}>{text.retry}</button></div>}
      {orders.currentData?.content.length === 0 && <p className={panel}>{text.empty}</p>}
      <ul className="space-y-3">
        {orders.currentData?.content.map((order) => (
          <li key={order.id} className={panel}>
            <Link href={`${basePath}/${order.id}`} className="flex flex-wrap items-center justify-between gap-3 hover:text-[#a43b15]">
              <div className="min-w-0 space-y-1">
                <p className="break-all font-bold" dir="ltr">{order.number}</p>
                <p>{order.partnerName}</p>
                <p className="text-sm text-slate-600">{date(order.createdAt, locale)}</p>
              </div>
              <Status status={order.status} locale={locale} />
              {order.subtotal !== null && <span className="font-bold">{formatMoney(String(order.subtotal), order.currency, locale)}</span>}
            </Link>
          </li>
        ))}
      </ul>
      {(page > 0 || (orders.currentData?.totalPages ?? 0) > 1) && (
        <div className="flex gap-2">
          <button type="button" className={button} disabled={page === 0 || orders.isFetching} onClick={() => setPage(page - 1)}>{text.previous}</button>
          <button type="button" className={button} disabled={orders.isFetching || page + 1 >= (orders.currentData?.totalPages ?? 0)}
            onClick={() => setPage(page + 1)}>{text.next}</button>
        </div>
      )}
    </section>
  );
}

export function OrderDetails({ portal, locale, id }: { portal: OrderPortal; locale: Locale; id: string }) {
  const text = copy[locale];
  const query = useGetOrderQuery({ portal, id });
  const me = useMeQuery();
  const [cancel, cancelState] = useCancelOrderMutation();
  const [fulfill, fulfillState] = useFulfillOrderMutation();
  const [failed, setFailed] = useState(false);
  const canUpdate = me.data?.role === "OWNER" || me.data?.role === "MANAGER";
  const updating = cancelState.isLoading || fulfillState.isLoading;

  async function update(status: OrderStatus) {
    if (status === "CANCELLED" && !window.confirm(text.confirmCancel)) return;
    setFailed(false);
    try {
      if (portal === "establishment") await cancel(id).unwrap();
      else await fulfill({ id, status }).unwrap();
    } catch {
      setFailed(true);
      void query.refetch();
    }
  }

  const back = getLocalizedPath(locale, `/${portal}/orders`);
  if (query.isLoading) return <p role="status">{text.load}</p>;
  if (query.isError || !query.data) {
    return <section className={panel}>
      <Link href={back} className="font-semibold underline">{text.back}</Link>
      <p role="alert" className="my-3">{text.error}</p>
      <button type="button" className={button} onClick={() => query.refetch()}>{text.retry}</button>
    </section>;
  }

  const { order, deliveryAddress, notes, lines, events, commissionAmount } = query.data;
  const nextActions: { status: OrderStatus; label: string }[] = [];
  if (canUpdate && order.status === "PENDING") {
    if (portal === "supplier") nextActions.push({ status: "CONFIRMED", label: text.accept });
    nextActions.push({ status: "CANCELLED", label: portal === "supplier" ? text.reject : text.cancel });
  }
  if (canUpdate && portal === "supplier") {
    if (order.status === "CONFIRMED") nextActions.push({ status: "IN_PREPARATION", label: text.prepare });
    if (order.status === "IN_PREPARATION") nextActions.push({ status: "SHIPPED", label: text.ship });
    if (order.status === "SHIPPED") nextActions.push({ status: "DELIVERED", label: text.deliver });
  }

  return (
    <section className="mx-auto max-w-5xl space-y-4 py-6 text-slate-900">
      <Link href={back} className="text-sm font-semibold text-[#a43b15] underline">{text.back}</Link>
      <div className={panel}>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h1 className="break-all text-xl font-black" dir="ltr">{order.number}</h1>
          <Status status={order.status} locale={locale} />
        </div>
        <p className="mt-2">{order.partnerName} · {date(order.createdAt, locale)}</p>
        {nextActions.length > 0 && <div className="mt-4 flex flex-wrap gap-2">
          {nextActions.map((action) => <button type="button" key={action.status} className={button} disabled={updating || query.isFetching}
            onClick={() => update(action.status)}>{action.label}</button>)}
        </div>}
        {failed && <p role="alert" className="mt-3 text-red-800">{text.updateFailed}</p>}
      </div>
      {deliveryAddress && <div className={panel}><h2 className="font-bold">{text.address}</h2><p className="mt-2 whitespace-pre-line">{deliveryAddress}</p></div>}
      {notes && <div className={panel}><h2 className="font-bold">{text.notes}</h2><p className="mt-2 whitespace-pre-line">{notes}</p></div>}
      <div className={panel}>
        <h2 className="font-bold">{text.products}</h2>
        <ul className="my-3 space-y-2">
          {lines.map((line) => <li key={line.id} className="flex justify-between gap-3">
            <span>{line.name} × {line.quantity} · {formatMoney(String(line.unitPrice), order.currency, locale)}</span>
            <span>{formatMoney(String(line.total), order.currency, locale)}</span>
          </li>)}
        </ul>
        {order.subtotal !== null && <p className="font-bold">{text.total} · {formatMoney(String(order.subtotal), order.currency, locale)}</p>}
        {commissionAmount !== null && <p className="text-sm text-slate-600">{text.commission} · {formatMoney(String(commissionAmount), order.currency, locale)}</p>}
      </div>
      {events.length > 0 && <div className={panel}>
        <h2 className="font-bold">{text.history}</h2>
        <ol className="mt-3 space-y-3">
          {events.map((event) => <li key={event.id} className="flex flex-wrap items-center gap-3">
            <Status status={event.status} locale={locale} /><time dateTime={event.createdAt}>{date(event.createdAt, locale)}</time>
          </li>)}
        </ol>
      </div>}
    </section>
  );
}
