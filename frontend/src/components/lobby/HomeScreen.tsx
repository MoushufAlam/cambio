import { CreateRoomForm } from "./CreateRoomForm";
import { JoinRoomForm } from "./JoinRoomForm";

export function HomeScreen() {
  return (
    <main className="mx-auto flex max-w-3xl flex-col gap-6 p-8">
      <h1 className="text-4xl font-bold">Cambio</h1>
      <p>A memory and bluffing card game for friends. Points only, lowest total wins.</p>
      <div className="grid gap-6 md:grid-cols-2">
        <CreateRoomForm />
        <JoinRoomForm />
      </div>
    </main>
  );
}
