import { fileURLToPath } from "node:url";
import { resolve } from "node:path";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const frontendRoot = fileURLToPath(new URL("..", import.meta.url));
const portalRoot = fileURLToPath(new URL(".", import.meta.url));

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: {
      axios: resolve(portalRoot, "node_modules/axios"),
      react: resolve(portalRoot, "node_modules/react"),
      "react-dom": resolve(portalRoot, "node_modules/react-dom"),
      "react-router-dom": resolve(portalRoot, "node_modules/react-router-dom"),
    },
  },
  server: {
    host: "0.0.0.0",
    port: 5175,
    fs: { allow: [frontendRoot] },
  },
});
