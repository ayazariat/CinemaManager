export default async function run(page, ui) {
  const reg = await page.request.post("http://localhost:8082/api/auth/login", {
    data: { email: "client@cinema.local", password: "CinemaClient2026!" },
  });
  const body = await reg.json();
  if (!body.token) return { error: "login failed", status: reg.status(), body };

  await page.goto("http://localhost:4200/films");
  await page.evaluate(
    ([token, user]) => {
      sessionStorage.setItem("cinemamanager.access-token", token);
      sessionStorage.setItem("cinemamanager.user", user);
    },
    [body.token, JSON.stringify(body.user)],
  );

  await page.goto("http://localhost:4200/reserver/4");
  await page.waitForTimeout(2800);

  const overview = await page.evaluate(() => {
    window.scrollBy(0, 500);
    return JSON.stringify({
      hero: document.querySelector(".flow-hero-card h3")?.innerText || null,
      dateTabs: Array.from(document.querySelectorAll(".date-tab")).map(
        (b) => b.innerText,
      ),
      sessionButtons: Array.from(
        document.querySelectorAll(".session-choice"),
      ).map((b) => b.innerText.replace(/\n/g, " ")),
      activeStep: document.querySelector(".step.active")?.innerText || null,
    });
  })();

  await page.locator(".session-choice").first().click();
  await page.waitForTimeout(1800);

  const seats = await page.evaluate(() => {
    const free = Array.from(
      document.querySelectorAll(".seat-button:not(.unavailable)"),
    );
    const vip = free.filter((b) => b.classList.contains("vip"));
    return JSON.stringify({
      total: document.querySelectorAll(".seat-button").length,
      libres: free.length,
      vipCount: vip.length,
    });
  });
  // Clic Angular réel sur le premier siège libre (de préférence VIP)
  const vipSeat = page.locator(".seat-button.vip:not(.unavailable)").first();
  if (await vipSeat.count()) await vipSeat.click();
  else await page.locator(".seat-button:not(.unavailable)").first().click();
  await page.waitForTimeout(900);
  const selectedCount = await page.evaluate(
    () => document.querySelectorAll(".seat-button.selected").length,
  );

  const afterQuote = await page.evaluate(() =>
    JSON.stringify({
      total: document.querySelector(".summary-total strong")?.innerText || null,
      lines: Array.from(document.querySelectorAll(".summary-line")).map((l) =>
        l.innerText.replace(/\n/g, "="),
      ),
    }),
  );

  if (selectedCount === 0) {
    return { overview, seats, selectedCount, aborted: true };
  }

  // Bouton « Calculer mon tarif » quand aucun devis n'est encore affiché
  const calcBtn = page.getByRole("button", { name: "Calculer mon tarif" });
  if (await calcBtn.count()) {
    await calcBtn.click();
    await page.waitForTimeout(1600);
  }

  // Création de la réservation (Bloquer les sièges) — via snapshot ui ref
  try {
    const snap = await ui.snapshot();
    const m = snap.match(/@(e\d+) button "Bloquer[^"]*"/);
    if (!m)
      return {
        overview,
        seats,
        afterQuote,
        clickError: "bouton absent du snapshot",
        snap: snap
          .split("\n")
          .filter((l) => l.includes("Bloquer") || l.includes("Calculer")),
      };
    await ui.click(m[1]);
    await page.waitForTimeout(5000);
  } catch (e) {
    return { overview, seats, afterQuote, clickError: String(e).slice(0, 300) };
  }

  const bookingState = await page.evaluate(() =>
    JSON.stringify({
      stepActive: document.querySelector(".step.active")?.innerText || null,
      hasCardForm: !!document.querySelector(".fake-card"),
      hasTicket: !!document.querySelector(".ticket-panel"),
      notice: document.querySelector(".alert-success")?.innerText || null,
      error: document.querySelector(".alert-error")?.innerText || null,
    }),
  );

  // Si un formulaire de paiement est présent, payer maintenant
  try {
    await page
      .getByRole("button", { name: "Payer maintenant" })
      .click({ timeout: 4000, noWaitAfter: true });
    await page.waitForTimeout(3000);
  } catch {
    /* ticket déjà confirmé */
  }

  const ticket = await page.evaluate(() =>
    JSON.stringify({
      stepActive: document.querySelector(".step.active")?.innerText || null,
      ticketRef:
        document.querySelector(".ticket-panel .section-kicker")?.innerText ||
        null,
      ticketBody: Array.from(
        document.querySelectorAll(".ticket-body > div"),
      ).map((d) => d.innerText.replace(/\n/g, "=")),
      status:
        document.querySelector(".ticket-panel .status-pill")?.innerText || null,
    }),
  );

  await page.setViewportSize({ width: 1440, height: 900 });
  await page.screenshot({ path: "res-ticket.png", fullPage: true });
  return { overview, seats, afterQuote, bookingState, ticket };
}
