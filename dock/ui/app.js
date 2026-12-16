// originDOCK UI (Bento Lime). `Dock` is the Android bridge (absent when opened in a desktop browser for testing).
const $ = id => document.getElementById(id);
const D = window.Dock || {setSpeaker() {}, speakerOn: () => false, phoneInfo: () => '{}', setOrientation() {}, vibrate() {}, haptic() {},
  chooseMode() {}, getSettings: () => localStorage.dock || '{}', saveSettings: j => localStorage.dock = j,
  background: () => '', pickBackground() {}, clearBackground() {}, getClip: () => '', setClip() {}, setScreenDim() {}};
const api = (path, body) => fetch('/api/' + path, body ? {method: 'POST', body: JSON.stringify(body)} : {})
  .then(r => r.json()).catch(() => ({}));
const icon = (name, cls = '') => `<span class="ms ${cls}">${name}</span>`;
const wait = ms => new Promise(r => setTimeout(r, ms));

const TILES = {clock: ['schedule', 'Clock'], notifications: ['notifications', 'Notifications'], music: ['music_note', 'Music'],
  apps: ['apps', 'Apps'], clipboard: ['content_paste', 'Clipboard'], obs: ['videocam', 'OBS']};
const ACCENTS = ['auto', '#c6f432', '#ff8a3d', '#ffc83d', '#4be3a5', '#5ac8fa', '#b388ff', '#ff6fae', '#f2f2f2'];
const FONTS = ['Space Grotesk', 'Inter', 'Outfit', 'Sora', 'JetBrains Mono'];
const DFONTS = [...FONTS, 'Doto'];  // dotted Doto only reads well big, so it's a clock font only
const ROTATIONS = {landscape: 'Landscape', reverse: 'Flipped', portrait: 'Portrait', auto: 'Auto-rotate'};
const STANDBY = {0: 'Off', 1: '1 min', 5: '5 min', 15: '15 min'};
let settings = {tiles: Object.keys(TILES), mic: 'Mic/Aux', rotation: 'landscape', vibrate: true, haptics: true,
  apps: [null, null, null, null], appList: [], accent: '#c6f432', font: FONTS[0], city: null, standby: 5};
let current = 'home', recording = false, notes = [], unread = 0, artColor = null, lastTouch = Date.now();

/* ---------- navigation (with a short zoom/fade between screens) ---------- */
function show(view) {
  document.querySelectorAll('.view').forEach(v => v.classList.toggle('on', v.id === view));
  current = view;
  if (view === 'obs') obsRefresh();
  if (view === 'music') nowPlaying();
  if (view === 'settings') renderSettings();
  if (view === 'notifications') { unread = 0; renderNotes(); }
  if (view === 'apps') renderLaunch();
  if (view === 'clock') renderTool();
  if (view === 'clipboard') clipRefresh();
}
const open = view => document.startViewTransition && view !== current ? document.startViewTransition(() => show(view)) : show(view);
const openSheet = () => document.querySelector('.sheet.open');
const closeSheets = () => document.querySelectorAll('.sheet.open').forEach(s => s.classList.remove('open'));
window.dockBack = () => $('menu').classList.contains('open') ? closeMenu() : openSheet() ? closeSheets()
  : current === 'home' ? $('pages').scrollTo({left: 0, behavior: 'smooth'}) : open('home');
document.querySelectorAll('.back').forEach(b => b.onclick = () => open('home'));
document.querySelectorAll('[data-close]').forEach(b => b.onclick = closeSheets);
document.querySelectorAll('.sheet').forEach(s => s.onclick = e => e.target === s && closeSheets());  // tap outside closes
$('pages').onscroll = () => {
  const i = Math.round($('pages').scrollLeft / $('pages').clientWidth);
  document.querySelectorAll('.dots i').forEach((d, j) => d.classList.toggle('on', i === j));
};
document.oncontextmenu = e => e.preventDefault();  // long-press is ours

/* ---------- long-press: options menu ---------- */
function hold(el, fn) {
  let t, x, y;
  el.addEventListener('pointerdown', e => { el.held = false; x = e.clientX; y = e.clientY; t = setTimeout(() => { el.held = true; fn(e); }, 500); });
  el.addEventListener('pointermove', e => { if (Math.hypot(e.clientX - x, e.clientY - y) > 10) clearTimeout(t); });
  for (const ev of ['pointerup', 'pointercancel']) el.addEventListener(ev, () => clearTimeout(t));
  el.addEventListener('click', e => { if (el.held) { el.held = false; e.stopImmediatePropagation(); } }, true);  // a hold is not a tap
}
function menu(e, items) {
  const m = $('menu');
  m.innerHTML = '';
  for (const [ic, label, fn] of items) {
    const b = document.createElement('button');
    b.innerHTML = icon(ic) + '<span></span>'; b.lastChild.textContent = label;
    b.onclick = () => { closeMenu(); fn(); };
    m.append(b);
  }
  m.classList.add('open');
  m.style.left = Math.min(e.clientX, innerWidth - m.offsetWidth - 8) + 'px';
  m.style.top = Math.min(e.clientY, innerHeight - m.offsetHeight - 8) + 'px';
}
const closeMenu = () => $('menu').classList.remove('open');
document.addEventListener('pointerdown', e => { if (!e.target.closest('.menu')) closeMenu(); }, true);

/* ---------- page 2 tiles: hold and drag to reorder, hold and let go to hide ---------- */
function renderTiles() {
  $('tiles').innerHTML = '';
  for (const id of [...settings.tiles.filter(t => TILES[t]), 'settings']) {
    const [ic, name] = TILES[id] || ['settings', 'Settings'];
    const b = document.createElement('button');
    b.className = 'c tile' + ($('tiles').children.length ? '' : ' lime');  // first tile is the highlighted one
    b.dataset.id = id;
    b.innerHTML = icon(ic) + `<span></span>`;
    b.lastChild.textContent = name;
    b.onclick = () => open(id);
    if (id !== 'settings') hold(b, e => dragTile(b, e));
    $('tiles').append(b);
  }
}
function dragTile(b, e) {
  const pages = $('pages'), x0 = e.clientX, y0 = e.clientY;
  let target = null, moved = false;
  pages.style.overflowX = 'hidden';  // the pager must not scroll while a tile is carried
  b.classList.add('lift'); D.haptic();
  try { b.setPointerCapture(e.pointerId); } catch (_) { }
  const move = ev => {
    if (Math.hypot(ev.clientX - x0, ev.clientY - y0) > 8) moved = true;
    b.style.transform = `translate(${ev.clientX - x0}px,${ev.clientY - y0}px) scale(1.05)`;
    const over = document.elementsFromPoint(ev.clientX, ev.clientY).map(el => el.closest('.tile')).find(t => t && t !== b);
    if (target) target.classList.remove('target');
    target = over && over.dataset.id !== 'settings' ? over : null;
    if (target) target.classList.add('target');
  };
  const up = ev => {
    b.removeEventListener('pointermove', move); b.removeEventListener('pointerup', up); b.removeEventListener('pointercancel', up);
    pages.style.overflowX = ''; b.classList.remove('lift'); b.style.transform = '';
    if (target) target.classList.remove('target');
    if (!moved) return menu(ev, [['visibility_off', 'Hide this tile', () => { saveSettings({tiles: settings.tiles.filter(t => t !== b.dataset.id)}); renderTiles(); }]]);
    if (target) {
      const tiles = settings.tiles.filter(t => t !== b.dataset.id);
      tiles.splice(tiles.indexOf(target.dataset.id) + (target.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_PRECEDING ? 1 : 0), 0, b.dataset.id);
      saveSettings({tiles}); renderTiles();
    }
  };
  b.addEventListener('pointermove', move); b.addEventListener('pointerup', up); b.addEventListener('pointercancel', up);
}

/* ---------- settings + background live on the phone, so mode switches never lose them ---------- */
function loadSettings() {
  try { Object.assign(settings, JSON.parse(D.getSettings())); } catch (e) { }
  settings.dfont = settings.dfont || settings.font;  // the clock starts in the text font
  // tiles added in an update show up once for existing setups
  const seen = settings.seenTiles || ['clock', 'notifications', 'music', 'obs', ...(settings.appsTileAdded ? ['apps'] : [])];
  const added = Object.keys(TILES).filter(t => !seen.includes(t));
  if (added.length || !settings.seenTiles) saveSettings({tiles: [...new Set([...settings.tiles, ...added])], seenTiles: Object.keys(TILES)});
  renderTiles(); renderApps(); applyBackground(); applyLook(); D.setOrientation(settings.rotation);
}
const saveSettings = patch => { Object.assign(settings, patch); D.saveSettings(JSON.stringify(settings)); };

/* ---------- look: accent (fixed, or taken from the album cover), fonts ---------- */
const inkFor = hex => { const n = parseInt(hex.slice(1), 16), l = .299 * (n >> 16) + .587 * (n >> 8 & 255) + .114 * (n & 255); return l > 140 ? '#0d0d0d' : '#f7f7f7'; };
function applyLook() {
  const r = document.documentElement.style, acc = settings.accent === 'auto' ? artColor || ACCENTS[1] : settings.accent;
  r.setProperty('--lime', acc); r.setProperty('--ink', inkFor(acc));
  r.setProperty('--font', `'${settings.font}'`); r.setProperty('--dfont', `'${settings.dfont}'`);
}
function coverColor(img) { // most colourful average of the cover, made bright enough to be an accent
  const c = document.createElement('canvas'), x = c.getContext('2d');
  c.width = c.height = 24; x.drawImage(img, 0, 0, 24, 24);
  const px = x.getImageData(0, 0, 24, 24).data;
  let r = 0, g = 0, b = 0, w = 0;
  for (let i = 0; i < px.length; i += 4) {
    const s = Math.max(px[i], px[i + 1], px[i + 2]) - Math.min(px[i], px[i + 1], px[i + 2]) + 1;  // weight by saturation
    r += px[i] * s; g += px[i + 1] * s; b += px[i + 2] * s; w += s;
  }
  [r, g, b] = [r / w, g / w, b / w];
  const max = Math.max(r, g, b), k = max ? 230 / max : 1;  // brighten to ~90% so it reads on dark tiles
  return '#' + [r, g, b].map(v => Math.round(Math.min(255, v * k)).toString(16).padStart(2, '0')).join('');
}
function swatches(parent, colors, current, onpick) {
  parent.innerHTML = '';
  for (const c of colors) {
    const b = document.createElement('button');
    b.style.background = c === 'auto' ? 'conic-gradient(#ff6fae,#ffc83d,#4be3a5,#5ac8fa,#b388ff,#ff6fae)' : c;
    if (c === 'auto') { b.textContent = 'Auto'; b.setAttribute('aria-label', 'Accent from album cover'); } else b.setAttribute('aria-label', c);
    b.className = c === current ? 'on' : '';
    b.onclick = () => onpick(c);
    parent.append(b);
  }
}

function applyBackground() {
  const kind = D.background(), el = $('bg');  // '' | 'image' | 'video'
  el.innerHTML = '';
  document.body.classList.toggle('hasbg', !!kind);
  if (!kind) return;
  const media = document.createElement(kind === 'video' ? 'video' : 'img');
  Object.assign(media, {src: '/phone-bg?' + Date.now(), autoplay: true, loop: true, muted: true, playsInline: true});
  el.append(media);
}
window.onBackground = () => { applyBackground(); renderSettings(); };

function chip(parent, html, on, onclick) {
  const b = document.createElement('button');
  b.innerHTML = html; b.className = on ? 'on' : ''; b.onclick = onclick;
  parent.append(b);
  return b;
}
function fontChips(parent, list, key) {
  parent.innerHTML = '';
  for (const f of list) {
    const b = chip(parent, '', settings[key] === f, () => { saveSettings({[key]: f}); applyLook(); renderSettings(); });
    b.textContent = f; b.style.fontFamily = `'${f}'`;
  }
}
function renderSettings() {
  $('tilepick').innerHTML = '';
  for (const [id, [ic, name]] of Object.entries(TILES))
    chip($('tilepick'), icon(ic) + name, settings.tiles.includes(id), () => {
      const tiles = settings.tiles.includes(id) ? settings.tiles.filter(t => t !== id) : [...settings.tiles, id];
      saveSettings({tiles}); renderTiles(); renderSettings();
    });
  swatches($('accentpick'), ACCENTS, settings.accent, c => { saveSettings({accent: c}); applyLook(); renderSettings(); });
  fontChips($('dfontpick'), DFONTS, 'dfont');
  fontChips($('fontpick'), FONTS, 'font');
  $('standbypick').innerHTML = '';
  for (const [m, label] of Object.entries(STANDBY))
    chip($('standbypick'), label, settings.standby === +m, () => { saveSettings({standby: +m}); renderSettings(); });
  $('vibtoggle').innerHTML = icon('vibration') + (settings.vibrate ? 'Buzz on notifications' : 'No buzz');
  $('vibtoggle').className = settings.vibrate ? 'on' : '';
  $('haptoggle').innerHTML = icon('touch_app') + (settings.haptics ? 'Tap feedback on' : 'Tap feedback off');
  $('haptoggle').className = settings.haptics ? 'on' : '';
  const kind = D.background();
  $('bginfo').textContent = kind ? `Using a ${kind} from this phone.` : 'Using the default background.';
  if (document.activeElement !== $('city')) $('city').value = settings.city ? settings.city.name : '';
  $('cityinfo').textContent = settings.city ? `Weather for ${settings.city.name}${settings.city.country ? ', ' + settings.city.country : ''}.` : 'Type a city to show the weather on the clock.';
  $('rotate').innerHTML = icon('screen_rotation') + ROTATIONS[settings.rotation];
}
$('vibtoggle').onclick = () => { saveSettings({vibrate: !settings.vibrate}); renderSettings(); };
$('haptoggle').onclick = () => { saveSettings({haptics: !settings.haptics}); renderSettings(); };
$('bgchoose').onclick = () => D.pickBackground();
$('bgclear').onclick = () => { D.clearBackground(); applyBackground(); renderSettings(); };
$('rotate').onclick = () => {
  const keys = Object.keys(ROTATIONS), next = keys[(keys.indexOf(settings.rotation) + 1) % keys.length];
  saveSettings({rotation: next}); D.setOrientation(next); renderSettings();
};
$('tomode').onclick = () => D.chooseMode();
$('citysave').onclick = async () => {
  const name = $('city').value.trim();
  if (!name) { saveSettings({city: null}); weather = null; renderSettings(); return; }
  $('cityinfo').textContent = 'Looking up…';
  const r = await api('geocode?name=' + encodeURIComponent(name));
  if (r.latitude == null) { $('cityinfo').textContent = `Couldn't find "${name}". Try another spelling.`; return; }
  saveSettings({city: {name: r.name, country: r.country || '', lat: r.latitude, lon: r.longitude}});
  $('city').blur(); renderSettings(); fetchWeather();
};

/* ---------- Windows apps: 4 home slots + the Apps page ---------- */
let onPick = null, allApps = [];
const hue = s => [...s].reduce((h, c) => (h * 31 + c.charCodeAt(0)) % 360, 7);
function letter(name) {
  const d = document.createElement('div');
  d.className = 'letter'; d.textContent = name[0].toUpperCase(); d.style.background = `hsl(${hue(name)} 75% 68%)`;
  return d;
}
function renderApps() {
  document.querySelectorAll('.slot.app').forEach(b => {
    const a = (settings.apps || [])[+b.dataset.slot];
    b.classList.toggle('empty', !a);
    b.innerHTML = a ? '<small></small>' : icon('add') + '<small>Add app</small>';
    if (a) { b.prepend(letter(a.name)); b.querySelector('small').textContent = a.name; }
    b.setAttribute('aria-label', a ? `Open ${a.name} (hold for options)` : 'Add an app');
  });
}
function pickApp(then, canClear) {
  onPick = then; $('appfilter').value = ''; $('appclear').hidden = !canClear; $('appsheet').classList.add('open');
  loadApps().then(renderAppList);
}
const loadApps = () => allApps.length ? Promise.resolve(allApps) : api('apps').then(l => allApps = Array.isArray(l) ? l : []);
function renderAppList() {
  const q = $('appfilter').value.toLowerCase();
  $('applist').innerHTML = '';
  for (const a of allApps.filter(a => a.name.toLowerCase().includes(q))) {
    const b = document.createElement('button');
    b.append(letter(a.name), a.name);
    b.onclick = () => { onPick(a); closeSheets(); };
    $('applist').append(b);
  }
}
const setSlot = slot => a => { const apps = [...(settings.apps || [])]; apps[slot] = a; saveSettings({apps}); renderApps(); };
const launch = a => api('launch', {id: a.id}).then(r => r.error ? toast({title: a.name, body: 'Could not open this app'}) : toast({title: 'Opening ' + a.name, body: ''}, null, 1500));
$('appfilter').oninput = renderAppList;
$('appclear').onclick = () => { onPick(null); closeSheets(); };
document.querySelectorAll('.slot.app').forEach(b => {
  const slot = +b.dataset.slot, app = () => (settings.apps || [])[slot];
  b.onclick = () => app() ? launch(app()) : pickApp(setSlot(slot), true);
  hold(b, e => menu(e, [['swap_horiz', 'Change app', () => pickApp(setSlot(slot), true)],
    ...(app() ? [['delete', 'Empty this slot', () => setSlot(slot)(null)]] : [])]));
});
function renderLaunch() {
  $('applaunch').innerHTML = settings.appList.length ? '' : '<p class="meta">Tap Add to put your Windows apps here.</p>';
  for (const [i, a] of settings.appList.entries()) {
    const b = document.createElement('button');
    b.className = 'c'; b.append(letter(a.name), Object.assign(document.createElement('span'), {textContent: a.name}));
    b.onclick = () => launch(a);
    hold(b, e => menu(e, [['delete', 'Remove ' + a.name, () => {
      const before = settings.appList;
      saveSettings({appList: before.filter((_, j) => j !== i)}); renderLaunch();
      toast({title: a.name + ' removed', body: 'Tap to undo'}, () => { saveSettings({appList: before}); renderLaunch(); });
    }]]));
    $('applaunch').append(b);
  }
}
$('appadd').onclick = () => pickApp(a => { if (a && !settings.appList.some(x => x.id === a.id)) saveSettings({appList: [...settings.appList, a]}); renderLaunch(); });

/* ---------- stats, mini graphs, batteries, offline state ---------- */
const hist = {cpu: [], gpu: [], ram: []}; let fails = 0;
function spark(id, pct, label) {
  $(id + 'v').textContent = label;
  if (pct == null) return;
  const h = hist[id];
  if (!h.length) h.push(...Array(59).fill(pct));  // start as a flat line, real history fills in from the right
  h.push(pct); if (h.length > 60) h.shift();  // last 2 minutes
  const pts = h.map((v, i) => `${(i + 60 - h.length)},${(20 - v / 5).toFixed(1)}`);
  $(id).firstChild.setAttribute('d', `M${pts.join(' L')}`);
}
const battIcon = name => /mouse|evofox|mx |logi/i.test(name) ? 'mouse' : /bud|pod|head|ear|airdope|stone/i.test(name) ? 'headphones' : 'bluetooth';
async function refreshStats() {
  const s = await api('stats'), p = JSON.parse(D.phoneInfo() || '{}');
  fails = s.cpu == null ? fails + 1 : 0;
  $('clocktile').classList.toggle('wait', s.cpu == null);
  spark('cpu', s.cpu, (s.cpu ?? '–') + '%');
  spark('gpu', s.gpu, (s.gpu ?? '–') + '%');
  $('gpul').textContent = s.gpu_temp != null ? `GPU ${s.gpu_temp}°` : 'GPU';
  spark('ram', s.ram, s.ram_gb ? s.ram_gb.split('/')[0] + 'G' : '–');
  $('disk').style.width = (s.disk ?? 0) + '%'; $('diskv').textContent = (s.disk ?? '–') + '%';
  $('netline').innerHTML = fails >= 3 ? icon('cloud_off') + 'PC not responding'
    : (weather ? icon(weather.icon) + weather.temp + '°' : '') + (unread ? `${weather ? ' · ' : ''}${icon('notifications')}${unread}` : '');
  $('ssid').textContent = s.ssid || 'Wi-Fi';
  const rows = [['laptop_chromebook', s.battery, s.charging, ''], ['smartphone', p.battery, p.charging, ''],
    ...(s.bt_devices || []).map(d => [battIcon(d.name), d.battery, false, d.name.replace(/ BT$/, '').split(' ')[0]])];
  $('batts').innerHTML = '';
  for (const [ic, pct, chg, name] of rows) {
    const d = document.createElement('div');
    d.innerHTML = icon(ic) + '<span></span>' + (chg ? icon('bolt', 'chg') : '');
    d.querySelector('span:not(.ms)').textContent = `${name ? name + ' ' : ''}${pct ?? '–'}%`;
    $('batts').append(d);
  }
  charging = !!p.charging;
}

/* ---------- weather (Open-Meteo through the PC, city from Settings) ---------- */
let weather = null;
const WX = [[[0], 'sunny', 'clear_night', 'Clear'], [[1, 2], 'partly_cloudy_day', 'partly_cloudy_night', 'Partly cloudy'], [[3], 'cloud', 'cloud', 'Cloudy'],
  [[45, 48], 'foggy', 'foggy', 'Fog'], [[71, 73, 75, 77, 85, 86], 'weather_snowy', 'weather_snowy', 'Snow'], [[95, 96, 99], 'thunderstorm', 'thunderstorm', 'Storm']];
async function fetchWeather() {
  if (!settings.city) return;
  const r = await api(`weather?lat=${settings.city.lat}&lon=${settings.city.lon}`);
  if (!r.current) return;
  const code = r.current.weather_code, day = r.current.is_day,
    m = WX.find(([codes]) => codes.includes(code)) || [[], 'rainy', 'rainy', 'Rain'];  // 51-67, 80-82 are all rain
  weather = {icon: day ? m[1] : m[2], text: m[3], temp: Math.round(r.current.temperature_2m),
    hi: Math.round(r.daily.temperature_2m_max[0]), lo: Math.round(r.daily.temperature_2m_min[0])};
}

/* ---------- clock + its tools: stopwatch (laps), timer, focus (25 min work / 5 min break) ---------- */
let tool = 'clock', charging = false;
const saved = JSON.parse(localStorage.tools || '{}');  // tools keep running across page reloads
const sw = saved.sw || {run: false, acc: 0, t0: 0, laps: []};
const cd = saved.cd || {timer: {run: false, left: 0, end: 0, total: 0}, focus: {run: false, left: 25 * 60000, end: 0, total: 25 * 60000, brk: false, round: 1}};
const saveTools = () => localStorage.tools = JSON.stringify({sw, cd});
const two = n => String(Math.floor(n)).padStart(2, '0');
const swMs = () => sw.acc + (sw.run ? Date.now() - sw.t0 : 0);
const left = c => c.run ? Math.max(0, c.end - Date.now()) : c.left;
const setBig = (a, b, c) => { $('bh').textContent = a; $('bm').textContent = b; $('bs').textContent = c; };
const hhmm = d => d.toTimeString().slice(0, 5);
function dateLine(d) {
  $('bigdate').innerHTML = '';
  $('bigdate').append(d.toLocaleDateString(undefined, {weekday: 'long', day: 'numeric', month: 'long'}));
  if (weather) $('bigdate').insertAdjacentHTML('beforeend', ` · ${icon(weather.icon)}${weather.temp}° <small>${weather.hi}° / ${weather.lo}°</small>`);
}
function tick() {
  const d = new Date(), t = d.toTimeString();
  $('minh').textContent = t.slice(0, 2); $('minm').textContent = t.slice(2, 5);
  $('mindate').textContent = d.toLocaleDateString('en-GB', {weekday: 'short', day: 'numeric', month: 'short'}).toUpperCase();
  checkTimers();
}
function draw() { // the big readout of whichever tool is open
  const now = new Date();
  if (tool === 'clock') {
    const t = now.toTimeString();
    setBig(t.slice(0, 2), t.slice(2, 5), t.slice(6, 8));
    $('tbar').style.width = (now.getSeconds() + now.getMilliseconds() / 1000) / 60 * 100 + '%';
    if (now.getSeconds() === 0 || !$('bigdate').textContent) dateLine(now);
  } else if (tool === 'stopwatch') {
    const ms = swMs();
    if (ms < 3600000) setBig(two(ms / 60000), ':' + two(ms / 1000 % 60), '.' + Math.floor(ms / 100 % 10));
    else setBig(String(Math.floor(ms / 3600000)), ':' + two(ms / 60000 % 60), two(ms / 1000 % 60));
    $('tbar').style.width = (ms / 1000 % 60) / 60 * 100 + '%';
  } else {
    const c = cd[tool], sec = Math.ceil(left(c) / 1000);  // whole seconds, like a kitchen timer
    if (sec < 3600) setBig(two(sec / 60), ':' + two(sec % 60), '');
    else setBig(String(Math.floor(sec / 3600)), ':' + two(sec / 60 % 60), two(sec % 60));
    $('tbar').style.width = (c.total ? left(c) / c.total * 100 : 0) + '%';
  }
}
function checkTimers() { // runs every second on any screen, so a timer finishes even when you're elsewhere
  for (const [name, c] of Object.entries(cd)) {
    if (!c.run || left(c) > 0) continue;
    c.run = false; c.left = 0; D.vibrate(400);
    if (name === 'focus') {
      toast({title: c.brk ? 'Break over' : 'Focus done', body: c.brk ? 'Back to work' : 'Take 5 minutes'});
      if (c.brk) c.round++;
      c.brk = !c.brk; c.total = c.left = (c.brk ? 5 : 25) * 60000; c.end = Date.now() + c.left; c.run = true;
    } else toast({title: 'Timer done', body: ''});
    saveTools();
    if (current === 'clock') renderTool();
  }
}
function ctl(buttons) {
  $('toolctl').innerHTML = '';
  for (const [label, fn, main, off] of buttons) {  // buttons never move; ones that don't apply yet are greyed out
    const b = document.createElement('button');
    b.textContent = label; b.className = main ? 'main' : ''; b.disabled = !!off;
    b.onclick = () => { fn(); saveTools(); renderTool(); };
    $('toolctl').append(b);
  }
}
const runCd = (c, on) => { if (on) c.end = Date.now() + c.left; else c.left = left(c); c.run = on; };
function renderTool() {
  document.querySelectorAll('[data-tool]').forEach(b => b.classList.toggle('on', b.dataset.tool === tool));
  $('laps').innerHTML = '';
  if (tool === 'clock') { ctl([]); dateLine(new Date()); }
  else if (tool === 'stopwatch') {
    $('bigdate').textContent = sw.run ? 'Running' : sw.acc ? 'Paused' : 'Stopwatch';
    ctl([[sw.run ? 'Pause' : sw.acc ? 'Resume' : 'Start', () => { if (sw.run) sw.acc = swMs(); else sw.t0 = Date.now(); sw.run = !sw.run; }, true],
      ['Lap', () => sw.laps.unshift(swMs()), false, !sw.run],
      ['Reset', () => { sw.run = false; sw.acc = 0; sw.laps = []; }, false, !sw.acc && !sw.run]]);
    sw.laps.slice(0, 4).forEach((ms, i) => $('laps').insertAdjacentHTML('beforeend',
      `<span>Lap ${sw.laps.length - i} <b>${two(ms / 60000)}:${two(ms / 1000 % 60)}.${Math.floor(ms / 100 % 10)}</b></span>`));
  } else if (tool === 'timer') {
    const c = cd.timer;
    $('bigdate').textContent = c.run ? 'Ends at ' + hhmm(new Date(c.end)) : left(c) ? 'Paused' : 'Add time to start';
    const add = m => () => { c.left = left(c) + m * 60000; c.total = Math.max(c.total, c.left); if (c.run) c.end = Date.now() + c.left; };
    ctl([['+1 min', add(1)], ['+5 min', add(5)], ['+10 min', add(10)],
      [c.run ? 'Pause' : 'Start', () => runCd(c, !c.run), true, !left(c)], ['Reset', () => { c.run = false; c.left = c.total = 0; }, false, !left(c)]]);
  } else {
    const c = cd.focus;
    $('bigdate').textContent = (c.brk ? 'Break' : 'Focus · round ' + c.round) + (c.run ? ' · until ' + hhmm(new Date(c.end)) : '');
    ctl([[c.run ? 'Pause' : 'Start', () => runCd(c, !c.run), true],
      ['Skip', () => { c.run = false; c.left = 0; c.end = Date.now(); c.run = true; }],
      ['Reset', () => Object.assign(c, {run: false, left: 25 * 60000, total: 25 * 60000, brk: false, round: 1})]]);
  }
  draw();
}
document.querySelectorAll('[data-tool]').forEach(b => b.onclick = () => { tool = b.dataset.tool; renderTool(); });
$('clocktile').onclick = () => open('clock');

/* ---------- StandBy: idle + charging -> dimmed desk clock; any touch wakes it ---------- */
let standby = null;  // {view, tool} to go back to
function enterStandby() {
  standby = {view: current, tool};
  closeSheets(); closeMenu(); tool = 'clock'; show('clock');
  $('clock').classList.add('standby'); D.setScreenDim(true);
}
function exitStandby() {
  $('clock').classList.remove('standby'); D.setScreenDim(false);
  tool = standby.tool; show(standby.view); standby = null;
}
setInterval(() => {
  if (!standby && settings.standby && charging && Date.now() - lastTouch > settings.standby * 60000) enterStandby();
}, 5000);
let swallowClick = false;
document.addEventListener('pointerdown', e => {
  lastTouch = Date.now();
  if (standby) { e.stopPropagation(); e.preventDefault(); swallowClick = true; exitStandby(); return; }
  if (settings.haptics && e.target.closest('button, input[type=range], .mus')) D.haptic();
}, true);
document.addEventListener('click', e => { if (swallowClick) { swallowClick = false; e.stopPropagation(); e.preventDefault(); } }, true);

/* ---------- PC controls ---------- */
let sliding = false; // don't move a slider the user is holding
function showPc(st) {
  if (!st || st.error) return;
  if (!sliding && st.brightness != null) $('pcbright').value = st.brightness;
  for (const b of document.querySelectorAll('[data-radio]')) {
    const on = !!st[b.dataset.radio];
    b.classList.toggle('on', on);
    b.querySelector('.ms').textContent = b.dataset.radio === 'WiFi' ? (on ? 'wifi' : 'wifi_off') : (on ? 'bluetooth' : 'bluetooth_disabled');
  }
  $('btlabel').textContent = st.Bluetooth ? 'Bluetooth' : 'Bluetooth off';
  $('airplane').classList.toggle('on', !!st.airplane);
}
function showAudio(a) {
  if (!a || a.error) return;
  lastAudio = a;
  if (!sliding) $('pcvol').value = a.volume;
  $('pcmute').classList.toggle('on', a.muted);
  $('pcmute').innerHTML = icon(a.muted ? 'volume_off' : 'volume_up') + `<small>${a.muted ? 'Muted' : 'Sound on'}</small>`;
  $('pcmic').classList.toggle('on', a.micMuted);  // highlighted = muted, like the Sound tile
  $('pcmic').innerHTML = icon(a.micMuted ? 'mic_off' : 'mic') + `<small>${a.micMuted ? 'Mic muted' : 'Mic on'}</small>`;
  const out = (a.out || []).find(d => d.default);
  $('outname').textContent = out ? out.name.replace(/^Speakers \((.*)\)$/, '$1') : '';
  showSpk();
  for (const [list, devs] of [['outs', a.out], ['ins', a.in]]) {
    $(list).innerHTML = '';
    for (const d of devs || []) {
      const b = document.createElement('button');
      b.className = 'dev' + (d.default ? ' on' : ''); b.textContent = d.name;
      b.onclick = () => api('audio', {default: d.id}).then(showAudio);
      $(list).append(b);
    }
  }
}
const pcState = () => { api('pc').then(showPc); api('audio').then(showAudio); };
document.querySelectorAll('[data-pc]').forEach(b => b.onclick = () => api('pc', {action: b.dataset.pc}).then(showPc));
document.querySelectorAll('[data-radio]').forEach(b => b.onclick = () =>
  api('pc', {action: b.dataset.radio, on: !b.classList.contains('on')}).then(showPc));
hold($('wifitile'), () => openWifi());
hold($('bttile'), e => menu(e, [['settings', 'Bluetooth settings on the PC', () => api('pc', {action: 'btsettings'})]]));
let armTimer;  // airplane mode cuts Wi-Fi and Bluetooth, so it takes two taps
$('airplane').onclick = () => {
  if (!$('airplane').classList.contains('arm')) {
    $('airplane').classList.add('arm');
    toast({title: 'Airplane mode', body: 'Tap ✈ again within 3 seconds to switch it ' + ($('airplane').classList.contains('on') ? 'off' : 'on')}, null, 3000);
    armTimer = setTimeout(() => $('airplane').classList.remove('arm'), 3000);
    return;
  }
  clearTimeout(armTimer); $('airplane').classList.remove('arm');
  api('pc', {action: 'All', on: $('airplane').classList.contains('on')}).then(showPc);
};
$('pcmute').onclick = () => api('audio', {mute: true}).then(showAudio);
$('pcmic').onclick = () => api('audio', {micmute: true}).then(showAudio);
// a slider counts as "held" from the first move until its value is sent, or until it is let go without a change
function slider(el, send, flag) {
  let pending = false;
  el.addEventListener('input', () => flag(true));
  el.addEventListener('change', () => { pending = true; send(+el.value).finally(() => { pending = false; flag(false); }); });
  for (const ev of ['pointerup', 'pointercancel', 'touchend']) el.addEventListener(ev, () => setTimeout(() => pending || flag(false), 80));
}
slider($('pcbright'), v => api('pc', {action: 'bright', level: v}).then(showPc), on => sliding = on);
slider($('pcvol'), v => api('audio', {vol: v}).then(showAudio), on => sliding = on);
/* phone as speaker: off -> phone + laptop -> phone only (laptop muted) -> off */
const SPK = ['off', 'both', 'phone'];
let spk = 'off', mutedBySpk = false, lastAudio = {};
function showSpk() {
  $('phonespk').classList.toggle('on', spk !== 'off');
  $('phonespk').querySelector('.ms').textContent = spk === 'both' ? 'speaker' : 'speaker_phone';
  $('phonespk').querySelector('small').textContent = {off: 'Phone off', both: 'Phone + PC', phone: 'Phone only'}[spk];
  if (spk !== 'off') $('outname').textContent = spk === 'both' ? 'Phone + laptop speakers' : 'Phone speaker only';
}
$('phonespk').onclick = async () => {
  spk = SPK[(SPK.indexOf(spk) + 1) % SPK.length];
  D.setSpeaker(spk !== 'off');
  if (spk === 'phone' && !lastAudio.muted) { mutedBySpk = true; showAudio(await api('audio', {mute: true})); }
  if (spk === 'off' && mutedBySpk) { mutedBySpk = false; showAudio(await api('audio', {mute: true})); }  // give the laptop its sound back
  showSpk();
};
/* sound sheet: devices + per-app volume (the Windows mixer) */
async function renderMixer() {
  const apps = await api('mixer');
  $('mixer').innerHTML = Array.isArray(apps) && apps.length ? '' : '<p class="meta">No app is playing sound.</p>';
  for (const a of Array.isArray(apps) ? apps : []) {
    const d = document.createElement('label');
    d.className = 'mix';
    d.innerHTML = '<span><b></b><i></i></span><input type="range" min="0" max="100">';
    d.querySelector('b').textContent = a.name; d.querySelector('i').textContent = a.vol + '%';
    const r = d.querySelector('input'); r.value = a.vol; r.setAttribute('aria-label', a.name + ' volume');
    r.oninput = () => d.querySelector('i').textContent = r.value + '%';
    r.onchange = () => api('mixer', {id: a.id, vol: +r.value});
    $('mixer').append(d);
  }
}
$('devbtn').onclick = () => { $('sheet').classList.add('open'); api('audio').then(showAudio); renderMixer(); };
/* known Wi-Fi networks (hold the Wi-Fi tile) */
async function openWifi() {
  $('wifisheet').classList.add('open');
  $('wifilist').innerHTML = '<p class="meta">Loading…</p>';
  const w = await api('wifi');
  $('wifilist').innerHTML = '';
  for (const name of w.known || []) {
    const b = document.createElement('button');
    b.className = 'dev' + (name === w.current ? ' on' : ''); b.textContent = name;
    b.onclick = () => api('wifi', {connect: name}).then(r => { toast({title: r.ok ? 'Connecting to ' + name : 'Could not connect', body: ''}); setTimeout(openWifi, 4000); });
    $('wifilist').append(b);
  }
}

/* ---------- notifications (floating toast on any screen; swipe one away in the list) ---------- */
let toastTimer, toastAction = null;
const ago = n => { const m = Math.round((Date.now() / 1000 - (n.ts || 0)) / 60); return !n.ts ? n.time : m < 1 ? 'now' : m < 60 ? m + ' min' : n.time; };
function renderNotes() {
  $('notelist').innerHTML = notes.length ? '' : '<p class="meta">No notifications.</p>';
  for (const n of notes) {
    const d = document.createElement('div');
    d.className = 'note';
    d.innerHTML = '<small></small><b></b><span></span>';
    d.querySelector('small').textContent = ago(n);
    d.querySelector('b').textContent = n.title;
    d.querySelector('span').textContent = n.body;
    swipeAway(d, () => { notes = notes.filter(x => x !== n); api('notifications', {delete: n.id}); renderNotes(); });
    $('notelist').append(d);
  }
}
function swipeAway(el, gone) {
  let x0 = null, dx = 0;
  el.ontouchstart = e => { x0 = e.touches[0].clientX; dx = 0; el.classList.add('drag'); };
  el.ontouchmove = e => {
    if (x0 == null) return;
    dx = e.touches[0].clientX - x0;
    el.style.transform = `translateX(${dx}px)`; el.style.opacity = 1 - Math.min(1, Math.abs(dx) / el.offsetWidth);
  };
  el.ontouchend = () => {
    el.classList.remove('drag'); x0 = null;
    if (Math.abs(dx) > el.offsetWidth * .35) { el.style.transform = `translateX(${Math.sign(dx) * 110}%)`; el.style.opacity = 0; setTimeout(gone, 200); }
    else { el.style.transform = ''; el.style.opacity = ''; }
  };
}
function toast(n, action = null, ms = 5000) {
  $('toast').innerHTML = '<b></b><span></span>';
  $('toast').querySelector('b').textContent = n.title;
  $('toast').querySelector('span').textContent = n.body;
  $('toast').classList.add('show');
  toastAction = action;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => $('toast').classList.remove('show'), ms);
}
$('toast').onclick = () => { clearTimeout(toastTimer); $('toast').classList.remove('show'); if (toastAction) toastAction(); toastAction = null; };
$('clearnotes').onclick = () => {
  const before = notes;
  notes = []; renderNotes(); api('notifications', {clear: true});
  if (before.length) toast({title: 'Notifications cleared', body: ''});
};
new EventSource('/api/events').onmessage = m => {
  const n = JSON.parse(m.data);
  notes.unshift(n); notes = notes.slice(0, 50);
  if (current !== 'notifications') unread++;
  toast(n);
  if (settings.vibrate) D.vibrate(250);
  if (current === 'notifications') renderNotes();
};

/* ---------- music: cover art, timeline, accent from the cover ---------- */
let track = {pos: 0, dur: 0, playing: false, at: 0, title: null}, seeking = false;
async function nowPlaying() {
  const n = await api('nowplaying'), playing = n.status === 'Playing';
  for (const s of ['', '2']) {
    $('nptitle' + s).textContent = n.title || 'Nothing playing';
    $('npartist' + s).textContent = n.artist || '';
    $('pp' + s).textContent = playing ? 'pause_circle' : 'play_circle';
  }
  $('npapp').textContent = n.app ? n.app.replace(/\.exe$/i, '').split(/[\\!]/).pop() : '';
  if (n.title !== track.title) loadCover(n.title);
  track = {pos: n.pos || 0, dur: n.dur || 0, playing, at: Date.now(), title: n.title};
  $('timeline').style.visibility = track.dur ? '' : 'hidden';  // some apps don't report a timeline
  $('seek').max = Math.floor(track.dur); $('tdur').textContent = mmss(track.dur);
  showPos();
  $('sbmusic').innerHTML = '';
  if (n.title && playing) {
    if (cover) $('sbmusic').append(Object.assign(new Image(), {src: cover.src}));
    $('sbmusic').append(Object.assign(document.createElement('span'), {textContent: n.title + (n.artist ? ' · ' + n.artist : '')}));
  }
}
let cover = null;
function loadCover(title) {
  const reset = () => {
    cover = null; artColor = null; applyLook();
    for (const id of ['art1', 'art2']) $(id).innerHTML = icon('music_note');
    $('mblur').classList.remove('on');
  };
  if (!title) return reset();
  const img = new Image();
  img.onload = () => {
    cover = img;
    for (const id of ['art1', 'art2']) { $(id).innerHTML = ''; $(id).append(Object.assign(new Image(), {src: img.src, alt: ''})); }
    $('mblur').style.backgroundImage = `url("${img.src}")`; $('mblur').classList.add('on');
    artColor = coverColor(img); applyLook();
    if (settings.accent === 'auto' && settings.autoColor !== artColor) saveSettings({autoColor: artColor});  // other modes use it too
  };
  img.onerror = reset;
  img.src = '/api/art?k=' + encodeURIComponent(title);
}
const mmss = t => `${Math.floor(t / 60)}:${String(Math.floor(t % 60)).padStart(2, '0')}`;
function showPos() { // between polls, move the slider ourselves
  if (!track.dur) { $('prog1').style.width = 0; return; }
  const p = Math.min(track.dur, track.pos + (track.playing ? (Date.now() - track.at) / 1000 : 0));
  $('prog1').style.width = p / track.dur * 100 + '%';
  if (seeking) return;
  $('seek').value = p; $('tpos').textContent = mmss(p);
}
$('seek').addEventListener('input', () => $('tpos').textContent = mmss(+$('seek').value));
slider($('seek'), v => api('seek', {pos: v}).then(() => setTimeout(nowPlaying, 500)), on => seeking = on);
$('mustile').onclick = e => { if (!e.target.closest('button')) open('music'); };
document.querySelectorAll('[data-key]').forEach(b => b.onclick = () =>
  api('media', {key: b.dataset.key}).then(() => setTimeout(nowPlaying, 700)));

/* ---------- OBS ---------- */
const obs = (...args) => api('obs', {args}).then(r => {
  const out = (r.out || '').split('\n')[0].replace(/^.*?\.ps1\s*:\s*/, '');  // no script paths on screen
  $('obsstatus').textContent = /not reachable/i.test(out) ? '' : out;
  $('obs').classList.toggle('offline', /not reachable/i.test(r.out || ''));
  return r;
});
async function obsStatus() {
  const r = await obs('status');
  recording = /Recording: True/.test(r.out || '');
  $('rec').classList.toggle('on', recording);
  $('rectext').textContent = recording ? ((r.out.match(/Time: (\d+:\d+:\d+)/) || [])[1] || 'Stop') : 'REC';
}
async function obsScenes() {
  const r = await obs('scenes');
  $('scenes').innerHTML = '';
  if (!r.ok) {
    const e = document.createElement('div');
    e.className = 'empty';
    e.innerHTML = icon('videocam_off') + '<span>OBS isn\'t open on the PC.<br>Open it, and turn on Tools → WebSocket Server Settings.</span>';
    const obsApp = (await loadApps()).find(a => /^OBS Studio/i.test(a.name));
    if (obsApp) { const b = document.createElement('button'); b.className = 'pill'; b.textContent = 'Open OBS'; b.onclick = () => launch(obsApp); e.append(b); }
    $('scenes').append(e);
    return;
  }
  const [cur, ...names] = r.out.split('\n'), active = cur.replace('current=', '');
  for (const n of names.reverse()) {  // OBS lists scenes bottom-up
    const b = document.createElement('button');
    b.textContent = n; b.className = 'c' + (n === active ? ' cur' : '');
    b.onclick = () => obs('scene', n).then(obsScenes);
    $('scenes').append(b);
  }
}
const obsRefresh = () => { obsScenes(); obsStatus(); };
$('rec').onclick = () => obs(...(recording ? ['stop', '-Label', 'dock'] : ['start'])).then(obsStatus);
$('replaysave').onclick = () => obs('replay-save', '-Label', 'dock-replay');
$('replayon').onclick = () => obs('replay-on');
$('mic').onclick = () => obs('mute', settings.mic).then(r => $('mic').classList.toggle('on', /: True/.test(r.out || '')));

/* ---------- clipboard: PC <-> phone ---------- */
async function clipRefresh() {
  $('phoneclip').textContent = D.getClip();
  $('pcclip').textContent = (await api('clipboard')).text || '';
}
$('cliprefresh').onclick = clipRefresh;
$('topone').onclick = () => { D.setClip($('pcclip').textContent); clipRefresh(); toast({title: 'Copied to the phone', body: ''}, null, 2000); };
$('topc').onclick = () => api('clipboard', {text: D.getClip()}).then(r => { clipRefresh(); toast({title: r.ok ? 'Sent to the PC' : 'Could not reach the PC', body: ''}, null, 2000); });

/* ---------- start ---------- */
loadSettings();
if (D.speakerOn()) spk = 'both';  // page reloaded while the speaker was running
$('clocktile').classList.add('wait');
tick(); setInterval(tick, 1000);
setInterval(() => current === 'clock' && draw(), 100);
setInterval(() => (current === 'home' || current === 'music') && showPos(), 1000);
api('notifications').then(h => { if (Array.isArray(h)) notes = h; refreshStats(); });
setInterval(refreshStats, 2000);
pcState(); setInterval(() => current === 'home' && !sliding && !openSheet() && pcState(), 8000);
nowPlaying(); setInterval(() => (current === 'home' || current === 'music' || standby) && nowPlaying(), 5000);
setInterval(() => current === 'obs' && obsStatus(), 3000);
fetchWeather(); setInterval(fetchWeather, 15 * 60000);
