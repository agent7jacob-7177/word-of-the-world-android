"""Renders the demo's sounds to WAV. From the repo root: uv run --no-project --with playwright python docs/design/touch-feedback/render_sounds.py"""

import os
import struct
import wave

from playwright.sync_api import sync_playwright

OUT = "shared/src/commonMain/composeResources/files/sounds"
JS = """async () => {
  const R = {};
  for (const k of Object.keys(S)) {
    const o = new OfflineAudioContext(1, 48000 * 2, 48000);
    ctx = o; out = null; o.resume = () => {};
    Object.defineProperty(o, 'state', { value: 'running' });
    S[k]();
    R[k] = Array.from((await o.startRendering()).getChannelData(0));
  }
  return R;
}"""

os.makedirs(OUT, exist_ok=True)
with sync_playwright() as p:
    browser = p.chromium.launch()
    page = browser.new_page()
    page.goto("file://" + os.path.abspath("docs/design/touch-feedback/demo.html"))
    sounds = page.evaluate(JS)
    browser.close()
for name, x in sounds.items():
    x = x[: max(i for i, v in enumerate(x) if abs(v) > 2e-4) + 480]
    for i in range(240):
        x[-1 - i] *= i / 240
    with wave.open(f"{OUT}/{name}.wav", "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(48000)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, v)) * 32767)) for v in x))
    print(name, round(len(x) / 48000, 3), "s, peak", round(max(map(abs, x)), 3))
