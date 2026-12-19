/* Responsive Popover Navigation Controller (Modern Web Guidance pattern)
   Uses inline layout when everything fits; collapses to native Popover menu automatically. */
(() => {
  const header = document.querySelector(".site-header");
  const inner = header?.querySelector(".header-inner");
  const menu = document.getElementById("site-menu");
  if (!header || !inner || !menu) return;

  if (!Object.hasOwn(HTMLElement.prototype, "popover")) {
    const script = document.createElement("script");
    script.src = "https://unpkg.com/@oddbird/popover-polyfill@0.4.2/dist/popover.min.js";
    script.defer = true;
    document.head.appendChild(script);
  }

  let lastWide = null;
  let lastCollapsedWidth = 0;

  function syncNav() {
    const wasOpen = menu.matches?.(":popover-open") || false;
    const width = header.getBoundingClientRect().width;
    if (lastWide === false && width <= lastCollapsedWidth) return;

    header.classList.add("is-measuring", "is-wide");
    menu.removeAttribute("popover");

    const fits = inner.scrollWidth <= inner.clientWidth + 1;
    header.classList.toggle("is-wide", fits);

    if (!fits) {
      menu.setAttribute("popover", "auto");
      lastCollapsedWidth = width;
      if (wasOpen && typeof menu.showPopover === "function") {
        try { menu.showPopover(); } catch {}
      }
    }
    lastWide = fits;
    requestAnimationFrame(() => header.classList.remove("is-measuring"));
  }

  // Close mobile popover after clicking an in-page link
  menu.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", () => {
      if (menu.hasAttribute("popover") && menu.matches?.(":popover-open")) {
        try { menu.hidePopover(); } catch {}
      }
    });
  });

  if (typeof ResizeObserver !== "undefined") {
    const ro = new ResizeObserver(() => syncNav());
    ro.observe(header);
    ro.observe(menu);
  } else {
    window.addEventListener("resize", syncNav);
  }
  syncNav();
})();
