import { AudioLines, Box, LayoutGrid, Orbit, type LucideIcon } from "lucide-react";
import VisualizerBars from "./VisualizerBars";

type Feature = {
  icon: LucideIcon;
  title: string;
  copy: string;
  details: string[];
};

const features: Feature[] = [
  {
    icon: AudioLines,
    title: "60fps Stereo Cava",
    copy: "Stereo frequency bars that move with the music, tuned for Nothing and Android audio capture.",
    details: ["Stereo channels", "60fps rendering", "Pill spectrum", "Live daemon"],
  },
  {
    icon: Orbit,
    title: "Iris reveals and 4 switchers",
    copy: "Circular wallpaper reveals plus four distinct motions for every mood.",
    details: ["Hex S-Curve", "Belt", "Orbit Arc", "Depth Deck"],
  },
  {
    icon: Box,
    title: "Spatial parallax and pywal",
    copy: "Gyroscope driven depth with accents pulled from the wallpaper you are wearing.",
    details: ["Gyroscope 3D", "Dynamic accent", "pywal extraction", "Depth layers"],
  },
  {
    icon: LayoutGrid,
    title: "Bento, Spotlight, widgets",
    copy: "Nothing style categories, math in the spotlight, and real external app widgets.",
    details: ["Bento categories", "Spotlight plus Math", "Resizable folders", "AppWidgetHost"],
  },
];

const shipping = ["v1.0.2 APK", "Live theme feed", "One tap .nori install", "Open source core"];

export default function Features() {
  return (
    <section id="features" className="section border-b border-silver/10">
      <div className="shell grid gap-12 lg:grid-cols-[minmax(0,0.8fr)_minmax(0,1.2fr)] lg:gap-16">
        <div className="flex flex-col gap-8 lg:sticky lg:top-24 lg:self-start">
          <h2 className="display-sm text-warm">Built to feel alive.</h2>
          <p className="copy text-sm">
            Four systems carry the home screen. Everything else follows.
          </p>

          <div className="panel flex flex-col gap-4 p-6">
            <p className="eyebrow">Now shipping</p>
            <ul className="flex flex-col gap-4">
              {shipping.map((item) => (
                <li
                  key={item}
                  className="flex items-start gap-4 font-mono text-[10px] leading-relaxed tracking-[0.12em] text-silver-faint uppercase"
                >
                  <span className="mt-2 h-2 w-2 shrink-0 bg-seafoam-dim" />
                  {item}
                </li>
              ))}
            </ul>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          {features.map((feature, index) => {
            const Icon = feature.icon;
            return (
              <article
                key={feature.title}
                className="panel flex flex-col gap-6 p-8 transition-colors duration-500 hover:border-seafoam-dim"
              >
                <div className="flex items-center justify-between gap-4">
                  <span className="eyebrow">{String(index + 1).padStart(2, "0")}</span>
                  {index === 0 ? (
                    <VisualizerBars bars={8} height={24} />
                  ) : (
                    <Icon size={20} strokeWidth={1.6} className="text-seafoam-dim" />
                  )}
                </div>

                <h3 className="font-display text-xl font-medium text-warm">{feature.title}</h3>

                <p className="text-sm leading-relaxed text-silver-dim">{feature.copy}</p>

                <ul className="flex flex-col gap-4 border-t border-silver/10 pt-6">
                  {feature.details.map((detail) => (
                    <li
                      key={detail}
                      className="font-mono text-[10px] tracking-[0.12em] text-silver-faint uppercase"
                    >
                      {detail}
                    </li>
                  ))}
                </ul>
              </article>
            );
          })}
        </div>
      </div>
    </section>
  );
}
