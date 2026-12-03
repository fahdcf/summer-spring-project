"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useAuth, useUser } from "@clerk/nextjs";
import { ArrowLeft, ArrowRight, CircleCheck, Info, Upload } from "lucide-react";
import Image from "next/image";
import Link from "next/link";
import { useLocale, useTranslations } from "next-intl";
import { useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import { useForm, useWatch } from "react-hook-form";
import { useDispatch } from "react-redux";
import { z } from "zod";
import type { AppDispatch } from "@/src/app/store";
import { baseApi } from "@/src/redux/baseApi";
import { defaultLocale, getLocalizedPath, isLocale } from "@/lib/i18n";
import styles from "./OnboardingForm.module.css";

type ErrorKey =
  | "sessionExpired" | "onboardingFailed" | "onboardingAlreadyCompleted"
  | "requiredOrganizationName" | "organizationNameTooLong"
  | "invalidPhone" | "requiredPhone" | "requiredFirstName" | "firstNameTooLong"
  | "requiredLastName" | "lastNameTooLong" | "requiredProfessionalEmail"
  | "invalidProfessionalEmail" | "requiredIce" | "iceTooLong"
  | "imageUploadFailed" | "backendUnavailable";

const apiErrorKeys: Record<string, ErrorKey> = {
  ONBOARDING_ALREADY_COMPLETED: "onboardingAlreadyCompleted",
  REQUEST_FAILED: "onboardingFailed",
  requiredOrganizationName: "requiredOrganizationName",
  organizationNameTooLong: "organizationNameTooLong",
  invalidPhone: "invalidPhone",
  requiredPhone: "requiredPhone",
  requiredFirstName: "requiredFirstName",
  firstNameTooLong: "firstNameTooLong",
  requiredLastName: "requiredLastName",
  lastNameTooLong: "lastNameTooLong",
  requiredProfessionalEmail: "requiredProfessionalEmail",
  invalidProfessionalEmail: "invalidProfessionalEmail",
  requiredIce: "requiredIce",
  iceTooLong: "iceTooLong",
};

function createOnboardingSchema(translate: (key: ErrorKey, fallback: string) => string) {
  return z.object({
    organizationName: z.string().trim()
      .min(1, translate("requiredOrganizationName", "Organization name is required."))
      .max(100, translate("organizationNameTooLong", "Organization name is too long.")),
    phone: z.string().trim()
      .min(1, translate("requiredPhone", "Phone number is required."))
      .regex(/^\+?[0-9][0-9\s().-]{5,18}[0-9]$/, translate("invalidPhone", "Enter a valid phone number.")),
    firstName: z.string().trim()
      .min(1, translate("requiredFirstName", "First name is required."))
      .max(50, translate("firstNameTooLong", "First name is too long.")),
    lastName: z.string().trim()
      .min(1, translate("requiredLastName", "Last name is required."))
      .max(50, translate("lastNameTooLong", "Last name is too long.")),
    professionalEmail: z.string().trim()
      .min(1, translate("requiredProfessionalEmail", "Professional email is required."))
      .email(translate("invalidProfessionalEmail", "Enter a valid professional email."))
      .max(254),
    ice: z.string().trim()
      .min(1, translate("requiredIce", "ICE is required."))
      .max(50, translate("iceTooLong", "ICE is too long.")),
  });
}

type OnboardingFormValues = z.infer<ReturnType<typeof createOnboardingSchema>>;
type OnboardingErrorResponse = { code?: string; message?: string; errors?: Record<string, string> };
type UploadedImageResponse = { secureUrl?: string };

export function OnboardingForm({
  organizationType,
  dashboardPath,
}: {
  organizationType: "SUPPLIER" | "ESTABLISHMENT";
  dashboardPath: string;
}) {
  const router = useRouter();
  const dispatch = useDispatch<AppDispatch>();
  const rawLocale = useLocale();
  const locale = isLocale(rawLocale) ? rawLocale : defaultLocale;
  const { getToken } = useAuth();
  const { isLoaded, isSignedIn, user } = useUser();
  const common = useTranslations("common");
  const onboarding = useTranslations("onboarding");
  const errorsT = useTranslations("errors");
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [logo, setLogo] = useState<File | null>(null);
  const [banner, setBanner] = useState<File | null>(null);
  const isSupplier = organizationType === "SUPPLIER";
  const translateError = (key: ErrorKey, fallback: string) => errorsT.has(key) ? errorsT(key) : fallback;

  const {
    register,
    handleSubmit,
    setValue,
    setError,
    control,
    formState: { errors, isSubmitting },
  } = useForm<OnboardingFormValues>({
    resolver: zodResolver(createOnboardingSchema(translateError)),
    defaultValues: { organizationName: "", phone: "", firstName: "", lastName: "", professionalEmail: "", ice: "" },
  });
  const values = useWatch({ control });

  useEffect(() => {
    if (!user) return;
    setValue("firstName", user.firstName ?? "");
    setValue("lastName", user.lastName ?? "");
    setValue("professionalEmail", user.primaryEmailAddress?.emailAddress ?? "");
  }, [setValue, user]);

  const localizeApiError = (code?: string) => {
    if (code && apiErrorKeys[code]) return translateError(apiErrorKeys[code], code);
    if (code && Object.values(apiErrorKeys).includes(code as ErrorKey)) return translateError(code as ErrorKey, code);
    return code || translateError("onboardingFailed", "Onboarding could not be completed.");
  };

  const onSubmit = async (formValues: OnboardingFormValues) => {
    setSubmitError(null);
    try {
      const token = await getToken();
      if (!token) {
        setSubmitError(translateError("sessionExpired", "Your session has expired."));
        return;
      }

      const [logoUrl, bannerUrl] = await Promise.all([
        logo ? uploadImage(logo, token) : Promise.resolve(undefined),
        banner ? uploadImage(banner, token) : Promise.resolve(undefined),
      ]);
      const phone = formValues.phone.startsWith("+") ? formValues.phone : `+212 ${formValues.phone.replace(/^0/, "")}`;
      const response = await fetch(`${apiUrl()}/api/v1/onboarding`, {
        method: "POST",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ ...formValues, phone, organizationType, logoUrl, bannerUrl }),
      });

      if (!response.ok) {
        const body = (await response.json().catch(() => null)) as OnboardingErrorResponse | null;
        Object.entries(body?.errors ?? {}).forEach(([field, codeOrMessage]) => {
          if (field in formValues) setError(field as keyof OnboardingFormValues, { message: localizeApiError(codeOrMessage) });
        });
        setSubmitError(response.status === 401
          ? translateError("sessionExpired", "Your session has expired.")
          : (body?.message || localizeApiError(body?.code)));
        return;
      }

      // Remove the cached pre-onboarding 409 before entering the portal.
      dispatch(baseApi.util.resetApiState());
      router.replace(dashboardPath);
      void user?.reload().catch(() => undefined);
      void getToken({ skipCache: true }).catch(() => undefined);
    } catch (error) {
      setSubmitError(toUserFacingError(error, translateError));
    }
  };

  if (!isLoaded) return <main className={styles.loading}>{common("loading")}</main>;
  if (!isSignedIn) return null;

  const copy = isSupplier ? {
    heading: onboarding("supplierFormHeading"),
    description: onboarding("supplierFormDescription"),
    sectionTitle: onboarding("supplierInformationTitle"),
    organizationPlaceholder: onboarding("supplierOrganizationPlaceholder"),
    illustration: "/images/supplier-onboarding-warehouse-v2.png",
    illustrationWidth: 1672,
    illustrationHeight: 941,
    illustrationAlt: onboarding("supplierIllustrationAlt"),
    noteTitle: onboarding("supplierNoteTitle"),
    noteBody: onboarding("supplierNoteBody"),
    submitLabel: onboarding("supplierSubmit"),
  } : {
    heading: onboarding("establishmentFormHeading"),
    description: onboarding("establishmentFormDescription"),
    sectionTitle: onboarding("establishmentInformationTitle"),
    organizationPlaceholder: onboarding("establishmentOrganizationPlaceholder"),
    illustration: "/images/establishment-onboarding-restaurant-v2.png",
    illustrationWidth: 1536,
    illustrationHeight: 1024,
    illustrationAlt: onboarding("establishmentIllustrationAlt"),
    noteTitle: onboarding("establishmentNoteTitle"),
    noteBody: onboarding("establishmentNoteBody"),
    submitLabel: onboarding("establishmentSubmit"),
  };

  return (
    <main className={styles.page}>
      <div className={styles.content}>
        <section className={styles.card}>
          <div className={styles.introPanel}>
            <div><h1>{copy.heading}</h1><p>{copy.description}</p></div>
            <div className={styles.illustrationWrap}>
              <Image alt={copy.illustrationAlt} className={styles.illustration} height={copy.illustrationHeight} priority src={copy.illustration} width={copy.illustrationWidth} />
            </div>
            <aside className={styles.infoCard}>
              <Info aria-hidden="true" />
              <span><strong>{copy.noteTitle}</strong><small>{copy.noteBody}</small></span>
            </aside>
          </div>

          <form className={styles.formPanel} onSubmit={handleSubmit(onSubmit)} noValidate>
            <fieldset className={styles.fieldset}>
              <legend>{copy.sectionTitle}</legend>
              <div className={styles.twoColumns}>
                <FormField error={errors.organizationName?.message} label={onboarding("organizationName")} valid={Boolean(values.organizationName)}>
                  <input {...register("organizationName")} aria-invalid={Boolean(errors.organizationName)} autoComplete="organization" placeholder={copy.organizationPlaceholder} />
                </FormField>
                <FormField error={errors.professionalEmail?.message} label={onboarding("professionalEmail")} valid={Boolean(values.professionalEmail)}>
                  <input {...register("professionalEmail")} aria-invalid={Boolean(errors.professionalEmail)} autoComplete="email" placeholder="contact@entreprise.com" type="email" />
                </FormField>
              </div>
              <div className={styles.twoColumns}>
                <FormField error={errors.phone?.message} label={onboarding("phone")} valid={Boolean(values.phone)}>
                  <div className={styles.phoneInput}>
                    <span aria-hidden="true">🇲🇦&nbsp; +212</span>
                    <input {...register("phone")} aria-invalid={Boolean(errors.phone)} autoComplete="tel" inputMode="tel" placeholder="6 12 34 56 78" />
                  </div>
                </FormField>
                <FormField error={errors.ice?.message} label={onboarding("ice")} valid={Boolean(values.ice)}>
                  <input {...register("ice")} aria-invalid={Boolean(errors.ice)} placeholder={onboarding("icePlaceholder")} />
                </FormField>
              </div>
            </fieldset>

            <div className={styles.separator} />

            <fieldset className={styles.fieldset}>
              <legend>{onboarding("personalInformationTitle")}</legend>
              <div className={styles.twoColumns}>
                <FormField error={errors.firstName?.message} label={onboarding("firstName")} valid={Boolean(values.firstName)}>
                  <input {...register("firstName")} aria-invalid={Boolean(errors.firstName)} autoComplete="given-name" />
                </FormField>
                <FormField error={errors.lastName?.message} label={onboarding("lastName")} valid={Boolean(values.lastName)}>
                  <input {...register("lastName")} aria-invalid={Boolean(errors.lastName)} autoComplete="family-name" />
                </FormField>
              </div>
              <div className={styles.twoColumns}>
                <ImageField label={onboarding("logo")} onChange={setLogo} selectedFile={logo} />
                <ImageField label={onboarding("banner")} onChange={setBanner} selectedFile={banner} />
              </div>
            </fieldset>

            {submitError ? <p className={styles.submitError} role="alert">{submitError}</p> : null}
            <button className={styles.submitButton} disabled={isSubmitting} type="submit">
              {isSubmitting ? onboarding("creating") : copy.submitLabel}
              {!isSubmitting ? <ArrowRight aria-hidden="true" /> : null}
            </button>
            <Link className={styles.backButton} href={getLocalizedPath(locale, "/onboarding")}>
              <ArrowLeft aria-hidden="true" />{onboarding("backToChoice")}
            </Link>
          </form>
        </section>
      </div>
    </main>
  );
}

function FormField({ label, error, valid, children }: { label: string; error?: string; valid?: boolean; children: ReactNode }) {
  return (
    <label className={styles.formField}>
      <span className={styles.fieldLabel}>{label}</span>
      <span className={styles.inputFrame}>{children}{valid && !error ? <CircleCheck className={styles.validIcon} aria-hidden="true" /> : null}</span>
      {error ? <span className={styles.fieldError}>{error}</span> : null}
    </label>
  );
}

function ImageField({ label, onChange, selectedFile }: { label: string; onChange: (file: File | null) => void; selectedFile: File | null }) {
  const onboarding = useTranslations("onboarding");
  return (
    <label className={styles.uploadField}>
      <span className={styles.fieldLabel}>{label} <small>— {onboarding("optional")}</small></span>
      <input accept="image/jpeg,image/png,image/webp" onChange={(event) => onChange(event.target.files?.[0] ?? null)} type="file" />
      <span className={styles.uploadControl}><Upload aria-hidden="true" /><span>{selectedFile?.name ?? onboarding("uploadHint")}</span></span>
    </label>
  );
}

async function uploadImage(file: File, token: string) {
  const formData = new FormData();
  formData.append("file", file);
  const response = await fetch(`${apiUrl()}/api/v1/onboarding/images`, { method: "POST", headers: { Authorization: `Bearer ${token}` }, body: formData });
  const payload = (await response.json().catch(() => null)) as UploadedImageResponse | null;
  if (!response.ok || !payload?.secureUrl) throw new Error("IMAGE_UPLOAD_FAILED");
  return payload.secureUrl;
}

function apiUrl() {
  return process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
}

function toUserFacingError(error: unknown, translate: (key: ErrorKey, fallback: string) => string) {
  if (error instanceof TypeError && error.message === "Failed to fetch") return translate("backendUnavailable", "The backend is unavailable. Start it and try again.");
  if (error instanceof Error && error.message === "IMAGE_UPLOAD_FAILED") return translate("imageUploadFailed", "Image upload failed.");
  return error instanceof Error ? error.message : translate("onboardingFailed", "Onboarding could not be completed.");
}
