"use client";

import { createContext, useContext, useCallback, useSyncExternalStore } from "react";

type Theme = "light" | "dark";

interface ThemeContextValue {
  theme: Theme;
  toggleTheme: () => void;
}

const ThemeContext = createContext<ThemeContextValue>({
  theme: "light",
  toggleTheme: () => { },
});

export function useTheme() {
  return useContext(ThemeContext);
}

/* ===== External store for theme (avoids setState-in-effect) ===== */

let currentTheme: Theme = "light";
const listeners = new Set<() => void>();

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

function getSnapshot(): Theme {
  return currentTheme;
}

function getServerSnapshot(): Theme {
  return "light";
}

function setThemeExternal(next: Theme) {
  if (next === currentTheme) return;
  currentTheme = next;
  if (typeof document !== "undefined") {
    document.documentElement.classList.toggle("dark", next === "dark");
    localStorage.setItem("dc-theme", next);
  }
  listeners.forEach((l) => l());
}

// Initialise from localStorage/system preference synchronously (runs once at module load in the browser)
if (typeof window !== "undefined") {
  const stored = localStorage.getItem("dc-theme") as Theme | null;
  if (stored === "light" || stored === "dark") {
    currentTheme = stored;
  } else if (window.matchMedia("(prefers-color-scheme: dark)").matches) {
    currentTheme = "dark";
  }
  // Apply immediately to avoid flash
  document.documentElement.classList.toggle("dark", currentTheme === "dark");
}

export default function ThemeProvider({
  children,
}: {
  children: React.ReactNode;
}) {
  const theme = useSyncExternalStore(subscribe, getSnapshot, getServerSnapshot);

  const toggleTheme = useCallback(() => {
    setThemeExternal(theme === "light" ? "dark" : "light");
  }, [theme]);

  return (
    <ThemeContext.Provider value={{ theme, toggleTheme }}>
      {children}
    </ThemeContext.Provider>
  );
}
