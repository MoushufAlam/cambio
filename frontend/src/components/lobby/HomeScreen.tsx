import { Logo } from "@/components/common/Logo";
import { CreateRoomForm } from "./CreateRoomForm";
import { HeroFan } from "./HeroFan";
import { JoinRoomForm } from "./JoinRoomForm";
import { MyRooms } from "./MyRooms";

export function HomeScreen() {
  return (
    <main className="mx-auto grid min-h-screen w-full max-w-6xl items-center gap-8 px-6 py-10 lg:grid-cols-[1.05fr_1fr]">
      <header className="rise flex flex-col items-center gap-5 text-center">
        <HeroFan />
        <h1 className="text-6xl sm:text-7xl">
          <Logo />
        </h1>
        <p className="max-w-md text-xl text-cream-200">
          Remember, bluff and stack. The card game for friends, right in your browser.
        </p>
        <p className="rounded-full bg-black/25 px-4 py-1 text-sm text-cream-200">
          2 to 8 players · Points only, lowest total wins
        </p>
      </header>
      <div className="rise flex flex-col gap-5" style={{ animationDelay: "0.12s" }}>
        <MyRooms />
        <CreateRoomForm />
        <JoinRoomForm />
      </div>
    </main>
  );
}
