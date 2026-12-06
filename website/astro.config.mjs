import { defineConfig } from "astro/config";

export default defineConfig({
  site: "https://rewind-launcher.pages.dev",
  output: "static",
  build: {
    format: "directory"
  }
});
