"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowLeft, ImagePlus, Languages, Package, Settings2 } from "lucide-react";
import Link from "next/link";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { Controller, useForm } from "react-hook-form";
import type { Resolver } from "react-hook-form";
import { useEffect, useState } from "react";
import { z } from "zod";

import { CategoryMultiSelect } from "@/components/catalogue/CategoryMultiSelect";
import { SupplierPage, SupplierPanel, supplierPrimaryButtonClass, supplierSecondaryButtonClass } from "@/components/portal/supplier/SupplierPageLayout";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";
import { type CategoryLocale } from "@/src/redux/api/categoryApi";
import {
  type CreateProductRequest,
  type ProductResponse,
  type ProductUnit,
  type PublicationStatus,
  useCreateProductMutation,
  useUpdateProductMutation,
  useUploadProductImageMutation,
} from "@/src/redux/api/productApi";

import { LocalizationFields } from "./LocalizationFields";

const localizedTextSchema = z.object({
  title: z.string().trim().min(1, "Title is required"),
  description: z.string().trim().optional(),
});

const productFormSchema = z.object({
  translations: z.object({ fr: localizedTextSchema, ar: localizedTextSchema, en: localizedTextSchema }),
  sku: z.string().trim().optional(),
  basePrice: z.coerce.number().min(0, "Price must be greater than or equal to zero"),
  currency: z.string().trim().min(1, "Currency is required"),
  unit: z.enum(["PIECE", "KG", "G", "L", "ML", "BOX", "PACK", "BOTTLE", "BAG"]),
  publicationStatus: z.enum(["DRAFT", "PUBLISHED", "UNPUBLISHED"]),
  active: z.boolean(),
  categoryIds: z.array(z.string().uuid()).min(1, "Select at least one category"),
});

export type ProductFormValues = z.infer<typeof productFormSchema>;

type ProductFormProps = { locale: CategoryLocale; mode?: "create" | "edit"; product?: ProductResponse };

export function ProductForm({ locale, mode = "create", product }: ProductFormProps) {
  const router = useRouter();
  const [createProduct, createState] = useCreateProductMutation();
  const [updateProduct, updateState] = useUpdateProductMutation();
  const [uploadProductImage, uploadState] = useUploadProductImageMutation();
  const [feedback, setFeedback] = useState<string | null>(null);
  const [image, setImage] = useState<File | null>(null);
  const isSaving = createState.isLoading || updateState.isLoading || uploadState.isLoading;
  const text = copy[locale];
  const { register, handleSubmit, reset, control, formState: { errors } } = useForm<ProductFormValues>({
    resolver: zodResolver(productFormSchema) as Resolver<ProductFormValues>,
    defaultValues: emptyValues,
  });

  useEffect(() => {
    if (!product) return;
    reset({
      translations: {
        fr: { title: product.translations.fr.title, description: product.translations.fr.description ?? "" },
        ar: { title: product.translations.ar.title, description: product.translations.ar.description ?? "" },
        en: { title: product.translations.en.title, description: product.translations.en.description ?? "" },
      },
      sku: product.sku ?? "", basePrice: Number(product.basePrice), currency: product.currency,
      unit: product.unit, publicationStatus: product.publicationStatus, active: product.active, categoryIds: product.categoryIds,
    });
  }, [product, reset]);

  async function onSubmit(values: ProductFormValues) {
    setFeedback(null);
    const body: CreateProductRequest = {
      translations: {
        fr: { title: values.translations.fr.title, description: nullable(values.translations.fr.description) },
        ar: { title: values.translations.ar.title, description: nullable(values.translations.ar.description) },
        en: { title: values.translations.en.title, description: nullable(values.translations.en.description) },
      },
      sku: nullable(values.sku), basePrice: values.basePrice, currency: values.currency.trim(),
      unit: values.unit as ProductUnit, publicationStatus: values.publicationStatus as PublicationStatus,
      active: values.active, categoryIds: values.categoryIds,
    };

    try {
      const saved = mode === "edit" && product
        ? await updateProduct({ productId: product.id, body }).unwrap()
        : await createProduct(body).unwrap();
      if (image) await uploadProductImage({ productId: saved.id, file: image }).unwrap();
      router.push(`/${locale}/supplier/catalogue`);
      router.refresh();
    } catch (error) {
      setFeedback(getErrorMessage(error));
    }
  }

  function selectImage(file: File | null) {
    if (!file) return setImage(null);
    if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) return setFeedback("Only JPG, PNG and WebP images are supported.");
    if (file.size > 5 * 1024 * 1024) return setFeedback("Image size must not exceed 5 MB.");
    setFeedback(null);
    setImage(file);
  }

  return (
    <SupplierPage>
      <header className="relative isolate min-h-[230px] overflow-hidden rounded-[20px] border border-[#eee4dd] bg-gradient-to-r from-[#fff8f3] to-white px-6 py-6 shadow-[0_10px_30px_rgba(54,37,27,0.055)] sm:px-8">
        <div className="relative z-10 max-w-[660px] lg:max-w-[58%]">
          <Link className="inline-flex items-center gap-2 text-sm font-bold text-[#77706c] transition hover:text-[#f0521b]" href={`/${locale}/supplier/catalogue`}><ArrowLeft className={`size-4 ${locale === "ar" ? "rotate-180" : ""}`} />{text.back}</Link>
          <p className="mt-5 text-xs font-extrabold uppercase tracking-[0.18em] text-[#f0521b]">{mode === "edit" ? text.editEyebrow : text.createEyebrow}</p>
          <h1 className="mt-2 text-[30px] font-extrabold tracking-[-0.04em] text-[#262321] sm:text-[36px]">{mode === "edit" ? text.editTitle : text.createTitle}</h1>
          <p className="mt-2 max-w-2xl text-sm leading-6 text-[#756e69]">{text.intro}</p>
        </div>
        <div className="pointer-events-none absolute inset-y-0 end-2 hidden w-[42%] lg:block"><Image alt="" className="scale-[0.88] object-contain object-center" fill priority sizes="42vw" src="/images/supplier-create-product.png" /></div>
      </header>

      <form className="space-y-6" noValidate onSubmit={handleSubmit(onSubmit)}>
        <SupplierPanel description={text.languagesDescription} title={text.languagesTitle}>
          <SectionLabel icon={<Languages className="size-4" />} text={text.requiredLanguages} />
          <LocalizationFields errors={errors} register={register} />
        </SupplierPanel>

        <SupplierPanel description={text.detailsDescription} title={text.detailsTitle}>
          <SectionLabel icon={<Package className="size-4" />} text={text.commercialData} />
          <div className="grid gap-5 md:grid-cols-3">
            <Field error={errors.sku?.message} label="SKU"><Input className={fieldClassName} {...register("sku")} placeholder="SKU-001" /></Field>
            <Field error={errors.basePrice?.message} label={text.basePrice}><Input className={fieldClassName} {...register("basePrice")} inputMode="decimal" min="0" step="0.01" type="number" /></Field>
            <Field error={errors.currency?.message} label={text.currency}><Input className={fieldClassName} {...register("currency")} placeholder="MAD" /></Field>
            <Field error={errors.unit?.message} label={text.unit}><select className={selectClassName} {...register("unit")}>{unitOptions.map((unit) => <option key={unit} value={unit}>{unit}</option>)}</select></Field>
            <Field error={errors.publicationStatus?.message} label={text.status}><select className={selectClassName} {...register("publicationStatus")}>{publicationStatusOptions.map((status) => <option key={status} value={status}>{status}</option>)}</select></Field>
            <Field error={errors.active?.message} label={text.availability}><span className="flex h-11 items-center gap-3 rounded-xl border border-[#e7ddd7] bg-[#fffdfb] px-3 text-sm"><input className="size-4 accent-[#ff4f16]" type="checkbox" {...register("active")} /><span className="font-semibold text-[#4f4945]">{text.enableProduct}</span></span></Field>
          </div>
        </SupplierPanel>

        <SupplierPanel description={text.organizationDescription} overflowVisible title={text.organizationTitle}>
          <SectionLabel icon={<Settings2 className="size-4" />} text={text.catalogSettings} />
          <div className="grid gap-6 lg:grid-cols-2">
            <Controller control={control} name="categoryIds" render={({ field }) => <CategoryMultiSelect errorMessage={errors.categoryIds?.message} label={text.categories} locale={locale} onChange={field.onChange} placeholder={text.selectCategories} triggerClassName="h-11 min-h-11" value={field.value} />} />
            <Field label={text.imageLabel}>
              <label className="flex h-11 cursor-pointer items-center gap-3 rounded-xl border border-[#e7ddd7] bg-[#fffdfb] px-3 transition hover:border-[#f4a281] hover:bg-[#fff8f3]">
                <ImagePlus className="size-4 shrink-0 text-[#f0521b]" />
                <span className="min-w-0 flex-1 truncate text-sm font-semibold text-[#4f4945]">{image?.name || text.chooseImage}</span>
                <span className="hidden shrink-0 text-xs text-[#8c847f] sm:block">JPG, PNG, WebP · 5 MB</span>
                <input className="sr-only" accept="image/jpeg,image/png,image/webp" onChange={(event) => selectImage(event.target.files?.[0] ?? null)} type="file" />
              </label>
            </Field>
          </div>
        </SupplierPanel>

        {feedback ? <p className={cn("rounded-xl border px-4 py-3 text-sm font-medium", "border-red-200 bg-red-50 text-red-700")}>{feedback}</p> : null}
        <div className="flex flex-col-reverse gap-3 rounded-[20px] border border-[#eee4dd] bg-white p-4 shadow-[0_10px_30px_rgba(54,37,27,0.055)] sm:flex-row sm:items-center sm:justify-between">
          <Link className={supplierSecondaryButtonClass} href={`/${locale}/supplier/catalogue`}>{text.cancel}</Link>
          <Button className={supplierPrimaryButtonClass} disabled={isSaving} type="submit">{isSaving ? text.saving : mode === "edit" ? text.update : text.create}</Button>
        </div>
      </form>
    </SupplierPage>
  );
}

function Field({ label, error, children }: { label: string; error?: string; children: React.ReactNode }) {
  return <label className="space-y-2"><span className="text-sm font-bold text-[#4f4945]">{label}</span>{children}{error ? <span className="block text-sm font-medium text-red-600">{error}</span> : null}</label>;
}

function SectionLabel({ icon, text }: { icon: React.ReactNode; text: string }) {
  return <div className="mb-5 flex items-center gap-2 text-xs font-extrabold uppercase tracking-[0.14em] text-[#f0521b]">{icon}{text}</div>;
}

function nullable(value?: string) { const trimmed = value?.trim(); return trimmed ? trimmed : null; }

function getErrorMessage(error: unknown) {
  if (!error || typeof error !== "object") return "Unable to save the product.";
  const response = error as { data?: { message?: string; code?: string }; error?: string };
  return response.data?.message ?? response.data?.code ?? response.error ?? "Unable to save the product.";
}

const emptyValues: ProductFormValues = {
  translations: { fr: { title: "", description: "" }, ar: { title: "", description: "" }, en: { title: "", description: "" } },
  sku: "", basePrice: 0, currency: "MAD", unit: "PIECE", publicationStatus: "DRAFT", active: true, categoryIds: [],
};
const unitOptions: ProductUnit[] = ["PIECE", "KG", "G", "L", "ML", "BOX", "PACK", "BOTTLE", "BAG"];
const publicationStatusOptions: PublicationStatus[] = ["DRAFT", "PUBLISHED", "UNPUBLISHED"];
const fieldClassName = "h-11 rounded-xl border-[#e7ddd7] bg-[#fffdfb] text-[#342f2c] placeholder:text-[#aaa19b] focus:border-[#ff4f16] focus:ring-[#ff4f16]/15";
const selectClassName = "h-11 w-full rounded-xl border border-[#e7ddd7] bg-[#fffdfb] px-3 text-sm text-[#342f2c] outline-none transition-colors focus:border-[#ff4f16] focus:ring-3 focus:ring-[#ff4f16]/10";

const copy = {
  fr: { back: "Retour au catalogue", createEyebrow: "Nouveau produit", editEyebrow: "Modifier le produit", createTitle: "Créer un produit", editTitle: "Mettre à jour le produit", intro: "Renseignez les informations commerciales et les traductions qui seront présentées à vos clients.", languagesTitle: "Informations multilingues", languagesDescription: "Ajoutez un titre et une description adaptés à chaque langue.", requiredLanguages: "Français, arabe et anglais", detailsTitle: "Détails du produit", detailsDescription: "Définissez le prix, l’unité et les paramètres de publication.", commercialData: "Données commerciales", basePrice: "Prix de base", currency: "Devise", unit: "Unité", status: "Statut de publication", availability: "Disponibilité", enableProduct: "Produit actif", organizationTitle: "Organisation et média", organizationDescription: "Classez le produit et ajoutez une image représentative.", catalogSettings: "Paramètres du catalogue", categories: "Catégories", selectCategories: "Sélectionner les catégories", imageLabel: "Image du produit — facultative", chooseImage: "Choisir une image", cancel: "Annuler", saving: "Enregistrement…", update: "Mettre à jour", create: "Créer le produit" },
  en: { back: "Back to catalogue", createEyebrow: "New product", editEyebrow: "Edit product", createTitle: "Create a product", editTitle: "Update product", intro: "Enter the commercial information and translations that will be presented to your customers.", languagesTitle: "Multilingual information", languagesDescription: "Add a title and description tailored to each language.", requiredLanguages: "French, Arabic and English", detailsTitle: "Product details", detailsDescription: "Define pricing, units, and publication settings.", commercialData: "Commercial data", basePrice: "Base price", currency: "Currency", unit: "Unit", status: "Publication status", availability: "Availability", enableProduct: "Active product", organizationTitle: "Organization and media", organizationDescription: "Classify the product and add a representative image.", catalogSettings: "Catalogue settings", categories: "Categories", selectCategories: "Select categories", imageLabel: "Product image — optional", chooseImage: "Choose an image", cancel: "Cancel", saving: "Saving…", update: "Update product", create: "Create product" },
  ar: { back: "العودة إلى الكتالوج", createEyebrow: "منتج جديد", editEyebrow: "تعديل المنتج", createTitle: "إنشاء منتج", editTitle: "تحديث المنتج", intro: "أدخل المعلومات التجارية والترجمات التي ستظهر لعملائك.", languagesTitle: "المعلومات متعددة اللغات", languagesDescription: "أضف عنواناً ووصفاً مناسبين لكل لغة.", requiredLanguages: "الفرنسية والعربية والإنجليزية", detailsTitle: "تفاصيل المنتج", detailsDescription: "حدد السعر والوحدة وإعدادات النشر.", commercialData: "البيانات التجارية", basePrice: "السعر الأساسي", currency: "العملة", unit: "الوحدة", status: "حالة النشر", availability: "التوفر", enableProduct: "منتج نشط", organizationTitle: "التنظيم والوسائط", organizationDescription: "صنّف المنتج وأضف صورة مناسبة.", catalogSettings: "إعدادات الكتالوج", categories: "الفئات", selectCategories: "اختر الفئات", imageLabel: "صورة المنتج — اختيارية", chooseImage: "اختر صورة", cancel: "إلغاء", saving: "جارٍ الحفظ…", update: "تحديث المنتج", create: "إنشاء المنتج" },
} as const;
