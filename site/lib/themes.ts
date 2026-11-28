import { THEMES_URL, WORKSHOP_API_URL } from "./constants";
import type { WorkshopTheme } from "./types";

function pickText(record: Record<string, unknown>, keys: string[]): string {
  for (const key of keys) {
    const value = record[key];
    if (typeof value === "string" && value.trim()) return value.trim();
    if (typeof value === "number") return String(value);
  }
  return "";
}

export function normalizeThemes(payload: unknown): WorkshopTheme[] {
  const root = (payload ?? {}) as Record<string, unknown>;
  const source = Array.isArray(payload)
    ? payload
    : root.themes ?? root.items ?? root.results ?? root.data;
  if (!Array.isArray(source)) return [];

  return source
    .map((entry) => {
      const item = (entry ?? {}) as Record<string, unknown>;
      const count = Number(pickText(item, ["downloads", "download_count", "downloadCount"]));
      const updated = Number(
        pickText(item, ["updated_at", "updatedAt", "created_at", "createdAt"]),
      );
      const rawAccent = pickText(item, ["accent_hex", "accentHex", "accent"]);
      const accent = /^#[0-9a-f]{6}$/i.test(rawAccent) ? rawAccent : "#8AB4F8";

      return {
        id: pickText(item, ["id", "_id", "themeId", "slug"]),
        title: pickText(item, ["title", "name", "riceName"]) || "Untitled rice",
        description: pickText(item, ["description", "desc", "subtitle"]),
        author:
          pickText(item, [
            "owner_username",
            "ownerUsername",
            "username",
            "githubUsername",
            "author",
          ]).replace(/^@/, "") || "creator",
        downloads: Number.isFinite(count) ? count : 0,
        accent,
        updatedAt: Number.isFinite(updated)
          ? updated > 0 && updated < 1e12
            ? updated * 1000
            : updated
          : 0,
        previewUrl:
          pickText(item, [
            "preview_url",
            "previewUrl",
            "screenshot_url",
            "screenshotUrl",
          ]) || null,
        noriUrl: pickText(item, ["nori_url", "noriUrl", "download_url", "downloadUrl"]) || null,
      } satisfies WorkshopTheme;
    })
    .filter((theme) => theme.id.length > 0);
}

export async function getThemes(signal?: AbortSignal): Promise<WorkshopTheme[]> {
  const response = await fetch(THEMES_URL, { signal, cache: "no-store" });
  if (!response.ok) throw new Error(`Theme feed returned ${response.status}`);
  return normalizeThemes(await response.json());
}

export const themeDownloadUrl = (id: string): string =>
  `${WORKSHOP_API_URL}/themes/${encodeURIComponent(id)}/download`;

export const formatCount = (value: number): string =>
  new Intl.NumberFormat("en-US").format(value);

export const slugify = (value: string): string =>
  value
    .toLowerCase()
    .replace(/[^a-z0-9._-]+/g, "-")
    .replace(/^-+|-+$/g, "") || "nori-theme";
