"use client";

import Image from "next/image";
import Link from "next/link";
import { ArrowUpRight, Plus, Store } from "lucide-react";
import { useTranslations } from "next-intl";
import { useState, type MouseEvent } from "react";

import { type MarketplaceProduct } from "@/components/marketplace/ProductCard";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { getCartErrorLabel } from "./EstablishmentAddToCartButton";
import { useAddCartItemMutation } from "@/src/redux/api/cartApi";

type EstablishmentProductCardProps = {
  product: MarketplaceProduct;
  locale: Locale;
  className?: string;
  compact?: boolean;
  detailBasePath?: string;
};

export function EstablishmentProductCard({
  product,
  locale,
  className,
  compact = false,
  detailBasePath = "/establishment/marketplace",
}: EstablishmentProductCardProps) {
  const t = useTranslations("ProductCard");
  const [isAdded, setIsAdded] = useState(false);
  const [error, setError] = useState(false);
  const [addCartItem, { isLoading: isAdding }] = useAddCartItemMutation();
  const addToCartLabel = getAddToCartLabel(locale, isAdded);

  const handleAddToCart = async (event: MouseEvent<HTMLButtonElement>) => {
    event.preventDefault();
    event.stopPropagation();

    if (isAdding || isAdded) {
      return;
    }

    setError(false);
    try {
      await addCartItem({ productId: product.id, quantity: 1 }).unwrap();
      setIsAdded(true);
    } catch {
      setError(true);
    }
  };

  return (
    <div
      className={cn(
        "group flex h-full flex-col overflow-hidden rounded-[1.75rem] border border-[#f1dfd4] bg-white shadow-[0_18px_60px_rgba(88,48,22,0.08)] transition hover:-translate-y-1 hover:border-[#ffb38f] hover:shadow-[0_24px_70px_rgba(255,91,22,0.12)]",
        className,
      )}
    >
      <Link
        href={getLocalizedPath(locale, `${detailBasePath}/products/${product.id}`)}
        className="flex flex-1 flex-col"
      >
        <div className={cn("relative bg-[#faf5f0]", compact ? "aspect-[4/3]" : "aspect-[4/3]")}>
          {product.imageUrl ? (
            <Image
              fill
              alt={product.title}
              className="object-cover transition duration-500 group-hover:scale-105"
              src={product.imageUrl}
            />
          ) : (
            <div className="flex h-full w-full items-center justify-center bg-[linear-gradient(135deg,_#fff1e6,_#f7efe7)]">
              <div className="flex items-center gap-2 rounded-full bg-white px-4 py-2 text-xs font-black uppercase tracking-[0.2em] text-slate-500 shadow-sm">
                <Store className="size-4" />
                <span>{t("noImage")}</span>
              </div>
            </div>
          )}
        </div>

        <div className={cn("flex flex-1 flex-col", compact ? "p-4" : "p-5")}>
          <p className="text-xs font-black uppercase tracking-[0.24em] text-[#c85e2f]">
            {product.organizationName}
          </p>
          <h3
            className={cn(
              "mt-2 font-black tracking-tight text-slate-950",
              compact ? "text-lg" : "text-xl",
            )}
          >
            {product.title}
          </h3>
          {product.description ? (
            <p
              className={cn(
                "mt-2 text-sm leading-6 text-slate-600",
                compact ? "text-[13px]" : "text-sm",
              )}
            >
              {product.description}
            </p>
          ) : null}

          <div className="mt-auto pt-4">
            <div className="flex items-end justify-between gap-3">
              <div>
                <p className="text-xs font-bold uppercase tracking-[0.22em] text-slate-400">
                  {t("price")}
                </p>
                <div className="mt-1 text-2xl font-black tracking-tight text-[#d84a15]">
                  {formatPrice(product.basePrice, product.currency, locale)}
                </div>
              </div>
              <div className="flex items-center gap-2 text-xs font-bold text-slate-500">
                <span>{t("perUnit", { unit: product.unit })}</span>
                <ArrowUpRight className="size-4 transition group-hover:-translate-y-0.5 group-hover:translate-x-0.5" />
              </div>
            </div>
          </div>
        </div>
      </Link>

      <div className="border-t border-[#f1dfd4] px-5 py-4">
        <button
          className={cn(
            "flex w-full items-center justify-center gap-2 rounded-lg px-4 py-2.5 text-sm font-bold transition-all",
            isAdded
              ? "bg-green-100 text-green-700"
              : isAdding
                ? "bg-[#fff0e6] text-[#ff6b35]"
                : "bg-[#ff6b35] text-white hover:bg-[#ff5722] active:scale-95",
          )}
          disabled={isAdding || isAdded}
          onClick={handleAddToCart}
          type="button"
        >
          <Plus className="size-4" />
          <span aria-live="polite">{error ? getCartErrorLabel(locale) : addToCartLabel}</span>
        </button>
      </div>
    </div>
  );
}

function formatPrice(value: string, currency: string, locale: Locale) {
  const numeric = Number.parseFloat(value);

  return new Intl.NumberFormat(locale === "ar" ? "ar-MA" : locale === "fr" ? "fr-MA" : "en-MA", {
    style: "currency",
    currency,
    maximumFractionDigits: 2,
  }).format(Number.isFinite(numeric) ? numeric : 0);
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
