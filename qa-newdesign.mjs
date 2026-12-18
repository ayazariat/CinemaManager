export default async function run(page, ui) {
  const log = {};
  try {
    const reg = await page.request.post(
      "http://localhost:8082/api/auth/login",
      {
        data: { email: "client@cinema.local", password: "CinemaClient2026!" },
      },
    );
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

    // ---------- ÉTAPE 1 : header + parcours + carte film + séances ----------
    await page.goto("http://localhost:4200/reserver/4");
    await page.waitForSelector(".session-card", { timeout: 20000 });
    log.step1 = await page.evaluate(() => ({
      header: document.querySelector(".rsv-header h2")?.innerText || null,
      journey: Array.from(document.querySelectorAll(".journey-label")).map(
        (e) => e.innerText,
      ),
      activeStep:
        document.querySelector(".journey-step.active .journey-label")
          ?.innerText || null,
      filmTitle: document.querySelector(".rsv-film-body h3")?.innerText || null,
      sessionCards: document.querySelectorAll(".session-card").length,
      dateTabs: Array.from(document.querySelectorAll(".date-tab")).map(
        (e) => e.innerText,
      ),
    }));
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.screenshot({ path: "nd-step1.png", fullPage: true });

    // Sélection d'une séance
    await page.locator(".session-card").first().click();
    await page.waitForSelector(".seat", { timeout: 20000 });
    await page.waitForTimeout(800);

    // ---------- ÉTAPE 2 : plan de salle ----------
    log.step2 = await page.evaluate(() => {
      const seats = Array.from(document.querySelectorAll(".seat"));
      return {
        header: document.querySelector(".rsv-count-pill")?.innerText || null,
        activeStep:
          document.querySelector(".journey-step.active .journey-label")
            ?.innerText || null,
        total: seats.length,
        libresGris: seats.filter(
          (s) =>
            !s.classList.contains("taken") && !s.classList.contains("selected"),
        ).length,
        rougesAuDepart: document.querySelectorAll(".seat.selected").length,
        occupes: document.querySelectorAll(".seat.taken").length,
        vip: seats.filter(
          (s) => s.classList.contains("vip") && !s.classList.contains("taken"),
        ).length,
        legend: Array.from(
          document.querySelectorAll(".seat-legend-row span"),
        ).map((e) => e.innerText),
        emptyMsg: document.querySelector(".selection-empty")?.innerText || null,
        screenGlow: !!document.querySelector(".screen-glow"),
      };
    });

    // Sélection d'un siège libre
    const seat = page.locator(".seat:not(.taken)").first();
    await seat.click();
    await page.waitForTimeout(600);
    const sel1 = await page.evaluate(() => ({
      rouges: document.querySelectorAll(".seat.selected").length,
      pill: document.querySelector(".rsv-count-pill")?.innerText,
      badges: Array.from(document.querySelectorAll(".seat-badge")).map(
        (b) => b.innerText,
      ),
    }));
    // Désélection
    await seat.click();
    await page.waitForTimeout(400);
    const sel0 = await page.evaluate(
      () => document.querySelectorAll(".seat.selected").length,
    );
    // Re-sélection + un VIP si disponible
    const vip = page.locator(".seat.vip:not(.taken)").first();
    if (await vip.count()) await vip.click();
    await seat.click();
    await page.waitForTimeout(700);
    log.selection = { apres1erClic: sel1, apresDeselection: sel0 };
    log.selectionFinale = await page.evaluate(() => ({
      rouges: document.querySelectorAll(".seat.selected").length,
      vipSelectionnes: document.querySelectorAll(".seat.vip.selected").length,
      pill: document.querySelector(".rsv-count-pill")?.innerText,
      badges: Array.from(document.querySelectorAll(".seat-badge")).map(
        (b) => b.innerText,
      ),
      vipNote: document.querySelector(".selection-vip-note")?.innerText || null,
    }));

    // ---------- Formulaire tarifaire dans le rail ----------
    log.tarifForm = await page.evaluate(() => ({
      selectCategorie: !!document.querySelector(".rail-price-form select"),
      justificatif: !!document.querySelector(".rail-check input"),
      ctaDisabled: document.querySelector(".rail-cta")?.disabled ?? null,
    }));
    await page.getByRole("button", { name: "Calculer mon tarif" }).click();
    await page.waitForSelector(".rail-total", { timeout: 20000 });
    log.quote = await page.evaluate(() => ({
      total: document.querySelector(".rail-total strong")?.innerText,
      details: Array.from(
        document.querySelectorAll(".rail-price-detail div"),
      ).map((d) => d.innerText.replace(/\n/g, "=")),
    }));
    await page.screenshot({ path: "nd-step2.png", fullPage: true });

    // ---------- Création → paiement ----------
    await page.getByRole("button", { name: /Bloquer mes sièges/ }).click();
    await page.waitForTimeout(4500);
    log.step3 = await page.evaluate(() => ({
      activeStep:
        document.querySelector(".journey-step.active .journey-label")
          ?.innerText || null,
      payBadge: document.querySelector(".pay-badge")?.innerText || null,
      cardVisual: !!document.querySelector(".credit-card-visual"),
      maskAvant: document.querySelector(".cc-number")?.innerText,
      total: document.querySelector(".pay-total strong")?.innerText,
      refuseBtn: !!Array.from(document.querySelectorAll("button")).find((b) =>
        b.innerText.includes("Simuler un refus"),
      ),
      confirmBtn: !!Array.from(document.querySelectorAll("button")).find((b) =>
        b.innerText.includes("Confirmer le paiement"),
      ),
    }));

    // Saisie carte → aperçu masqué live
    await page
      .locator('.pay-form input[placeholder="Prénom Nom"]')
      .fill("Ada Lovelace");
    await page
      .locator('.pay-form input[placeholder="4242 4242 4242 4242"]')
      .fill("4242 4242 4242 4242");
    await page.locator('.pay-form input[placeholder="MM/AA"]').fill("12/29");
    await page.waitForTimeout(400);
    log.maskedLive = await page.evaluate(() => ({
      number: document.querySelector(".cc-number")?.innerText,
      holder: document.querySelector(".cc-bottom span")?.innerText,
    }));

    // PAIEMENT ACCEPTÉ
    await page.getByRole("button", { name: "Confirmer le paiement" }).click();
    await page.waitForTimeout(4000);
    log.step4 = await page.evaluate(() => ({
      activeStep:
        document.querySelector(".journey-step.active .journey-label")
          ?.innerText || null,
      successMsg:
        document.querySelector(".ticket-success h3")?.innerText || null,
      checkIcon: !!document.querySelector(".ticket-check"),
      ref: document.querySelector(".ticket-ref")?.innerText || null,
      statusPill: document.querySelector(".status-pill")?.innerText || null,
      downloadBtn: !!Array.from(document.querySelectorAll("button")).find((b) =>
        b.innerText.includes("Télécharger le ticket"),
      ),
      myResBtn: !!Array.from(document.querySelectorAll("a")).find((a) =>
        a.innerText.includes("Voir mes réservations"),
      ),
    }));
    await page.screenshot({ path: "nd-step4.png", fullPage: true });

    // ---------- MOBILE ----------
    await page.setViewportSize({ width: 390, height: 844 });
    await page.waitForTimeout(500);
    await page.screenshot({ path: "nd-mobile.png", fullPage: true });
  } catch (e) {
    log.error = String(e).slice(0, 350);
  }
  return log;
}
