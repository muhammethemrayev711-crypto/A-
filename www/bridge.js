/* Android WebView'de olmayan özellikleri (indirme, kopyalama, sesli okuma) tamamlar. */
(function () {
  var A = window.AndroidBridge;
  if (!A) return;
  var current = {}, seq = 0;
  window.SpeechSynthesisUtterance = function (t) { this.text = t; this.lang = "tr-TR"; };
  window.speechSynthesis = {
    getVoices: function () { return []; },
    addEventListener: function () {},
    cancel: function () { current = {}; A.stopSpeak(); },
    speak: function (u) { var id = "u" + (++seq); current[id] = u; A.speak(u.text, u.lang, id); }
  };
  window.__ttsDone = function (id) { var u = current[id]; delete current[id]; if (u && u.onend) u.onend(); };
  Object.defineProperty(navigator, "clipboard", {
    value: { writeText: function (t) { A.copy(t); return Promise.resolve(); } }
  });
  window.addEventListener("DOMContentLoaded", function () {
    window.downloadFile = function (name, content, mime) {
      var s = String(content);
      if (s.indexOf("data:") === 0) { A.save(name, s.split(",")[1], "image/png"); return; }
      var r = new FileReader();
      r.onload = function () { A.save(name, r.result.split(",")[1] || "", (mime || "text/plain").split(";")[0]); };
      r.readAsDataURL(new Blob([s]));
    };
  });
})();
