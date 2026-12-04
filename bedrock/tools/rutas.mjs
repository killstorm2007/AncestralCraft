import path from "node:path";
import { fileURLToPath } from "node:url";

export const RAIZ = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
export const DIST = path.join(RAIZ, "dist");
export const BP_DIST = path.join(DIST, "AncestralCraft_BP");
export const RP_DIST = path.join(DIST, "AncestralCraft_RP");
const appdata = process.env.APPDATA ?? "";
export const COM_MOJANG = path.join(appdata, "Minecraft Bedrock", "Users", "Shared", "games", "com.mojang");
