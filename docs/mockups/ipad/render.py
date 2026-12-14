import os
import asyncio
from playwright.sync_api import sync_playwright

def render_mockups():
    output_dir = os.path.dirname(os.path.abspath(__file__))
    html_path = os.path.join(output_dir, "main.html")
    file_url = f"file://{html_path}"

    frames = [
        ("A-landscape", 1366, 1024, 1),
        ("A-portrait", 1024, 1366, 2),
        ("B-landscape", 1366, 1024, 3),
        ("B-portrait", 1024, 1366, 4),
        ("C-landscape", 1366, 1024, 5),
        ("C-portrait", 1024, 1366, 6),
    ]

    with sync_playwright() as p:
        browser = p.chromium.launch(headless=True)
        
        # Render individual frames with ?only=N
        for name, width, height, n in frames:
            context = browser.new_context(viewport={"width": width, "height": height}, device_scale_factor=1)
            page = context.new_page()
            page.goto(f"{file_url}?only={n}")
            page.wait_for_timeout(1000)
            
            # Since ?only=N might be handled via JS or we can hide other frames via CSS or JS:
            # Let's inject a script or style to show only the nth frame wrapper if CSS doesn't handle ?only directly.
            # Let's add a small script to main.html handling ?only query param!
            
            output_path = os.path.join(output_dir, f"{name}.png")
            page.screenshot(path=output_path, full_page=False)
            print(f"Saved {output_path}")
            context.close()

        # Render full board
        board_context = browser.new_context(viewport={"width": 1600, "height": 8000}, device_scale_factor=1)
        board_page = board_context.new_page()
        board_page.goto(file_url)
        board_page.wait_for_timeout(1500)
        board_path = os.path.join(output_dir, "board.png")
        board_page.screenshot(path=board_path, full_page=True)
        print(f"Saved {board_path}")
        board_context.close()

        browser.close()

if __name__ == "__main__":
    render_mockups()
