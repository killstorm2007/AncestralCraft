import fs from "node:fs";
import path from "node:path";
import { execFileSync } from "node:child_process";
import { DIST, BP_DIST, RP_DIST } from "./rutas.mjs";

const zip = path.join(DIST, "AncestralCraft.zip");
const mcaddon = path.join(DIST, "AncestralCraft.mcaddon");
fs.rmSync(zip, { force: true });
fs.rmSync(mcaddon, { force: true });
execFileSync("powershell", ["-NoProfile", "-Command",
  `Compress-Archive -Path '${BP_DIST}','${RP_DIST}' -DestinationPath '${zip}'`], { stdio: "inherit" });
fs.renameSync(zip, mcaddon);
console.log("Paquete: " + mcaddon);
