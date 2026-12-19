// Playwright configuration for the CampusFix REST API regression suite.
// The suite talks to a running backend (default http://localhost:8080) through
// Playwright's APIRequestContext; no browser is needed because the client is an Android app.
const { defineConfig } = require('@playwright/test');

module.exports = defineConfig({
    testDir: './tests',
    fullyParallel: false,
    workers: 1,
    retries: 0,
    timeout: 30_000,
    reporter: [['list'], ['json', { outputFile: 'results/results.json' }], ['html', { outputFolder: 'results/html', open: 'never' }]],
    use: {
        baseURL: process.env.CAMPUSFIX_URL || 'http://localhost:8080',
        extraHTTPHeaders: { Accept: 'application/json' },
    },
});