import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { TimeRing } from "./TimeRing";

const drain = (container: HTMLElement) =>
  container.querySelector<SVGElement>(".time-ring-left")?.style.getPropertyValue("--ring-time");

describe("step 3.5 the stack time ring", () => {
  it("R-STACK-07 drains over the time that is left, and later updates do not restart it", () => {
    const { container, rerender } = render(<TimeRing msLeft={5000} seconds={5} />);
    expect(drain(container)).toBe("5000ms");

    rerender(<TimeRing msLeft={3000} seconds={3} />);

    expect(drain(container)).toBe("5000ms");
    expect(screen.getByTestId("wait-seconds")).toHaveTextContent("3 s");
  });

  it("R-STACK-08 marks the look after a Jack as a different ring", () => {
    const { container } = render(<TimeRing msLeft={5000} seconds={5} look />);
    expect(container.querySelector(".time-ring")).toHaveAttribute("data-look");
  });
});
