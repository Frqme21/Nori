"use client";

import { Pause, Play } from "lucide-react";
import { useEffect, useRef, useState } from "react";

export default function VideoShowcase() {
  const videoRef = useRef<HTMLVideoElement>(null);
  const [ready, setReady] = useState(false);
  const [playing, setPlaying] = useState(false);
  const [reduced, setReduced] = useState(false);

  useEffect(() => {
    const query = window.matchMedia("(prefers-reduced-motion: reduce)");
    const sync = () => setReduced(query.matches);
    sync();
    query.addEventListener("change", sync);
    return () => query.removeEventListener("change", sync);
  }, []);

  function togglePlayback() {
    const video = videoRef.current;
    if (!video) return;
    if (video.paused) {
      void video.play().catch(() => setPlaying(false));
    } else {
      video.pause();
    }
  }

  return (
    <section id="showcase" className="section border-b border-silver/10">
      <div className="shell flex flex-col gap-8">
        <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
          <div className="flex flex-col gap-4">
            <p className="eyebrow">01 / Showcase</p>
            <h2 className="display-sm text-warm">Nori in motion.</h2>
          </div>
          <p className="copy max-w-md text-sm">
            The launcher, the transitions, and the details between them.
          </p>
        </div>

        <div className="panel relative mx-auto aspect-[9/20] w-full max-w-[360px] overflow-hidden bg-abyss">
          {!reduced ? (
            <video
              ref={videoRef}
              src="/nori.mp4"
              autoPlay
              muted
              loop
              playsInline
              preload="metadata"
              onCanPlay={() => setReady(true)}
              onPlay={() => setPlaying(true)}
              onPause={() => setPlaying(false)}
              className="showcase-video absolute inset-0 h-full w-full object-contain"
            />
          ) : null}

          {!reduced && !ready ? (
            <div className="absolute inset-0 flex flex-col items-center justify-center gap-4 bg-abyss">
              <img src="/icon.svg" alt="" width={64} height={64} className="h-16 w-16" />
              <p className="eyebrow">Preparing preview</p>
            </div>
          ) : null}

          {reduced ? (
            <div className="showcase-static absolute inset-0 flex-col items-center justify-center gap-4 bg-abyss">
              <img src="/icon.svg" alt="Nori" width={64} height={64} className="h-16 w-16" />
              <p className="eyebrow">Static preview</p>
            </div>
          ) : null}

          {!reduced ? (
            <button
              type="button"
              onClick={togglePlayback}
              aria-label={playing ? "Pause showcase video" : "Play showcase video"}
              className="absolute bottom-4 right-4 flex h-11 w-11 items-center justify-center border border-silver/20 bg-abyss-deep text-warm transition-colors duration-300 hover:border-seafoam hover:text-seafoam"
            >
              {playing ? <Pause size={16} /> : <Play size={16} />}
            </button>
          ) : null}
        </div>
      </div>
    </section>
  );
}
