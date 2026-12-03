"use client";

import { Package, RefreshCcw } from "lucide-react";

import { Button } from "@/components/ui/button";
import { type CategoryLocale } from "@/src/redux/api/categoryApi";
import { type Locale } from "@/lib/locales";
import { useGetProductQuery } from "@/src/redux/api/productApi";

import { ProductForm } from "./ProductForm";

export function ProductEditPage({ locale, productId }: { locale: Locale; productId: string }) {
  const query = useGetProductQuery(productId);

  if (query.isLoading) return <State description="Fetching product details." title="Loading product" />;
  if (query.isError || !query.data) return <State action={<Button onClick={() => query.refetch()} type="button" variant="outline"><RefreshCcw className="size-4" />Retry</Button>} description={readError(query.error)} title="Unable to load product" />;

  return <ProductForm locale={locale as CategoryLocale} mode="edit" product={query.data} />;
}

function State({ title, description, action }: { title: string; description: string; action?: React.ReactNode }) {
  return <div className="grid min-h-72 place-items-center rounded-2xl border border-dashed border-white/15 bg-white/[0.03] px-6 text-center"><div className="space-y-4"><Package className="mx-auto size-8 text-cyan-300" /><div><h1 className="text-xl font-semibold text-white">{title}</h1><p className="mt-2 text-sm text-slate-400">{description}</p></div>{action}</div></div>;
}

function readError(error: unknown) {
  if (!error || typeof error !== "object") return "The product could not be loaded.";
  const response = error as { data?: { message?: string }; error?: string };
  return response.data?.message ?? response.error ?? "The product could not be loaded.";
}
