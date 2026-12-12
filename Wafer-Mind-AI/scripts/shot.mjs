import { chromium } from 'playwright';
const [,, to, out] = process.argv;
const browser = await chromium.launch({headless:true});
const context = await browser.newContext({viewport:{width:1440,height:900}});
const page = await context.newPage();
await page.goto('http://127.0.0.1:4173/login', {waitUntil:'networkidle'});
await page.locator('input').nth(0).fill('admin');
await page.locator('input[type="password"]').fill('ChangeMe!123');
await page.getByRole('button', {name:/sign in/i}).click();
await page.waitForTimeout(1500);
if (to && to !== '/') { await page.goto('http://127.0.0.1:4173'+to, {waitUntil:'networkidle'}); await page.waitForTimeout(1500); }
await page.screenshot({path: out, fullPage:false});
await browser.close();
console.log('ok');
