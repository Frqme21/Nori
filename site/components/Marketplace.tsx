"use client";

import { ArrowDownToLine, Download, RefreshCw, Search, X } from "lucide-react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { formatCount, getThemes, slugify, themeDownloadUrl } from "@/lib/themes";
import type { WorkshopTheme } from "@/lib/types";
import VisualizerBars from "./VisualizerBars";

type Filter = "latest" | "popular";

const filters: { id: Filter; label: string }[] = [
  { id: "latest", label: "Latest" },
  { id: "popular", label: "Popular" },
];

export default function Marketplace() {
  const [themes, setThemes] = useState<WorkshopTheme[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState<Filter>("latest");
  const [busyId, setBusyId] = useState<string | null>(null);
  const [notice, setNotice] = useState("");
  const [reload, setReload] = useState(0);
  const mountedRef = useRef(true);
  const cleanupsRef = useRef<Set<() => void>>(new Set());

  useEffect(() => {
    mountedRef.current = true;
    const cleanups = cleanupsRef.current;
    return () => {
      mountedRef.current = false;
      cleanups.forEach((cleanup) => cleanup());
      cleanups.clear();
    };
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");

    getThemes(controller.signal)
      .then((items) => {
        if (!controller.signal.aborted) setThemes(items);
      })
      .catch((reason: unknown) => {
        if (controller.signal.aborted) return;
        if ((reason as Error)?.name !== "AbortError") {
          setError("The theme feed is unreachable right now. Try again.");
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });

    return () => controller.abort();
  }, [reload]);

  const visibleThemes = useMemo(() => {
    const needle = query.trim().toLowerCase();
    const matched = themes.filter((theme) => {
      if (!needle) return true;
      return [theme.title, theme.author, theme.description]
        .join(" ")
        .toLowerCase()
        .includes(needle);
    });

    return [...matched].sort((a, b) => {
      if (filter === "popular") {
        return b.downloads - a.downloads || b.updatedAt - a.updatedAt;
      }
      return b.updatedAt - a.updatedAt;
    });
  }, [themes, query, filter]);

  const downloadTheme = useCallback(
    async (theme: WorkshopTheme) => {
      if (!theme.noriUrl || busyId !== null) return;
      setBusyId(theme.id);
      setNotice("");

      await fetch(themeDownloadUrl(theme.id), { method: "POST" }).catch(() => undefined);

      try {
        const response = await fetch(theme.noriUrl);
        if (!response.ok) throw new Error(`File returned ${response.status}`);

        const blob = await response.blob();
        const objectUrl = URL.createObjectURL(blob);
        const anchor = document.createElement("a");
        anchor.href = objectUrl;
        anchor.download = `${slugify(theme.title)}.nori`;
        document.body.appendChild(anchor);
        anchor.click();
        anchor.remove();

        let timer = 0;
        const release = () => {
          window.clearTimeout(timer);
          URL.revokeObjectURL(objectUrl);
          cleanupsRef.current.delete(release);
        };
        cleanupsRef.current.add(release);
        timer = window.setTimeout(release, 1000);

        if (mountedRef.current) setNotice(`Downloading ${theme.title}.`);
      } catch {
        const anchor = document.createElement("a");
        anchor.href = theme.noriUrl;
        anchor.target = "_blank";
        anchor.rel = "noreferrer";
        document.body.appendChild(anchor);
        anchor.click();
        anchor.remove();

        if (mountedRef.current) setNotice("Opened the .nori file in a new tab.");
      } finally {
        if (mountedRef.current) setBusyId(null);
      }
    },
    [busyId],
  );

  return (
    <section id="marketplace" className="section border-b border-silver/10">
      <div className="shell flex flex-col gap-8">
        <div className="flex flex-col gap-8 border-b border-silver/10 pb-8 md:flex-row md:items-end md:justify-between">
          <div className="flex max-w-2xl flex-col gap-4">
            <p className="eyebrow">03 / Theme Marketplace</p>
            <h2 className="display-sm text-warm">Live rices, one tap away.</h2>
            <p className="copy text-sm">
              Browse community setups and drop a .nori file straight into Nori.
            </p>
          </div>

          <div className="flex items-center gap-4">
            <span className="tag">
              <span className="h-2 w-2 bg-seafoam" aria-hidden="true" />
              Live feed
              <VisualizerBars bars={8} height={16} />
            </span>
            <button
              type="button"
              onClick={() => setReload((value) => value + 1)}
              aria-label="Refresh themes"
              className="flex h-11 w-11 items-center justify-center border border-silver/15 text-silver-dim transition-colors duration-300 hover:text-seafoam"
            >
              <RefreshCw size={16} />
            </button>
          </div>
        </div>

        <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <label className="flex min-h-12 flex-1 items-center gap-4 border border-silver/15 bg-abyss px-4">
            <Search size={16} className="shrink-0 text-silver-faint" aria-hidden="true" />
            <input
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="Search by name, creator, or note"
              aria-label="Search themes"
              className="field min-w-0 flex-1 border-0 bg-transparent px-0"
            />
            {query ? (
              <button
                type="button"
                onClick={() => setQuery("")}
                aria-label="Clear search"
                className="flex h-11 w-11 shrink-0 items-center justify-center text-silver-faint transition-colors duration-300 hover:text-seafoam"
              >
                <X size={16} />
              </button>
            ) : null}
          </label>

          <div className="flex items-center gap-2" role="group" aria-label="Sort themes">
            {filters.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => setFilter(item.id)}
                aria-pressed={filter === item.id}
                data-variant={filter === item.id ? undefined : "quiet"}
                className="btn"
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>

        <div className="min-h-6 font-mono text-[10px] uppercase tracking-[0.16em] text-silver-faint" aria-live="polite">
          {notice ||
            (loading
              ? "Reading the live feed"
              : `${visibleThemes.length} setup${visibleThemes.length === 1 ? "" : "s"} in view`)}
        </div>

        {error ? (
          <div className="panel flex min-h-[280px] flex-col items-center justify-center gap-4 p-8 text-center">
            <p className="font-display text-xl text-warm">The feed went quiet.</p>
            <p className="copy max-w-sm text-sm">{error}</p>
            <button
              type="button"
              onClick={() => setReload((value) => value + 1)}
              className="btn"
            >
              <RefreshCw size={15} />
              Retry
            </button>
          </div>
        ) : loading ? (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-hidden="true">
            {Array.from({ length: 6 }).map((_, index) => (
              <div key={index} className="panel flex flex-col gap-4 p-6">
                <div className="aspect-video bg-abyss-deep" />
                <div className="h-5 w-2/3 bg-hull" />
                <div className="h-3 w-1/3 bg-hull" />
                <div className="h-3 w-full bg-hull" />
                <div className="h-12 bg-hull" />
              </div>
            ))}
          </div>
        ) : visibleThemes.length === 0 ? (
          <div className="panel flex min-h-[280px] flex-col items-center justify-center gap-4 p-8 text-center">
            <Search size={24} className="text-silver-faint" />
            <p className="font-display text-xl text-warm">No setups found.</p>
            <p className="copy text-sm">Try a different name or creator.</p>
          </div>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {visibleThemes.map((theme) => (
              <article
                key={theme.id}
                className="panel flex flex-col overflow-hidden transition-colors duration-500 hover:border-seafoam-dim"
              >
                <div className="relative aspect-video overflow-hidden border-b border-silver/10 bg-abyss-deep">
                  {theme.previewUrl ? (
                    <img
                      src={theme.previewUrl}
                      alt={`${theme.title} preview`}
                      loading="lazy"
                      className="h-full w-full object-contain"
                    />
                  ) : (
                    <div className="flex h-full w-full items-center justify-center bg-abyss">
                      <img src="/icon.svg" alt="" width={64} height={64} className="h-16 w-16" />
                    </div>
                  )}
                </div>

                <div className="flex flex-1 flex-col gap-4 p-6">
                  <div className="flex items-start justify-between gap-4">
                    <div className="flex min-w-0 flex-col gap-2">
                      <h3 className="font-display truncate text-lg font-medium text-warm">
                        {theme.title}
                      </h3>
                      <p className="font-mono text-[11px] text-seafoam-dim">@{theme.author}</p>
                    </div>
                    <span className="flex min-h-11 shrink-0 items-center gap-2 border border-silver/10 px-4 text-xs tabular-nums text-silver-dim">
                      <Download size={13} aria-hidden="true" />
                      {formatCount(theme.downloads)}
                    </span>
                  </div>

                  <p className="line-clamp-3 text-sm leading-relaxed text-silver-dim">
                    {theme.description || "A community setup ready to apply."}
                  </p>

                  <button
                    type="button"
                    onClick={() => void downloadTheme(theme)}
                    disabled={!theme.noriUrl || busyId !== null}
                    aria-busy={busyId === theme.id}
                    className="btn mt-auto w-full"
                  >
                    <ArrowDownToLine size={15} />
                    {busyId === theme.id ? "Preparing download" : "Download .nori"}
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}
