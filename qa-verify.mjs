export default async function run(page, ui) {
  const reg = await page.request.post("http://localhost:8082/api/auth/login", {
    data: { email: "client@cinema.local", password: "CinemaClient2026!" },
  });
  const body = await reg.json();
  if (!body.token) return { error: "login failed" };
  await page.goto("http://localhost:4200/films");
  await page.evaluate(
    ([token, user]) => {
      sessionStorage.setItem("cinemamanager.access-token", token);
      sessionStorage.setItem("cinemamanager.user", user);
    },
    [body.token, JSON.stringify(body.user)],
  );
  await page.goto("http://localhost:4200/reserver/4");
  await page.waitForSelector(".session-choice", { timeout: 20000 });
  await page.locator(".session-choice").first().click();
  await page.waitForSelector(".seat-button", { timeout: 20000 });

  const probe = await page.evaluate(() => {
    const btn = document.querySelector(".seat-button:not(.unavailable)");
    const cs = btn ? getComputedStyle(btn) : null;
    const legend = document.querySelector(".seat-selection-info");
    return {
      seatBg: cs ? cs.backgroundColor : null,
      seatRadius: cs ? cs.borderRadius : null,
      selectionInfoPresent: !!legend,
      screenLabelShadow: !!document.querySelector(".screen-label span"),
      hallPlanBg: getComputedStyle(document.querySelector(".hall-plan")).backgroundImage.slice(0, 60),
    };
  });
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.screenshot({ path: "design-check.png", fullPage: false });
  return probe;
}
