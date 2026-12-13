import {
  Bookmark,
  Cast,
  Download,
  FastForward,
  Film,
  Gauge,
  HardDrive,
  Layers,
  Maximize2,
  Palette,
  Play,
  QrCode,
  Radio,
  Search,
  ShieldCheck,
  Sliders,
  Smartphone,
  Sparkles,
  Subtitles,
  Tv,
} from "lucide-react";

const iconMap = {
  Bookmark,
  Cast,
  Download,
  FastForward,
  Film,
  Gauge,
  HardDrive,
  Layers,
  Maximize2,
  Palette,
  Play,
  QrCode,
  Radio,
  Search,
  ShieldCheck,
  Sliders,
  Smartphone,
  Sparkles,
  Subtitles,
  Tv,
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
