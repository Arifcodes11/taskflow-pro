// Runs before first paint so the saved theme applies without a flash.
// External file (not inline) so the CSP can keep script-src 'self'.
(function () {
  var theme = 'dark';
  try {
    var saved = localStorage.getItem('taskflow_theme');
    if (saved === 'dark' || saved === 'light') theme = saved;
  } catch (e) { /* private mode: stay dark */ }
  document.documentElement.setAttribute('data-theme', theme);
})();
