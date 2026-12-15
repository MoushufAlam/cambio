import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import { DeviceGate } from "@/components/common/DeviceGate";
import { StoreProvider } from "@/store/StoreProvider";
import "./globals.css";

const geistSans = Geist({ variable: "--font-geist-sans", subsets: ["latin"] });
const geistMono = Geist_Mono({ variable: "--font-geist-mono", subsets: ["latin"] });

export const metadata: Metadata = {
  title: "Cambio",
  description: "A card game for friends: memory, bluffing and quick hands.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en" className={`${geistSans.variable} ${geistMono.variable} h-full antialiased`}>
      <body className="min-h-full flex flex-col">
        <StoreProvider>
          <DeviceGate>{children}</DeviceGate>
        </StoreProvider>
      </body>
    </html>
  );
}
