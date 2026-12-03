"use client";

import { useTranslations } from "next-intl";
import { ProductOfWeekSection } from "@/components/marketplace/ProductOfWeekSection";
import { PopularSuppliersSection } from "@/components/marketplace/PopularSuppliersSection";
import { EstablishmentMarketplaceProductGrid } from "@/components/marketplace/establishment/EstablishmentMarketplaceProductGrid";
import { getDirection, type Locale } from "@/lib/i18n";

type EstablishmentMarketplacePageClientProps = {
  locale: Locale;
  initialPage: number;
  supplierId?: string;
};

export function EstablishmentMarketplacePageClient({
  locale,
  initialPage,
  supplierId,
}: EstablishmentMarketplacePageClientProps) {
  const t = useTranslations("marketplace");
  const establishmentCopy = getEstablishmentCopy(locale);

  return (
    <div className="mx-auto flex w-full max-w-7xl flex-col gap-8 px-4 py-6 sm:px-6 lg:px-8">
      <section
        className="relative overflow-hidden rounded-[2rem] border border-white/70 bg-white/85 p-6 shadow-[0_24px_90px_rgba(88,48,22,0.10)] backdrop-blur sm:p-8 lg:p-10"
        dir={getDirection(locale)}
      >
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_top_right,_rgba(255,91,22,0.16),_transparent_34%),radial-gradient(circle_at_bottom_left,_rgba(255,163,94,0.10),_transparent_26%)]" />
        <div className="relative flex flex-col gap-6 lg:flex-row lg:items-end lg:justify-between">
          <div className="max-w-3xl">
            <p className="text-xs font-black uppercase tracking-[0.3em] text-[#d84a15]">
              {establishmentCopy.eyebrow}
            </p>
            <h1 className="mt-3 text-4xl font-black tracking-tight text-slate-950 sm:text-5xl">
              {establishmentCopy.title}
            </h1>
            <p className="mt-4 max-w-2xl text-base leading-8 text-slate-600 sm:text-lg">
              {establishmentCopy.description}
            </p>
          </div>
        </div>
      </section>

      <section className="space-y-4">
        <SectionHeading title={t("weeklyTitle")} />
        <ProductOfWeekSection basePath="/establishment/marketplace" locale={locale} />
      </section>

      <section className="space-y-4">
        <SectionHeading title={t("suppliersTitle")} />
        <PopularSuppliersSection basePath="/establishment/marketplace" locale={locale} />
      </section>

      <section id="all-products" className="space-y-4">
        <SectionHeading title={t("allProductsTitle")} />
        <EstablishmentMarketplaceProductGrid
          initialPage={initialPage}
          locale={locale}
          supplierId={supplierId}
        />
      </section>
    </div>
  );
}

function SectionHeading({ title, description }: { title: string; description?: string }) {
  return (
    <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <h2 className="text-2xl font-black tracking-tight text-slate-950 sm:text-3xl">{title}</h2>
        {description ? (
          <p className="mt-1 max-w-2xl text-sm leading-6 text-slate-600 sm:text-base">{description}</p>
        ) : null}
      </div>
    </div>
  );
}

function getEstablishmentCopy(locale: Locale) {
  if (locale === "fr") {
    return {
      eyebrow: "Marketplace établissement",
      title: "Parcourez et commandez auprès de fournisseurs vérifiés",
      description:
        "Découvrez des produits de qualité issus de fournisseurs de confiance, ajoutez-les à votre panier et gérez tous vos achats au même endroit.",
    };
  }

  if (locale === "ar") {
    return {
      eyebrow: "سوق المؤسسة",
      title: "تصفّح واشترِ لدى موردين موثوقين",
      description:
        "اكتشف منتجات عالية الجودة من موردين موثوقين، أضفها إلى سلة المشتريات الخاصة بك وأدر كل مشترياتك في مكان واحد.",
    };
  }

  return {
    eyebrow: "Establishment marketplace",
    title: "Browse and purchase from verified suppliers",
    description:
      "Discover quality products from trusted suppliers, add them to your cart, and manage all your purchases in one place.",
  };
}
