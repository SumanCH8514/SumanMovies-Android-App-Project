import { productFeatures } from "@/config/product";
import { FeatureIcon } from "@/components/sections/FeatureIcon";
import { Reveal, StaggerGroup, StaggerItem } from "@/components/motion/MotionPrimitives";
import type { ProductFeature } from "@/types";

const categoryTitles: Record<ProductFeature["category"], string> = {
  discovery: "Streaming & Discovery",
  player: "Advanced Media Player",
  downloads: "Offline Download Manager",
  anime: "Anime Experience",
  personalization: "Personalization",
  platform: "Android Platform",
};

function FeatureItem({ feature }: { feature: ProductFeature }) {
  return (
    <article className="flex h-full flex-col justify-between bg-surface-elevated p-5 sm:p-6">
      <div>
        <div className="flex items-center gap-2.5">
          <span className="text-accent">
            <FeatureIcon name={feature.iconName} className="h-[18px] w-[18px]" />
          </span>
          <h3 className="text-base font-semibold text-text-primary">{feature.title}</h3>
        </div>
        <p className="mt-2.5 text-sm leading-relaxed text-text-secondary">{feature.description}</p>
      </div>
      {feature.qualification && (
        <p className="mt-3 text-xs text-text-muted">{feature.qualification}</p>
      )}
    </article>
  );
}

export function FeatureGrid({
  grouped = false,
  limit,
}: {
  grouped?: boolean;
  limit?: number;
}) {
  if (!grouped) {
    const list = typeof limit === "number" ? productFeatures.slice(0, limit) : productFeatures;
    return (
      <StaggerGroup className="grid grid-cols-1 gap-px overflow-hidden rounded-card border border-border bg-border sm:grid-cols-2 lg:grid-cols-3">
        {list.map((feature) => (
          <StaggerItem key={feature.id} className="h-full">
            <FeatureItem feature={feature} />
          </StaggerItem>
        ))}
      </StaggerGroup>
    );
  }

  const categories = Object.keys(categoryTitles) as ProductFeature["category"][];

  return (
    <div className="space-y-12">
      {categories.map((category) => {
        const items = productFeatures.filter((f) => f.category === category);
        if (items.length === 0) return null;
        return (
          <section key={category} aria-labelledby={`cat-${category}`}>
            <Reveal>
              <h2
                id={`cat-${category}`}
                className="text-xl font-semibold tracking-tight text-text-primary sm:text-2xl"
              >
                {categoryTitles[category]}
              </h2>
            </Reveal>
            <StaggerGroup className="mt-5 grid grid-cols-1 gap-px overflow-hidden rounded-card border border-border bg-border sm:grid-cols-2 lg:grid-cols-3">
              {items.map((feature) => (
                <StaggerItem key={feature.id} className="h-full">
                  <FeatureItem feature={feature} />
                </StaggerItem>
              ))}
            </StaggerGroup>
          </section>
        );
      })}
    </div>
  );
}
