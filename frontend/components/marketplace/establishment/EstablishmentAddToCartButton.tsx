"use client";

import { Plus } from "lucide-react";
import { useState } from "react";

import { type Locale } from "@/lib/i18n";
import { useAddCartItemMutation } from "@/src/redux/api/cartApi";

type EstablishmentAddToCartButtonProps = {
  productId: string;
  locale: Locale;
};

export function EstablishmentAddToCartButton({
  productId,
  locale,
}: EstablishmentAddToCartButtonProps) {
  const [isAdded, setIsAdded] = useState(false);
  const [error, setError] = useState(false);
  const [addCartItem, { isLoading: isAdding }] = useAddCartItemMutation();

  const handleAdd = async () => {
    if (isAdding || isAdded) {
      return;
    }

    setError(false);
    try {
      await addCartItem({ productId, quantity: 1 }).unwrap();
      setIsAdded(true);
    } catch {
      setError(true);
    }
  };

  return (
    <button
      className={[
        "inline-flex w-full items-center justify-center gap-2 rounded-2xl px-5 py-3 text-sm font-bold transition-all sm:w-auto",
        isAdded
          ? "bg-green-100 text-green-700"
          : isAdding
            ? "bg-[#fff0e6] text-[#ff6b35]"
            : "bg-[#ff6b35] text-white hover:bg-[#ff5722] active:scale-[0.99]",
      ].join(" ")}
      disabled={isAdding || isAdded}
      onClick={handleAdd}
      type="button"
    >
      <Plus className="size-4" />
      <span aria-live="polite">{error ? getCartErrorLabel(locale) : getAddToCartLabel(locale, isAdded)}</span>
    </button>
  );
}

export function getCartErrorLabel(locale: Locale) {
  if (locale === "fr") return "Ajout impossible. Réessayer.";
  if (locale === "ar") return "تعذرت الإضافة. أعد المحاولة.";
  return "Could not add item. Retry.";
}

function getAddToCartLabel(locale: Locale, isAdded: boolean) {
  if (isAdded) {
    return locale === "fr"
      ? "Ajouté au panier"
      : locale === "ar"
        ? "تمت الإضافة إلى السلة"
        : "Added to cart";
  }

  return locale === "fr"
    ? "Ajouter au panier"
    : locale === "ar"
      ? "إضافة إلى السلة"
      : "Add to cart";
}
