/* Site-wide UI behaviour: scroll reveal, animated counters, navbar on scroll, hero headline. */
(function () {
    'use strict';
    var reduceMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    // ---- Navbar: transparent over the home hero, solid once the page scrolls ----
    var nav = document.querySelector('.luxe-navbar.navbar-overlay');
    if (nav) {
        var onScroll = function () { nav.classList.toggle('is-scrolled', window.scrollY > 40); };
        onScroll();
        window.addEventListener('scroll', onScroll, { passive: true });
    }

    // ---- Hero headline: split into words that rise in one after another ----
    document.querySelectorAll('[data-split-words]').forEach(function (el) {
        if (reduceMotion) return;
        var delay = parseFloat(el.getAttribute('data-split-words')) || 0;
        var i = 0;
        var wrap = function (node) {
            Array.prototype.slice.call(node.childNodes).forEach(function (child) {
                if (child.nodeType === 3) {
                    var frag = document.createDocumentFragment();
                    child.textContent.split(/(\s+)/).forEach(function (part) {
                        if (!part) return;
                        if (/^\s+$/.test(part)) { frag.appendChild(document.createTextNode(part)); return; }
                        var span = document.createElement('span');
                        span.className = 'word';
                        span.style.animationDelay = (delay + i++ * 0.08) + 's';
                        span.textContent = part;
                        frag.appendChild(span);
                    });
                    child.parentNode.replaceChild(frag, child);
                } else if (child.nodeType === 1) {
                    wrap(child);
                }
            });
        };
        wrap(el);
    });

    // ---- Scroll reveal ----
    var revealables = document.querySelectorAll('.reveal');
    if (!('IntersectionObserver' in window) || reduceMotion) {
        revealables.forEach(function (el) { el.classList.add('is-visible'); });
    } else {
        var io = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) {
                    entry.target.classList.add('is-visible');
                    io.unobserve(entry.target);
                }
            });
        }, { threshold: 0.12, rootMargin: '0px 0px -40px 0px' });
        revealables.forEach(function (el) { io.observe(el); });
    }

    // ---- Animated counters: <span data-count="42">0</span> ----
    var counters = document.querySelectorAll('[data-count]');
    var runCounter = function (el) {
        var target = parseFloat(el.getAttribute('data-count')) || 0;
        if (reduceMotion || target === 0) { el.textContent = target.toLocaleString(); return; }
        var start = null, duration = 1600;
        var step = function (ts) {
            if (!start) start = ts;
            var p = Math.min((ts - start) / duration, 1);
            var eased = 1 - Math.pow(1 - p, 3);
            el.textContent = Math.round(target * eased).toLocaleString();
            if (p < 1) requestAnimationFrame(step);
        };
        requestAnimationFrame(step);
    };
    if ('IntersectionObserver' in window) {
        var co = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) { runCounter(entry.target); co.unobserve(entry.target); }
            });
        }, { threshold: 0.5 });
        counters.forEach(function (el) { co.observe(el); });
    } else {
        counters.forEach(runCounter);
    }

    // ---- Hero search: keep check-out after check-in ----
    var inEl = document.querySelector('[data-checkin]');
    var outEl = document.querySelector('[data-checkout]');
    if (inEl && outEl) {
        inEl.addEventListener('change', function () {
            if (!inEl.value) return;
            var next = new Date(inEl.value);
            next.setDate(next.getDate() + 1);
            var iso = next.toISOString().slice(0, 10);
            outEl.min = iso;
            if (!outEl.value || outEl.value <= inEl.value) outEl.value = iso;
        });
    }
})();
