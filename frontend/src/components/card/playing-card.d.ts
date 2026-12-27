import "react";

declare module "react" {
  namespace JSX {
    interface IntrinsicElements {
      "playing-card": React.HTMLAttributes<HTMLElement> & { cid: string; class?: string };
    }
  }
}
