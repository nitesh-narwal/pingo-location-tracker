'use strict';

// What the phone's own hardware adds: compass, voice, alarm sound and a buzz under the thumb.
// In the Android app these go through the bridge; in a browser they use whatever the browser has.
const Senses = (() => {
  // ---------------------------------------------------------------- compass

  const compass = (() => {
    const listeners = new Set();
    let running = false;
    let degrees = null; // clockwise from true north, 0..360
    let turned = 0; // the same angle without the 359 to 0 jump, so a CSS transition never spins backwards
    let release = null;

    function set(value) {
      if (typeof value !== 'number' || Number.isNaN(value)) return;
      const next = ((value % 360) + 360) % 360;
      if (degrees === null) {
        turned = next;
      } else {
        let delta = next - degrees;
        if (delta > 180) delta -= 360;
        if (delta < -180) delta += 360;
        turned += delta;
      }
      degrees = next;
      for (const listener of listeners) listener({ degrees, turned });
    }

    function start() {
      if (running) return;
      running = true;
      if (Native.available) {
        Native.compass(true);
        release = Native.on('heading', (data) => set(data && data.degrees));
        return;
      }
      const type = 'ondeviceorientationabsolute' in window ? 'deviceorientationabsolute' : 'deviceorientation';
      const handler = (event) => {
        if (typeof event.webkitCompassHeading === 'number') set(event.webkitCompassHeading);
        else if (event.absolute && typeof event.alpha === 'number') set(360 - event.alpha);
      };
      window.addEventListener(type, handler, true);
      release = () => window.removeEventListener(type, handler, true);
    }

    function stop() {
      if (!running) return;
      running = false;
      if (Native.available) Native.compass(false);
      release?.();
      release = null;
      degrees = null;
      for (const listener of listeners) listener(null);
    }

    /** Safari only hands out the compass after a tap. */
    function prime() {
      if (typeof DeviceOrientationEvent !== 'undefined' && typeof DeviceOrientationEvent.requestPermission === 'function') {
        DeviceOrientationEvent.requestPermission().catch(() => {});
      }
    }

    return {
      start,
      stop,
      prime,
      get degrees() { return degrees; },
      get turned() { return turned; },
      get running() { return running; },
      listen(listener) {
        listeners.add(listener);
        return () => listeners.delete(listener);
      },
    };
  })();

  // ---------------------------------------------------------------- voice

  const voice = {
    get supported() { return Native.available || 'speechSynthesis' in window; },
    /** The Android app speaks by itself, also with the screen off; a browser only while the page is open. */
    say(text) {
      if (Native.available || !('speechSynthesis' in window)) return;
      speechSynthesis.cancel();
      speechSynthesis.speak(Object.assign(new SpeechSynthesisUtterance(text), { rate: 0.95 }));
    },
  };

  // ---------------------------------------------------------------- alarm

  const alarm = (() => {
    let context = null;
    let timer = null;
    let limit = null;

    /** Browsers play sound only after a tap, so the watch button calls this. */
    function prime() {
      if (Native.available) return;
      try {
        context = context || new (window.AudioContext || window.webkitAudioContext)();
        context.resume?.();
      } catch (e) {
        context = null;
      }
    }

    function beep(at, hertz) {
      const oscillator = context.createOscillator();
      const gain = context.createGain();
      oscillator.type = 'square';
      oscillator.frequency.value = hertz;
      gain.gain.setValueAtTime(0.0001, at);
      gain.gain.exponentialRampToValueAtTime(0.3, at + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.0001, at + 0.22);
      oscillator.connect(gain).connect(context.destination);
      oscillator.start(at);
      oscillator.stop(at + 0.25);
    }

    function stop() {
      const wasRinging = timer !== null;
      clearInterval(timer);
      clearTimeout(limit);
      timer = null;
      limit = null;
      if (Native.available) Native.stopAlarm();
      else if (wasRinging) navigator.vibrate?.(0); // a browser refuses vibration before the first tap
    }

    /** Rings until stopped, or for two minutes. The Android app rings by itself, also with the screen off. */
    function start() {
      if (Native.available) return;
      stop();
      prime();
      const round = () => {
        if (context && context.state === 'running') {
          const at = context.currentTime + 0.02;
          beep(at, 880);
          beep(at + 0.3, 660);
          beep(at + 0.6, 880);
        }
        navigator.vibrate?.([450, 150, 450, 150, 450]);
      };
      round();
      timer = setInterval(round, 1800);
      limit = setTimeout(stop, 120000);
    }

    return { prime, start, stop, get ringing() { return timer !== null; } };
  })();

  // ---------------------------------------------------------------- haptics

  const PATTERNS = { tick: 12, done: [20, 50, 20], alert: [300, 150, 300] };

  function haptic(kind) {
    if (Native.available) Native.haptic(kind);
    else navigator.vibrate?.(PATTERNS[kind] || 10);
  }

  return { compass, voice, alarm, haptic };
})();
