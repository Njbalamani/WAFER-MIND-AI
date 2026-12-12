from playwright.sync_api import sync_playwright
import sys
url = sys.argv[1]
out = sys.argv[2]
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    context = browser.new_context(viewport={'width':1440,'height':900})
    page = context.new_page()
    page.goto('http://127.0.0.1:4173/capture.html?to=' + url, wait_until='networkidle', timeout=30000)
    page.wait_for_timeout(1500)
    page.screenshot(path=out, full_page=False)
    browser.close()
print('ok')
