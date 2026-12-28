import { defineConfig } from "vite";
import react from "@vitejs/plugin-react-swc";
import path from "path";
const proxy = { "/api": { target: "http://127.0.0.1:8085", changeOrigin: true } };
export default defineConfig({
  server: { host: "127.0.0.1", port: 5173, strictPort: true, proxy },
  preview: { host: "127.0.0.1", port: 4173, strictPort: true, proxy },
  plugins: [react()],
  resolve: { alias: { "@": path.resolve(__dirname, "./src") } },
});
