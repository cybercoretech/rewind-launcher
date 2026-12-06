import { cp, mkdir, rm } from "node:fs/promises";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const websiteRoot = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const source = resolve(websiteRoot, "..", "assets-pack");
const destination = resolve(websiteRoot, "public", "assets");
const screenshotsSource = resolve(websiteRoot, "..", "docs", "screenshots");
const screenshotsDestination = resolve(websiteRoot, "public", "screenshots");

await rm(destination, { recursive: true, force: true });
await rm(screenshotsDestination, { recursive: true, force: true });
await mkdir(destination, { recursive: true });
await mkdir(screenshotsDestination, { recursive: true });
await cp(source, destination, { recursive: true });
await cp(screenshotsSource, screenshotsDestination, { recursive: true });
