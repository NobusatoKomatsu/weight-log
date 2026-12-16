// Google アナリティクス 4（GA4）。測定 ID が空なら何もしない。
// 数えるもの：ページを見た／「Google Play で入手」を押した／「友だちに教える」を押した
(function () {
  var GA_ID = "G-QMXY4EMYGH";
  if (!GA_ID) return;

  window.dataLayer = window.dataLayer || [];
  function gtag() { dataLayer.push(arguments); }
  window.gtag = gtag;

  // 欧州経済領域・英国・スイスでは、Cookie を使わない計測（同意モード）にする
  gtag("consent", "default", {
    analytics_storage: "denied", ad_storage: "denied", ad_user_data: "denied", ad_personalization: "denied",
    region: ["AT","BE","BG","HR","CY","CZ","DK","EE","FI","FR","DE","GR","HU","IS","IE","IT","LV","LI","LT","LU","MT","NL","NO","PL","PT","RO","SK","SI","ES","SE","GB","CH"]
  });
  // それ以外の地域：アクセス解析だけ（広告のための Cookie は使わない）
  gtag("consent", "default", {
    analytics_storage: "granted", ad_storage: "denied", ad_user_data: "denied", ad_personalization: "denied"
  });
  gtag("js", new Date());
  gtag("config", GA_ID);

  var s = document.createElement("script");
  s.async = true;
  s.src = "https://www.googletagmanager.com/gtag/js?id=" + GA_ID;
  document.head.appendChild(s);

  document.addEventListener("click", function (e) {
    var el = e.target.closest && e.target.closest("a, button");
    if (!el) return;
    if (el.closest("#share")) {
      gtag("event", "share", { method: el.getAttribute("data-app") || el.id || "other", content_type: "app", transport_type: "beacon" });
      return;
    }
    var href = el.getAttribute("href") || "";
    if (href.indexOf("https://play.google.com/store/apps/details") !== 0) return;
    var all = document.querySelectorAll('a[href^="https://play.google.com/store/apps/details"]');
    gtag("event", "select_content", { content_type: "cta", item_id: el === all[0] ? "hero_play" : "bottom_play", transport_type: "beacon" });
  }, true);
})();
