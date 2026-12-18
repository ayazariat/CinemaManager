import { createRequire } from "module";
const { chromium } = createRequire(import.meta.url)(
  "C:/Users/LENOVO/AppData/Roaming/npm/node_modules/playwright",
);
import run from "./qa-newdesign.mjs";
const browser = await chromium.launch();
const page = await browser.newPage();
const log = await run(page);
console.log(JSON.stringify(log, null, 2));
await browser.close();
