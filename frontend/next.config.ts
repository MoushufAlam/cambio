import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  /* config options here */
  // The app is a client-driven game: pages are not cached server output.
  cacheComponents: false,
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
