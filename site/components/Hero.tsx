import { ArrowDown, Download } from "lucide-react";
import { APK_URL } from "@/lib/constants";
import VisualizerBars from "./VisualizerBars";

const notes = [
  { label: "Version", value: "v1.0.2" },
  { label: "Platform", value: "Android" },
  { label: "Themes", value: ".nori files" },
];

export default function Hero() {
  return (
    <section
      id="top"
      className="section flex min-h-[100svh] flex-col justify-center border-b border-silver/10 pt-32"
    >
      <div className="shell flex flex-col gap-16 lg:flex-row lg:items-end lg:justify-between">
        <div className="flex max-w-3xl flex-col gap-8">
          <div className="flex items-center gap-4">
            <img src="/icon.svg" alt="" width={64} height={64} className="h-16 w-16" />
            <p className="eyebrow">Nori Launcher</p>
          </div>

          <h1 className="display text-warm">Your home, sculpted.</h1>

          <p className="copy text-base">Motion, color, portable themes.</p>

          <div className="flex flex-wrap items-center gap-4">
            <a href={APK_URL} target="_blank" rel="noreferrer" className="btn">
              <Download size={16} strokeWidth={2} />
              Download APK
            </a>
            <a href="#marketplace" className="btn" data-variant="quiet">
              Browse themes
              <ArrowDown size={16} />
            </a>
          </div>
        </div>

        <div className="flex w-full max-w-sm flex-col gap-4 border-t border-silver/10 pt-8 lg:w-auto">
          <div className="flex items-center justify-between gap-4">
            <p className="eyebrow">Release notes</p>
            <VisualizerBars bars={10} height={24} />
          </div>
          {notes.map((note) => (
            <div
              key={note.label}
              className="flex items-center justify-between gap-4 border-b border-silver/10 pb-4"
            >
              <span className="font-mono text-[10px] uppercase tracking-[0.2em] text-silver-faint">
                {note.label}
              </span>
              <span className="text-sm text-silver">{note.value}</span>
            </div>
          ))}
          <a href="#showcase" className="nav-link w-fit">
            See it in motion
            <ArrowDown size={15} />
          </a>
        </div>
      </div>
    </section>
  );
}
