// ストア用の画像を作り直す
//   node render-graphics.js <出力先(store)> <画面の見本のフォルダ（中に ja/ と en/）> [太字フォント(woff2)のあるフォルダ]
// フォントは @fontsource/noto-sans-jp の files フォルダを渡す（なければ端末のゴシック体で描く）
// 画面の見本は、Robolectric + Roborazzi でサンプルのアプリを表示して描いたもの（1-list / 2-detail / 3-groups / 4-home-plan）
const { chromium } = require('playwright');
const fs = require('fs');
const [store, shots, fontDir] = process.argv.slice(2);

const face = (file) => fontDir && fs.existsSync(`${fontDir}/${file}`)
  ? `@font-face{font-family:Logo;font-weight:900;src:url(data:font/woff2;base64,${fs.readFileSync(`${fontDir}/${file}`).toString('base64')})}` : '';
const fonts = `<style>${face('noto-sans-jp-japanese-900-normal.woff2')}${face('noto-sans-jp-latin-900-normal.woff2')}
  body{margin:0;font-family:Logo,'Noto Sans JP','IPAPGothic',sans-serif;font-weight:900}</style>`;

// 正方形のアイコン：赤い地に、赤が点いた縦型の信号（アプリのアイコンと同じ絵。108 のうち中央の 72 を切り出す）
const icon = (size) => `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="18 18 72 72">
  <rect x="18" y="18" width="72" height="72" fill="#E3130A"/>
  <rect x="39" y="23" width="30" height="62" rx="15" fill="#fff"/>
  <rect x="41" y="25" width="26" height="58" rx="13" fill="#14171A"/>
  <circle cx="54" cy="38" r="9.5" fill="#FF2A1C"/><ellipse cx="50.5" cy="33" rx="3" ry="2" fill="#fff" opacity=".5"/>
  <circle cx="54" cy="54" r="6.5" fill="#4A4F55"/><circle cx="54" cy="70" r="6.5" fill="#4A4F55"/></svg>`;

// 横長のロゴ：水色・黄・赤の 3 つが点いた横型の信号
const signal = (width) => `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" viewBox="0 0 156 60">
  <rect x="2" y="2" width="152" height="56" rx="28" fill="#14171A" stroke="#6B7280" stroke-width="2"/>
  <circle cx="32" cy="30" r="19" fill="#35B6F2"/><circle cx="78" cy="30" r="19" fill="#FFC400"/><circle cx="124" cy="30" r="19" fill="#F5190F"/>
  <g fill="#fff" opacity=".45"><ellipse cx="26" cy="22" rx="6" ry="4"/><ellipse cx="72" cy="22" rx="6" ry="4"/><ellipse cx="118" cy="22" rx="6" ry="4"/></g></svg>`;

const feature = (title, tagline) => `${fonts}<body><div style="width:1024px;height:500px;background:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:26px">
  <div style="display:flex;align-items:center;gap:36px">${signal(330)}<div style="font-size:112px;line-height:1;color:#0B0B0B">${title}</div></div>
  <div style="font-size:44px;color:#0B0B0B">${tagline}</div></div></body>`;

(async () => {
  const b = await chromium.launch();
  const p = await b.newPage({ viewport: { width: 512, height: 512 } });
  await p.setContent(`<body style="margin:0">${icon(512)}</body>`);
  await p.screenshot({ path: `${store}/icon-512.png` });

  await p.setViewportSize({ width: 1024, height: 500 });
  await p.setContent(feature('アプリ整理', '入っているアプリを、<span style="color:#E3130A">信号の色</span>で点検'));
  await p.evaluate(() => document.fonts.ready);
  await p.screenshot({ path: `${store}/feature-graphic-1024x500.png` });
  await p.setContent(feature('App Check', 'Review your apps by <span style="color:#E3130A">traffic-light</span> colours'));
  await p.evaluate(() => document.fonts.ready);
  await p.screenshot({ path: `${store}/feature-graphic-1024x500-en.png` });

  // スクリーンショット：横 1080 に縮め、下の広告の空きを切り落として 1080×2156（長い辺が短い辺の 2 倍以内）にする。
  // 見本のフォルダには ja/ と en/ があり、それぞれ screenshots/ と screenshots-en/ に出す
  if (shots) {
    await p.setViewportSize({ width: 1080, height: 2156 });
    for (const [lang, out] of [['ja', 'screenshots'], ['en', 'screenshots-en']]) {
      if (!fs.existsSync(`${shots}/${lang}`)) continue;
      fs.mkdirSync(`${store}/${out}`, { recursive: true });
      for (const name of ['1-list', '2-detail', '3-groups', '4-home-plan']) {
        const data = fs.readFileSync(`${shots}/${lang}/${name}.png`).toString('base64');
        await p.setContent(`<body style="margin:0;overflow:hidden;background:#fff"><img src="data:image/png;base64,${data}" style="width:1080px;display:block"></body>`);
        await p.screenshot({ path: `${store}/${out}/${name}.png` });
      }
    }
  }
  await b.close();
})();
