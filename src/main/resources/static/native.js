'use strict';

// The Android app gives this page a bridge called PingoNative. In a browser it does not exist:
// every call below then does nothing and `Native.available` is false, so one app.js serves both.
const Native = (() => {
  const bridge = window.PingoNative || null;
  const handlers = new Map();
  const waiting = new Map();
  let counter = 0;

  function call(name, ...args) {
    try {
      return bridge && typeof bridge[name] === 'function' ? bridge[name](...args) : null;
    } catch (e) {
      return null;
    }
  }

  function parse(text, fallback) {
    try {
      return text === null || text === undefined ? fallback : JSON.parse(text);
    } catch (e) {
      return fallback;
    }
  }

  const read = (name, fallback, ...args) => parse(call(name, ...args), fallback);

  function on(type, handler) {
    if (!handlers.has(type)) handlers.set(type, new Set());
    handlers.get(type).add(handler);
    return () => handlers.get(type).delete(handler);
  }

  /** True if some handler took the event (returned true): the app then knows the page showed it. */
  function dispatch(type, data) {
    let handled = false;
    for (const handler of [...(handlers.get(type) || [])]) {
      try {
        if (handler(data) === true) handled = true;
      } catch (e) {
        console.error(e);
      }
    }
    return handled;
  }

  // The app calls these from Java.
  window.PingoHost = {
    // Only an alert needs an answer: the app shows its own notification when the page could not.
    emit(type, text) {
      const handled = dispatch(type, parse(text, null));
      return type === 'alert' ? handled : true;
    },
    resolve(id, ok, text) {
      const slot = waiting.get(id);
      waiting.delete(id);
      if (!slot) return;
      const data = parse(text, null);
      if (ok) slot.resolve(data);
      else slot.reject(new Error((data && data.message) || 'Could not get your location'));
    },
    /** The hardware back button: true when the page used it up. */
    back() {
      let used = false;
      for (const handler of [...(handlers.get('back') || [])]) used = handler() === true || used;
      return used;
    },
  };

  // ---------------------------------------------------------------- settings that outlive the page

  const DEFAULTS = {
    speak: false, compass: true, watch: true, primerSeen: false, carAddress: '', carName: '', lock: false, hideRecents: false,
  };
  const KEY = 'pingo.pref.';
  let cache = null;

  function prefs() {
    if (!cache) {
      cache = { ...DEFAULTS, ...(bridge ? read('getPrefs', {}) : {}) };
      if (!bridge) {
        for (const key of Object.keys(DEFAULTS)) {
          try {
            const raw = localStorage.getItem(KEY + key);
            if (raw !== null) cache[key] = JSON.parse(raw);
          } catch (e) {
            // storage blocked: the defaults stand
          }
        }
      }
    }
    return cache;
  }

  function setPref(key, value) {
    prefs()[key] = value;
    if (bridge) {
      call('setPref', key, JSON.stringify(value));
      return;
    }
    try {
      localStorage.setItem(KEY + key, JSON.stringify(value));
    } catch (e) {
      // not saved, still applied for this visit
    }
  }

  // ---------------------------------------------------------------- the area under the status and navigation bars

  function applyInsets(insets) {
    if (!insets) return;
    const style = document.documentElement.style;
    for (const side of ['top', 'right', 'bottom', 'left']) style.setProperty(`--inset-${side}`, `${insets[side] || 0}px`);
  }

  on('insets', applyInsets);
  if (bridge) applyInsets(read('insets', null));

  /** One position from the phone, fresh enough to act on. */
  function fix() {
    return new Promise((resolve, reject) => {
      const id = String(++counter);
      waiting.set(id, { resolve, reject });
      if (call('requestFix', id) === null) {
        waiting.delete(id);
        reject(new Error('Could not get your location'));
        return;
      }
      setTimeout(() => {
        if (waiting.delete(id)) reject(new Error('Could not get your location'));
      }, 30000);
    });
  }

  return {
    available: !!bridge,
    on,
    prefs,
    setPref,
    fix,
    info: () => read('info', {}),
    permissions: () => read('permissions', {}),
    ask: (kind) => call('requestPermissions', kind),
    open: (screen) => call('openSettings', screen),
    sync: (reminders) => call('sync', JSON.stringify(reminders)),
    watch: (wanted) => call('setWatching', !!wanted) === true,
    devices: () => read('bondedDevices', []),
    drain: () => read('drain', []),
    share: (text) => call('share', text),
    test: () => call('test'),
    snooze: (id, minutes) => call('snooze', id, minutes),
    stopAlarm: () => call('stopAlarm'),
    haptic: (kind) => call('haptic', kind),
    bar: (light) => call('statusBar', !!light),
    compass: (wanted) => call('compass', !!wanted),
    changeServer: () => call('changeServer'),
    wipe: () => call('wipe'),
  };
})();
