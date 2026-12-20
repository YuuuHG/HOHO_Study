import { animate as transition } from 'motion/mini';
import { animate } from 'animejs';
import Ola from 'ola';
import lottie from 'lottie-web/build/player/lottie_light.js';
import check from './media/hoho-check.json';

import T from '../../motion-design-system/tokens.json';
import { startCelebration, stopCelebration } from './celebration.js';

const styles = document.documentElement.style;
for (const [name, value] of Object.entries({
  press: T.pressMs, option: T.optionMs, dialog: T.dialogMs,
  marquee: T.bankScrollMs, pause: T.bankPauseMs,
})) styles.setProperty('--hoho-' + name, value + 'ms');
styles.setProperty('--hoho-scale', T.pressScale);
styles.setProperty('--hoho-dialog-scale', T.dialogScale);
const constrained = navigator.deviceMemory <= 2 || navigator.hardwareConcurrency <= 2;
let lastNav = null, lastMonth = null, wasAtGoal = false, options = [], numbers = [];
const reduced = matchMedia('(prefers-reduced-motion: reduce)');
const cleanups = [];
let requested = true;

function finish() {
  for (const stop of cleanups.splice(0)) stop();
}

function applyPreference() {
  const enabled = requested && !reduced.matches && !constrained;
  document.documentElement.dataset.motion = enabled ? 'on' : 'off';
  const hint = document.querySelector('#motion-hint');
  if (hint) hint.textContent = reduced.matches ? 'Windows 已开启减少动态效果，界面动效已暂停。' :
    constrained ? '设备资源受限，当前使用静态反馈。' : enabled ? '切页、进度、答对提示和庆祝礼花。' : '已关闭动效，直接显示结果。';
  if (!enabled) { finish(); stopCelebration(); }
  return enabled;
}
reduced.addEventListener('change', applyPreference);
window.addEventListener('pagehide', () => { finish(); stopCelebration(); });

// The app replaces the view on each render. Snapshot the visible fill, not its target,
// so rapidly advancing several questions stays continuous, then release old players.
export function beforeRender(root) {
  const bar = root.querySelector('[data-progress]');
  const nav = root.querySelector('.nav .active');
  lastNav = nav?.getBoundingClientRect();
  lastMonth = root.querySelector('[data-month]')?.dataset.month;
  options = [...root.querySelectorAll('.option')].map(el => {
    const state = getComputedStyle(el);
    const letter = getComputedStyle(el.querySelector('.letter'));
    return { backgroundColor: state.backgroundColor, borderColor: state.borderColor,
      letter: letter.backgroundColor, color: letter.color, hadIcon: !!el.querySelector('svg') };
  });
  numbers = [...root.querySelectorAll('[data-counter], [data-figure]')].map(el => Number(el.textContent));
  const oldRatio = bar ? new DOMMatrixReadOnly(getComputedStyle(bar).transform).a : 0;
  finish();
  return oldRatio;
}

function enter(element) {
  const effect = transition(element, {
    opacity: [0.82, 1], transform: ['translateY(5px)', 'translateY(0)'],
  }, { duration: T.questionMs / 1000, ease: 'easeOut' });
  cleanups.push(() => {
    effect.cancel();
    element.style.removeProperty('transform');
    element.style.removeProperty('opacity');
  });
}

function updateBar(bar, oldRatio, play) {
  const ratio = Number(bar.dataset.progress) / 100;
  const setFinal = () => { bar.style.transform = `scaleX(${ratio})`; };
  if (!play || ratio === oldRatio) return setFinal();
  const effect = animate(bar, { scaleX: [oldRatio, ratio], duration: T.progressMs, ease: 'outQuad', onComplete: setFinal });
  cleanups.push(() => { effect.cancel(); setFinal(); });
}

function count(element, initial) {
  const target = Number(element.textContent);
  if (!Number.isFinite(target) || initial === target) return;
  const counter = Ola(Number.isFinite(initial) ? initial : 0, T.numberMs);
  counter.value = target;
  const start = performance.now();
  let frame;
  function tick(now) {
    if (now - start >= T.numberMs) { element.textContent = target; return; }
    element.textContent = Math.round(counter.value);
    frame = requestAnimationFrame(tick);
  }
  tick(start);
  cleanups.push(() => { cancelAnimationFrame(frame); element.textContent = target; });
}

function celebrate(container) {
  const fallback = container.firstElementChild;
  const player = lottie.loadAnimation({
    container: container.querySelector('.player'), renderer: 'svg', animationData: structuredClone(check), loop: false, autoplay: true,
  });
  fallback.hidden = true;
  cleanups.push(() => { player.destroy(); fallback.hidden = false; });
}

function animateView(element, frames, duration) {
  const animation = element.animate(frames, {duration, easing: 'ease-out'});
  cleanups.push(() => animation.cancel());
}

function updateOptions(root) {
  root.querySelectorAll('.option').forEach((el, i) => {
    const before = options[i];
    if (!before) return;
    const { backgroundColor, borderColor, letter, color, hadIcon } = before;
    const target = getComputedStyle(el);
    if (backgroundColor === target.backgroundColor && borderColor === target.borderColor) return;
    animateView(el, [{ backgroundColor, borderColor }, {}], T.optionMs);
    animateView(el.querySelector('.letter'), [{ backgroundColor: letter, color }, {}], T.optionMs);
    const icon = el.querySelector('svg');
    if (icon && !hadIcon) animateView(icon, [{opacity: 0}, {opacity: 1}], T.optionMs);
  });
}

function showMotionGuide(root) {
  const host = root.querySelector('#motion-preferences');
  if (!host) return;
  const panel = document.createElement('details');
  const link = document.createElement('summary');
  link.textContent = '查看动效说明';
  panel.append(link);
  const title = document.createElement('strong');
  title.textContent = 'HOHO Motion Design System';
  panel.append(title);
  for (const [label, ms] of [
    ['按下缩至 ' + Math.round(T.pressScale * 100) + '%', T.pressMs], ['选项颜色与图标', T.optionMs],
    ['导航指示器', T.tabMs], ['切题淡入', T.questionMs], ['弹窗缩放', T.dialogMs],
    ['日历切月', T.calendarMs], ['统计数字', T.numberMs], ['答题进度', T.progressMs], ['答对提示', T.checkMs],
  ]) {
    const row = document.createElement('p');
    row.textContent = label + ' · ' + ms + ' 毫秒';
    panel.append(row);
  }
  panel.append('礼花独立播放一轮，切页不中断，未落完不重复。');
  host.replaceChildren(panel);
}

export function afterRender(root, { motionEnabled, changed, questionOnly, oldRatio, correct, goalReached, examCelebration }) {
  requested = motionEnabled !== false;
  const enabled = applyPreference();
  showMotionGuide(root);
  if (enabled && (examCelebration || (goalReached && !wasAtGoal))) startCelebration(examCelebration);
  wasAtGoal = goalReached;
  const bar = root.querySelector('[data-progress]');
  if (bar) updateBar(bar, questionOnly ? oldRatio : 0, enabled && changed);
  if (!enabled) return;
  if (changed) {
    enter(root.querySelector(questionOnly ? '#reader' : '#main-content'));
  } else updateOptions(root);
  root.querySelectorAll('[data-counter], [data-figure]').forEach((el, i) => count(el, changed ? 0 : numbers[i]));
  const nav = root.querySelector('.nav .active');
  if (lastNav && nav) {
    const y = lastNav.top - nav.getBoundingClientRect().top;
    if (y) {
      const indicator = document.createElement('i');
      indicator.className = 'nav-slider';
      indicator.setAttribute('aria-hidden', 'true');
      nav.prepend(indicator);
      animateView(indicator, [{ transform: 'translateY(' + y + 'px)' }, {transform: 'translateY(0)'}], T.tabMs);
    }
  }
  const grid = root.querySelector('[data-month]');
  if (grid && lastMonth && lastMonth !== grid.dataset.month) {
    const x = lastMonth < grid.dataset.month ? 18 : -18;
    animateView(grid, [{transform: 'translateX(' + x + 'px)'}, {transform: 'translateX(0)'}], T.calendarMs);
  }
  const badge = root.querySelector('.answer-check');
  if (correct && badge) celebrate(badge);
}
