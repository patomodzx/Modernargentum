export async function browserNotify(title: string, body: string): Promise<boolean> {
  if (typeof Notification === "undefined") return false;
  try {
    if (Notification.permission === "default") {
      await Notification.requestPermission();
    }
    if (Notification.permission !== "granted") return false;
    try {
      new Notification(title, { body, icon: "/images/hero-planet.jpg" });
    } catch {
      return false;
    }
    return true;
  } catch {
    return false;
  }
}

export function notifyChanged() {
  if (typeof window !== "undefined") window.dispatchEvent(new Event("ma:refresh"));
}

export function refreshOnChange(handler: () => void) {
  if (typeof window === "undefined") return () => {};
  window.addEventListener("ma:refresh", handler);
  return () => window.removeEventListener("ma:refresh", handler);
}
