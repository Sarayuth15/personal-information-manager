import type { Metadata } from "next";
import { LoginCard } from "@/features/auth/components/login-card";

export const metadata: Metadata = { title: "Sign in" };

export default function LoginPage() {
  return (
    <main className="flex min-h-full items-center justify-center bg-sidebar px-4 py-12">
      <LoginCard />
    </main>
  );
}
