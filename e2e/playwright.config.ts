import { defineConfig, devices } from '@playwright/test';
import * as dotenv from 'dotenv';
import * as path from 'path';

dotenv.config({ path: path.resolve(__dirname, '.env') });

// La VPS de Jenkins es lenta (1 vCPU / 2 GB). Solo ese entorno activa
// E2E_SLOW=true; local y GitHub Actions conservan los timeouts normales.
const slowE2E = process.env.E2E_SLOW === 'true';

export default defineConfig({
  testDir: './specs',
  fullyParallel: false,          // un solo worker: ambiente compartido
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: 1,
  timeout: slowE2E ? 120_000 : 30_000,
  expect: {
    timeout: slowE2E ? 15_000 : 5_000,
  },
  reporter: [
    ['html', { open: 'never', outputFolder: 'playwright-report' }],
    ['junit', { outputFile: 'test-results/junit.xml' }],
    ['list'],
  ],
  use: {
    baseURL: process.env.BASE_URL || 'http://localhost:8080',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    actionTimeout: slowE2E ? 30_000 : 10_000,
    navigationTimeout: slowE2E ? 60_000 : 15_000,
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
  ],
});
