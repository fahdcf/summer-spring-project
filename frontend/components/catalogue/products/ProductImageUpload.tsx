"use client";

import { ImagePlus, LoaderCircle } from "lucide-react";
import Image from "next/image";
import { useEffect, useRef, useState } from "react";

import { Button } from "@/components/ui/button";
import { type CategoryLocale } from "@/src/redux/api/categoryApi";
import { useUploadProductImageMutation } from "@/src/redux/api/productApi";

type ProductImageUploadProps = {
  productId: string;
  locale: CategoryLocale;
  imageUrl: string | null;
  compact?: boolean;
};

type Feedback =
  | { tone: "success"; message: string }
  | { tone: "error"; message: string }
  | null;

const copy = {
  fr: {
    choose: "Ajouter / remplacer",
    uploading: "Envoi...",
    preview: "Aperçu de l’image produit",
    success: "Image enregistrée.",
    error: "Impossible d’envoyer l’image.",
    fileHint: "JPG, PNG ou WebP",
  },
  en: {
    choose: "Add / replace",
    uploading: "Uploading...",
    preview: "Product image preview",
    success: "Image saved.",
    error: "Unable to upload the image.",
    fileHint: "JPG, PNG or WebP",
  },
  ar: {
    choose: "إضافة / استبدال",
    uploading: "جارٍ الرفع...",
    preview: "معاينة صورة المنتج",
    success: "تم حفظ الصورة.",
    error: "تعذر رفع الصورة.",
    fileHint: "JPG أو PNG أو WebP",
  },
} as const;

export function ProductImageUpload({ productId, locale, imageUrl, compact = false }: ProductImageUploadProps) {
  const text = copy[locale];
  const [uploadImage, { isLoading }] = useUploadProductImageMutation();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [localPreviewUrl, setLocalPreviewUrl] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<Feedback>(null);
  const previewUrl = localPreviewUrl ?? imageUrl;

  useEffect(() => {
    return () => {
      if (previewUrl?.startsWith("blob:")) {
        URL.revokeObjectURL(previewUrl);
      }
    };
  }, [previewUrl]);

  async function handleChange(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    event.target.value = "";

    if (!file) {
      return;
    }

    setFeedback(null);
    const localPreview = URL.createObjectURL(file);
    setLocalPreviewUrl(localPreview);

    try {
      const result = await uploadImage({ productId, file }).unwrap();
      setLocalPreviewUrl(result.imageUrl ?? localPreview);
      setFeedback({ tone: "success", message: text.success });
    } catch (error) {
      setFeedback({ tone: "error", message: readError(error, text.error) });
    }
  }

  if (compact) {
    return (
      <div className="shrink-0" dir={locale === "ar" ? "rtl" : "ltr"}>
        <input ref={fileInputRef} accept="image/jpeg,image/png,image/webp" className="sr-only" disabled={isLoading} onChange={handleChange} type="file" />
        <button aria-label={text.choose} className="group relative grid size-[72px] place-items-center overflow-hidden rounded-2xl border border-dashed border-[#e6d9d1] bg-[#fff8f3] text-[#f0521b] transition hover:border-[#f3a180] hover:bg-[#fff1e9]" disabled={isLoading} onClick={() => fileInputRef.current?.click()} title={text.choose} type="button">
          {previewUrl ? <Image alt={text.preview} className="size-full object-cover" height={72} width={72} src={previewUrl} unoptimized /> : isLoading ? <LoaderCircle className="size-5 animate-spin" /> : <ImagePlus className="size-5" />}
          <span className="absolute inset-x-0 bottom-0 translate-y-full bg-[#f0521b]/90 py-1 text-center text-[9px] font-bold text-white transition group-hover:translate-y-0">{text.choose}</span>
        </button>
        {feedback ? <p aria-live="polite" className={feedback.tone === "success" ? "mt-1 max-w-[72px] text-[10px] text-emerald-700" : "mt-1 max-w-[72px] text-[10px] text-red-600"}>{feedback.message}</p> : null}
      </div>
    );
  }

  return (
    <div className="space-y-2" dir={locale === "ar" ? "rtl" : "ltr"}>
      <div className="flex items-center gap-2">
        {previewUrl ? (
          <Image
            alt={text.preview}
            height={48}
            width={48}
            unoptimized
            className="size-12 rounded-lg border border-[#e8dfd9] object-cover"
            src={previewUrl}
          />
        ) : (
          <div className="grid size-12 place-items-center rounded-lg border border-dashed border-[#e4d8d1] bg-[#fff8f3] text-[#f0521b]">
            <ImagePlus className="size-4" />
          </div>
        )}
        <input
          ref={fileInputRef}
          accept="image/jpeg,image/png,image/webp"
          className="sr-only"
          disabled={isLoading}
          onChange={handleChange}
          type="file"
        />
        <Button
          disabled={isLoading}
          onClick={() => fileInputRef.current?.click()}
          size="sm"
          type="button"
          className="border-[#e5dcd6] bg-white text-[#514b47] hover:bg-[#fff3ed] hover:text-[#e95019]"
          variant="outline"
        >
          {isLoading ? <LoaderCircle className="size-3.5 animate-spin" /> : <ImagePlus className="size-3.5" />}
          {isLoading ? text.uploading : text.choose}
        </Button>
      </div>
      <p className="text-xs text-[#8d8580]">{text.fileHint}</p>
      {feedback ? (
        <p
          aria-live="polite"
          className={feedback.tone === "success" ? "text-xs text-emerald-700" : "text-xs text-red-600"}
        >
          {feedback.message}
        </p>
      ) : null}
    </div>
  );
}

function readError(error: unknown, fallback: string) {
  if (!error || typeof error !== "object") {
    return fallback;
  }

  const response = error as { data?: { message?: string }; error?: string };
  return response.data?.message ?? response.error ?? fallback;
}
