/* Motion and small interactions. No library; everything degrades to plain, visible content. */
(function () {
  'use strict';

  var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var each = function (sel, fn, root) { Array.prototype.forEach.call((root || document).querySelectorAll(sel), fn); };

  /* Header: transparent at the top, frosted and a little shorter after 80px. */
  var header = document.querySelector('[data-header]');
  if (header) {
    var onScroll = function () { header.classList.toggle('is-scrolled', window.scrollY > 80); };
    window.addEventListener('scroll', onScroll, { passive: true });
    onScroll();
  }

  /* Full-screen menu on small screens. A dialog gives us focus trapping and Escape for free. */
  var menu = document.getElementById('site-menu');
  if (menu && menu.showModal) {
    var lastOpener = null;
    each('[data-menu-open]', function (opener) {
      opener.addEventListener('click', function () {
        lastOpener = opener;
        menu.showModal();
        opener.setAttribute('aria-expanded', 'true');
      });
    });
    menu.addEventListener('close', function () {
      each('[data-menu-open]', function (o) { o.setAttribute('aria-expanded', 'false'); });
      if (lastOpener) { lastOpener.focus(); }
    });
    each('[data-menu-close]', function (b) { b.addEventListener('click', function () { menu.close(); }); }, menu);
  }

  /* Inside the phone preview: keep the compact layout as the visitor moves from page to page. */
  if (document.body.classList.contains('is-embed')) {
    document.addEventListener('click', function (e) {
      var a = e.target.closest ? e.target.closest('a[href]') : null;
      if (!a || a.target === '_blank') { return; }
      var u = new URL(a.href, window.location.href);
      if (u.origin !== window.location.origin || u.searchParams.has('embed')) { return; }
      u.searchParams.set('embed', '1');
      a.href = u.pathname + u.search + u.hash;
    }, true);
    each('form', function (form) {
      if ((form.getAttribute('method') || 'get').toLowerCase() !== 'get') {
        var to = new URL(form.getAttribute('action') || window.location.href, window.location.href);
        if (to.origin === window.location.origin && !to.searchParams.has('embed')) {
          to.searchParams.set('embed', '1');
          form.setAttribute('action', to.pathname + to.search);
        }
        return;
      }
      var keep = document.createElement('input');
      keep.type = 'hidden'; keep.name = 'embed'; keep.value = '1';
      form.appendChild(keep);
    });
  }

  /* Hero: label, then the headline line by line, then the lede, then the strip. */
  var hero = document.querySelector('.hero');
  if (hero) {
    var title = hero.querySelector('[data-lines]');
    var step = 0;
    var seq = [];
    each('.hero-in', function (el) { seq.push(el); }, hero);
    var start = function () {
      if (hero.classList.contains('is-ready')) { return; }
      if (title) {
        var words = title.textContent.trim().split(/\s+/);
        title.setAttribute('aria-label', title.textContent.trim());
        title.textContent = '';
        words.forEach(function (word, i) {
          var span = document.createElement('span');
          span.className = 'w';
          span.setAttribute('aria-hidden', 'true');
          span.textContent = word;
          title.appendChild(span);
          if (i < words.length - 1) { title.appendChild(document.createTextNode(' ')); }
        });
      }
      // Order: the label first, the headline's lines next, then whatever follows.
      var label = seq.shift();
      if (label) { label.style.setProperty('--i', step++); }
      if (title) {
        var top = null;
        each('.w', function (w) {
          if (top !== null && w.offsetTop > top + 4) { step++; }
          top = w.offsetTop;
          w.style.setProperty('--i', step);
        }, title);
        step++;
      }
      seq.forEach(function (el) { el.style.setProperty('--i', step++); });
      hero.classList.add('is-ready');
    };
    // Wait for the headline face so the line breaks are the real ones, but never for long.
    var timer = setTimeout(start, 600);
    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(function () { clearTimeout(timer); start(); });
    }
  }

  /* Figures count up from zero, keeping Indian digit grouping. */
  var grouped = function (n) { return Math.round(n).toLocaleString('en-IN'); };
  var countUp = function (el) {
    var target = Number(el.getAttribute('data-count'));
    if (!isFinite(target) || reduce) { return; }
    var began = null;
    var tick = function (now) {
      if (began === null) { began = now; }
      var t = Math.min(1, (now - began) / 1400);
      el.textContent = grouped(target * (1 - Math.pow(1 - t, 3)));
      if (t < 1) { requestAnimationFrame(tick); }
    };
    el.textContent = '0';
    requestAnimationFrame(tick);
  };

  /* Headings and ruled rows fade and rise once as they enter; neighbours follow 60ms apart. */
  var revealables = document.querySelectorAll('[data-reveal], [data-count]');
  if ('IntersectionObserver' in window) {
    var io = new IntersectionObserver(function (entries) {
      var n = 0;
      entries.forEach(function (entry) {
        if (!entry.isIntersecting) { return; }
        var el = entry.target;
        io.unobserve(el);
        if (el.hasAttribute('data-count')) { countUp(el); }
        if (el.hasAttribute('data-reveal')) {
          el.style.setProperty('--d', Math.min(n++, 10) * 60 + 'ms');
          el.classList.add('in');
        }
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.05 });
    Array.prototype.forEach.call(revealables, function (el) { io.observe(el); });
  } else {
    each('[data-reveal]', function (el) { el.classList.add('in'); });
  }

  /* Chapter meets: add the visitor's own local time beside the chapter's. */
  each('time[data-visitor-time]', function (el) {
    var when = new Date(el.getAttribute('datetime'));
    if (isNaN(when)) { return; }
    try {
      el.textContent = new Intl.DateTimeFormat(undefined, {
        weekday: 'long', day: 'numeric', month: 'long', hour: 'numeric', minute: '2-digit', timeZoneName: 'short'
      }).format(when);
    } catch (e) { /* keep the server's text */ }
  });

  var list = function (sel, root) { return Array.prototype.slice.call((root || document).querySelectorAll(sel)); };
  var clamp = function (n, lo, hi) { return Math.min(hi, Math.max(lo, n)); };

  /* A thin line under the top edge shows how far down the page you are. */
  if (!reduce && !document.body.classList.contains('is-embed')) {
    var meter = document.createElement('div');
    meter.className = 'scrollbar';
    meter.setAttribute('aria-hidden', 'true');
    document.body.appendChild(meter);
    var meterDue = false;
    var drawMeter = function () {
      meterDue = false;
      var room = document.documentElement.scrollHeight - window.innerHeight;
      meter.style.transform = 'scaleX(' + (room > 0 ? clamp(window.scrollY / room, 0, 1) : 0) + ')';
    };
    window.addEventListener('scroll', function () {
      if (!meterDue) { meterDue = true; requestAnimationFrame(drawMeter); }
    }, { passive: true });
    drawMeter();
  }

  /* Tools page: type to filter the tiles. */
  var toolSearch = document.querySelector('[data-tool-search]');
  if (toolSearch) {
    var noTool = document.querySelector('[data-tool-empty]');
    toolSearch.addEventListener('input', function () {
      var q = toolSearch.value.trim().toLowerCase();
      var any = false;
      each('.shelf', function (group) {
        var here = 0;
        each('[data-tool]', function (li) {
          var hit = !q || li.getAttribute('data-tool').indexOf(q) !== -1;
          li.hidden = !hit;
          if (hit) { here++; }
        }, group);
        group.hidden = here === 0;
        if (q && here) { group.open = true; }
        any = any || here > 0;
      });
      if (noTool) { noTool.hidden = any; }
    });
  }

  /* Copy a block of text, and say so on the button. */
  each('[data-copy]', function (button) {
    button.addEventListener('click', function () {
      /* With no id given, the thing pressed is itself the text to copy. */
      var from = button.getAttribute('data-copy') ? document.getElementById(button.getAttribute('data-copy')) : button;
      if (!from || !navigator.clipboard) { return; }
      navigator.clipboard.writeText(from.textContent.trim()).then(function () {
        var was = button.textContent;
        button.textContent = button.getAttribute('data-copied') || 'Copied';
        setTimeout(function () { button.textContent = was; }, 1800);
      });
    });
  });
  each('[data-print]', function (button) { button.addEventListener('click', function () { window.print(); }); });

  /* The news. Photographs wait in black and white on the left; the one in the main place is in colour and its
     story is told beside it. One story is put first each day. Every minute the page asks the server for the news
     again: the figures are brought up to date, and a story the office has passed since is put at the front.
     This part has a function of its own, so its names cannot collide with the other parts of this file. */
  (function () {
    var spot = document.querySelector('[data-spot]');
    if (!spot) { return; }
    var track = spot.querySelector('.spot__track');
    var stories = list('.spot__card', spot);
    var counter = spot.querySelector('[data-spot-count]');
    var pauseBtn = spot.querySelector('[data-spot-toggle]');
    var now = spot.querySelector('[data-spot-now]');
    var flagEl = spot.querySelector('[data-spot-flag]');
    var metaEl = spot.querySelector('[data-spot-meta]');
    var total = stories.length;
    var live = total >= 6 && !!now;
    var at = 0;
    var held = false;
    var over = false;
    var seen = false;
    var timer = null;
    var told = null;
    var DOT = ' \u00B7 ';

    var fill = function () {
      var card = stories[at];
      var flag = card.getAttribute('data-flag') || '';
      now.querySelector('[data-spot-label]').textContent = card.querySelector('.label').textContent;
      now.querySelector('[data-spot-title]').textContent = card.querySelector('strong').textContent;
      now.querySelector('[data-spot-body]').textContent = card.querySelector('.spot__body').textContent;
      now.querySelector('[data-spot-link]').setAttribute('href', card.querySelector('a').getAttribute('href'));
      if (flagEl) { flagEl.textContent = flag; flagEl.hidden = !flag; }
      if (metaEl) { metaEl.textContent = card.getAttribute('data-ago') + DOT + card.getAttribute('data-by'); }
    };
    var tell = function () {
      var card = stories[at];
      fill();
      if (told === card) { return; }
      told = card;
      now.classList.remove('is-in');
      void now.offsetWidth;
      now.classList.add('is-in');
    };
    var place = function () {
      stories.forEach(function (card, i) {
        var k = (i - at + total) % total;
        card.style.setProperty('--k', k);
        card.classList.toggle('is-active', k === 0);
        card.classList.toggle('is-gone', k === total - 1);
        card.classList.toggle('is-far', k > 3 && k < total - 1);
        card.setAttribute('aria-hidden', k === 0 ? 'false' : 'true');
        card.querySelector('a').tabIndex = k === 0 ? 0 : -1;
      });
      spot.style.setProperty('--f', ((at + 1) / total).toFixed(4));
      if (counter) { counter.textContent = (at + 1) + ' of ' + total; }
      tell();
    };
    var queue = function () {
      clearTimeout(timer);
      if (reduce || held || over || !seen) { return; }
      timer = setTimeout(function () { go(at + 1); }, 5200);
    };
    var go = function (to) {
      at = (to + total) % total;
      place();
      queue();
    };
    var wire = function (card) {
      card.addEventListener('click', function (e) {
        var i = stories.indexOf(card);
        if (live && i !== at) { e.preventDefault(); go(i); }
      });
    };
    var find = function (id) {
      for (var i = 0; i < stories.length; i++) {
        if (stories[i].getAttribute('data-id') === String(id)) { return i; }
      }
      return -1;
    };

    if (live) {
      /* The page opens on the story of the day. */
      stories.forEach(function (card, i) { if (card.getAttribute('data-flag') === 'Story of the day') { at = i; } });
      spot.classList.add('is-live');
      stories.forEach(wire);
      spot.querySelector('[data-spot-prev]').addEventListener('click', function () { go(at - 1); });
      spot.querySelector('[data-spot-next]').addEventListener('click', function () { go(at + 1); });
      if (pauseBtn) {
        if (reduce) { pauseBtn.hidden = true; }
        pauseBtn.addEventListener('click', function () {
          held = !held;
          pauseBtn.setAttribute('aria-pressed', held ? 'true' : 'false');
          pauseBtn.textContent = held ? 'Play' : 'Pause';
          queue();
        });
      }
      ['mouseenter', 'focusin'].forEach(function (type) { spot.addEventListener(type, function () { over = true; queue(); }); });
      ['mouseleave', 'focusout'].forEach(function (type) { spot.addEventListener(type, function () { over = false; queue(); }); });
      if ('IntersectionObserver' in window) {
        new IntersectionObserver(function (entries) { seen = entries[0].isIntersecting; queue(); }, { threshold: 0.3 }).observe(spot);
      }
      place();
    }

    /* The headlines under the stories: with the carousel on, one brings its story to the main place. */
    var rail = list('[data-news-latest] a', spot);
    rail.forEach(function (a) {
      a.addEventListener('click', function (e) {
        var i = find(a.getAttribute('data-story'));
        if (live && i >= 0) { e.preventDefault(); go(i); }
      });
    });

    /* Keeping up to date. */
    var feedUrl = spot.getAttribute('data-feed');
    var dayEl = spot.querySelector('[data-news-day]');
    var atEl = spot.querySelector('[data-news-at]');
    var freshEl = spot.querySelector('[data-news-fresh]');
    var asked = Date.now();
    var stamp = function () {
      if (!atEl) { return; }
      atEl.textContent = 'Updated ' + new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
      atEl.hidden = false;
    };
    var make = function (s) {
      var card = stories[0].cloneNode(true);
      var link = card.querySelector('a');
      card.className = 'spot__card';
      card.removeAttribute('style');
      card.setAttribute('data-id', s.id);
      link.setAttribute('href', link.getAttribute('href').replace(/#e\d+$/, '#e' + s.id));
      each('img', function (img) {
        img.setAttribute('src', s.img);
        img.setAttribute('width', s.width);
        img.setAttribute('height', s.height);
      }, card);
      card.querySelector('.spot__colour').setAttribute('alt', s.alt);
      card.querySelector('strong').textContent = s.title;
      card.querySelector('.spot__body').textContent = s.body;
      return card;
    };
    /* The parts of a story that change as time passes. */
    var dress = function (card, s) {
      card.setAttribute('data-ago', s.ago);
      card.setAttribute('data-by', s.by);
      card.setAttribute('data-flag', s.flag || '');
      card.querySelector('.label').textContent = s.place + DOT + s.tag;
      var when = card.querySelector('.spot__when');
      if (when) { when.textContent = s.ago + DOT + s.by; }
    };
    var take = function (feed) {
      if (!feed || !feed.stories || !feed.stories.length) { return; }
      if (dayEl && feed.today) { dayEl.textContent = feed.today; }
      (feed.facts || []).forEach(function (f) {
        if (!/^[a-z]+$/.test(f.key)) { return; }
        var li = spot.querySelector('[data-fact="' + f.key + '"]');
        if (!li) { return; }
        var b = li.querySelector('b');
        if (b.textContent !== f.value) {
          b.textContent = f.value;
          li.classList.remove('is-changed');
          void li.offsetWidth;
          li.classList.add('is-changed');
        }
        li.querySelector('span').textContent = f.label;
        if (/^\/[A-Za-z0-9\/-]*$/.test(f.href)) { li.querySelector('a').setAttribute('href', f.href); }
      });
      var added = 0;
      for (var i = feed.stories.length - 1; i >= 0; i--) {
        var s = feed.stories[i];
        var n = find(s.id);
        var card = n >= 0 ? stories[n] : null;
        if (!card) {
          card = make(s);
          track.insertBefore(card, track.firstChild);
          stories.unshift(card);
          wire(card);
          added++;
        }
        dress(card, s);
      }
      rail.forEach(function (a, n) {
        var s = feed.stories[n];
        if (!s) { return; }
        a.setAttribute('data-story', s.id);
        a.setAttribute('href', a.getAttribute('href').replace(/#e\d+$/, '#e' + s.id));
        a.querySelector('[data-l-ago]').textContent = s.ago;
        a.querySelector('[data-l-place]').textContent = s.place;
        a.querySelector('[data-l-title]').textContent = s.title;
        a.querySelector('[data-l-tag]').textContent = s.tag;
      });
      if (added) {
        total = stories.length;
        if (freshEl) {
          freshEl.textContent = added === 1 ? 'A new story has just come in.' : added + ' new stories have just come in.';
          freshEl.hidden = false;
        }
        if (live) { told = null; go(0); }
      } else if (live) {
        fill();
      }
      stamp();
    };
    var refresh = function () {
      if (!feedUrl || !window.fetch || document.hidden) { return; }
      asked = Date.now();
      fetch(feedUrl, { headers: { 'Accept': 'application/json' }, credentials: 'same-origin' })
        .then(function (r) { return r.ok ? r.json() : null; })
        .then(take)
        .catch(function () { /* offline for a moment: the next minute tries again */ });
    };
    stamp();
    setInterval(refresh, 60000);
    document.addEventListener('visibilitychange', function () {
      if (!document.hidden && Date.now() - asked > 20000) { refresh(); }
    });
  })();

  /* The helper in the corner. With the AI switched on, a typed question goes to this site's server, which asks
     Gemini and sends back only the answer; the key never reaches the browser. Without it, or if the call fails,
     the helper answers from the fixed list that came with the page. */
  var helper = document.querySelector('[data-helper]');
  if (helper) {
    var panel = helper.querySelector('dialog');
    var log = helper.querySelector('[data-helper-log]');
    var topics = list('[data-helper-topics] li', helper).map(function (li) {
      var q = li.querySelector('[data-q]');
      return {
        fallback: li.hasAttribute('data-fallback'),
        keys: (li.getAttribute('data-keys') || '').split(/\s+/),
        question: q ? q.textContent : '',
        answer: li.querySelector('[data-a]').textContent,
        href: li.querySelector('a').getAttribute('href'),
        link: li.getAttribute('data-link')
      };
    });
    var known = topics.filter(function (t) { return !t.fallback; });
    var unsure = topics.filter(function (t) { return t.fallback; })[0];
    var cameFrom = null;
    var line = function (cls, text, topic) {
      var p = document.createElement('p');
      p.className = cls;
      p.textContent = text;
      if (topic && topic.href && topic.link) {
        p.appendChild(document.createElement('br'));
        var a = document.createElement('a');
        a.href = topic.href;
        a.textContent = topic.link;
        p.appendChild(a);
      }
      log.appendChild(p);
      log.scrollTop = log.scrollHeight;
    };
    var answer = function (topic, asked) {
      line('helper__me', asked || topic.question);
      line('helper__bot', topic.answer, topic);
    };
    var find = function (text) {
      var words = text.toLowerCase().split(/[^a-z0-9]+/).filter(function (w) { return w.length > 2; });
      var best = null;
      var top = 0;
      known.forEach(function (t) {
        var score = 0;
        words.forEach(function (w) {
          if (t.keys.some(function (k) { return k === w || (k.length > 3 && (k.indexOf(w) === 0 || w.indexOf(k) === 0)); })) { score++; }
        });
        if (score > top) { top = score; best = t; }
      });
      return best;
    };
    var openHelper = function (from) {
      if (panel.open) { return; }
      cameFrom = from;
      if (panel.show) { panel.show(); } else { panel.setAttribute('open', ''); }
      helper.classList.add('is-open');
      each('[data-helper-open]', function (b) { b.setAttribute('aria-expanded', 'true'); });
      var first = helper.querySelector('.helper__chips button');
      if (first) { first.focus({ preventScroll: true }); }
    };
    var closeHelper = function () {
      if (panel.close) { panel.close(); } else { panel.removeAttribute('open'); }
      helper.classList.remove('is-open');
      each('[data-helper-open]', function (b) { b.setAttribute('aria-expanded', 'false'); });
      if (cameFrom) { cameFrom.focus({ preventScroll: true }); }
    };
    each('[data-helper-open]', function (b) { b.addEventListener('click', function () { openHelper(b); }); });
    helper.querySelector('[data-helper-close]').addEventListener('click', closeHelper);
    panel.addEventListener('keydown', function (e) { if (e.key === 'Escape') { e.preventDefault(); closeHelper(); } });
    each('.helper__chips button', function (b) {
      b.addEventListener('click', function () { answer(known[parseInt(b.getAttribute('data-topic'), 10)]); });
    }, helper);
    helper.querySelector('[data-helper-form]').addEventListener('submit', function (e) {
      e.preventDefault();
      var box = helper.querySelector('#helper-q');
      var text = box.value.trim();
      if (!text) { return; }
      box.value = '';
      var askUrl = this.getAttribute('data-ask');
      if (!askUrl || !window.fetch) { answer(find(text) || unsure, text); return; }
      line('helper__me', text);
      var wait = document.createElement('p');
      wait.className = 'helper__bot helper__bot--wait';
      wait.innerHTML = '<span></span><span></span><span></span>';
      wait.setAttribute('aria-label', 'Thinking');
      log.appendChild(wait);
      log.scrollTop = log.scrollHeight;
      var headers = { 'Content-Type': 'application/json', 'Accept': 'application/json' };
      var tk = document.querySelector('meta[name="csrf-token"]');
      var hd = document.querySelector('meta[name="csrf-header"]');
      if (tk && hd) { headers[hd.content] = tk.content; }
      var fallback = function () {
        var t = find(text) || unsure;
        line('helper__bot', t.answer, t);
      };
      fetch(askUrl, { method: 'POST', headers: headers, credentials: 'same-origin', body: JSON.stringify({ q: text }) })
        .then(function (r) { return r.ok ? r.json() : { ok: false }; })
        .then(function (d) {
          wait.remove();
          if (d && d.ok) {
            var base = askUrl.replace(/\/helper\/ask$/, '');
            line('helper__bot helper__bot--ai', d.text, d.href ? { href: base + d.href + (document.body.classList.contains('is-embed') ? '?embed=1' : ''), link: 'Open the page' } : null);
          } else if (d && d.reason === 'limit') {
            line('helper__bot', d.text);
          } else {
            fallback();
          }
        })
        .catch(function () { wait.remove(); fallback(); });
    });
  }

  /* Phone status bars show the real time. */
  var clocks = list('[data-clock]');
  if (clocks.length) {
    var tick = function () {
      var d = new Date();
      var t = d.getHours() % 12 === 0 ? 12 : d.getHours() % 12;
      var txt = t + ':' + ('0' + d.getMinutes()).slice(-2);
      clocks.forEach(function (c) { c.textContent = txt; });
    };
    tick();
    setInterval(tick, 20000);
  }

  /* The app preview: the list switches the phone's screen. On the preview page the size buttons resize the
     phone and a tour moves down the list by itself until the visitor pauses it or touches a screen. On the home
     page it is a still phone: it loads when it comes near the window and changes only when asked. */
  var pv = document.querySelector('[data-preview]');
  if (pv) {
    var still = pv.getAttribute('data-preview') === 'still';
    var dev = pv.querySelector('[data-dev]');
    var frame = pv.querySelector('[data-dev-frame]');
    var items = list('[data-pv-list] button', pv);
    var nowName = pv.querySelector('[data-pv-now]');
    var openLink = pv.querySelector('[data-pv-open]');
    var playBtn = pv.querySelector('[data-pv-play]');
    var playLabel = pv.querySelector('[data-pv-play-label]');
    var bar = pv.querySelector('[data-pv-bar]');
    var phoneShown = window.matchMedia('(min-width: 761px)');
    var at = 0;
    var awake = !still;
    var running = !reduce && !still;
    var tourTimer = null;
    var started = 0;
    var STAY = 9000;

    var fit = function () {
      if (still) { return; }
      var w = parseInt(dev.style.getPropertyValue('--w'), 10) || 393;
      var h = parseInt(dev.style.getPropertyValue('--h'), 10) || 852;
      var room = window.innerHeight - (parseInt(getComputedStyle(document.documentElement).getPropertyValue('--header-h'), 10) || 88) - 170;
      var s = Math.max(.5, Math.min(.86, room / (h + 28)));
      dev.style.setProperty('--s', s.toFixed(3));
      bar.parentNode.style.width = Math.round((w + 28) * s) + 'px';
    };
    var load = function () {
      var src = items[at].getAttribute('data-src');
      if (!awake || !phoneShown.matches || frame.getAttribute('src') === src) { return; }
      frame.classList.add('is-loading');
      frame.src = src;
    };
    var show = function (n, fromUser) {
      at = (n + items.length) % items.length;
      var b = items[at];
      items.forEach(function (x) { x.setAttribute('aria-current', x === b ? 'true' : 'false'); });
      nowName.textContent = b.querySelector('b').textContent;
      openLink.href = b.getAttribute('data-open');
      var group = b.closest ? b.closest('details') : null;
      if (group && !group.open) { group.open = true; }
      load();
      if (!phoneShown.matches) { return; }
      if (fromUser) { setRun(false); } else { restart(); }
    };
    var restart = function () {
      clearTimeout(tourTimer);
      started = performance.now();
      if (running) { tourTimer = setTimeout(function () { show(at + 1); }, STAY); }
    };
    var setRun = function (on) {
      running = on && !reduce && !still;
      if (!playBtn) { return; }
      playBtn.setAttribute('aria-pressed', running ? 'false' : 'true');
      playLabel.textContent = running ? 'Pause tour' : 'Play tour';
      if (running) { restart(); } else { clearTimeout(tourTimer); bar.style.width = '0'; }
    };
    var grow = function () {
      if (running) { bar.style.width = Math.min(100, (performance.now() - started) / STAY * 100) + '%'; }
      requestAnimationFrame(grow);
    };
    frame.addEventListener('load', function () { frame.classList.remove('is-loading'); });
    items.forEach(function (b, n) {
      b.addEventListener('click', function () {
        if (!phoneShown.matches) { window.location.href = b.getAttribute('data-open'); return; }
        show(n, true);
      });
    });
    pv.querySelector('[data-pv-prev]').addEventListener('click', function () { show(at - 1, true); });
    pv.querySelector('[data-pv-next]').addEventListener('click', function () { show(at + 1, true); });
    if (playBtn) {
      playBtn.addEventListener('click', function () { setRun(!running); });
      /* A visitor who reaches into the phone is using it: stop the tour so it does not pull the page away. */
      window.addEventListener('blur', function () { if (document.activeElement === frame) { setRun(false); } });
      if (reduce) { playBtn.hidden = true; }
    }
    list('.sizes input', pv).forEach(function (r) {
      r.addEventListener('change', function () {
        var wh = r.value.split('x');
        dev.style.setProperty('--w', wh[0]);
        dev.style.setProperty('--h', wh[1]);
        fit();
      });
    });
    window.addEventListener('resize', function () { fit(); load(); });
    fit();
    var startAt = 0;
    var screenAsked = /[?&]screen=([a-z0-9-]+)/.exec(window.location.search);
    if (screenAsked) { items.forEach(function (b, n) { if (b.getAttribute('data-key') === screenAsked[1]) { startAt = n; } }); }
    var howMany = pv.querySelector('[data-pv-n]');
    if (howMany) { howMany.textContent = items.length + ' screens'; }
    show(startAt);
    setRun(running && startAt === 0);
    if (running) { requestAnimationFrame(grow); }
    if (still) {
      var wake = function () { awake = true; load(); };
      if ('IntersectionObserver' in window) {
        var near = new IntersectionObserver(function (seen) {
          if (seen.some(function (e) { return e.isIntersecting; })) { near.disconnect(); wake(); }
        }, { rootMargin: '500px 0px' });
        near.observe(pv);
      } else { wake(); }
    }
  }

  /* Registration: each institution asks its own questions. Show the chosen institution's and leave the rest
     out of the form; with no script every group stays visible under its institution's name. */
  var instPick = document.getElementById('institutionId');
  var extraSets = list('[data-extra-for]');
  if (instPick && extraSets.length) {
    var showExtras = function () {
      extraSets.forEach(function (set) {
        var on = set.getAttribute('data-extra-for') === instPick.value;
        set.hidden = !on;
        Array.prototype.forEach.call(set.querySelectorAll('input, select, textarea'), function (box) { box.disabled = !on; });
      });
    };
    instPick.addEventListener('change', showExtras);
    showExtras();
  }

  /* Logins: the form asks only what the chosen kind of login needs. A desk and a member belong to one
     institution; only a member has a programme and a batch. With no script every field stays visible. */
  each('form[data-loginform]', function (form) {
    var kindPick = form.querySelector('[data-loginkind]');
    if (!kindPick) { return; }
    function fit() {
      var chosen = kindPick.options[kindPick.selectedIndex];
      var needs = { one: chosen.getAttribute('data-one') === 'true', member: chosen.getAttribute('data-member') === 'true' };
      Array.prototype.forEach.call(form.querySelectorAll('[data-for]'), function (part) {
        var on = needs[part.getAttribute('data-for')];
        part.hidden = !on;
        Array.prototype.forEach.call(part.querySelectorAll('input, select, textarea'), function (box) { box.disabled = !on; });
      });
    }
    kindPick.addEventListener('change', fit);
    fit();
  });

  /* Set-up: tick or untick every section in one go. The buttons appear only when this script runs. */
  each('form[data-ticks]', function (form) {
    function setAll(value) {
      Array.prototype.forEach.call(form.querySelectorAll('input[type="checkbox"]'), function (box) { box.checked = value; });
    }
    Array.prototype.forEach.call(form.querySelectorAll('[data-tick-all], [data-tick-none]'), function (button) {
      button.hidden = false;
      button.addEventListener('click', function () { setAll(button.hasAttribute('data-tick-all')); });
    });
  });

  /* A select that shows its choice at once (the filter above the reports). The Show button is the fallback. */
  each('select[data-autosubmit]', function (sel) {
    sel.addEventListener('change', function () { sel.form.submit(); });
  });

  /* Charts: one read-out for all of them. Bars and columns answer to the pointer and to the arrow keys. A line
     chart follows the pointer with a crosshair and gives every line's value for that month, read from the
     table under the chart, so the read-out and the table can never disagree. */
  var vizes = list('[data-viz]');
  if (vizes.length) {
    var vizTip = document.createElement('div');
    vizTip.className = 'viztip';
    vizTip.hidden = true;
    vizTip.setAttribute('role', 'status');
    document.body.appendChild(vizTip);
    var tell = function (title, rows, x, y) {
      vizTip.textContent = '';
      var head = document.createElement('strong');
      head.textContent = title;
      vizTip.appendChild(head);
      rows.forEach(function (row) {
        var line = document.createElement('span');
        if (row.slot !== undefined && row.slot !== null) {
          var key = document.createElement('i');
          key.className = 'key key--line key--' + row.slot;
          line.appendChild(key);
        }
        if (row.value) {
          var value = document.createElement('b');
          value.textContent = row.value;
          line.appendChild(value);
        }
        if (row.name) { line.appendChild(document.createTextNode(row.name)); }
        vizTip.appendChild(line);
      });
      vizTip.hidden = false;
      var w = vizTip.offsetWidth;
      var h = vizTip.offsetHeight;
      var top = y - h - 14;
      vizTip.style.left = Math.max(8, Math.min(window.innerWidth - w - 8, x - w / 2)) + 'px';
      vizTip.style.top = (top < 8 ? y + 18 : top) + 'px';
    };
    var hush = function () { vizTip.hidden = true; };
    window.addEventListener('scroll', hush, { passive: true });

    vizes.forEach(function (box) {
      var hot = -1;
      var count = 0;
      var point = function () {};
      if (box.getAttribute('data-viz') === 'lines') {
        var table = box.closest('.viz').querySelector('.viz__table table');
        var names = list('thead th', table).slice(1).map(function (th) { return th.textContent; });
        var rows = list('tbody tr', table);
        var lines = list('polyline', box);
        var path = lines.map(function (l) {
          return l.getAttribute('points').trim().split(/\s+/).map(function (p) { return p.split(',').map(Number); });
        });
        var cross = box.querySelector('.plot__cross');
        var dots = lines.map(function (l) {
          var d = document.createElement('span');
          d.className = 'plot__dot key--' + l.getAttribute('data-slot');
          d.hidden = true;
          box.appendChild(d);
          return d;
        });
        var unit = box.getAttribute('data-unit') || '';
        count = rows.length;
        point = function (i) {
          hot = i;
          if (i < 0) { cross.hidden = true; dots.forEach(function (d) { d.hidden = true; }); hush(); return; }
          var x = count === 1 ? 50 : i / (count - 1) * 100;
          var highest = 100;
          cross.hidden = false;
          cross.style.left = x + '%';
          dots.forEach(function (d, k) {
            d.hidden = false;
            d.style.left = x + '%';
            d.style.top = path[k][i][1] + '%';
            highest = Math.min(highest, path[k][i][1]);
          });
          var cells = list('td', rows[i]);
          var r = box.getBoundingClientRect();
          tell(rows[i].querySelector('th').textContent, names.map(function (name, k) {
            return { slot: lines[k].getAttribute('data-slot'), value: cells[k].textContent, name: names.length > 1 ? name : unit };
          }), r.left + r.width * x / 100, r.top + r.height * highest / 100);
        };
        box.addEventListener('pointermove', function (e) {
          var r = box.getBoundingClientRect();
          var i = Math.max(0, Math.min(count - 1, Math.round((e.clientX - r.left) / r.width * (count - 1))));
          if (i !== hot) { point(i); }
        });
      } else {
        var marks = list('[data-mark]', box);
        count = marks.length;
        point = function (i) {
          hot = i;
          marks.forEach(function (m, k) { m.classList.toggle('is-hot', k === i); });
          if (i < 0) { hush(); return; }
          var m = marks[i];
          var bar = m.querySelector('.hbars__bar');
          var r = (bar || m.querySelector('.vcols__bar') || m).getBoundingClientRect();
          var said = [{ value: m.getAttribute('data-value') }];
          if (m.getAttribute('data-note')) { said.push({ name: m.getAttribute('data-note') }); }
          tell(m.getAttribute('data-name'), said, bar ? r.right : r.left + r.width / 2, r.top);
        };
        marks.forEach(function (m, i) { m.addEventListener('pointerenter', function () { point(i); }); });
      }
      box.addEventListener('pointerleave', function () { point(-1); });
      box.addEventListener('blur', function () { point(-1); });
      box.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') { point(-1); return; }
        var by = (e.key === 'ArrowRight' || e.key === 'ArrowDown') ? 1 : ((e.key === 'ArrowLeft' || e.key === 'ArrowUp') ? -1 : 0);
        if (!by || !count) { return; }
        e.preventDefault();
        point(hot < 0 ? (by > 0 ? 0 : count - 1) : Math.max(0, Math.min(count - 1, hot + by)));
      });
    });
  }

  /* Home hero: the campus film plays once, then the photos take turns. The arrows, or a swipe, move through
     the photos by hand. With reduced motion nothing moves by itself, and the arrows still work. */
  var media = document.querySelector('[data-hero-media]');
  if (media) {
    var film = media.querySelector('[data-hero-video]');
    var slides = list('.hero__slide', media);
    var heroBox = media.parentNode;
    var pick = heroBox.querySelector('[data-hero-pick]');
    var place = heroBox.querySelector('[data-hero-place]');
    var count = heroBox.querySelector('[data-hero-count]');
    var cur = 0;
    var want = 0;
    var onFilm = false;
    var turn = null;
    var safety = null;
    var label = function () {
      if (place) { place.textContent = onFilm ? 'Campus film' : (slides[cur].getAttribute('data-label') || 'Campus'); }
      if (count) { count.textContent = onFilm ? slides.length + ' campus photos follow' : (cur + 1) + ' of ' + slides.length; }
    };
    var fetchPhoto = function (img) {
      if (img.getAttribute('data-src') && !img.getAttribute('src')) {
        img.setAttribute('srcset', img.getAttribute('data-srcset'));
        img.setAttribute('src', img.getAttribute('data-src'));
      }
    };
    var go = function (n) {
      want = (n + slides.length) % slides.length;
      var to = want;
      var img = slides[to];
      fetchPhoto(img);
      var swap = function () {
        if (to !== want || to === cur) { return; }
        slides[cur].classList.remove('is-on');
        cur = to;
        slides[cur].classList.add('is-on');
        label();
        fetchPhoto(slides[(cur + 1) % slides.length]);
      };
      if (img.complete && img.naturalWidth) { swap(); } else { img.addEventListener('load', swap, { once: true }); }
    };
    var auto = function () {
      clearInterval(turn);
      if (reduce || slides.length < 2) { return; }
      turn = setInterval(function () { if (!document.hidden) { go(want + 1); } }, 6000);
    };
    var photos = function () {
      clearTimeout(safety);
      onFilm = false;
      media.classList.remove('is-film');
      media.classList.add('is-photos');
      if (film) { film.pause(); }
      label();
      if (slides.length > 1) { fetchPhoto(slides[1]); }
      auto();
    };
    var turnTo = function (by) {
      media.classList.add('is-hand');
      if (onFilm) { photos(); if (by < 0) { go(slides.length - 1); } return; }
      go(want + by);
      auto();
    };
    if (pick && slides.length > 1) {
      pick.hidden = false;
      pick.querySelector('[data-hero-prev]').addEventListener('click', function () { turnTo(-1); });
      pick.querySelector('[data-hero-next]').addEventListener('click', function () { turnTo(1); });
      pick.addEventListener('keydown', function (e) {
        if (e.key === 'ArrowLeft') { turnTo(-1); } else if (e.key === 'ArrowRight') { turnTo(1); }
      });
      var sx = 0;
      var sy = 0;
      heroBox.addEventListener('touchstart', function (e) { sx = e.touches[0].clientX; sy = e.touches[0].clientY; }, { passive: true });
      heroBox.addEventListener('touchend', function (e) {
        var t = e.changedTouches[0];
        var dx = t.clientX - sx;
        var dy = t.clientY - sy;
        if (Math.abs(dx) > 48 && Math.abs(dx) > Math.abs(dy) * 1.6 && !e.target.closest('input, button, a')) { turnTo(dx < 0 ? 1 : -1); }
      }, { passive: true });
    }
    if (film && !reduce) {
      onFilm = true;
      media.classList.add('is-film');
      label();
      safety = setTimeout(photos, 30000);
      film.addEventListener('ended', photos, { once: true });
      film.addEventListener('error', photos, { once: true });
      var p = film.play();
      if (p && p.catch) { p.catch(photos); }
    } else {
      if (film) { film.remove(); film = null; }
      photos();
    }
  }
})();

/* Sign-in page: email with a password, or a mobile number with a code. The switch shows one form at a time. */
(function () {
  var sw = document.querySelector('[data-signin-switch]');
  var forms = document.querySelectorAll('[data-signin]');
  if (!sw || forms.length < 2) { return; }
  var set = function (kind, focus) {
    forms.forEach(function (f) {
      var on = f.getAttribute('data-signin') === kind;
      f.hidden = !on;
      if (on && focus) { var first = f.querySelector('input'); if (first) { first.focus(); } }
    });
    sw.querySelectorAll('.seg__b').forEach(function (b) {
      var on = b.getAttribute('data-kind') === kind;
      b.classList.toggle('is-on', on);
      b.setAttribute('aria-pressed', on ? 'true' : 'false');
    });
  };
  sw.querySelectorAll('.seg__b').forEach(function (b) {
    b.addEventListener('click', function () { set(b.getAttribute('data-kind'), true); });
  });
  sw.hidden = false;
  set(document.querySelector('[data-signin="mobile"][data-open]') ? 'mobile' : 'email', false);
})();

/* A "show" button in every password box, so what was typed can be checked before it is sent.
   The box goes back to dots when its form is sent, so the browser treats it as a password. */
(function () {
  var EYE = '<svg class="reveal__on" viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z"/><circle cx="12" cy="12" r="3"/></svg>';
  var EYE_OFF = '<svg class="reveal__off" viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 4l16 16"/><path d="M9.9 5.8A9.6 9.6 0 0 1 12 5.5c6 0 9.5 6.5 9.5 6.5a17 17 0 0 1-3 3.7M6.3 7.7A16.6 16.6 0 0 0 2.5 12S6 18.5 12 18.5a9.3 9.3 0 0 0 3.7-.8"/><path d="M9.9 9.9a3 3 0 0 0 4.2 4.2"/></svg>';
  var boxes = document.querySelectorAll('input[type="password"]');
  Array.prototype.forEach.call(boxes, function (box) {
    if (box.hasAttribute('data-no-reveal') || box.closest('.reveal')) { return; }
    var what = box.getAttribute('data-reveal-name') || 'password';
    var wrap = document.createElement('span');
    wrap.className = 'reveal';
    box.parentNode.insertBefore(wrap, box);
    wrap.appendChild(box);
    var btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'reveal__btn';
    btn.innerHTML = EYE + EYE_OFF;
    wrap.appendChild(btn);
    var show = function (on) {
      box.type = on ? 'text' : 'password';
      btn.setAttribute('aria-pressed', on ? 'true' : 'false');
      btn.setAttribute('aria-label', (on ? 'Hide the ' : 'Show the ') + what);
      btn.title = (on ? 'Hide the ' : 'Show the ') + what;
    };
    show(false);
    btn.addEventListener('click', function () { show(box.type === 'password'); });
    if (box.form) {
      box.form.addEventListener('submit', function () { show(false); });
    }
  });
})();
