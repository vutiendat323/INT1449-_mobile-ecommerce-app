/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        primary: {
          DEFAULT: "#4B47CC",
          dark: "#3835A8",
          light: "#6B67D6",
          50: "#EEEEF9",
          100: "#D5D4F2",
          200: "#ABAAE5",
          500: "#4B47CC",
          600: "#3835A8",
        },
        surface: "#F5F5F5",
        card: "#FFFFFF",
        border: "#E5E7EB",
        text: {
          primary: "#1A1A1A",
          secondary: "#8A8A8A",
          muted: "#B0B0B0",
        },
        status: {
          ordered: "#4B47CC",
          confirmed: "#0EA5E9",
          shipped: "#F59E0B",
          delivered: "#10B981",
          cancelled: "#EF4444",
        },
      },
      fontFamily: {
        sans: ["Poppins", "sans-serif"],
      },
      borderRadius: {
        DEFAULT: "0.75rem",
        lg: "1rem",
        xl: "1.25rem",
        "2xl": "1.5rem",
      },
      boxShadow: {
        card: "0 4px 16px rgba(75, 71, 204, 0.08)",
        "card-hover": "0 8px 24px rgba(75, 71, 204, 0.14)",
      },
    },
  },
  plugins: [],
};
