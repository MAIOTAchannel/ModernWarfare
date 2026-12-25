// 冒頭の地図の切り替え
const maps = JSON.parse(document.getElementById('maps').textContent), $ = id => document.getElementById(id);
const at = ([x, z]) => `left:${(x + 330) / 6.6}%;top:${(z + 330) / 6.6}%`, img = $('map'), dir = img.getAttribute('src').replace(/[^/]+$/, '');
const make = (tag, cls, text, style) => { const e = document.createElement(tag); if (cls) e.className = cls; if (text) e.textContent = text; if (style) e.style.cssText = style; return e; };
let want;
async function show(m) {
  want = m;
  document.querySelectorAll('[data-map]').forEach(b => b.setAttribute('aria-pressed', b.dataset.map === m.id));
  const next = new Image(); next.src = dir + m.id + '.webp';
  try { await next.decode(); } catch { /* 絵が無くても名前は替える */ }
  if (want !== m) return;
  img.src = next.src;
  document.querySelector('.table-top').style.setProperty('--ground', m.bg);
  $('map-name').textContent = m.name; $('map-desc').textContent = m.desc;
  $('pins').replaceChildren(make('i', 'base blue', '', at(m.blue)), make('i', 'base red', '', at(m.red)), ...m.flags.map(([k, x, z]) => make('span', 'flag', k, at([x, z]))));
  $('map-flags').replaceChildren(...m.flags.map(([k], i) => { const li = make('li'); li.append(make('b', '', k), m.names[i]); return li; }));
}
document.querySelector('.maps').addEventListener('click', e => { const b = e.target.closest('[data-map]'); if (b) show(maps.find(m => m.id === b.dataset.map)); });
// 拠点の名前に触れると、地図の旗が目立つ
for (const [type, on] of [['mouseover', true], ['mouseout', false]]) $('map-flags').addEventListener(type, e => {
  const li = e.target.closest('li'); if (li) $('pins').querySelectorAll('.flag')[[...li.parentNode.children].indexOf(li)]?.classList.toggle('on', on);
});
