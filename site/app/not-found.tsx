import { ArrowLeft, Download } from "lucide-react";
import Link from "next/link";
import { APK_URL } from "@/lib/constants";

export default function NotFound() {
  return (
    <main className="section flex min-h-screen items-center justify-center">
      <div className="shell flex max-w-xl flex-col items-center gap-8 text-center">
        <img src="/icon.svg" alt="Nori" width={64} height={64} className="h-16 w-16" />
        <p className="eyebrow">404 / Page not found</p>
        <h1 className="display text-warm">Nothing here yet.</h1>
        <p className="copy text-sm">
          This page drifted out of orbit. Head back to the launcher or grab the latest APK.
        </p>
        <div className="flex flex-wrap items-center justify-center gap-4">
          <Link href="/" className="btn">
            <ArrowLeft size={15} />
            Back home
          </Link>
          <a href={APK_URL} target="_blank" rel="noreferrer" className="btn" data-variant="quiet">
            <Download size={15} />
            Download APK
          </a>
        </div>
      </div>
    </main>
  );
}
