import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // The build for the shared link (step 2.8) goes to its own folder, so it never overwrites the normal build.
  distDir: process.env.NEXT_DIST_DIR ?? ".next",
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
