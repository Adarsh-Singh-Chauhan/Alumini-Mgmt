/*
 * The service worker: what lets the site be installed on a phone and open like an app.
 *
 * It keeps three kinds of thing, and nothing else:
 *   1. the "you are offline" page and the few files that page needs,
 *   2. stylesheets and scripts (their addresses carry a hash, so a kept copy is never out of date),
 *   3. pictures and icons (the kept copy is shown at once and refreshed behind it).
 *
 * Pages are never kept. Every page is asked from the server each time, so nobody's account,
 * directory or office page is ever stored on the phone, and signing out leaves nothing behind.
 * Forms, the news feed, the helper and film are passed straight through untouched.
 */
var KEEP = 'alumni-app-v1';
var FIRST = ['/offline.html', '/img/app-192.png', '/img/teambytes-mark.png', '/img/favicon.png'];

self.addEventListener('install', function (event) {
  event.waitUntil(
    caches.open(KEEP)
      .then(function (cache) { return cache.addAll(FIRST); })
      .then(function () { return self.skipWaiting(); })
  );
});

self.addEventListener('activate', function (event) {
  event.waitUntil(
    caches.keys()
      .then(function (names) {
        return Promise.all(names.filter(function (n) { return n !== KEEP; }).map(function (n) { return caches.delete(n); }));
      })
      .then(function () { return self.clients.claim(); })
  );
});

function keep(request, response) {
  // Only whole, ordinary answers from this site are kept: no part-answers, no errors, no redirects.
  if (response && response.status === 200 && response.type === 'basic') {
    var copy = response.clone();
    caches.open(KEEP).then(function (cache) { cache.put(request, copy); });
  }
  return response;
}

self.addEventListener('fetch', function (event) {
  var request = event.request;
  if (request.method !== 'GET') { return; }
  var url = new URL(request.url);
  if (url.origin !== self.location.origin) { return; }

  // A page: always from the server. Only when the network is gone, the offline page.
  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request).catch(function () { return caches.match('/offline.html'); })
    );
    return;
  }

  if (request.headers.has('range')) { return; }

  // Stylesheets and scripts: the address changes when the file does, so the kept copy is right.
  if (/^\/(css|js)\//.test(url.pathname)) {
    event.respondWith(
      caches.match(request).then(function (hit) {
        return hit || fetch(request).then(function (response) { return keep(request, response); });
      })
    );
    return;
  }

  // Pictures and icons: show the kept copy now, and fetch a fresh one for next time.
  if (/^\/img\//.test(url.pathname)) {
    event.respondWith(
      caches.match(request).then(function (hit) {
        var fresh = fetch(request).then(function (response) { return keep(request, response); });
        if (hit) { fresh.catch(function () {}); return hit; }
        return fresh;
      })
    );
  }
});
