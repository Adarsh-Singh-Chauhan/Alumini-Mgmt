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
      var from = document.getElementById(button.getAttribute('data-copy'));
      if (!from || !navigator.clipboard) { return; }
      navigator.clipboard.writeText(from.textContent.trim()).then(function () {
        var was = button.textContent;
        button.textContent = button.getAttribute('data-copied') || 'Copied';
        setTimeout(function () { button.textContent = was; }, 1800);
      });
    });
  });
  each('[data-print]', function (button) { button.addEventListener('click', function () { window.print(); }); });

  /* Hero: the small phone loads last, so it never slows the first view. */
  var heroFrame = document.querySelector('[data-hero-frame]');
  if (heroFrame) {
    heroFrame.addEventListener('load', function () { heroFrame.classList.remove('is-loading'); });
    var wakeHero = function () {
      if (heroFrame.offsetParent !== null && !heroFrame.getAttribute('src')) {
        heroFrame.src = heroFrame.getAttribute('data-hero-frame');
      }
    };
    if (document.readyState === 'complete') { setTimeout(wakeHero, 400); }
    else { window.addEventListener('load', function () { setTimeout(wakeHero, 400); }); }
  }

  /* Spotlight: stories keep coming. Photographs wait in black and white on the left; the one in the main
     place is in colour and its story is told beside it. */
  var spot = document.querySelector('[data-spot]');
  if (spot) {
    var stories = list('.spot__card', spot);
    var counter = spot.querySelector('[data-spot-count]');
    var pauseBtn = spot.querySelector('[data-spot-toggle]');
    var now = spot.querySelector('[data-spot-now]');
    var total = stories.length;
    if (total >= 6 && now) {
      var at = 0;
      var held = false;
      var over = false;
      var seen = false;
      var tick = null;
      var told = -1;
      var tell = function () {
        if (told === at) { return; }
        told = at;
        var card = stories[at];
        now.querySelector('[data-spot-label]').textContent = card.querySelector('.label').textContent;
        now.querySelector('[data-spot-title]').textContent = card.querySelector('strong').textContent;
        now.querySelector('[data-spot-body]').textContent = card.querySelector('.spot__body').textContent;
        now.querySelector('[data-spot-link]').setAttribute('href', card.querySelector('a').getAttribute('href'));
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
        clearTimeout(tick);
        if (reduce || held || over || !seen) { return; }
        tick = setTimeout(function () { go(at + 1); }, 4800);
      };
      var go = function (to) {
        at = (to + total) % total;
        place();
        queue();
      };
      spot.classList.add('is-live');
      stories.forEach(function (card, i) {
        card.addEventListener('click', function (e) {
          if (i !== at) { e.preventDefault(); go(i); }
        });
      });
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
  }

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

  /* The phone: this site, live, in a frame held in a drawn hand. On the home page the stage stays put while
     you scroll and the scroll moves it through its screens. On the phone demo page the same sequence plays by
     itself against a clock, with Pause. With reduced motion or little room it is a plain phone with buttons. */
  var reel = document.querySelector('[data-reel]');
  if (reel) {
    var selfRun = reel.hasAttribute('data-reel-auto');
    var frame = reel.querySelector('.reel__phone iframe');
    var steps = list('.reel__steps li', reel);
    var tabsBox = reel.querySelector('.reel__tabs');
    var openLink = reel.querySelector('[data-reel-open]');
    var say = reel.querySelector('[data-reel-say]');
    var phone = reel.querySelector('.reel__phone');
    var hold = reel.querySelector('.reel__hold');
    var introBox = reel.querySelector('.reel__intro');
    var tip = reel.querySelector('[data-reel-tip]');
    var playBtn = reel.querySelector('[data-reel-play]');
    var againBtn = reel.querySelector('[data-reel-again]');
    var clockBox = reel.querySelector('[data-reel-clock]');
    var floats = list('.reel__cards li', reel);
    var firstTip = tip ? tip.textContent : '';
    var shown = -1;
    var ready = -1;
    var loading = null;
    var near = false;
    var mode = 'static';
    var due = false;
    var playing = false;
    var stopped = false;
    var inView = false;
    var clock = 0;
    var lastTick = 0;
    var lastSeg = null;
    var roomy = window.matchMedia('(min-width: 900px) and (min-height: 600px)');

    // Words light up one after another as a line is reached.
    var words = function (el) {
      var parts = el.textContent.trim().split(/\s+/);
      el.textContent = '';
      return parts.map(function (word, i) {
        var span = document.createElement('span');
        span.className = 'rw';
        span.textContent = word;
        el.appendChild(span);
        if (i < parts.length - 1) { el.appendChild(document.createTextNode(' ')); }
        return span;
      });
    };
    var light = function (spans, share) {
      var upTo = share * spans.length;
      spans.forEach(function (span, i) { span.classList.toggle('on', i < upTo); });
    };
    var sayWords = say ? words(say) : [];
    var stepWords = steps.map(function (li) { return words(li.querySelector('h3')); });

    // One piece for each thing the phone shows, and one for the line in between.
    // w is its share of the scroll on the home page; secs is how long it stays in the demo that plays by itself.
    var segs = [{ kind: 'intro', screen: 0, w: 0.8, secs: 7 }];
    var spoken = false;
    steps.forEach(function (li, i) {
      var kind = li.getAttribute('data-kind');
      if (kind !== 'a' && !spoken) { segs.push({ kind: 'b', screen: null, w: 0.8, secs: 6 }); spoken = true; }
      segs.push({ kind: kind, screen: i, w: 1, secs: kind === 'd' ? 14 : 13 });
    });
    var weight = segs.reduce(function (sum, s) { return sum + s.w; }, 0);
    var length = segs.reduce(function (sum, s) { return sum + s.secs; }, 0);
    var from = 0;
    var began = 0;
    segs.forEach(function (s) { s.from = from / weight; from += s.w; s.to = from / weight; s.t0 = began; began += s.secs; });
    var aFrom = segs[1].from;
    var aTo = segs.filter(function (s) { return s.kind === 'a'; }).pop().to;
    var mmss = function (s) { s = Math.floor(s); return Math.floor(s / 60) + ':' + ('0' + (s % 60)).slice(-2); };

    var segOf = function (i) { return segs.filter(function (s) { return s.screen === i && s.kind !== 'intro'; })[0]; };
    var tabs = steps.map(function (li, i) {
      var b = document.createElement('button');
      var n = document.createElement('b');
      var name = document.createElement('i');
      b.type = 'button';
      n.textContent = String(i + 1);
      name.textContent = li.getAttribute('data-name');
      b.appendChild(n);
      b.appendChild(name);
      b.setAttribute('aria-label', (i + 1) + ': ' + li.getAttribute('data-name'));
      b.setAttribute('title', li.getAttribute('data-name'));
      b.setAttribute('aria-pressed', 'false');
      b.addEventListener('click', function () {
        var seg = segOf(i);
        if (mode === 'scrub') {
          var room = reel.offsetHeight - window.innerHeight;
          var top = reel.getBoundingClientRect().top + window.scrollY + (seg.from + (seg.to - seg.from) * 0.3) * room;
          window.scrollTo({ top: top, behavior: reduce ? 'auto' : 'smooth' });
        } else if (mode === 'tour') {
          clock = seg.t0 + 0.6;
          paint();
        } else {
          show(i);
        }
      });
      tabsBox.appendChild(b);
      return b;
    });

    var show = function (i) {
      if (i === shown) { return; }
      shown = i;
      ready = -1;
      var li = steps[i];
      var outside = li.hasAttribute('data-external');
      tabs.forEach(function (b, k) { b.setAttribute('aria-pressed', k === i ? 'true' : 'false'); });
      openLink.setAttribute('href', li.getAttribute('data-open'));
      openLink.textContent = li.getAttribute('data-cta') || 'Open this page';
      if (outside) { openLink.setAttribute('target', '_blank'); openLink.setAttribute('rel', 'noopener'); }
      else { openLink.removeAttribute('target'); openLink.removeAttribute('rel'); }
      frame.classList.add('is-loading');
      if (hold && !reduce) {
        hold.classList.remove('is-tap');
        void hold.offsetWidth;
        hold.classList.add('is-tap');
      }
      clearTimeout(loading);
      loading = setTimeout(function () {
        // Someone else's site gets a sandbox; this site's own pages do not need one.
        if (outside) { frame.setAttribute('sandbox', 'allow-scripts allow-same-origin allow-popups allow-forms'); }
        else { frame.removeAttribute('sandbox'); }
        frame.setAttribute('title', outside ? li.getAttribute('data-name') + ': portfolio website' : 'This site as it appears on a phone');
        frame.src = li.getAttribute('data-src');
      }, 240);
    };
    frame.addEventListener('load', function () { frame.classList.remove('is-loading'); ready = shown; });

    var speak = function (text) {
      if (!tip || tip.textContent === text) { return; }
      tip.textContent = text;
      tip.classList.remove('is-new');
      void tip.offsetWidth;
      tip.classList.add('is-new');
    };

    // Move the page inside the phone while its turn lasts. Only this site's own pages can be moved.
    var glide = function (seg, t) {
      if (seg.screen === null || seg.kind === 'intro' || ready !== seg.screen || steps[seg.screen].hasAttribute('data-external')) { return; }
      try {
        var win = frame.contentWindow;
        var room = Math.min(win.document.documentElement.scrollHeight - win.innerHeight, 2400);
        var e = clamp((t - 0.14) / 0.76, 0, 1);
        e = e * e * (3 - 2 * e);
        win.scrollTo({ top: Math.max(0, room) * e, behavior: 'instant' });
      } catch (err) { /* a page from elsewhere: leave it alone */ }
    };

    var render = function (p) {
      var vh = window.innerHeight;
      var seg = segs[segs.length - 1];
      for (var i = 0; i < segs.length; i++) { if (p < segs[i].to) { seg = segs[i]; break; } }
      var t = clamp((p - seg.from) / (seg.to - seg.from), 0, 1);

      reel.setAttribute('data-scene', seg.kind);
      reel.style.setProperty('--p', p.toFixed(4));
      steps.forEach(function (li, k) {
        var on = seg.screen === k && seg.kind !== 'intro';
        li.classList.toggle('is-on', on);
        if (on) { light(stepWords[k], t * 2.4); }
      });
      if (seg.kind === 'b') { light(sayWords, t * 1.35); }

      var fit = Math.min(1, (vh - 190) / 622);
      var y = 0;
      var size = fit;
      if (seg.kind === 'intro') {
        // The phone waits under the heading, then rises to the middle as the heading leaves.
        var e = clamp((t - 0.25) / 0.75, 0, 1);
        e = 1 - Math.pow(1 - e, 3);
        var small = fit * 0.88;
        var under = introBox.offsetTop + introBox.offsetHeight + 40 - vh / 2 + 311 * small;
        y = Math.max(under, vh * 0.16) * (1 - e);
        size = fit * (0.88 + 0.12 * e);
        var leave = clamp((t - 0.25) / 0.3, 0, 1);
        introBox.style.setProperty('--io', (1 - leave).toFixed(3));
        introBox.style.setProperty('--iy', (-36 * leave).toFixed(1) + 'px');
      }
      phone.style.setProperty('--py', y.toFixed(1) + 'px');
      phone.style.setProperty('--ps', size.toFixed(4));
      phone.style.setProperty('--po', seg.kind === 'b' ? '0' : '1');

      var q = (p - aFrom) / (aTo - aFrom);
      floats.forEach(function (card) {
        var depth = parseFloat(card.style.getPropertyValue('--d')) || 1;
        card.style.transform = 'translate3d(0,' + ((0.5 - q) * depth * vh * 0.55).toFixed(1) + 'px,0)';
      });

      if (seg !== lastSeg) {
        lastSeg = seg;
        if (seg.kind === 'intro') { speak(firstTip); }
        else if (seg.kind === 'b') { speak(tip.getAttribute('data-tip-b')); }
        else { speak(steps[seg.screen].getAttribute('data-tip') || firstTip); }
      }
      if (near && seg.screen !== null) { show(seg.screen); }
      glide(seg, t);
    };

    // Home page: where you are in the scroll decides what is shown.
    var draw = function () {
      due = false;
      if (mode !== 'scrub') { return; }
      var vh = window.innerHeight;
      var box = reel.getBoundingClientRect();
      document.body.classList.toggle('reel-on', box.top <= 0 && box.bottom >= vh);
      if (box.bottom < -vh || box.top > 2 * vh) { return; }
      render(clamp(-box.top / (reel.offsetHeight - vh), 0, 1));
    };
    var ask = function () { if (!due) { due = true; requestAnimationFrame(draw); } };

    // Phone demo page: a clock decides what is shown.
    var paint = function () {
      var seg = segs[segs.length - 1];
      for (var i = 0; i < segs.length; i++) { if (clock < segs[i].t0 + segs[i].secs) { seg = segs[i]; break; } }
      var t = clamp((clock - seg.t0) / seg.secs, 0, 1);
      render(Math.min(0.99999, seg.from + (seg.to - seg.from) * t));
      if (clockBox) { clockBox.textContent = mmss(clock) + ' / ' + mmss(length); }
    };
    var setPlaying = function (on) {
      playing = on;
      if (playBtn) {
        playBtn.textContent = on ? 'Pause' : 'Play';
        playBtn.setAttribute('aria-pressed', on ? 'false' : 'true');
      }
      if (on) { lastTick = 0; requestAnimationFrame(step); }
    };
    var step = function (stamp) {
      if (!playing || mode !== 'tour') { return; }
      if (lastTick) { clock += Math.min(0.1, (stamp - lastTick) / 1000); }
      lastTick = stamp;
      if (clock >= length) {
        clock = length;
        paint();
        stopped = true;
        setPlaying(false);
        if (playBtn) { playBtn.textContent = 'Play again'; }
        speak(tip.getAttribute('data-tip-end'));
        return;
      }
      paint();
      requestAnimationFrame(step);
    };
    if (playBtn) {
      playBtn.addEventListener('click', function () {
        if (playing) { stopped = true; setPlaying(false); return; }
        if (clock >= length) { clock = 0; lastSeg = null; }
        stopped = false;
        setPlaying(true);
      });
    }
    if (againBtn) {
      againBtn.addEventListener('click', function () { clock = 0; lastSeg = null; stopped = false; paint(); if (!playing) { setPlaying(true); } });
    }
    if (selfRun && hold) {
      // Reach for the phone and the demo waits for you.
      hold.addEventListener('mouseenter', function () {
        if (mode === 'tour' && playing) { stopped = true; setPlaying(false); speak(tip.getAttribute('data-tip-held')); }
      });
    }

    var arrange = function () {
      var want = (roomy.matches && !reduce) ? (selfRun ? 'tour' : 'scrub') : 'static';
      mode = want;
      reel.classList.toggle('is-scrub', want !== 'static');
      reel.classList.toggle('is-tour', want === 'tour');
      if (want === 'scrub') {
        reel.style.height = Math.round((weight * 0.85 + 1) * window.innerHeight) + 'px';
        ask();
      } else if (want === 'tour') {
        reel.style.height = '';
        paint();
        if (inView && !playing && !stopped) { setPlaying(true); }
      } else {
        reel.style.height = '';
        reel.removeAttribute('data-scene');
        document.body.classList.remove('reel-on');
        if (playing) { setPlaying(false); }
        steps.forEach(function (li, k) { li.classList.remove('is-on'); light(stepWords[k], 2); });
        if (near && shown < 0 && window.matchMedia('(min-width: 760px)').matches) { show(0); }
      }
    };
    window.addEventListener('scroll', ask, { passive: true });
    window.addEventListener('resize', arrange);
    if ('IntersectionObserver' in window) {
      new IntersectionObserver(function (entries) {
        if (entries[0].isIntersecting) { near = true; arrange(); }
      }, { rootMargin: '600px 0px' }).observe(reel);
      if (selfRun) {
        new IntersectionObserver(function (entries) {
          inView = entries[0].intersectionRatio >= 0.5;
          document.body.classList.toggle('reel-on', inView && mode === 'tour');
          if (mode !== 'tour') { return; }
          if (inView && !playing && !stopped) { setPlaying(true); }
          if (!inView && playing) { setPlaying(false); }
        }, { threshold: [0, 0.5, 1] }).observe(reel);
      }
    } else { near = true; }
    arrange();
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

  /* The app preview: the size buttons resize the phone, the list on the right switches its screen, and a
     tour moves down the list by itself until the visitor pauses it or touches a screen. */
  var pv = document.querySelector('[data-preview]');
  if (pv) {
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
    var running = !reduce;
    var timer = null;
    var started = 0;
    var STAY = 9000;

    var fit = function () {
      var w = parseInt(dev.style.getPropertyValue('--w'), 10) || 393;
      var h = parseInt(dev.style.getPropertyValue('--h'), 10) || 852;
      var room = window.innerHeight - (parseInt(getComputedStyle(document.documentElement).getPropertyValue('--header-h'), 10) || 88) - 170;
      var s = Math.max(.5, Math.min(.86, room / (h + 28)));
      dev.style.setProperty('--s', s.toFixed(3));
      bar.parentNode.style.width = Math.round((w + 28) * s) + 'px';
    };
    var show = function (n, fromUser) {
      at = (n + items.length) % items.length;
      var b = items[at];
      items.forEach(function (x) { x.setAttribute('aria-current', x === b ? 'true' : 'false'); });
      nowName.textContent = b.querySelector('b').textContent;
      openLink.href = b.getAttribute('data-open');
      if (!phoneShown.matches) { return; }
      if (frame.getAttribute('src') !== b.getAttribute('data-src')) {
        frame.classList.add('is-loading');
        frame.src = b.getAttribute('data-src');
      }
      if (fromUser) { setRun(false); } else { restart(); }
    };
    var restart = function () {
      clearTimeout(timer);
      started = performance.now();
      if (running) { timer = setTimeout(function () { show(at + 1); }, STAY); }
    };
    var setRun = function (on) {
      running = on && !reduce;
      playBtn.setAttribute('aria-pressed', running ? 'false' : 'true');
      playLabel.textContent = running ? 'Pause tour' : 'Play tour';
      if (running) { restart(); } else { clearTimeout(timer); bar.style.width = '0'; }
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
    playBtn.addEventListener('click', function () { setRun(!running); });
    /* A visitor who reaches into the phone is using it: stop the tour so it does not pull the page away. */
    window.addEventListener('blur', function () { if (document.activeElement === frame) { setRun(false); } });
    list('.sizes input', pv).forEach(function (r) {
      r.addEventListener('change', function () {
        var wh = r.value.split('x');
        dev.style.setProperty('--w', wh[0]);
        dev.style.setProperty('--h', wh[1]);
        fit();
      });
    });
    window.addEventListener('resize', fit);
    fit();
    if (reduce) { playBtn.hidden = true; }
    show(0);
    setRun(running);
    if (!reduce) { requestAnimationFrame(grow); }
  }

  /* Home hero: the campus film plays once, then the photos take turns. With reduced motion, the first photo stays. */
  var media = document.querySelector('[data-hero-media]');
  if (media) {
    var film = media.querySelector('[data-hero-video]');
    var slides = list('.hero__slide', media);
    var place = media.querySelector('[data-hero-place]');
    var cur = 0;
    var label = function () {
      if (!place) { return; }
      place.textContent = slides[cur].getAttribute('data-label') || '';
      place.classList.toggle('is-on', !!place.textContent);
    };
    var load = function (img) {
      if (img.getAttribute('data-src') && !img.getAttribute('src')) {
        img.setAttribute('srcset', img.getAttribute('data-srcset'));
        img.setAttribute('src', img.getAttribute('data-src'));
      }
    };
    var next = function () {
      var n = (cur + 1) % slides.length;
      load(slides[n]);
      load(slides[(n + 1) % slides.length]);
      var go = function () {
        slides[cur].classList.remove('is-on');
        cur = n;
        slides[cur].classList.add('is-on');
        label();
      };
      if (slides[n].complete) { go(); } else { slides[n].addEventListener('load', go, { once: true }); }
    };
    var photos = function () {
      media.classList.remove('is-film');
      media.classList.add('is-photos');
      label();
      if (reduce || slides.length < 2) { return; }
      load(slides[1]);
      setInterval(function () { if (!document.hidden) { next(); } }, 6000);
    };
    if (film && !reduce) {
      media.classList.add('is-film');
      var safety = setTimeout(photos, 30000);
      var done = function () { clearTimeout(safety); photos(); };
      film.addEventListener('ended', done, { once: true });
      film.addEventListener('error', done, { once: true });
      var p = film.play();
      if (p && p.catch) { p.catch(done); }
    } else {
      if (film) { film.remove(); }
      photos();
    }
  }
})();

/* Sign-in page: one field takes an email or a mobile number. The switch sets the label and the right keyboard. */
(function () {
  var sw = document.querySelector('[data-signin-switch]');
  var input = document.getElementById('email');
  if (!sw || !input) { return; }
  var label = document.querySelector('[data-signin-label]');
  var hint = document.querySelector('[data-signin-hint]');
  var kinds = {
    email: { label: 'Email', type: 'email', mode: 'email', auto: 'username', hint: 'The email you registered with.' },
    mobile: { label: 'Mobile number', type: 'tel', mode: 'tel', auto: 'tel', hint: '10 digits. Outside India, start with + and your country code.' }
  };
  var set = function (kind) {
    var k = kinds[kind];
    input.type = k.type;
    input.setAttribute('inputmode', k.mode);
    input.setAttribute('autocomplete', k.auto);
    if (label) { label.textContent = k.label; }
    if (hint) { hint.textContent = k.hint; }
    sw.querySelectorAll('.seg__b').forEach(function (b) {
      var on = b.getAttribute('data-kind') === kind;
      b.classList.toggle('is-on', on);
      b.setAttribute('aria-pressed', on ? 'true' : 'false');
    });
  };
  sw.querySelectorAll('.seg__b').forEach(function (b) {
    b.addEventListener('click', function () { set(b.getAttribute('data-kind')); input.value = ''; input.focus(); });
  });
  sw.hidden = false;
  set('email');
})();
