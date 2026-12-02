import {
  Bookmark,
  Download,
  FastForward,
  Film,
  Gauge,
  HardDrive,
  Maximize2,
  Palette,
  Play,
  Radio,
  Search,
  Sliders,
  Smartphone,
  Sparkles,
  Subtitles,
} from "lucide-react";

const iconMap = {
  Bookmark,
  Download,
  FastForward,
  Film,
  Gauge,
  HardDrive,
  Maximize2,
  Palette,
  Play,
  Radio,
  Search,
  Sliders,
  Smartphone,
  Sparkles,
  Subtitles,
};

export function FeatureIcon({
  name,
  className = "h-5 w-5",
}: {
  name: string;
  className?: string;
}) {
  const IconComponent = iconMap[name as keyof typeof iconMap] ?? Film;
  return <IconComponent className={className} aria-hidden="true" />;
}
