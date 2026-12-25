/**
 * Leaving the signed-in area always uses a full page load, not the Next.js
 * router: the router keeps previous pages in memory, and the user's messages
 * must not stay there after sign-out or when the session has expired.
 */

const LOGIN_PATH = "/login";

function leaveTo(url: string): void {
  // Browsers can also bring back a whole page from memory on "Back". Hide it
  // now so the messages are not shown again, and reload it if that happens.
  document.body.hidden = true;
  window.addEventListener("pageshow", (event) => {
    if (event.persisted) window.location.reload();
  });
  window.location.replace(url);
}

/** Goes to the sign-in page and remembers the current page for afterwards. */
export function redirectToLogin(): void {
  const { pathname, search } = window.location;
  if (pathname === LOGIN_PATH) return;
  const current = `${pathname}${search}`;
  leaveTo(current === "/" ? LOGIN_PATH : `${LOGIN_PATH}?next=${encodeURIComponent(current)}`);
}

/** Goes to the sign-in page after signing out. */
export function leaveToLogin(): void {
  leaveTo(LOGIN_PATH);
}

/**
 * The page to open after signing in, from the `next` parameter. Only paths on
 * this website are accepted, so a crafted link can't send the user elsewhere.
 */
export function safeNextPath(next: string | null, origin: string): string {
  if (!next?.startsWith("/")) return "/";
  try {
    const url = new URL(next, origin);
    if (url.origin !== origin || url.pathname === LOGIN_PATH) return "/";
    const path = `${url.pathname}${url.search}`;
    return path.startsWith("//") ? "/" : path;
  } catch {
    return "/";
  }
}
