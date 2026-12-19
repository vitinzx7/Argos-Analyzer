const { after, before, test } = require("node:test");
const assert = require("node:assert/strict");
const { spawn } = require("node:child_process");
const { readFile } = require("node:fs/promises");
const { chromium } = require("playwright");

let server;
let browser;
let baseUrl;

before(async () => {
    server = spawn("java", [
        "-jar", "target/resume-match-0.0.1-SNAPSHOT.jar",
        "--server.port=0",
        "--resumematch.csv.enabled=false",
        "--resumematch.jobs.enabled=false",
        "--resumematch.feedback.enabled=false"
    ]);

    baseUrl = await new Promise((resolve, reject) => {
        let output = "";
        const timeout = setTimeout(() => reject(new Error(`Servidor não iniciou:\n${output}`)), 30000);
        server.stdout.on("data", (chunk) => {
            output += chunk.toString();
            const match = output.match(/Tomcat started on port (\d+)/);
            if (match) {
                clearTimeout(timeout);
                resolve(`http://127.0.0.1:${match[1]}`);
            }
        });
        server.stderr.on("data", (chunk) => { output += chunk.toString(); });
        server.once("error", (error) => { clearTimeout(timeout); reject(error); });
        server.once("exit", (code) => {
            clearTimeout(timeout);
            if (!baseUrl) reject(new Error(`Servidor encerrou com código ${code}:\n${output}`));
        });
    });

    browser = await chromium.launch({ executablePath: process.env.CHROMIUM_PATH || undefined });
});

after(async () => {
    if (browser) await browser.close();
    if (server && server.exitCode === null) server.kill();
});

test("analisa texto, filtra os requisitos e permite editar e simular", async () => {
    const page = await browser.newPage();
    try {
        await page.goto(baseUrl);
        await page.locator("#tab-text").click();
        await page.locator("#resume-text").fill("Desenvolvi uma API em Java. Tecnologias: Docker.");
        await page.locator("#job").fill("Requisitos: Java, Docker e AWS. Boa comunicação.");
        await page.locator("#submit").click();
        await page.locator("#result").waitFor({ state: "visible" });
        assert.equal(await page.locator("#score").innerText(), "50");
        assert.equal(await page.locator("#coverage-scope").isVisible(), true);

        await page.locator("#filters").getByRole("button", { name: /Ausentes/ }).click();
        assert.equal(await page.locator("#groups h3").count(), 1);
        assert.equal(await page.locator("#groups h3").first().innerText(), "AWS");

        await page.locator("#tab-improve").click();
        assert.match(await page.locator("#simulation-total").innerText(), /cobertura iria de 50 para/);
        assert.equal(await page.locator("#score").innerText(), "50");

        await page.locator("#again").click();
        assert.match(await page.locator("#resume-text").inputValue(), /Java/);
        await page.locator("#job").fill("Requisitos: Java.");
        await page.locator("#submit").click();
        await page.locator("#result").waitFor({ state: "visible" });
        assert.equal(await page.locator("#score").innerText(), "100");
        assert.equal(await page.locator("#coverage-scope").isVisible(), false);
    } finally {
        await page.close();
    }
});

test("analisa o PDF de exemplo e mostra o que ficou fora da cobertura", async () => {
    const page = await browser.newPage({ viewport: { width: 1440, height: 1000 }, deviceScaleFactor: 1 });
    try {
        const job = await readFile("docs/exemplos/vaga-ficticia.txt", "utf8");
        await page.goto(baseUrl);
        await page.locator("#resume").setInputFiles("docs/exemplos/curriculo-ficticio.pdf");
        await page.locator("#job").fill(job);
        await page.locator("#submit").click();
        await page.locator("#result").waitFor({ state: "visible" });
        assert.equal(await page.locator("#score").innerText(), "80");
        assert.match(await page.locator("#groups").innerText(), /Java/);
        assert.equal(await page.locator("#coverage-scope").isVisible(), true);
        if (process.env.ARGOS_SCREENSHOT_PATH) {
            await page.screenshot({ path: process.env.ARGOS_SCREENSHOT_PATH, fullPage: true });
        }
        await page.locator("#show-unevaluated").click();
        assert.match(await page.locator("#panel-unevaluated").innerText(), /Boa comunicação/);
        assert.equal(await page.locator("#tab-unevaluated").getAttribute("aria-selected"), "true");
    } finally {
        await page.close();
    }
});
