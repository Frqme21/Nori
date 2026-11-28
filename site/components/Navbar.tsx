"use client";

import { Download, GitBranch, Menu, X } from "lucide-react";
import { useState } from "react";
import { APK_URL, GITHUB_REPO } from "@/lib/constants";

const sections = [
  { label: "Showcase", href: "#showcase" },
  { label: "Features", href: "#features" },
  { label: "Themes", href: "#marketplace" },
  { label: "FAQ", href: "#faq" },
];

const island = "flex h-12 items-center rounded-full border border-silver/15 bg-abyss";

export default function Navbar() {
  const [open, setOpen] = useState(false);

  return (
    <header className="fixed inset-x-0 top-0 z-50 pt-4">
      <nav
        aria-label="Primary navigation"
        className="shell flex items-center justify-between gap-4"
      >
        <a href="#top" className={`${island} gap-2 px-4`} aria-label="Nori home">
          <img src="/icon.svg" alt="" width={32} height={32} className="h-8 w-8" />
          <span className="font-display text-base font-medium tracking-tight text-warm">Nori</span>
          <span className="hidden font-mono text-[10px] uppercase tracking-[0.16em] text-silver-faint sm:inline">
            by Frqme21
          </span>
        </a>

        <div className={`${island} hidden gap-4 px-4 md:flex`}>
          {sections.map((section) => (
            <a key={section.href} href={section.href} className="nav-link">
              {section.label}
            </a>
          ))}
        </div>

        <div className={`${island} gap-2 px-2`}>
          <span className="hidden font-mono text-[10px] uppercase tracking-[0.16em] text-seafoam-dim lg:inline">
            v1.0.2
          </span>
          <a
            href={APK_URL}
            target="_blank"
            rel="noreferrer"
            aria-label="Download APK"
            className="btn h-11 min-h-11 w-11 rounded-full px-0 sm:w-auto sm:px-4"
          >
            <Download size={15} strokeWidth={2} />
            <span className="hidden sm:inline">Download APK</span>
          </a>
          <a
            href={GITHUB_REPO}
            target="_blank"
            rel="noreferrer"
            aria-label="Nori on GitHub"
            data-variant="quiet"
            className="btn h-11 min-h-11 w-11 rounded-full px-0 sm:w-auto sm:px-4"
          >
            <GitBranch size={15} strokeWidth={1.8} />
            <span className="hidden sm:inline">GitHub</span>
          </a>
          <button
            type="button"
            onClick={() => setOpen((value) => !value)}
            aria-expanded={open}
            aria-controls="mobile-nav"
            aria-label={open ? "Close navigation" : "Open navigation"}
            className="flex h-11 w-11 items-center justify-center rounded-full text-silver-dim transition-colors duration-300 hover:text-seafoam md:hidden"
          >
            {open ? <X size={18} /> : <Menu size={18} />}
          </button>
        </div>
      </nav>

      {open ? (
        <div id="mobile-nav" className="shell mt-4 md:hidden">
          <div className="flex flex-col gap-2 rounded-3xl border border-silver/15 bg-abyss p-4">
            {sections.map((section) => (
              <a
                key={section.href}
                href={section.href}
                onClick={() => setOpen(false)}
                className="nav-link"
              >
                {section.label}
              </a>
            ))}
          </div>
        </div>
      ) : null}
    </header>
  );
}
