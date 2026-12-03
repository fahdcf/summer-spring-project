import { ClipboardList, ShoppingCart, Store } from "lucide-react";
import Link from "next/link";

import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { SupplierPage, SupplierPageHero } from "@/components/portal/supplier/SupplierPageLayout";

const copy = {
  fr: { title: "Bienvenue dans votre espace établissement", body: "Parcourez les catalogues des fournisseurs, préparez vos achats et suivez vos commandes.",
    marketplace: "Parcourir la marketplace", cart: "Voir votre panier", orders: "Suivre vos commandes" },
  en: { title: "Welcome to your establishment workspace", body: "Browse supplier catalogues, prepare purchases and track your orders.",
    marketplace: "Browse the marketplace", cart: "View your cart", orders: "Track your orders" },
  ar: { title: "مرحباً بك في مساحة مؤسستك", body: "تصفح كتالوجات الموردين وحضّر مشترياتك وتابع طلباتك.",
    marketplace: "تصفح السوق", cart: "عرض السلة", orders: "متابعة الطلبات" },
} satisfies Record<Locale, Record<string, string>>;

export function EstablishmentDashboard({ locale }: { locale: Locale }) {
  const t = copy[locale];
  const links = [
    { label: t.marketplace, path: "/establishment/marketplace", Icon: Store },
    { label: t.cart, path: "/establishment/cart", Icon: ShoppingCart },
    { label: t.orders, path: "/establishment/orders", Icon: ClipboardList },
  ];
  return (
    <SupplierPage>
      <SupplierPageHero description={t.body} illustrationSrc="/images/establishment-dashboard.png" orange title={t.title} />
      <div className="mt-6 grid gap-4 sm:grid-cols-3">
        {links.map(({ label, path, Icon }) => (
          <Link key={path} href={getLocalizedPath(locale, path)}
            className="flex items-center gap-3 rounded-xl border border-[#eee7e1] bg-white p-5 font-bold text-[#a43b15] hover:bg-[#fff1e9]">
            <Icon className="size-5" />{label}
          </Link>
        ))}
      </div>
    </SupplierPage>
  );
}
