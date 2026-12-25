import type { Metadata } from "next";
import { Suspense } from "react";
import { MessageDetailView } from "@/features/messages/components/message-detail-view";

export const metadata: Metadata = { title: "Message" };

export default function MessagePage() {
  return (
    <Suspense fallback={null}>
      <MessageDetailView />
    </Suspense>
  );
}
