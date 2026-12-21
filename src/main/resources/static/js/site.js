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
      if ((form.getAttribute('method') || 'get').toLowerCase() !== 'get') { return; }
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

  /* Spotlight: stories keep coming. The card in the middle is in colour; its neighbours wait in black and white. */
  var spot = document.querySelector('[data-spot]');
  if (spot) {
    var stories = list('.spot__card', spot);
    var track = spot.querySelector('.spot__track');
    var counter = spot.querySelector('[data-spot-count]');
    var pauseBtn = spot.querySelector('[data-spot-toggle]');
    var total = stories.length;
    if (total >= 6) {
      var at = 0;
      var held = false;
      var over = false;
      var seen = false;
      var tick = null;
      var place = function () {
        var tallest = 0;
        stories.forEach(function (card, i) {
          var o = i - at;
          if (o > total / 2) { o -= total; }
          if (o < -total / 2) { o += total; }
          card.style.setProperty('--o', o);
          card.style.opacity = Math.abs(o) > 2 ? '0' : '';
          card.style.visibility = Math.abs(o) > 2 ? 'hidden' : '';
          card.classList.toggle('is-active', o === 0);
          card.setAttribute('aria-hidden', o === 0 ? 'false' : 'true');
          card.querySelector('a').tabIndex = o === 0 ? 0 : -1;
          tallest = Math.max(tallest, card.offsetHeight);
        });
        track.style.height = tallest + 'px';
        if (counter) { counter.textContent = (at + 1) + ' of ' + total; }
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
      window.addEventListener('resize', place);
      window.addEventListener('load', place);
      place();
    }
  }

  /* The phone further down: this site, live, in a frame. On a wide screen it stays put while you scroll
     and the scroll moves it through its screens; anywhere else it is a plain phone with buttons. */
  var reel = document.querySelector('[data-reel]');
  if (reel) {
    var frame = reel.querySelector('.reel__phone iframe');
    var steps = list('.reel__steps li', reel);
    var tabsBox = reel.querySelector('.reel__tabs');
    var openLink = reel.querySelector('[data-reel-open]');
    var say = reel.querySelector('[data-reel-say]');
    var phone = reel.querySelector('.reel__phone');
    var floats = list('.reel__cards li', reel);
    var shown = -1;
    var loading = null;
    var near = false;
    var scrub = false;
    var due = false;
    var roomy = window.matchMedia('(min-width: 900px) and (min-height: 600px)');

    // Words light up one after another as you scroll through a line.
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

    // One piece of the scroll for each thing the phone shows, and one for the line in between.
    var segs = [{ kind: 'intro', screen: 0, w: 0.8 }];
    var spoken = false;
    steps.forEach(function (li, i) {
      var kind = li.getAttribute('data-kind');
      if (kind !== 'a' && !spoken) { segs.push({ kind: 'b', screen: null, w: 0.8 }); spoken = true; }
      segs.push({ kind: kind, screen: i, w: 1 });
    });
    var weight = segs.reduce(function (sum, s) { return sum + s.w; }, 0);
    var from = 0;
    segs.forEach(function (s) { s.from = from / weight; from += s.w; s.to = from / weight; });
    var aFrom = segs[1].from;
    var aTo = segs.filter(function (s) { return s.kind === 'a'; }).pop().to;

    var tabs = steps.map(function (li, i) {
      var b = document.createElement('button');
      b.type = 'button';
      b.textContent = li.getAttribute('data-name');
      b.setAttribute('aria-pressed', 'false');
      b.addEventListener('click', function () {
        if (!scrub) { show(i); return; }
        var seg = segs.filter(function (s) { return s.screen === i && s.kind !== 'intro'; })[0];
        var room = reel.offsetHeight - window.innerHeight;
        var top = reel.getBoundingClientRect().top + window.scrollY + (seg.from + (seg.to - seg.from) * 0.55) * room;
        window.scrollTo({ top: top, behavior: reduce ? 'auto' : 'smooth' });
      });
      tabsBox.appendChild(b);
      return b;
    });

    var show = function (i) {
      if (i === shown) { return; }
      shown = i;
      var li = steps[i];
      var outside = li.hasAttribute('data-external');
      tabs.forEach(function (b, k) { b.setAttribute('aria-pressed', k === i ? 'true' : 'false'); });
      openLink.setAttribute('href', li.getAttribute('data-open'));
      openLink.textContent = li.getAttribute('data-cta') || 'Open this page';
      if (outside) { openLink.setAttribute('target', '_blank'); openLink.setAttribute('rel', 'noopener'); }
      else { openLink.removeAttribute('target'); openLink.removeAttribute('rel'); }
      frame.classList.add('is-loading');
      clearTimeout(loading);
      loading = setTimeout(function () {
        // Someone else's site gets a sandbox; this site's own pages do not need one.
        if (outside) { frame.setAttribute('sandbox', 'allow-scripts allow-same-origin allow-popups allow-forms'); }
        else { frame.removeAttribute('sandbox'); }
        frame.setAttribute('title', outside ? li.getAttribute('data-name') + ': portfolio website' : 'This site as it appears on a phone');
        frame.src = li.getAttribute('data-src');
      }, 240);
    };
    frame.addEventListener('load', function () { frame.classList.remove('is-loading'); });

    var draw = function () {
      due = false;
      if (!scrub) { return; }
      var vh = window.innerHeight;
      var box = reel.getBoundingClientRect();
      if (box.bottom < -vh || box.top > 2 * vh) { return; }
      var room = reel.offsetHeight - vh;
      var p = clamp(-box.top / room, 0, 1);
      var seg = segs[segs.length - 1];
      for (var i = 0; i < segs.length; i++) { if (p < segs[i].to) { seg = segs[i]; break; } }
      var t = clamp((p - seg.from) / (seg.to - seg.from), 0, 1);

      reel.setAttribute('data-scene', seg.kind);
      reel.style.setProperty('--p', p.toFixed(4));
      steps.forEach(function (li, k) {
        var on = seg.screen === k && seg.kind !== 'intro';
        li.classList.toggle('is-on', on);
        if (on) { light(stepWords[k], t * 1.9); }
      });
      if (seg.kind === 'b') { light(sayWords, t * 1.35); }

      var fit = Math.min(1, (vh - 190) / 622);
      var y = 0;
      var size = fit;
      if (seg.kind === 'intro') {
        var e = clamp((t - 0.3) / 0.7, 0, 1);
        e = 1 - Math.pow(1 - e, 3);
        y = vh * 0.44 * (1 - e);
        size = fit * (0.88 + 0.12 * e);
      }
      phone.style.setProperty('--py', y.toFixed(1) + 'px');
      phone.style.setProperty('--ps', size.toFixed(4));
      phone.style.setProperty('--po', seg.kind === 'b' ? '0' : '1');

      var q = (p - aFrom) / (aTo - aFrom);
      floats.forEach(function (card) {
        var depth = parseFloat(card.style.getPropertyValue('--d')) || 1;
        card.style.transform = 'translate3d(0,' + ((0.5 - q) * depth * vh * 0.55).toFixed(1) + 'px,0)';
      });

      if (near && seg.screen !== null) { show(seg.screen); }
    };
    var ask = function () { if (!due) { due = true; requestAnimationFrame(draw); } };

    var arrange = function () {
      scrub = roomy.matches && !reduce;
      reel.classList.toggle('is-scrub', scrub);
      if (scrub) {
        reel.style.height = Math.round((weight * 0.85 + 1) * window.innerHeight) + 'px';
        ask();
      } else {
        reel.style.height = '';
        reel.removeAttribute('data-scene');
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
    } else { near = true; }
    arrange();
  }
})();
