import fs from "node:fs";
import path from "node:path";
import { BP_DIST, RP_DIST, COM_MOJANG } from "./rutas.mjs";

if (!fs.existsSync(COM_MOJANG)) {
  console.error("No encuentro la carpeta de Bedrock: " + COM_MOJANG);
  process.exit(1);
}
for (const [origen, carpeta] of [[BP_DIST, "development_behavior_packs"], [RP_DIST, "development_resource_packs"]]) {
  const destino = path.join(COM_MOJANG, carpeta, path.basename(origen));
  fs.rmSync(destino, { recursive: true, force: true });
  fs.cpSync(origen, destino, { recursive: true });
  console.log("Instalado: " + destino);
}
