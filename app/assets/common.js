// Shared by every mode page: the dock's accent colour + fonts, tap feedback, small helpers.
const $ = id => document.getElementById(id);
const icon = name => `<span class="ms">${name}</span>`;
const pad = n => String(n).padStart(2, '0');
const look = (() => { try { return JSON.parse(Dock.getSettings()); } catch (e) { return {}; } })();
(() => {
  const acc = (look.accent === 'auto' ? look.autoColor : look.accent) || '#c6f432', r = document.documentElement.style;  // auto = last album-cover colour
  const n = parseInt(acc.slice(1), 16), light = .299 * (n >> 16) + .587 * (n >> 8 & 255) + .114 * (n & 255) > 140;
  r.setProperty('--lime', acc); r.setProperty('--ink', light ? '#0d0d0d' : '#f7f7f7');
  if (look.font) r.setProperty('--font', `'${look.font}'`);
  r.setProperty('--dfont', `'${look.dfont || look.font || 'Space Grotesk'}'`);
})();
document.addEventListener('pointerdown', e => { if (look.haptics !== false && e.target.closest('button')) Dock.haptic(); }, true);
document.oncontextmenu = e => e.preventDefault();

// Current weather for the city saved in the dock's Settings, straight from Open-Meteo (free, no key)
const WX = [[[0], 'sunny', 'clear_night'], [[1, 2], 'partly_cloudy_day', 'partly_cloudy_night'], [[3], 'cloud', 'cloud'],
  [[45, 48], 'foggy', 'foggy'], [[71, 73, 75, 77, 85, 86], 'weather_snowy', 'weather_snowy'], [[95, 96, 99], 'thunderstorm', 'thunderstorm']];
async function weatherNow() {
  if (!look.city) return null;
  try {
    const r = await (await fetch(`https://api.open-meteo.com/v1/forecast?latitude=${look.city.lat}&longitude=${look.city.lon}&current=temperature_2m,weather_code,is_day`)).json();
    const m = WX.find(([codes]) => codes.includes(r.current.weather_code)) || [[], 'rainy', 'rainy'];
    return {icon: r.current.is_day ? m[1] : m[2], temp: Math.round(r.current.temperature_2m)};
  } catch (e) { return null; }  // offline: just no weather
}
