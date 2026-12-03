import { ArrowRight } from 'lucide-react';
import Image from 'next/image';
import Link from 'next/link';

import { type Locale } from '@/lib/locales';
import { SupplierPage, SupplierPageHero } from '@/components/portal/supplier/SupplierPageLayout';

const copy = {
  fr: {
    heroTitle: 'Bienvenue dans votre espace fournisseur',
    heroBody: 'Votre catalogue et vos commandes prendront vie ici. Commencez par ajouter vos produits pour bien démarrer.',
    heroAction: 'Gérer mon catalogue',
    emptyTitle: 'Votre activité apparaîtra ici',
    emptyBody: 'Une fois votre catalogue publié, vous retrouverez ici vos commandes et l’activité de votre espace fournisseur.',
    comingSoon: 'Bientôt disponible',
    emptyAction: 'Découvrir le catalogue',
  },
  en: {
    heroTitle: 'Welcome to your supplier workspace',
    heroBody: 'Your catalog and orders will come to life here. Start by adding your products to get up and running.',
    heroAction: 'Manage my catalog',
    emptyTitle: 'Your activity will appear here',
    emptyBody: 'Once your catalog is published, you will find your orders and supplier workspace activity here.',
    comingSoon: 'Coming soon',
    emptyAction: 'Explore the catalog',
  },
  ar: {
    heroTitle: 'مرحباً بك في مساحة المورد الخاصة بك',
    heroBody: 'سيظهر الكتالوج والطلبات هنا. ابدأ بإضافة منتجاتك للانطلاق بشكل جيد.',
    heroAction: 'إدارة الكتالوج',
    emptyTitle: 'سيظهر نشاطك هنا',
    emptyBody: 'بعد نشر الكتالوج، ستجد هنا طلباتك ونشاط مساحة المورد.',
    comingSoon: 'قريباً',
    emptyAction: 'استكشف الكتالوج',
  },
} satisfies Record<Locale, Record<string, string>>;

export function SupplierDashboard({ locale }: { locale: Locale }) {
  const t = copy[locale];

  return (
    <SupplierPage>
      <SupplierPageHero
        actions={(
          <Link className="inline-flex h-12 items-center gap-3 rounded-xl bg-white px-5 text-sm font-bold text-[#f24b16] shadow-sm transition hover:-translate-y-0.5 hover:shadow-md" href={`/${locale}/supplier/catalogue`}>
            {t.heroAction}<ArrowRight className={`size-5 ${locale === 'ar' ? 'rotate-180' : ''}`} />
          </Link>
        )}
        description={t.heroBody}
        illustrationSrc="/images/supplier-dashboard-hero-v2.png"
        orange
        title={t.heroTitle}
      />

      <section className="mt-7 grid min-h-[330px] overflow-hidden rounded-[18px] border border-[#eee7e1] bg-[#fff8f3] shadow-[0_10px_30px_rgba(54,37,27,0.06)] lg:grid-cols-[0.9fr_1.1fr]">
        <div className="flex flex-col justify-center px-7 py-9 sm:px-10 lg:px-12">
          <span className="mb-5 w-fit rounded-full bg-[#ffe5d8] px-3 py-1.5 text-xs font-bold uppercase tracking-[0.12em] text-[#f0521b]">{t.comingSoon}</span>
          <h2 className="text-[26px] font-extrabold tracking-[-0.03em] text-[#252525] sm:text-[30px]">{t.emptyTitle}</h2>
          <p className="mt-3 max-w-[510px] text-[15px] leading-6 text-[#6f6a67]">{t.emptyBody}</p>
          <Link className="mt-6 inline-flex w-fit items-center gap-2 rounded-xl bg-white px-5 py-3 text-sm font-bold text-[#f0521b] shadow-sm ring-1 ring-[#f4ded3] transition hover:bg-[#fff1e9]" href={`/${locale}/supplier/catalogue`}>
            {t.emptyAction}<ArrowRight className={`size-4 ${locale === 'ar' ? 'rotate-180' : ''}`} />
          </Link>
        </div>
        <div className="relative min-h-[250px] overflow-hidden lg:min-h-full">
          <Image alt="" className="object-contain object-center" fill sizes="(max-width: 1024px) 100vw, 55vw" src="/images/supplier-dashboard-coming-soon-transparent.png" />
        </div>
      </section>
    </SupplierPage>
  );
}
