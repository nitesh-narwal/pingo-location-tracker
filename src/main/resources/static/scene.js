'use strict';

// Presentation only: photos, icons, the time-of-day sky, the "around you" dial and motion.
const Scene = (() => {
  const calm = window.matchMedia('(prefers-reduced-motion: reduce)');
  const SPRING = 'cubic-bezier(.2, .8, .2, 1)';
  const SVG_NS = 'http://www.w3.org/2000/svg';
  const byId = (id) => document.getElementById(id);

  // ---------------------------------------------------------------- photos and icons

  // First match wins, so "Buy medicines" is medicine rather than shopping.
  const CATEGORIES = [
    ['medicine', /medic|pharm|chemist|\bpills?\b|doctor|clinic|hospital|prescription/i],
    ['parcel', /parcel|package|courier|post ?office|deliver|amazon|locker|\border\b/i],
    ['gym', /\bgym\b|workout|fitness|yoga|swim|training/i],
    ['car', /\bcar\b|parking|fuel|petrol|diesel|gas station|garage/i],
    ['quiet', /temple|church|mosque|gurdwara|prayer|library|cinema|theat(er|re)|\bexam|lecture|silent|quiet/i],
    ['transit', /\bstop\b|station|metro|train|\bbus\b|airport|platform|commute|flight|\bride\b/i],
    ['cafe', /coffee|caf[eé]|lunch|dinner|breakfast|restaurant|food|\btea\b|bakery/i],
    ['shop', /shop|\bbuy\b|milk|bread|grocer|market|store|vegetable|fruit|\bmall\b/i],
    ['work', /office|\bwork\b|meeting|college|school|class/i],
    ['home', /home|house|\bkeys?\b|leaving|\bdoor\b|\bflat\b|apartment/i],
  ];
  const category = (title) => (CATEGORIES.find(([, words]) => words.test(title)) || ['place'])[0];
  const photo = (title) => `/img/${category(title)}.webp`;
  const thumb = (title) => `/img/thumb-${category(title)}.webp`;

  function icon(name, className = '') {
    const svg = document.createElementNS(SVG_NS, 'svg');
    svg.setAttribute('class', className);
    svg.setAttribute('aria-hidden', 'true');
    const use = document.createElementNS(SVG_NS, 'use');
    use.setAttribute('href', `#i-${name}`);
    svg.append(use);
    return svg;
  }

  function setSky(node) {
    const hour = new Date().getHours();
    let sky = 'night';
    if (hour >= 5 && hour < 10) sky = 'dawn';
    else if (hour >= 10 && hour < 17) sky = 'day';
    else if (hour >= 17 && hour < 20) sky = 'dusk';
    node.dataset.sky = sky;
  }

  // ---------------------------------------------------------------- sign-in slideshow

  const MOMENTS = [
    { photo: 'shop', title: 'You are here: Shopping list', body: 'Milk, Bread, Eggs' },
    { photo: 'home', title: 'Before you go: Leaving home', body: 'Keys, Wallet, Phone charger' },
    { photo: 'parcel', title: 'You are here: Pick up parcel', body: 'Reminds you once' },
    { photo: 'transit', title: 'Wake up: My stop', body: 'Rings until you stop it' },
    { photo: 'quiet', title: 'Library: phone on vibrate', body: 'Back to normal when you leave' },
    { photo: 'car', title: 'Your car', body: '120 m to the south' },
  ];
  let momentTimer = null;
  let moment = 0;

  function showMoment(index) {
    moment = index % MOMENTS.length;
    const { title, body } = MOMENTS[moment];
    [...byId('slides').children].forEach((slide, i) => slide.classList.toggle('on', i === moment));
    const demo = byId('demo');
    demo.classList.remove('in');
    void demo.offsetWidth; // restart the entrance
    byId('demo-title').textContent = title;
    byId('demo-body').textContent = body;
    demo.classList.add('in');
  }

  function playMoments() {
    const slides = byId('slides');
    if (!slides.children.length) {
      for (const m of MOMENTS) {
        const slide = document.createElement('div');
        slide.className = 'slide';
        slide.style.backgroundImage = `url('/img/${m.photo}.webp')`;
        slides.append(slide);
      }
    }
    clearInterval(momentTimer);
    showMoment(0);
    if (!calm.matches) {
      momentTimer = setInterval(() => {
        if (document.visibilityState === 'visible') showMoment(moment + 1);
      }, 4500);
    }
  }

  function stopMoments() {
    clearInterval(momentTimer);
  }

  // ---------------------------------------------------------------- the "around you" dial

  // North is up. Distance is logarithmic so a shop 80 m away and an office 8 km away both fit.
  const dial = (() => {
    const NEAREST = 20;
    const FARTHEST = 10000;
    const PIN = 40;
    const CORE = 104; // the watch button in the middle
    const pins = new Map();
    let drawnSize = 0;

    function geometry() {
      const size = byId('dial').clientWidth || 340;
      return { size, c: size / 2, inner: CORE / 2 + PIN / 2 + 4, outer: size / 2 - PIN / 2 - 2 };
    }

    function radiusFor(distance, g) {
      const span = Math.log10(FARTHEST) - Math.log10(NEAREST);
      const t = (Math.log10(Math.max(distance, NEAREST)) - Math.log10(NEAREST)) / span;
      return g.inner + (g.outer - g.inner) * Math.min(t, 1);
    }

    function svgNode(name, attributes, text) {
      const node = document.createElementNS(SVG_NS, name);
      for (const [key, value] of Object.entries(attributes)) node.setAttribute(key, value);
      if (text) node.textContent = text;
      return node;
    }

    function drawRings(g) {
      if (g.size === drawnSize) return;
      drawnSize = g.size;
      const svg = byId('rings');
      svg.setAttribute('viewBox', `0 0 ${g.size} ${g.size}`);
      const nodes = [];
      [[100, '100 m'], [1000, '1 km'], [10000, '10 km']].forEach(([distance, label], i) => {
        const r = radiusFor(distance, g);
        nodes.push(svgNode('circle', { cx: g.c, cy: g.c, r, pathLength: 1, style: `--i:${i}` }));
        const angle = (122 * Math.PI) / 180; // lower right, clear of the headline
        nodes.push(svgNode('text', {
          x: g.c + r * Math.sin(angle), y: g.c - r * Math.cos(angle) + 4, 'text-anchor': 'middle',
        }, label));
      });
      nodes.push(svgNode('text', { x: g.c, y: g.c - g.outer - 7, 'text-anchor': 'middle', class: 'north' }, 'N'));
      svg.replaceChildren(...nodes);
    }

    /** Push overlapping pins apart while keeping each on the ring band. */
    function spread(points, g) {
      for (let pass = 0; pass < 30; pass++) {
        let moved = false;
        for (let i = 0; i < points.length; i++) {
          for (let j = i + 1; j < points.length; j++) {
            const a = points[i];
            const b = points[j];
            let dx = b.x - a.x;
            let dy = b.y - a.y;
            let gap = Math.hypot(dx, dy);
            if (gap >= PIN) continue;
            if (gap < 0.5) { dx = 1; dy = 0; gap = 1; }
            const push = (PIN - gap) / 2;
            a.x -= (dx / gap) * push;
            a.y -= (dy / gap) * push;
            b.x += (dx / gap) * push;
            b.y += (dy / gap) * push;
            moved = true;
          }
        }
        for (const p of points) {
          const r = Math.hypot(p.x - g.c, p.y - g.c) || 1;
          const k = Math.min(Math.max(r, g.inner), g.outer) / r;
          p.x = g.c + (p.x - g.c) * k;
          p.y = g.c + (p.y - g.c) * k;
        }
        if (!moved) break;
      }
    }

    /** entries: {id, distance, bearing, kind, off, src, label} */
    function update(entries, onPick) {
      const g = geometry();
      drawRings(g);
      const points = entries.map((entry) => {
        const r = radiusFor(entry.distance, g);
        const angle = (entry.bearing * Math.PI) / 180;
        return { ...entry, x: g.c + r * Math.sin(angle), y: g.c - r * Math.cos(angle) };
      });
      spread(points, g);

      const present = new Set();
      points.forEach((p, i) => {
        present.add(p.id);
        let pin = pins.get(p.id);
        const fresh = !pin;
        if (fresh) {
          pin = document.createElement('button');
          pin.type = 'button';
          pin.style.setProperty('--delay', `${i * 80}ms`);
          pins.set(p.id, pin);
        }
        const face = p.src || 'car';
        if (pin.dataset.face !== face) {
          pin.dataset.face = face;
          pin.replaceChildren(p.src ? Object.assign(new Image(), { src: p.src, alt: '' }) : icon('car-simple'));
        }
        pin.className = `pin ${p.kind}${p.off ? ' off' : ''}`;
        pin.setAttribute('aria-label', p.label);
        pin.onclick = () => onPick(p.id);
        pin.style.transform = `translate(${p.x}px, ${p.y}px)`;
        if (fresh) byId('pins').append(pin); // positioned first, so it does not fly in from a corner
      });
      for (const [id, pin] of pins) {
        if (!present.has(id)) {
          pin.remove();
          pins.delete(id);
        }
      }
    }

    function clear() {
      pins.forEach((pin) => pin.remove());
      pins.clear();
    }

    /** One ring per position check sent to the server. */
    function ripple() {
      if (calm.matches) return;
      const ring = document.createElement('span');
      ring.className = 'ripple';
      ring.addEventListener('animationend', () => ring.remove());
      byId('ripples').append(ring);
    }

    function intro() {
      const root = byId('dial');
      root.classList.add('intro');
      setTimeout(() => root.classList.remove('intro'), 1700);
    }

    return { update, clear, ripple, intro };
  })();

  // ---------------------------------------------------------------- motion helpers

  /** Rebuild a list, gliding rows from where they were to where they are now. */
  function flip(list, rebuild) {
    const before = new Map([...list.children].map((row) => [row.dataset.id, row.getBoundingClientRect().top]));
    rebuild();
    if (calm.matches || !before.size) return;
    for (const row of list.children) {
      const top = before.get(row.dataset.id);
      if (top === undefined) {
        row.animate([{ opacity: 0, transform: 'scale(.92)' }, { opacity: 1, transform: 'none' }],
          { duration: 450, easing: SPRING });
        continue;
      }
      const shift = top - row.getBoundingClientRect().top;
      if (Math.abs(shift) > 1) {
        row.animate([{ transform: `translateY(${shift}px)` }, { transform: 'none' }], { duration: 500, easing: SPRING });
      }
    }
  }

  function setText(node, text) {
    if (node.textContent === text) return;
    node.textContent = text;
    if (!calm.matches) {
      node.animate([{ opacity: 0, transform: 'translateY(10px)' }, { opacity: 1, transform: 'none' }],
        { duration: 420, easing: SPRING });
    }
  }

  const closing = new WeakMap();

  function openSheet(dialog) {
    clearTimeout(closing.get(dialog));
    dialog.classList.remove('closing');
    if (!dialog.open) dialog.showModal();
  }

  function closeSheet(dialog) {
    if (!dialog.open) return;
    const finish = () => {
      dialog.classList.remove('closing');
      dialog.close();
    };
    if (calm.matches) {
      finish();
      return;
    }
    dialog.classList.add('closing');
    clearTimeout(closing.get(dialog));
    closing.set(dialog, setTimeout(finish, 220));
  }

  const reducedMotion = () => calm.matches;

  return {
    category, photo, thumb, icon, setSky, playMoments, stopMoments, dial, flip, setText, openSheet, closeSheet,
    calm: reducedMotion,
  };
})();
