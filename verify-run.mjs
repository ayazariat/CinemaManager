import { chromium } from "playwright";
import run from "./qa-verify.mjs";
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1440, height: 900 } });
try {
  const log = await run(page, null);
  console.log(JSON.stringify(log, null, 2));
} catch (e) {
  console.log("ERROR: " + String(e).slice(0, 500));
}
await browser.close();
