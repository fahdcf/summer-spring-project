import type { FieldErrors, UseFormRegister } from "react-hook-form";

import { Input } from "@/components/ui/input";

import type { ProductFormValues } from "./ProductForm";

type LocalizationFieldsProps = { register: UseFormRegister<ProductFormValues>; errors: FieldErrors<ProductFormValues> };

const fields = [
  { locale: "fr", title: "Titre français", placeholder: "Tomates cerises", description: "Description française" },
  { locale: "ar", title: "Titre arabe", placeholder: "طماطم كرزية", description: "Description arabe" },
  { locale: "en", title: "Titre anglais", placeholder: "Cherry tomatoes", description: "Description anglaise" },
] as const;

export function LocalizationFields({ register, errors }: LocalizationFieldsProps) {
  return <div className="grid gap-4 md:grid-cols-3">{fields.map((field) => <div className="space-y-3 rounded-2xl border border-[#eee5df] bg-[#fffdfb] p-4" dir={field.locale === "ar" ? "rtl" : "ltr"} key={field.locale}><label className="block space-y-2"><span className="text-sm font-bold text-[#4f4945]">{field.title} *</span><Input className="h-11 rounded-xl border-[#e7ddd7] bg-white text-[#342f2c] placeholder:text-[#aaa19b] focus:border-[#ff4f16]" {...register(`translations.${field.locale}.title`)} placeholder={field.placeholder} /></label>{errors.translations?.[field.locale]?.title?.message ? <span className="block text-sm font-medium text-red-600">{errors.translations[field.locale]?.title?.message}</span> : null}<label className="block space-y-2"><span className="text-sm font-bold text-[#4f4945]">{field.description}</span><textarea className="min-h-24 w-full rounded-xl border border-[#e7ddd7] bg-white px-3 py-2.5 text-sm text-[#342f2c] placeholder:text-[#aaa19b] outline-none transition focus:border-[#ff4f16] focus:ring-3 focus:ring-[#ff4f16]/10" {...register(`translations.${field.locale}.description`)} /></label></div>)}</div>;
}
