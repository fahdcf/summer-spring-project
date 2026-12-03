"use client";

import { LoaderCircle, Power, Trash2 } from "lucide-react";
import { useState } from "react";

import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { type CategoryLocale } from "@/src/redux/api/categoryApi";
import {
  useActivateProductMutation,
  useDeactivateProductMutation,
  useDeleteProductMutation,
} from "@/src/redux/api/productApi";

type ActionKind = "activate" | "deactivate" | "delete";

type ProductActionsProps = {
  productId: string;
  active: boolean;
  locale: CategoryLocale;
  compact?: boolean;
};

const copy = {
  fr: {
    activate: "Activer",
    deactivate: "Désactiver",
    delete: "Supprimer",
    title: "Confirmer l’action",
    cancel: "Annuler",
    confirm: "Confirmer",
    activateQuestion: "Voulez-vous activer ce produit ?",
    deactivateQuestion: "Voulez-vous désactiver ce produit ? Il restera dans le catalogue, mais sera inactif.",
    deleteQuestion: "Voulez-vous supprimer ce produit ? Il sera retiré du catalogue, mais ses données resteront conservées.",
    success: "Action effectuée.",
    error: "Impossible d’effectuer cette action.",
  },
  en: {
    activate: "Activate",
    deactivate: "Deactivate",
    delete: "Delete",
    title: "Confirm action",
    cancel: "Cancel",
    confirm: "Confirm",
    activateQuestion: "Do you want to activate this product?",
    deactivateQuestion: "Do you want to deactivate this product? It will remain in the catalogue but become inactive.",
    deleteQuestion: "Do you want to delete this product? It will be removed from the catalogue while its data is retained.",
    success: "Action completed.",
    error: "This action could not be completed.",
  },
  ar: {
    activate: "تفعيل",
    deactivate: "إلغاء التفعيل",
    delete: "حذف",
    title: "تأكيد الإجراء",
    cancel: "إلغاء",
    confirm: "تأكيد",
    activateQuestion: "هل تريد تفعيل هذا المنتج؟",
    deactivateQuestion: "هل تريد إلغاء تفعيل هذا المنتج؟ سيبقى في الكتالوج لكنه سيكون غير نشط.",
    deleteQuestion: "هل تريد حذف هذا المنتج؟ سيُزال من الكتالوج مع الاحتفاظ ببياناته.",
    success: "تم تنفيذ الإجراء.",
    error: "تعذر تنفيذ هذا الإجراء.",
  },
} as const;

export function ProductActions({ productId, active, locale, compact = false }: ProductActionsProps) {
  const text = copy[locale];
  const [pendingAction, setPendingAction] = useState<ActionKind | null>(null);
  const [feedback, setFeedback] = useState<{ tone: "success" | "error"; message: string } | null>(null);
  const [activateProduct, activateState] = useActivateProductMutation();
  const [deactivateProduct, deactivateState] = useDeactivateProductMutation();
  const [deleteProduct, deleteState] = useDeleteProductMutation();
  const isWorking = activateState.isLoading || deactivateState.isLoading || deleteState.isLoading;

  async function confirmAction() {
    if (!pendingAction) return;

    try {
      if (pendingAction === "activate") await activateProduct(productId).unwrap();
      if (pendingAction === "deactivate") await deactivateProduct(productId).unwrap();
      if (pendingAction === "delete") await deleteProduct(productId).unwrap();
      setFeedback({ tone: "success", message: text.success });
      setPendingAction(null);
    } catch {
      setFeedback({ tone: "error", message: text.error });
    }
  }

  const question = pendingAction ? text[`${pendingAction}Question`] : "";

  return (
    <div className="space-y-2" dir={locale === "ar" ? "rtl" : "ltr"}>
      <div className="flex flex-wrap gap-2">
        {active ? (
          <Button aria-label={text.deactivate} className={cn("border-[#e5dcd6] bg-white text-[#514b47] hover:bg-[#fff3ed] hover:text-[#e95019]", compact && "size-8 p-0")} disabled={isWorking} onClick={() => setPendingAction("deactivate")} size={compact ? "icon" : "sm"} title={text.deactivate} type="button" variant="outline">
            <Power className="size-3.5" />
            {compact ? null : text.deactivate}
          </Button>
        ) : (
          <Button aria-label={text.activate} className={cn("border-[#e5dcd6] bg-white text-[#514b47] hover:bg-[#fff3ed] hover:text-[#e95019]", compact && "size-8 p-0")} disabled={isWorking} onClick={() => setPendingAction("activate")} size={compact ? "icon" : "sm"} title={text.activate} type="button" variant="outline">
            <Power className="size-3.5" />
            {compact ? null : text.activate}
          </Button>
        )}
        <Button aria-label={text.delete} className={compact ? "size-8 p-0" : undefined} disabled={isWorking} onClick={() => setPendingAction("delete")} size={compact ? "icon" : "sm"} title={text.delete} type="button" variant="destructive">
          <Trash2 className="size-3.5" />
          {compact ? null : text.delete}
        </Button>
      </div>

      {feedback ? <p aria-live="polite" className={feedback.tone === "success" ? "text-xs text-emerald-700" : "text-xs text-red-600"}>{feedback.message}</p> : null}

      {pendingAction ? (
        <div className="fixed inset-0 z-50 grid place-items-center bg-[#28180f]/45 px-4 backdrop-blur-sm" role="dialog" aria-modal="true" aria-labelledby={`product-action-${productId}`}>
          <div className="w-full max-w-md rounded-[20px] border border-[#eee4dd] bg-white p-6 shadow-2xl">
            <h3 className="text-lg font-extrabold text-[#292522]" id={`product-action-${productId}`}>{text.title}</h3>
            <p className="mt-2 text-sm text-[#68615d]">{question}</p>
            <div className="mt-6 flex justify-end gap-3">
              <Button className="border-[#e5dcd6] bg-white text-[#514b47] hover:bg-[#fff3ed] hover:text-[#e95019]" disabled={isWorking} onClick={() => setPendingAction(null)} type="button" variant="outline">{text.cancel}</Button>
              <Button disabled={isWorking} onClick={confirmAction} type="button" variant={pendingAction === "delete" ? "destructive" : "default"}>
                {isWorking ? <LoaderCircle className="size-4 animate-spin" /> : null}
                {text.confirm}
              </Button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}
