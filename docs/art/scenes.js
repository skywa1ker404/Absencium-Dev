const ph = (inner, cx, cy, s = 1, r = 0) => `<div class="phone" style="left:${cx - 180}px;top:${cy - 390}px;transform:rotate(${r}deg) scale(${s})"><div class="screen">${inner}</div></div>`;
const deco = (list) => list.map(([k, size, x, y, col]) => `<div class="blob" style="left:${x}px;top:${y}px">${shape(k, size, col)}</div>`).join('');
const chips = (arr, st = '') => arr.map(t => `<span class="chip" style="background:rgba(99,113,105,.13);color:#3F4A45;font-size:17px;padding:9px 18px;${st}">${t}</span>`).join('');
const heroScene = (w, h, k, tag) => ({
  w, h, bg: 'linear-gradient(120deg,#FBF5E3 0%,#EEF1DE 55%,#DCE8D6 100%)',
  html: () => deco([['cookie', 520 * k, w * .62, -h * .2, 'rgba(216,229,207,.7)'], ['flower', 300 * k, w * .5, h * .62, 'rgba(226,227,184,.6)'], ['sunny', 200 * k, -60 * k, h * .72, 'rgba(213,225,221,.8)']]) +
    `<div style="position:absolute;left:${96 * k}px;top:0;bottom:0;width:${700 * k}px;display:flex;flex-direction:column;justify-content:center">
<div class="tag" style="font-size:${17 * k}px;align-self:flex-start">${tag}</div><h1 style="font-size:${128 * k}px;line-height:1;letter-spacing:${-3 * k}px;color:#3F4A45">Absencium</h1>
<p style="font-size:${30 * k}px;line-height:1.35;margin-top:${22 * k}px;color:#56656B;font-weight:500;max-width:${700 * k}px">Attendance, notes and deadlines for students.<br>On your phone, and nowhere else.</p>
<div style="display:flex;flex-wrap:wrap;gap:${10 * k}px;margin-top:${30 * k}px;zoom:${k}">${chips(['Offline-first', 'No ads, no tracking', 'GPL-3.0', 'Android 9+'])}</div></div>` +
    ph(S.attendance(), w * .6, h * .56, .86 * k * 1.0, -7) + ph(S.vault(), w * .89, h * .58, .86 * k, 7) + ph(S.home(), w * .745, h * .52, 1 * k, 0)
});
const SC = {};
SC.hero = heroScene(1600, 820, 1, 'Student companion for Android');
SC.social = heroScene(1280, 640, .78, 'Open source · GPL-3.0');
SC.og = heroScene(1200, 630, .75, 'Open source · GPL-3.0');

const feat = (o) => ({
  w: 1400, h: 640, bg: `linear-gradient(${o.left ? 100 : 260}deg,${o.c1} 0%,#FBF5E3 78%)`,
  html: () => deco([[o.shape, 360, o.left ? 880 : -80, -120, 'rgba(255,255,255,.5)'], [o.shape2 || 'flower', 220, o.left ? 80 : 1100, 470, 'rgba(255,255,255,.4)']]) +
    `<div class="cap" style="${o.left ? 'left:620px;' : 'left:100px;'}top:0;bottom:0;width:690px;display:flex;flex-direction:column;justify-content:center"><div class="tag" style="align-self:flex-start">${o.tag}</div><h2>${o.title}</h2><ul>${o.items.map(t => `<li><b>${ic('check', 16, 'color:#fff')}</b>${t}</li>`).join('')}</ul></div>` +
    o.phones.map(p => ph(p[0](), p[1], p[2], p[3] || .82, p[4] || 0)).join('')
});
SC['feature-attendance'] = feat({ left: true, c1: '#E2E3B8', shape: 'cookie', tag: 'Attendance', title: 'Attendance that<br>does the maths', items: ['Present, absent, excused or bunked, per subject', 'See how many lectures you can still skip', 'Timetable, holidays and exam days built in'], phones: [[S.attendance, 190, 380, .8, -5], [S.timetable, 440, 400, .86, 3]] });
SC['feature-vault'] = feat({ left: false, c1: '#D6E4D2', shape: 'flower', tag: 'Vault', title: 'A vault for<br>your notes', items: ['One folder per subject', 'Block editor with photos, sketches and recordings', 'A trash you can restore from'], phones: [[S.vault, 1000, 380, .8, -4], [() => S.editor(false), 1250, 400, .86, 4]] });
SC['feature-ai'] = feat({ left: true, c1: '#D5E1DD', shape: 'sunny', tag: 'AI, optional', title: 'AI, on<br>your terms', items: ['Off until you switch it on', 'Your own provider and your own key', 'Summarise, shorten, translate, quiz yourself'], phones: [[S.ai, 190, 380, .8, -5], [() => S.editor(true), 440, 400, .86, 3]] });
SC['feature-study'] = feat({ left: false, c1: '#FFD3C3', shape: 'cookie', shape2: 'sunny', tag: 'Study', title: 'Study tools<br>in one place', items: ['Focus timer, stopwatch and breaks', 'Flashcards, grades and GPA', 'An exam countdown on your home screen'], phones: [[S.study, 1000, 380, .8, -4], [S.exams, 1250, 400, .86, 4]] });

SC['feature-looks'] = { w: 1400, h: 640, bg: 'linear-gradient(100deg,#E4E0F0 0%,#FBF5E3 80%)', html: () => deco([['clover', 380, 900, -130, 'rgba(255,255,255,.5)'], ['puffy', 220, 70, 470, 'rgba(255,255,255,.4)']]) +
  `<div class="cap" style="left:620px;top:0;bottom:0;width:690px;display:flex;flex-direction:column;justify-content:center"><div class="tag" style="align-self:flex-start">Looks</div><h2>Make it<br>your own</h2><ul>${['Light, dark and Monet colours', 'Colour presets, Liquid Glass and more styles', 'Corner radius, bottom bar and avatar shape'].map(t => `<li><b>${ic('check', 16, 'color:#fff')}</b>${t}</li>`).join('')}</ul></div>` + ph(S.appearance(), 190, 380, .82, -5) + ph(S.home(), 440, 400, .86, 3) };

SC.presets = { w: 1400, h: 560, bg: 'linear-gradient(100deg,#FBF5E3 0%,#E9EEDB 100%)', html: () => deco([['cookie', 360, -90, 300, 'rgba(216,229,207,.7)']]) +
  `<div class="cap" style="left:96px;top:0;bottom:0;width:380px;display:flex;flex-direction:column;justify-content:center"><div class="tag" style="align-self:flex-start">Colour</div><h2 style="font-size:46px">Pick a preset,<br>or mix your own</h2><p style="margin-top:18px;font-size:20px;line-height:1.4;color:#56656B">Light and dark schemes, Monet on Android 12 and newer, or your own hex colours.</p></div>
<div style="position:absolute;left:520px;top:50%;transform:translateY(-50%);display:grid;grid-template-columns:repeat(4,196px);gap:26px 22px">${PRESETS.map(presetTile).join('')}</div>` };

SC.privacy = { w: 1400, h: 560, bg: 'linear-gradient(100deg,#FBF5E3 0%,#E2ECD9 100%)', html: () => deco([['sunny', 300, 1130, -100, 'rgba(255,255,255,.5)']]) +
  `<svg width="1400" height="560" style="position:absolute;inset:0"><path d="M820 280 C 900 280, 940 280, 1010 280" stroke="#637169" stroke-width="3" stroke-dasharray="3 12" stroke-linecap="round" fill="none"/><path d="M1000 268 L1016 280 L1000 292" fill="none" stroke="#637169" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg>` +
  `<div style="position:absolute;left:90px;top:96px;width:430px"><h3 style="font-size:36px;color:#3F4A45">Stays on your phone</h3><div style="display:flex;flex-wrap:wrap;gap:11px;margin-top:20px">${['Attendance', 'Notes', 'Timetable', 'Exams', 'Settings', 'Backups'].map(t => `<span class="chip" style="background:#fff;color:#3F4A45;font-size:19px;padding:10px 18px;box-shadow:0 1px 4px rgba(80,90,70,.15)">${ic('check', 17, 'color:#637169')}${t}</span>`).join('')}</div>
<div style="margin-top:32px;font-size:20px;color:#56656B;line-height:1.4">No account, no ads, no analytics.<br>A backup is a file you choose to make.</div>
<div style="display:flex;gap:10px;margin-top:22px">${['Accounts', 'Ads', 'Analytics'].map(t => `<span class="chip" style="border:2px dashed #9AA7A3;color:#7C8B88;font-size:17px;padding:8px 16px;text-decoration:line-through">${t}</span>`).join('')}</div></div>` +
  ph(`<div class="pad" style="display:grid;place-items:center;padding:0"><div style="display:grid;place-items:center;gap:18px;transform:translateY(-30px)">${shape('cookie', 150, '#637169', ic('lock', 70, 'color:#EEE8DA'))}<div style="font-size:23px;font-weight:700;color:#4E5E63">Your data</div><div class="sub" style="max-width:220px;text-align:center">Notes, attendance and settings live here.</div></div></div>`, 690, 285, .66, 0) +
  `<div style="position:absolute;left:1030px;top:96px;width:300px"><h3 style="font-size:36px;color:#3F4A45">Leaves only if you say so</h3><div style="margin-top:22px;display:flex;gap:16px;align-items:center"><div style="width:96px;height:96px;border-radius:30px;background:#D5E1DD;display:grid;place-items:center;color:#5A7A88">${ic('cloud', 56)}</div><div style="font-size:19px;line-height:1.35;color:#56656B">Optional AI. Only what you press send on, to the provider you chose.</div></div><div style="margin-top:22px"><span class="chip" style="background:#3F4A45;color:#fff;font-size:17px;padding:9px 18px">AI Features: off by default</span></div></div>` };

SC.gallery = { w: 1600, h: 740, bg: 'linear-gradient(120deg,#FBF5E3 0%,#EAF0DE 100%)', html: () => deco([['cookie', 420, -120, 300, 'rgba(216,229,207,.6)'], ['flower', 360, 1380, -100, 'rgba(226,227,184,.6)']]) +
  [S.home, S.attendance, S.vault, S.study, S.appearance].map((f, i) => ph(f(), 190 + i * 305, 392, .8, 0)).join('') };

/* One phone on a transparent background, for the website and for the README. */
[['home', S.home], ['attendance', S.attendance], ['timetable', S.timetable], ['vault', S.vault], ['editor', () => S.editor(false)], ['editor-ai', () => S.editor(true)], ['study', S.study], ['exams', S.exams], ['ai', S.ai], ['appearance', S.appearance]]
  .forEach(([n, f]) => SC['phone-' + n] = { w: 440, h: 850, bg: 'transparent', html: () => ph(f(), 220, 420, 1, 0) });
