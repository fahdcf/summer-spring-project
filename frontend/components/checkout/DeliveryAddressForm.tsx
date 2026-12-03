"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { LoaderCircle, Save } from "lucide-react";
import { useEffect } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";

import {
  useGetEstablishmentOrganizationQuery,
  useUpdateEstablishmentAddressMutation,
} from "@/src/redux/api/cartApi";
import { useMeQuery } from "@/src/redux/baseApi";
import type { Locale } from "@/lib/i18n";

const schema = z.object({ address: z.string().trim().min(1).max(500) });
type FormValues = z.infer<typeof schema>;

export function DeliveryAddressForm({ locale = "en", onSaved }: { locale?: Locale; onSaved?: (address: string) => void }) {
  const t = copy(locale);
  const { data: organization, isLoading } = useGetEstablishmentOrganizationQuery();
  const { data: me, isLoading: isMeLoading } = useMeQuery();
  const [updateAddress, { isLoading: isSaving, isSuccess, isError }] = useUpdateEstablishmentAddressMutation();
  const canEdit = me?.role === "OWNER" || me?.role === "MANAGER";
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { address: "" },
  });

  useEffect(() => {
    reset({ address: organization?.address ?? "" });
  }, [organization?.address, reset]);

  const onSubmit = async (values: FormValues) => {
    const result = await updateAddress(values);
    if ("data" in result && result.data) {
      onSaved?.(result.data.address ?? values.address);
    }
  };

  return (
    <form className="space-y-4" onSubmit={handleSubmit(onSubmit)}>
      <div>
        <label className="text-sm font-bold text-slate-800" htmlFor="delivery-address">{t.label}</label>
        <textarea
          {...register("address")}
          className="mt-2 min-h-28 w-full resize-y rounded-lg border border-[#e7d9cf] bg-white px-4 py-3 text-sm outline-none transition focus:border-[#ff5b16] focus:ring-2 focus:ring-[#ff5b16]/15"
          disabled={isLoading || isMeLoading || isSaving || !canEdit}
          id="delivery-address"
          maxLength={500}
          placeholder={t.placeholder}
        />
        {errors.address ? <p className="mt-1 text-xs font-semibold text-red-600">{t.required}</p> : null}
      </div>
      <button className="inline-flex h-11 items-center gap-2 rounded-lg bg-[#ff5b16] px-5 text-sm font-extrabold text-white disabled:opacity-50" disabled={isLoading || isMeLoading || isSaving || !canEdit} type="submit">
        {isSaving ? <LoaderCircle className="size-4 animate-spin" /> : <Save className="size-4" />}
        {isSaving ? t.saving : t.save}
      </button>
      {isError ? <p role="alert" className="text-sm text-red-700">{t.error}</p> : null}
      {isSuccess ? <p className="text-sm font-semibold text-green-700">{t.saved}</p> : null}
      {!isMeLoading && !canEdit ? <p className="text-sm text-slate-500">{getReadOnlyLabel(locale)}</p> : null}
    </form>
  );
}

function getReadOnlyLabel(locale: Locale) {
  if (locale === "fr") return "Votre role ne permet pas de modifier cette adresse.";
  if (locale === "ar") return "لا يسمح دورك بتعديل هذا العنوان.";
  return "Your role does not allow changing this address.";
}

function copy(locale: Locale) {
  if (locale === "fr") return { label: "Adresse de livraison", placeholder: "Saisissez l'adresse de livraison du store", required: "Saisissez une adresse de livraison.", save: "Enregistrer l'adresse", saving: "Enregistrement...", saved: "Adresse enregistrée.", error: "Impossible d’enregistrer cette adresse." };
  if (locale === "ar") return { label: "عنوان التوصيل", placeholder: "أدخل عنوان توصيل المتجر", required: "أدخل عنوان التوصيل.", save: "حفظ العنوان", saving: "جاري الحفظ...", saved: "تم حفظ العنوان.", error: "تعذر حفظ العنوان." };
  return { label: "Delivery address", placeholder: "Enter the store delivery address", required: "Enter a delivery address.", save: "Save address", saving: "Saving...", saved: "Address saved.", error: "The address could not be saved." };
}
