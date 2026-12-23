import { useEffect, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import { ArrowUp, Zap } from "lucide-react";
import { SystemProvider, useSystem } from "./system/SystemContext";
import Navbar from "./components/Navbar";
import Hero from "./components/Hero";
import ControlCenter from "./components/ControlCenter";
import GameSpace from "./components/GameSpace";
import FireFreeLab from "./components/FireFreeLab";
import AriaChat from "./components/AriaChat";
import Profiles from "./components/Profiles";
import Terminal from "./components/Terminal";
import BuildGuide from "./components/BuildGuide";
import ConnectGuide from "./components/ConnectGuide";
import Superpoderes from "./components/Superpoderes";
import Faq from "./components/Faq";
import Footer from "./components/Footer";
import ApkBanner from "./components/ApkDownload";

function Toast() {
  const sys = useSystem();
  return (
    <div className="pointer-events-none fixed inset-x-0 bottom-6 z-50 flex justify-center px-4">
      <AnimatePresence>
        {sys.toast && (
          <motion.div
            key={sys.toast.id}
            initial={{ opacity: 0, y: 18, scale: .96 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: .97 }}
            transition={{ type: "spring", stiffness: 420, damping: 30 }}
            className="pointer-events-auto flex items-center gap-2.5 rounded-2xl border border-mint/30 bg-carbon-900/95 px-4 py-3 shadow-[0_18px_50px_rgba(0,0,0,.6),0_0_30px_rgba(61,220,132,.12)] backdrop-blur-xl"
            role="status"
          >
            <span className="flex h-6 w-6 items-center justify-center rounded-lg bg-mint/15"><Zap size={13} className="text-mint" /></span>
            <span className="text-[12px] font-medium text-silver-100">{sys.toast.text}</span>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

function BackToTop() {
  const [show, setShow] = useState(false);
  useEffect(() => {
    const onScroll = () => setShow(window.scrollY > 480);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);
  return (
    <AnimatePresence>
      {show && (
        <motion.a
          href="#top"
          initial={{ opacity: 0, scale: .6 }}
          animate={{ opacity: 1, scale: 1 }}
          exit={{ opacity: 0, scale: .6 }}
          className="fixed bottom-6 right-5 z-40 flex h-12 w-12 items-center justify-center rounded-2xl border border-carbon-600 bg-carbon-850/90 text-silver-300 shadow-[0_12px_36px_rgba(0,0,0,.5)] backdrop-blur-lg transition-colors hover:border-mint/40 hover:text-mint"
          aria-label="Volver arriba"
        >
          <ArrowUp size={18} />
        </motion.a>
      )}
    </AnimatePresence>
  );
}

export default function App() {
  return (
    <SystemProvider>
      <Navbar />
      <main>
        <Hero />
        <ApkBanner />
        <ControlCenter />
        <GameSpace />
        <FireFreeLab />
        <AriaChat />
        <Profiles />
        <Terminal />
        <ConnectGuide />
        <BuildGuide />
        <Superpoderes />
        <Faq />
      </main>
      <Footer />
      <Toast />
      <BackToTop />
    </SystemProvider>
  );
}
