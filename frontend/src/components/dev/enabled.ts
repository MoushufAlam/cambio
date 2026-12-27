/** The preview pages exist while developing and in builds made for testing, never in a normal production build. */
export const devPagesEnabled = () =>
  process.env.NODE_ENV !== "production" || process.env.NEXT_PUBLIC_DEV_PAGES === "1";
