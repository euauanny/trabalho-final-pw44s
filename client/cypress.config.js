import { defineConfig } from "cypress";

export default defineConfig({
  e2e: {
    baseUrl: "http://localhost:5173",
    specPattern: "cypress/**/*.cy.js",
    supportFile: false,
    viewportWidth: 1280,
    viewportHeight: 720,
  },
});