// 사용법:
//   node render.js                 → out/video_noaudio.mp4 (450프레임, 30fps)
//   node render.js --still 1.5 4.4 → out/still_1.5.png ... (특정 시각 미리보기)
const { chromium } = require('playwright');
const { spawn } = require('child_process');
const path = require('path');
const fs = require('fs');

const FPS = 30, DUR = 15;
const outDir = path.join(__dirname, 'out');
fs.mkdirSync(outDir, { recursive: true });

(async () => {
  const args = process.argv.slice(2);
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1080, height: 1920 } });
  page.on('console', m => console.log('[page]', m.text()));
  page.on('pageerror', e => console.error('[page error]', e.message));
  await page.goto('file://' + path.join(__dirname, 'index.html') + '?capture');
  await page.waitForFunction(() => window.READY === true, null, { timeout: 180000 });

  const grab = async t => {
    const url = await page.evaluate(tt => { window.renderFrame(tt); return document.getElementById('cv').toDataURL('image/png'); }, t);
    return Buffer.from(url.split(',')[1], 'base64');
  };

  if (args[0] === '--still') {
    for (const t of args.slice(1)) fs.writeFileSync(path.join(outDir, `still_${t}.png`), await grab(parseFloat(t)));
    await browser.close();
    return;
  }

  const out = path.join(outDir, 'video_noaudio.mp4');
  const ff = spawn('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'image2pipe', '-framerate', String(FPS), '-c:v', 'png', '-i', '-',
    '-c:v', 'libx264', '-preset', 'slow', '-crf', '17', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', out], { stdio: ['pipe', 'inherit', 'inherit'] });
  const total = FPS * DUR;
  for (let f = 0; f < total; f++) {
    const buf = await grab(f / FPS);
    if (!ff.stdin.write(buf)) await new Promise(r => ff.stdin.once('drain', r));
    if (f % 30 === 0) console.log(`frame ${f}/${total}`);
  }
  ff.stdin.end();
  await new Promise(r => ff.on('close', r));
  await browser.close();
  console.log('saved', out);
})();
