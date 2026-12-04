// node render.js                → out/video_noaudio.mp4 (450프레임)
// node render.js --still 1 4.5  → out/still_1.png ...
// node render.js --thumb        → out/thumbnail.png
const { chromium } = require('playwright');
const { spawn } = require('child_process');
const http = require('http'), path = require('path'), fs = require('fs');
const FPS = 30, DUR = 15, root = __dirname, outDir = path.join(root, 'out');
fs.mkdirSync(outDir, { recursive: true });
const MIME = { '.html': 'text/html', '.js': 'text/javascript', '.ttf': 'font/ttf' };
const server = http.createServer((req, res) => {
  const f = path.join(root, decodeURIComponent(req.url.split('?')[0]));
  if (!f.startsWith(root) || !fs.existsSync(f) || fs.statSync(f).isDirectory()) { res.writeHead(404); return res.end(); }
  res.writeHead(200, { 'Content-Type': MIME[path.extname(f)] || 'application/octet-stream' }); fs.createReadStream(f).pipe(res);
});
(async () => {
  await new Promise(r => server.listen(0, r));
  const port = server.address().port, args = process.argv.slice(2);
  const browser = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const page = await browser.newPage({ viewport: { width: 1080, height: 1920 } });
  page.on('console', m => console.log('[page]', m.text()));
  page.on('pageerror', e => console.error('[page error]', e.message));
  await page.goto(`http://localhost:${port}/index.html?capture`);
  await page.waitForFunction(() => window.READY === true, null, { timeout: 300000 });
  const grab = async t => {
    const url = await page.evaluate(tt => { window.renderFrame(tt); return document.getElementById('cv').toDataURL('image/png'); }, t);
    return Buffer.from(url.split(',')[1], 'base64');
  };
  if (args[0] === '--thumb') {
    const url = await page.evaluate(() => { window.renderThumb(); return document.getElementById('cv').toDataURL('image/png'); });
    fs.writeFileSync(path.join(outDir, 'thumbnail.png'), Buffer.from(url.split(',')[1], 'base64')); console.log('thumbnail.png');
  } else if (args[0] === '--still') {
    for (const t of args.slice(1)) { const t0 = Date.now(); fs.writeFileSync(path.join(outDir, `still_${t}.png`), await grab(parseFloat(t))); console.log(t, Date.now() - t0, 'ms'); }
  } else {
    const ff = spawn('ffmpeg', ['-y', '-loglevel', 'error', '-f', 'image2pipe', '-framerate', String(FPS), '-c:v', 'png', '-i', '-',
      '-c:v', 'libx264', '-preset', 'slow', '-crf', '17', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', path.join(outDir, 'video_noaudio.mp4')], { stdio: ['pipe', 'inherit', 'inherit'] });
    const from = +(process.env.FROM || 0), to = +(process.env.TO || FPS * DUR);
    for (let f = from; f < to; f++) {
      const buf = await grab(f / FPS);
      if (!ff.stdin.write(buf)) await new Promise(r => ff.stdin.once('drain', r));
      if (f % 15 === 0) console.log(`frame ${f}/${to}`);
    }
    ff.stdin.end(); await new Promise(r => ff.on('close', r));
  }
  await browser.close(); server.close();
})();
