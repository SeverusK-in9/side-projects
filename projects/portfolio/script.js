// ===== 테마(밝게/어둡게) 바꾸기 =====
const root = document.documentElement;
const toggle = document.getElementById('theme-toggle');

function currentTheme() {
  if (root.dataset.theme) return root.dataset.theme;
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

toggle.addEventListener('click', () => {
  const next = currentTheme() === 'dark' ? 'light' : 'dark';
  root.dataset.theme = next;
  try { localStorage.setItem('theme', next); } catch (e) {}
});

// ===== 스크롤하면 섹션이 부드럽게 나타나기 =====
const sections = document.querySelectorAll('.reveal');
if ('IntersectionObserver' in window) {
  const observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add('visible');
        observer.unobserve(entry.target);
      }
    });
  }, { threshold: 0.15 });
  sections.forEach((el) => observer.observe(el));
} else {
  sections.forEach((el) => el.classList.add('visible'));
}

// ===== 하단 연도 자동 표시 =====
document.getElementById('year').textContent = new Date().getFullYear();
