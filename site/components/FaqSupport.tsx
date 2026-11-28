import { ArrowUpRight, GitBranch, Heart, Plus } from "lucide-react";
import { GITHUB_REPO, KOFI_URL } from "@/lib/constants";

const faqs = [
  {
    question: "Why is Nori sideload only?",
    answer:
      "Google Play needs a developer account and a signed release. Nori ships as an APK while that one time fee is being covered.",
  },
  {
    question: "What travels inside a .nori file?",
    answer:
      "It is a portable dotfile archive. Icons, wallpapers, colors, margins, and widget layout move together in one file.",
  },
];

export default function FaqSupport() {
  return (
    <section id="faq" className="section light-section">
      <div className="shell grid gap-12 lg:grid-cols-[minmax(0,1.2fr)_minmax(0,0.8fr)] lg:gap-16">
        <div className="flex flex-col gap-8">
          <p className="eyebrow">04 / FAQ and support</p>
          <h2 className="display-sm">Good to know.</h2>

          <div className="flex flex-col border-t border-ink/15">
            {faqs.map((faq) => (
              <details key={faq.question} className="group border-b border-ink/15">
                <summary className="flex min-h-14 cursor-pointer list-none items-center justify-between gap-4 py-6 text-left font-display text-base text-ink">
                  <span>{faq.question}</span>
                  <Plus
                    size={16}
                    strokeWidth={1.8}
                    className="shrink-0 transition-transform duration-500 ease-glide group-open:rotate-45"
                  />
                </summary>
                <p className="pb-6 pr-16 text-sm leading-relaxed text-ink/70">{faq.answer}</p>
              </details>
            ))}
          </div>
        </div>

        <div className="flex flex-col gap-8">
          <a
            href={KOFI_URL}
            target="_blank"
            rel="noreferrer"
            className="flex min-h-[340px] flex-col justify-between gap-8 border border-ink/15 bg-paper-deep p-8"
          >
            <div className="flex items-start justify-between gap-4">
              <span className="eyebrow">Support</span>
              <Heart size={20} strokeWidth={1.8} className="text-seafoam-dim" />
            </div>

            <div className="flex flex-col gap-4">
              <p className="font-display text-[clamp(2.5rem,6vw,4rem)] leading-none">$25</p>
              <p className="copy max-w-xs text-sm">
                One time Google Play Developer fee. It unlocks a store listing for everyone.
              </p>
            </div>

            <span className="inline-flex min-h-11 items-center justify-center gap-2 bg-ink px-6 font-mono text-[11px] font-semibold uppercase tracking-[0.14em] text-paper">
              Support on Ko-fi
              <ArrowUpRight size={15} />
            </span>
          </a>

          <div className="flex flex-col gap-4 border border-ink/15 p-6">
            <p className="eyebrow">Prefer GitHub?</p>
            <a href={GITHUB_REPO} target="_blank" rel="noreferrer" className="light-link w-fit">
              Read the source
              <ArrowUpRight size={15} />
            </a>
          </div>
        </div>
      </div>

      <footer className="shell mt-16 flex flex-col gap-4 border-t border-ink/15 pt-8 text-xs text-ink/60 sm:flex-row sm:items-center sm:justify-between">
        <p>Nori Launcher by Frqme21. Built for the way you use your phone.</p>
        <div className="flex items-center gap-2">
          <a
            href={GITHUB_REPO}
            target="_blank"
            rel="noreferrer"
            aria-label="Nori on GitHub"
            className="flex h-11 w-11 items-center justify-center border border-ink/15 transition-colors duration-300 hover:text-seafoam-dim"
          >
            <GitBranch size={17} strokeWidth={1.8} />
          </a>
          <a href="#top" className="light-link">
            Back to top
          </a>
        </div>
      </footer>
    </section>
  );
}
