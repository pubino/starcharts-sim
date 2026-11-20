import threading
import unittest
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from playwright.sync_api import (
    Browser,
    BrowserContext,
    Page,
    Playwright,
    expect,
    sync_playwright,
)

BUILD = Path(__file__).resolve().parents[1] / "build"


class BrowserTest(unittest.TestCase):
    server: ThreadingHTTPServer
    thread: threading.Thread
    playwright: Playwright
    browser: Browser
    context: BrowserContext
    page: Page

    @classmethod
    def setUpClass(cls) -> None:
        if not (BUILD / "site/index.html").is_file():
            raise RuntimeError("Build the site before running browser tests.")
        # Serve from a subdirectory to match a GitHub project Pages URL.
        cls.server = ThreadingHTTPServer(
            ("127.0.0.1", 0), partial(SimpleHTTPRequestHandler, directory=BUILD)
        )
        cls.thread = threading.Thread(target=cls.server.serve_forever, daemon=True)
        cls.thread.start()
        cls.addClassCleanup(cls.server.server_close)
        cls.addClassCleanup(cls.thread.join, 5)
        cls.addClassCleanup(cls.server.shutdown)
        cls.playwright = sync_playwright().start()
        cls.addClassCleanup(cls.playwright.stop)
        cls.browser = cls.playwright.chromium.launch()
        cls.addClassCleanup(cls.browser.close)

    def setUp(self) -> None:
        self.context = self.browser.new_context()
        self.addCleanup(self.context.close)
        self.page = self.context.new_page()
        self.base_url = f"http://127.0.0.1:{self.server.server_port}/site/"

    def test_stereo_projection_and_layers(self) -> None:
        self.page.goto(self.base_url)
        status = self.page.get_by_role("status")
        expect(status).to_have_text("Andromeda", timeout=45_000)
        constellation = self.page.locator("#chart")
        expect(constellation.locator("option")).to_have_count(89)
        left, right = self.page.locator("#left"), self.page.locator("#right")
        image = "(canvas) => canvas.toDataURL()"
        self.assertNotEqual(left.evaluate(image), right.evaluate(image))
        self.page.get_by_label("Parallax factor").fill("0")
        self.page.get_by_role("button", name="Show chart").click()
        expect(status).to_have_text("Andromeda")
        self.assertEqual(left.evaluate(image), right.evaluate(image))
        self.page.get_by_role("button", name="Next", exact=True).click()
        expect(status).to_have_text("Antlia")
        self.page.get_by_role("button", name="Previous", exact=True).click()
        expect(status).to_have_text("Andromeda")
        constellation.select_option(label="Orion")
        expect(status).to_have_text("Orion")
        before = left.evaluate(image)
        self.page.get_by_label("Lines and grid").uncheck()
        expect(status).to_have_text("Orion")
        self.assertNotEqual(left.evaluate(image), before)
        before = left.evaluate(image)
        self.page.get_by_label("Sun distance (pc)").fill("45")
        self.page.get_by_role("button", name="Show chart").click()
        expect(status).to_have_text("Orion")
        self.assertNotEqual(left.evaluate(image), before)
        self.page.set_viewport_size({"width": 390, "height": 844})
        self.assertTrue(
            self.page.evaluate("document.documentElement.scrollWidth <= innerWidth")
        )

    def test_runtime_failure_shows_retry(self) -> None:
        self.page.route("**/vendor/pyodide.js", lambda route: route.abort())
        self.page.goto(self.base_url)
        expect(self.page.get_by_role("alert")).to_contain_text("Python could not load")
        expect(self.page.get_by_role("button", name="Reload")).to_be_visible()
