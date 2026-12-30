import type { Config } from "tailwindcss";

const config: Config = {
  content: ["./app/**/*.{ts,tsx}", "./components/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        canvas: "#f7f6f3",
        surface: "#ffffff",
        ink: "#1b2420",
        muted: "#5b6660",
        line: "#d8dcd6",
        accent: "#0f6e5e",
      },
    },
  },
  plugins: [],
};

export default config;
