/*
 * The site as an app on a phone.
 *
 * - Registers the service worker (see /sw.js), which is what makes the site installable.
 * - "Install" buttons: where the browser can install by itself (Chrome, Edge, Samsung Internet) one press does it;
 *   elsewhere (Safari on an iPhone) the button opens the three steps to follow.
 * - Opened from the home screen it runs without the browser's bars, so this adds a back button and
 *   says when the phone is offline.
 *
 * Kept apart from site.js on purpose: that file is one long function whose names are shared.
 */
(function () {
  'use strict';
  var root = document.documentElement;
  var embedded = document.body.classList.contains('is-embed');
  if (embedded) { return; }

  var standalone = false;
  try {
    standalone = window.matchMedia('(display-mode: standalone)').matches
      || window.matchMedia('(display-mode: minimal-ui)').matches
      || window.navigator.standalone === true;
  } catch (e) { /* an old browser: treated as a normal tab */ }
  if (standalone) { root.classList.add('is-app'); }

  if ('serviceWorker' in navigator && window.isSecureContext) {
    window.addEventListener('load', function () {
      navigator.serviceWorker.register('/sw.js').catch(function () { /* the site works without it */ });
    });
  }

  // ---- Installing
  var offer = null;                       // the browser's own install offer, when it has made one
  var buttons = document.querySelectorAll('[data-install]');
  var bar = document.querySelector('[data-getapp]');
  var steps = document.getElementById('how-install');
  var LATER = 'alumni.getapp.later';

  function device() {
    var ua = navigator.userAgent || '';
    if (/iPad|iPhone|iPod/.test(ua) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1)) { return 'ios'; }
    if (/Android/i.test(ua)) { return 'android'; }
    return 'computer';
  }

  function hideOffers() {
    document.querySelectorAll('[data-install-part]').forEach(function (part) { part.hidden = true; });
    if (bar) { bar.hidden = true; root.classList.remove('has-getapp'); }
  }

  function showSteps() {
    if (!steps) { return; }
    var kind = device();
    steps.querySelectorAll('details[data-for]').forEach(function (d) { d.open = d.getAttribute('data-for') === kind; });
    if (typeof steps.showModal === 'function') { if (!steps.open) { steps.showModal(); } }
    else { steps.setAttribute('open', ''); }
  }

  function install() {
    if (!offer) { showSteps(); return; }
    var asked = offer, answer;
    offer = null;                         // an offer can be used once; the browser makes a new one if it is turned down
    try { answer = asked.prompt(); } catch (e) { showSteps(); return; }
    var outcome = (answer && answer.then) ? answer : asked.userChoice;
    if (outcome && outcome.then) {
      outcome.then(function (choice) {
        if (choice && choice.outcome === 'accepted') { hideOffers(); }
      }, function () { showSteps(); });
    }
  }

  window.addEventListener('beforeinstallprompt', function (event) {
    event.preventDefault();               // keep the browser's small banner away; our button asks instead
    offer = event;
    root.classList.add('can-install');
  });
  window.addEventListener('appinstalled', function () { offer = null; hideOffers(); });

  buttons.forEach(function (b) { b.addEventListener('click', install); });

  if (steps) {
    steps.querySelectorAll('[data-steps-close]').forEach(function (b) {
      b.addEventListener('click', function () { if (steps.close) { steps.close(); } else { steps.removeAttribute('open'); } });
    });
    steps.addEventListener('click', function (event) {
      if (event.target === steps && steps.close) { steps.close(); }   // a press on the dimmed area closes it
    });
  }

  if (standalone) {
    hideOffers();
  } else if (bar && !document.querySelector('main.preview')) {
    var put = 0;
    try { put = parseInt(window.localStorage.getItem(LATER) || '0', 10) || 0; } catch (e) { put = 0; }
    var fortnight = 14 * 24 * 60 * 60 * 1000;
    if (Date.now() - put > fortnight && window.matchMedia('(max-width: 759px)').matches) {
      window.setTimeout(function () {
        if (root.classList.contains('is-app')) { return; }
        bar.hidden = false;
        root.classList.add('has-getapp');
      }, 2600);
    }
    var later = bar.querySelector('[data-getapp-close]');
    if (later) {
      later.addEventListener('click', function () {
        bar.hidden = true;
        root.classList.remove('has-getapp');
        try { window.localStorage.setItem(LATER, String(Date.now())); } catch (e) { /* private mode */ }
      });
    }
  }

  // ---- Running as an app: a way back, since there is no browser bar
  var back = document.querySelector('[data-app-back]');
  if (back) {
    if (standalone && window.location.pathname !== '/') { root.classList.add('can-back'); }
    back.addEventListener('click', function () {
      var cameFromHere = document.referrer && document.referrer.indexOf(window.location.origin) === 0;
      if (cameFromHere && window.history.length > 1) { window.history.back(); }
      else { window.location.href = '/'; }
    });
  }

  // ---- Saying so when the connection goes
  var note = null;
  function connection() {
    if (navigator.onLine) {
      if (note) { note.remove(); note = null; }
      return;
    }
    if (note) { return; }
    note = document.createElement('p');
    note.className = 'netnote';
    note.setAttribute('role', 'status');
    note.textContent = 'You are offline. Pages will open again when the connection is back.';
    document.body.appendChild(note);
  }
  window.addEventListener('offline', connection);
  window.addEventListener('online', connection);
  connection();
})();
