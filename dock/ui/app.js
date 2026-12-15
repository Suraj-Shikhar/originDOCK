// originDOCK UI (Bento Lime). `Dock` is the Android bridge (absent when opened in a desktop browser for testing).
const $ = id => document.getElementById(id);
const D = window.Dock || {setSpeaker() {}, speakerOn: () => false, phoneInfo: () => '{}', setWifi() {}, setBluetooth() {}, setOrientation() {}, vibrate() {},
  chooseMode() {}, getSettings: () => localStorage.dock || '{}', saveSettings: j => localStorage.dock = j,
  background: () => '', pickBackground() {}, clearBackground() {}};
const api = (path, body) => fetch('/api/' + path, body ? {method: 'POST', body: JSON.stringify(body)} : {})
  .then(r => r.json()).catch(() => ({}));
const icon = (name, cls = '') => `<span class="ms ${cls}">${name}</span>`;

const TILES = {clock: ['schedule', 'Clock'], notifications: ['notifications', 'Notifications'],
  music: ['music_note', 'Music'], obs: ['videocam', 'OBS']};
const ROTATIONS = {landscape: 'Landscape', reverse: 'Flipped', portrait: 'Portrait', auto: 'Auto-rotate'};
let settings = {tiles: Object.keys(TILES), mic: 'Mic/Aux', rotation: 'landscape', vibrate: true, apps: [null, null, null]};
let current = 'home', recording = false, notes = [];

/* ---------- navigation ---------- */
function open(view) {
  document.querySelectorAll('.view').forEach(v => v.classList.toggle('on', v.id === view));
  current = view;
  if (view === 'obs') obsRefresh();
  if (view === 'music') nowPlaying();
  if (view === 'settings') renderSettings();
  if (view === 'notifications') renderNotes();
}
const openSheet = () => document.querySelector('.sheet.open');
window.dockBack = () => openSheet() ? openSheet().classList.remove('open')
  : current === 'home' ? $('pages').scrollTo({left: 0, behavior: 'smooth'}) : open('home');
document.querySelectorAll('.back').forEach(b => b.onclick = () => open('home'));
document.querySelectorAll('[data-close]').forEach(b => b.onclick = () => b.closest('.sheet').classList.remove('open'));
$('pages').onscroll = () => {
  const i = Math.round($('pages').scrollLeft / $('pages').clientWidth);
  document.querySelectorAll('.dots i').forEach((d, j) => d.classList.toggle('on', i === j));
};

function renderTiles() {
  $('tiles').innerHTML = '';
  for (const id of [...settings.tiles.filter(t => TILES[t]), 'settings']) {
    const [ic, name] = TILES[id] || ['settings', 'Settings'];
    const b = document.createElement('button');
    b.className = 'c tile';
    b.innerHTML = icon(ic) + `<span></span>`;
    b.lastChild.textContent = name;
    b.onclick = () => open(id);
    $('tiles').append(b);
  }
}

/* ---------- settings + background live on the phone, so mode switches never lose them ---------- */
function loadSettings() {
  try { Object.assign(settings, JSON.parse(D.getSettings())); } catch (e) { }
  renderTiles(); renderApps(); applyBackground(); D.setOrientation(settings.rotation);
}
const saveSettings = patch => { Object.assign(settings, patch); D.saveSettings(JSON.stringify(settings)); };

function applyBackground() {
  const kind = D.background(), el = $('bg');  // '' | 'image' | 'video'
  el.innerHTML = '';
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
}
function renderSettings() {
  $('tilepick').innerHTML = '';
  for (const [id, [ic, name]] of Object.entries(TILES))
    chip($('tilepick'), icon(ic) + name, settings.tiles.includes(id), () => {
      const tiles = settings.tiles.includes(id) ? settings.tiles.filter(t => t !== id) : [...settings.tiles, id];
      saveSettings({tiles}); renderTiles(); renderSettings();
    });
  const p = JSON.parse(D.phoneInfo() || '{}');
  $('phonepick').innerHTML = '';
  chip($('phonepick'), icon(p.wifi ? 'wifi' : 'wifi_off') + 'Wi-Fi', p.wifi, () => { D.setWifi(!p.wifi); setTimeout(renderSettings, 1500); });
  chip($('phonepick'), icon(p.bt ? 'bluetooth' : 'bluetooth_disabled') + 'Bluetooth', p.bt, () => { D.setBluetooth(!p.bt); setTimeout(renderSettings, 1500); });
  $('vibtoggle').innerHTML = icon('vibration') + (settings.vibrate ? 'Vibrate on' : 'Vibrate off');
  $('vibtoggle').className = settings.vibrate ? 'on' : '';
  const kind = D.background();
  $('bginfo').textContent = kind ? `Using a ${kind} from this phone.` : 'Using the default background.';
  $('rotate').innerHTML = icon('screen_rotation') + ROTATIONS[settings.rotation];
}
$('vibtoggle').onclick = () => { saveSettings({vibrate: !settings.vibrate}); renderSettings(); };
$('bgchoose').onclick = () => D.pickBackground();
$('bgclear').onclick = () => { D.clearBackground(); applyBackground(); renderSettings(); };
$('rotate').onclick = () => {
  const keys = Object.keys(ROTATIONS), next = keys[(keys.indexOf(settings.rotation) + 1) % keys.length];
  saveSettings({rotation: next}); D.setOrientation(next); renderSettings();
};
$('tomode').onclick = () => D.chooseMode();

/* ---------- Windows app buttons (any app from the Start menu) ---------- */
let pickSlot = 0, allApps = [];
function renderApps() {
  document.querySelectorAll('.app').forEach(b => {
    const a = (settings.apps || [])[+b.dataset.slot];
    b.classList.toggle('empty', !a);
    b.innerHTML = a ? `<div class="letter"></div><small></small>` : icon('add') + '<small>Add app</small>';
    if (a) { b.querySelector('.letter').textContent = a.name[0]; b.querySelector('small').textContent = a.name; }
  });
}
function pickApp(slot) {
  pickSlot = slot; $('appfilter').value = ''; $('appsheet').classList.add('open');
  api('apps').then(list => { allApps = Array.isArray(list) ? list : []; renderAppList(); });
}
function renderAppList() {
  const q = $('appfilter').value.toLowerCase();
  $('applist').innerHTML = '';
  for (const a of allApps.filter(a => a.name.toLowerCase().includes(q))) {
    const b = document.createElement('button');
    b.textContent = a.name;
    b.onclick = () => { setSlot(a); $('appsheet').classList.remove('open'); };
    $('applist').append(b);
  }
}
function setSlot(a) { const apps = [...(settings.apps || [null, null, null])]; apps[pickSlot] = a; saveSettings({apps}); renderApps(); }
$('appfilter').oninput = renderAppList;
$('appclear').onclick = () => { setSlot(null); $('appsheet').classList.remove('open'); };
document.querySelectorAll('.app').forEach(b => {
  let timer, long = false;
  b.ontouchstart = () => { long = false; timer = setTimeout(() => { long = true; pickApp(+b.dataset.slot); }, 600); };
  b.ontouchend = b.ontouchmove = () => clearTimeout(timer);
  b.onclick = () => {
    if (long) return;  // long-press = change app
    const a = (settings.apps || [])[+b.dataset.slot];
    a ? api('launch', {id: a.id}).then(r => r.error && toast({title: a.name, body: 'Could not open this app'})) : pickApp(+b.dataset.slot);
  };
});

/* ---------- stats + batteries ---------- */
function stat(id, pct, label) { $(id).style.width = (pct ?? 0) + '%'; $(id + 'v').textContent = label; }
const battIcon = name => /mouse|evofox|mx |logi/i.test(name) ? 'mouse' : /bud|pod|head|ear|airdope|stone/i.test(name) ? 'headphones' : 'bluetooth';
async function refreshStats() {
  const s = await api('stats'), p = JSON.parse(D.phoneInfo() || '{}');
  stat('cpu', s.cpu, (s.cpu ?? '–') + '%');
  stat('gpu', s.gpu, (s.gpu ?? '–') + '%');
  $('gpul').textContent = s.gpu_temp != null ? `GPU ${s.gpu_temp}°` : 'GPU';
  stat('ram', s.ram, s.ram_gb ? s.ram_gb.split('/')[0] + 'G' : '–');
  stat('disk', s.disk, (s.disk ?? '–') + '%');
  $('netline').textContent = [s.ssid, notes.length ? `${notes.length} notification${notes.length > 1 ? 's' : ''}` : ''].filter(Boolean).join(' · ');
  $('ssid').textContent = s.ssid || 'Wi-Fi';
  const rows = [['laptop_chromebook', s.battery, s.charging, ''], ['smartphone', p.battery, p.charging, ''],
    ...(s.bt_devices || []).map(d => [battIcon(d.name), d.battery, false, d.name.replace(/ BT$/, '')])];
  $('batts').innerHTML = '';
  for (const [ic, pct, chg, name] of rows) {
    const d = document.createElement('div');
    d.innerHTML = icon(ic) + '<span></span>' + (chg ? icon('bolt', 'chg') : '');
    d.querySelector('span:not(.ms)').textContent = `${name ? name + ' ' : ''}${pct ?? '–'}%`;
    $('batts').append(d);
  }
}

/* ---------- clock ---------- */
function tick() {
  const d = new Date();
  $('mintime').textContent = $('bigtime').textContent = d.toTimeString().slice(0, 5);
  $('mindate').textContent = d.toLocaleDateString('en-GB', {weekday: 'short', day: 'numeric', month: 'short'}).toUpperCase();
  $('bigdate').textContent = d.toLocaleDateString(undefined, {weekday: 'long', day: 'numeric', month: 'long'});
}

/* ---------- PC controls ---------- */
let sliding = false; // don't move a slider the user is dragging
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
  $('pcmic').classList.toggle('on', !a.micMuted);
  $('pcmic').querySelector('.ms').textContent = a.micMuted ? 'mic_off' : 'mic';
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
$('airplane').onclick = () => api('pc', {action: 'All', on: $('airplane').classList.contains('on')}).then(showPc);
$('pcmute').onclick = () => api('audio', {mute: true}).then(showAudio);
$('pcmic').onclick = () => api('audio', {micmute: true}).then(showAudio);
for (const [id, send] of [['pcbright', v => api('pc', {action: 'bright', level: v}).then(showPc)],
                          ['pcvol', v => api('audio', {vol: v}).then(showAudio)]]) {
  $(id).oninput = () => { sliding = true; };
  $(id).onchange = e => { send(+e.target.value).finally(() => { sliding = false; }); };
}
/* phone as speaker: off -> phone + laptop -> phone only (laptop muted) -> off */
const SPK = ['off', 'both', 'phone'];
let spk = 'off', mutedBySpk = false, lastAudio = {};
function showSpk() {
  $('phonespk').classList.toggle('on', spk !== 'off');
  $('phonespk').querySelector('.ms').textContent = spk === 'phone' ? 'speaker_phone' : spk === 'both' ? 'speaker' : 'speaker_phone';
  if (spk !== 'off') $('outname').textContent = spk === 'both' ? 'Phone + laptop speakers' : 'Phone speaker only';
}
$('phonespk').onclick = async () => {
  spk = SPK[(SPK.indexOf(spk) + 1) % SPK.length];
  D.setSpeaker(spk !== 'off');
  if (spk === 'phone' && !lastAudio.muted) { mutedBySpk = true; showAudio(await api('audio', {mute: true})); }
  if (spk === 'off' && mutedBySpk) { mutedBySpk = false; showAudio(await api('audio', {mute: true})); }  // give the laptop its sound back
  showSpk();
};
$('devbtn').onclick = e => { e.preventDefault(); $('sheet').classList.add('open'); api('audio').then(showAudio); };

/* ---------- notifications (floating toast on any screen, tap to dismiss) ---------- */
let toastTimer;
function renderNotes() {
  $('notelist').innerHTML = notes.length ? '' : '<p class="meta">No notifications yet.</p>';
  for (const n of notes) {
    const d = document.createElement('div');
    d.className = 'note';
    d.innerHTML = '<small></small><b></b><span></span>';
    d.querySelector('small').textContent = n.time;
    d.querySelector('b').textContent = n.title;
    d.querySelector('span').textContent = n.body;
    $('notelist').append(d);
  }
}
function toast(n) {
  $('toast').innerHTML = '<b></b><span></span>';
  $('toast').querySelector('b').textContent = n.title;
  $('toast').querySelector('span').textContent = n.body;
  $('toast').classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => $('toast').classList.remove('show'), 5000);
  if (settings.vibrate) D.vibrate(250);
}
$('toast').onclick = () => { clearTimeout(toastTimer); $('toast').classList.remove('show'); };
$('clearnotes').onclick = () => { notes = []; renderNotes(); };
new EventSource('/api/events').onmessage = m => {
  const n = JSON.parse(m.data);
  notes.unshift(n); notes = notes.slice(0, 50);
  toast(n);
  if (current === 'notifications') renderNotes();
};

/* ---------- music ---------- */
async function nowPlaying() {
  const n = await api('nowplaying'), playing = n.status === 'Playing';
  for (const s of ['', '2']) {
    $('nptitle' + s).textContent = n.title || 'Nothing playing';
    $('npartist' + s).textContent = n.artist || '';
    $('pp' + s).textContent = playing ? 'pause_circle' : 'play_circle';
  }
  $('npapp').textContent = n.app ? n.app.replace(/\.exe$/i, '').split(/[\\!]/).pop() : '';
}
document.querySelectorAll('[data-key]').forEach(b => b.onclick = () =>
  api('media', {key: b.dataset.key}).then(() => setTimeout(nowPlaying, 700)));

/* ---------- OBS ---------- */
const obs = (...args) => api('obs', {args}).then(r => { $('obsstatus').textContent = (r.out || '').split('\n')[0]; return r; });
async function obsStatus() {
  const r = await obs('status');
  recording = /Recording: True/.test(r.out || '');
  $('rec').classList.toggle('on', recording);
  $('rectext').textContent = recording ? ((r.out.match(/Time: (\d+:\d+:\d+)/) || [])[1] || 'Stop') : 'REC';
}
async function obsScenes() {
  const r = await obs('scenes');
  if (!r.ok) return;
  const [cur, ...names] = r.out.split('\n'), active = cur.replace('current=', '');
  $('scenes').innerHTML = '';
  for (const n of names.reverse()) {  // OBS lists scenes bottom-up
    const b = document.createElement('button');
    b.textContent = n; b.className = n === active ? 'cur' : '';
    b.onclick = () => obs('scene', n).then(obsScenes);
    $('scenes').append(b);
  }
}
const obsRefresh = () => { obsScenes(); obsStatus(); };
$('rec').onclick = () => obs(...(recording ? ['stop', '-Label', 'dock'] : ['start'])).then(obsStatus);
$('replaysave').onclick = () => obs('replay-save', '-Label', 'dock-replay');
$('replayon').onclick = () => obs('replay-on');
$('mic').onclick = () => obs('mute', settings.mic).then(r => $('mic').classList.toggle('on', /: True/.test(r.out || '')));

/* ---------- start ---------- */
loadSettings();
if (D.speakerOn()) spk = 'both';  // page reloaded while the speaker was running
tick(); setInterval(tick, 1000);
api('notifications').then(h => { if (Array.isArray(h)) notes = h; refreshStats(); });
setInterval(refreshStats, 2000);
pcState(); setInterval(() => current === 'home' && !sliding && !openSheet() && pcState(), 8000);
nowPlaying(); setInterval(() => (current === 'home' || current === 'music') && nowPlaying(), 5000);
setInterval(() => current === 'obs' && obsStatus(), 3000);
