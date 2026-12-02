import { productFeatures } from "@/config/product";
import { FeatureIcon } from "@/components/sections/FeatureIcon";
import {
  InteractiveCard,
  Reveal,
  StaggerGroup,
  StaggerItem,
} from "@/components/motion/MotionPrimitives";
import type { ProductFeature } from "@/types";

const categoryTitles: Record<ProductFeature["category"], string> = {
  discovery: "Streaming & Discovery",
  player: "Advanced Media Player",
  downloads: "Offline Download Manager",
  anime: "Anime Experience",
  personalization: "Personalization",
  platform: "Android Platform",
};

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
      <StaggerGroup className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
        {list.map((feature) => (
          <StaggerItem key={feature.id} className="h-full">
            <InteractiveCard className="h-full">
              <article className="h-full rounded-card border border-border bg-surface-elevated p-6 transition-colors duration-150 hover:border-accent/40 hover:shadow-sm">
                <div className="flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                  <FeatureIcon name={feature.iconName} />
                </div>
                <h3 className="mt-4 text-lg font-semibold text-text-primary">{feature.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-text-secondary">
                  {feature.description}
                </p>
                {feature.qualification && (
                  <p className="mt-2.5 text-xs text-text-muted">{feature.qualification}</p>
                )}
              </article>
            </InteractiveCard>
          </StaggerItem>
        ))}
      </StaggerGroup>
    );
  }

  const categories = Object.keys(categoryTitles) as ProductFeature["category"][];

  return (
    <div className="space-y-14">
      {categories.map((category) => {
        const items = productFeatures.filter((f) => f.category === category);
        if (items.length === 0) return null;
        return (
          <section key={category} aria-labelledby={`cat-${category}`}>
            <Reveal>
              <h2
                id={`cat-${category}`}
                className="text-2xl font-semibold tracking-tight text-text-primary"
              >
                {categoryTitles[category]}
              </h2>
            </Reveal>
            <StaggerGroup className="mt-6 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
              {items.map((feature) => (
                <StaggerItem key={feature.id} className="h-full">
                  <InteractiveCard className="h-full">
                    <article className="h-full rounded-card border border-border bg-surface-elevated p-6 transition-colors duration-150 hover:border-accent/40 hover:shadow-sm">
                      <div className="flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                        <FeatureIcon name={feature.iconName} />
                      </div>
                      <h3 className="mt-4 text-lg font-semibold text-text-primary">
                        {feature.title}
                      </h3>
                      <p className="mt-2 text-sm leading-relaxed text-text-secondary">
                        {feature.description}
                      </p>
                      {feature.qualification && (
                        <p className="mt-2.5 text-xs text-text-muted">{feature.qualification}</p>
                      )}
                    </article>
                  </InteractiveCard>
                </StaggerItem>
              ))}
            </StaggerGroup>
          </section>
        );
      })}
    </div>
  );
}
