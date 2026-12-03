"use client";

import { ArrowRight, Check, LockKeyhole } from "lucide-react";
import Image from "next/image";
import Link from "next/link";
import { useTranslations } from "next-intl";
import { useState } from "react";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import styles from "./OrganizationTypeSelector.module.css";

const profiles = [
  {
    type: "supplier",
    image: "/images/supplier-onboarding-warehouse-v2.png",
    imageWidth: 1672,
    imageHeight: 941,
  },
  {
    type: "establishment",
    image: "/images/establishment-onboarding-restaurant-v2.png",
    imageWidth: 1536,
    imageHeight: 1024,
  },
] as const;

export function OrganizationTypeSelector({ locale }: { locale: Locale }) {
  const onboarding = useTranslations("onboarding");
  const [selectedType, setSelectedType] = useState<(typeof profiles)[number]["type"]>("supplier");
  const selectedPath = selectedType === "supplier" ? "/onboarding/supplier" : "/onboarding/establishment";

  return (
    <section className={styles.selection}>
      <header className={styles.heading}>
        <h1>{onboarding("choiceTitle")}</h1>
        <p>{onboarding("choiceDescription")}</p>
      </header>

      <div className={styles.grid}>
        {profiles.map((profile) => {
          const selected = selectedType === profile.type;
          const titleKey = profile.type === "supplier" ? "supplierChoiceTitle" : "establishmentChoiceTitle";
          const descriptionKey = profile.type === "supplier" ? "supplierChoiceDescription" : "establishmentChoiceDescription";
          const benefitPrefix = profile.type === "supplier" ? "supplierBenefit" : "establishmentBenefit";

          return (
            <label className={`${styles.card} ${selected ? styles.selected : ""}`} key={profile.type}>
              <input
                checked={selected}
                name="organizationType"
                onChange={() => setSelectedType(profile.type)}
                type="radio"
                value={profile.type}
              />
              <span className={styles.radio} aria-hidden="true" />
              <span className={styles.artwork}>
                <Image
                  alt=""
                  height={profile.imageHeight}
                  priority
                  src={profile.image}
                  width={profile.imageWidth}
                />
              </span>
              <h2>{onboarding(titleKey)}</h2>
              <p>{onboarding(descriptionKey)}</p>
              <ul>
                {[1, 2, 3].map((number) => (
                  <li key={number}>
                    <Check aria-hidden="true" />
                    {onboarding(`${benefitPrefix}${number}`)}
                  </li>
                ))}
              </ul>
            </label>
          );
        })}
      </div>

      <div className={styles.actions}>
        <button disabled type="button">{onboarding("back")}</button>
        <Link href={getLocalizedPath(locale, selectedPath)} prefetch>
          {onboarding("continue")}
          <ArrowRight aria-hidden="true" />
        </Link>
      </div>
      <p className={styles.securityNote}><LockKeyhole aria-hidden="true" />{onboarding("securityNote")}</p>
    </section>
  );
}
