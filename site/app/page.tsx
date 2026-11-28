import FaqSupport from "@/components/FaqSupport";
import Features from "@/components/Features";
import Hero from "@/components/Hero";
import Marketplace from "@/components/Marketplace";
import VideoShowcase from "@/components/VideoShowcase";

export default function Home() {
  return (
    <main>
      <Hero />
      <VideoShowcase />
      <Features />
      <Marketplace />
      <FaqSupport />
    </main>
  );
}
