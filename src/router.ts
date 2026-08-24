export type ScreenId = "timeline" | "fuel" | "settings";

const DEFAULT_SCREEN: ScreenId = "timeline";
const VALID_SCREENS: ScreenId[] = ["timeline", "fuel", "settings"];

function parseHash(): ScreenId {
  const hash = window.location.hash.replace(/^#\/?/, "");
  return (VALID_SCREENS as string[]).includes(hash) ? (hash as ScreenId) : DEFAULT_SCREEN;
}

export function onRouteChange(callback: (screen: ScreenId) => void): void {
  window.addEventListener("hashchange", () => callback(parseHash()));
  callback(parseHash());
}

export function navigate(screen: ScreenId): void {
  window.location.hash = `/${screen}`;
}
