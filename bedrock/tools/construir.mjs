import { build } from "esbuild";
import fs from "node:fs";
import path from "node:path";
import { RAIZ, BP_DIST, RP_DIST } from "./rutas.mjs";

fs.rmSync(BP_DIST, { recursive: true, force: true });
fs.rmSync(RP_DIST, { recursive: true, force: true });
fs.cpSync(path.join(RAIZ, "behavior_pack"), BP_DIST, { recursive: true });
fs.cpSync(path.join(RAIZ, "resource_pack"), RP_DIST, { recursive: true });

await build({
  entryPoints: [path.join(RAIZ, "scripts", "main.ts")],
  outfile: path.join(BP_DIST, "scripts", "main.js"),
  bundle: true,
  format: "esm",
  target: "es2023",
  external: ["@minecraft/*"],
  logLevel: "warning",
});
console.log("Construido en dist/");
