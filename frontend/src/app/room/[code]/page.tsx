import { RoomPage } from "@/components/lobby/RoomPage";

export default async function Room({ params }: PageProps<"/room/[code]">) {
  const { code } = await params;
  return <RoomPage code={code.toUpperCase()} />;
}
