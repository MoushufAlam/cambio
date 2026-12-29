import type { Metadata } from "next";
import Script from "next/script";
import { Fredoka, Geist_Mono, Lilita_One, Nunito } from "next/font/google";
import { DeviceGate } from "@/components/common/DeviceGate";
import { StoreProvider } from "@/store/StoreProvider";
import "./globals.css";

const fredoka = Fredoka({ variable: "--font-fredoka", subsets: ["latin"] });
const nunito = Nunito({ variable: "--font-nunito", subsets: ["latin"] });
const geistMono = Geist_Mono({ variable: "--font-geist-mono", subsets: ["latin"] });

// The lettering of the logo.
const lilita = Lilita_One({ variable: "--logo-lilita", weight: "400", subsets: ["latin"] });

export const metadata: Metadata = {
  title: "Cambio",
  description: "A card game for friends: memory, bluffing and quick hands.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html
      lang="en"
      className={`${fredoka.variable} ${nunito.variable} ${geistMono.variable} ${lilita.variable} h-full antialiased`}
    >
      <body className="min-h-full flex flex-col">
        <StoreProvider>
          <DeviceGate>{children}</DeviceGate>
        </StoreProvider>
        {/* The traditional card faces for the Classic look (CardMeister, public domain, D-062). */}
        <Script src="/vendor/cardmeister.min.js" strategy="afterInteractive" />
      </body>
    </html>
  );
}
