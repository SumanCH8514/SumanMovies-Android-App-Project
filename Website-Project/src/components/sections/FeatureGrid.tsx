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

function FeatureItem({
  feature,
  delaySeconds = 0,
}: {
  feature: ProductFeature;
  delaySeconds?: number;
}) {
  return (
    <div
      className="neon-card-border h-full transition-transform duration-300 hover:-translate-y-1"
      style={{ "--neon-delay": `${delaySeconds}s` } as React.CSSProperties}
    >
      <article className="neon-card-inner flex h-full flex-col justify-between p-5 sm:p-6">
        <div>
          <div className="flex h-10 w-10 items-center justify-center rounded-full border border-border bg-surface text-text-primary">
            <FeatureIcon name={feature.iconName} className="h-[18px] w-[18px]" />
          </div>
          <h3 className="mt-4 font-display text-base font-semibold tracking-tight text-text-primary sm:text-lg">
            {feature.title}
          </h3>
          <p className="mt-2 text-sm leading-relaxed text-text-secondary">
            {feature.description}
          </p>
        </div>
        {feature.qualification && (
          <p className="mt-3 text-xs text-text-muted">{feature.qualification}</p>
        )}
      </article>
    </div>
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
      <StaggerGroup className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {list.map((feature, idx) => (
          <StaggerItem key={feature.id} className="h-full">
            <FeatureItem feature={feature} delaySeconds={idx * -1.1} />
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
                className="font-display text-xl font-semibold tracking-tight text-text-primary sm:text-2xl"
              >
                {categoryTitles[category]}
              </h2>
            </Reveal>
            <StaggerGroup className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {items.map((feature, idx) => (
                <StaggerItem key={feature.id} className="h-full">
                  <FeatureItem feature={feature} delaySeconds={idx * -1.1} />
                </StaggerItem>
              ))}
            </StaggerGroup>
          </section>
        );
      })}
    </div>
  );
}
