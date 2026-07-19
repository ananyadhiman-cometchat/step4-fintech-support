import { test, expect } from '@playwright/test'

// Seed credentials — must match backend seed
const SEED_PASSWORD = 'Fin@seed2026!'
const DEMO_ACCOUNTS = {
  customer: 'alice@fin.io',
  agent: 'bob.agent@fin.io',
  manager: 'carol.mgr@fin.io',
  admin: 'admin@fin.io',
  guest: 'eve.guest@fin.io',
}

test('@smoke — customer logs in and sees dashboard', async ({ page }) => {
  await page.goto('/login')

  // Demo fill button fills credentials in one tap
  await page.getByTestId('demo-fill-customer').click()

  await expect(page.getByTestId('email-input')).toHaveValue(DEMO_ACCOUNTS.customer)
  await expect(page.getByTestId('password-input')).toHaveValue(SEED_PASSWORD)

  await page.getByTestId('login-submit').click()

  // Dashboard renders — wait for the heading
  await expect(page).toHaveURL('/', { timeout: 10_000 })
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible()
})

// ── Negative-path tests below (NOT @smoke — must not gate boot) ──

test('shows error on invalid credentials', async ({ page }) => {
  await page.goto('/login')
  await page.getByTestId('email-input').fill('nobody@fin.io')
  await page.getByTestId('password-input').fill('wrongpassword')
  await page.getByTestId('login-submit').click()
  // An error alert should appear
  await expect(page.locator('.alert-error')).toBeVisible({ timeout: 8_000 })
})

test('demo fill buttons are present for all roles', async ({ page }) => {
  await page.goto('/login')
  for (const role of Object.keys(DEMO_ACCOUNTS)) {
    await expect(page.getByTestId(`demo-fill-${role}`)).toBeVisible()
  }
})

test('redirects authenticated user away from /login', async ({ page }) => {
  // Log in first
  await page.goto('/login')
  await page.getByTestId('demo-fill-customer').click()
  await page.getByTestId('login-submit').click()
  await expect(page).toHaveURL('/', { timeout: 10_000 })

  // Visiting /login again should redirect to dashboard
  await page.goto('/login')
  await expect(page).toHaveURL('/', { timeout: 5_000 })
})

test('protected routes redirect unauthenticated user to /login', async ({ page }) => {
  await page.goto('/tickets')
  await expect(page).toHaveURL(/\/login/, { timeout: 5_000 })
})
