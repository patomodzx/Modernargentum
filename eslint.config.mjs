import { defineConfig, globalIgnores } from "eslint/config";
import nextCoreWebVitals from "eslint-config-next/core-web-vitals";

export default defineConfig([
  ...nextCoreWebVitals,
  globalIgnores([".next/**", "out/**", "build/**", "next-env.d.ts", "android/**/build/**", "android/app/src/main/assets/lab/**", "android/app/src/main/assets/app/hugo-local.js"]),
]);
