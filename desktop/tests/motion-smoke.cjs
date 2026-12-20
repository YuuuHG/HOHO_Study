const { _electron: electron } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const os = require('node:os');
const { version } = require('../package.json');
const motion = require('../../motion-design-system/tokens.json');

const packaged = process.argv.includes('--packaged');
const checkMedia = !process.argv.includes('--skip-media');
const root = path.resolve(__dirname, '..');
const output = path.join(root, 'test-results', packaged ? 'portable' : 'development');
const exe = packaged ? path.join(root, 'dist', version, 'HOHO-win32-x64', 'HOHO.exe') : path.join(root, 'node_modules/electron/dist/electron.exe');
const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'hoho-motion-'));
const env = { ...process.env, HOHO_DATA_DIR: directory };
delete env.ELECTRON_RUN_AS_NODE;
fs.mkdirSync(output, { recursive: true });
const errors = [];
let app;

async function launch() {
  app = await electron.launch({ executablePath: exe, args: packaged ? [] : [root], env, timeout: 30000 });
  const page = await app.firstWindow();
  page.setDefaultTimeout(7000);
  page.on('pageerror', error => errors.push(error.message));
  page.on('console', message => { if (message.type() === 'error') errors.push(message.text()); });
  page.on('request', request => { if (/^https?:/.test(request.url())) errors.push(request.url()); });
  await page.emulateMedia({ reducedMotion: 'no-preference' });
  await page.locator('#main-content').waitFor();
  return page;
}

async function lesson(page, id) {
  await page.locator(`[data-action="video:${id}"]`).click();
  const video = page.locator('#lesson[open] video');
  await video.waitFor();
  await page.waitForFunction(() => {
    const video = document.querySelector('video');
    if (video.error) throw Error(video.error.message);
    return video.readyState >= 1;
  });
  const metadata = await video.evaluate(async player => {
    if (!player.paused) throw Error('Video auto-started');
    player.playbackRate = 1.5;
    await player.play();
    return { duration: player.duration, width: player.videoWidth, height: player.videoHeight, speed: player.playbackRate };
  });
  assert.ok(metadata.duration > 0 && metadata.width > 0 && metadata.height > 0 && metadata.speed === 1.5);
  const bounds = await video.boundingBox();
  assert.ok(Math.abs(bounds.width / bounds.height - 16 / 9) < .01);
  assert.ok(bounds.y >= 0 && bounds.y + bounds.height <= await page.evaluate(() => innerHeight));
  if (id === 'guide') {
    assert.equal(metadata.width, 1600);
    assert.equal(metadata.height, 900);
    assert.ok(Math.abs(metadata.duration - 53) < 0.05, "Expected the 53 s Remotion desktop guide");
  }
  await page.waitForFunction(() => document.querySelector('video').currentTime > 0.25);
  await video.evaluate(player => { player.currentTime = player.duration * 0.5; });
  await page.waitForFunction(() => {
    const video = document.querySelector('video');
    return !video.seeking && video.currentTime >= video.duration * 0.5 && video.getVideoPlaybackQuality().totalVideoFrames > 0;
  });
  await page.screenshot({ path: path.join(output, `${id}.png`) });
  if (id === 'guide') await page.keyboard.press('Escape');
  else await page.locator('#lesson button').click();
  await page.waitForFunction(() => !document.querySelector('video').hasAttribute('src'));
  return metadata;
}

// Capture the first keyframes in the same event turn as the render: on CI an
// 80–180 ms transition may already be finished by the next Playwright call.
async function effects(page, action, ...selectors) {
  return page.evaluate(({ action, selectors }) => {
    document.querySelector('[data-action="' + action + '"]').click();
    return selectors.map(selector => document.querySelector(selector).getAnimations().map(animation => ({
      duration: animation.effect.getTiming().duration,
      from: animation.effect.getKeyframes()[0],
    })));
  }, {action, selectors});
}

async function homeMotion(page) {
  const button = page.locator('[data-action="month:-1"]');
  await button.hover();
  await page.mouse.down();
  try {
    const press = await button.evaluate(el => {
      const style = getComputedStyle(el);
      const index = style.transitionProperty.split(', ').indexOf('transform');
      const duration = parseFloat(style.transitionDuration.split(', ')[index]) * 1000;
      for (const transition of el.getAnimations()) transition.finish();
      return { duration, scale: new DOMMatrixReadOnly(style.transform).a };
    });
    assert.deepEqual(press, { duration: motion.pressMs, scale: motion.pressScale });
  } finally {
    await page.mouse.move(0, 0);
    await page.mouse.up();
  }
  const initial = await page.locator('[data-month]').getAttribute('data-month');
  const [[back]] = await effects(page, 'month:-1', '[data-month]');
  assert.equal(back.duration, motion.calendarMs);
  assert.match(back.from.transform, /translateX\(-/);
  assert.notEqual(await page.locator('[data-month]').getAttribute('data-month'), initial);
  const [[forward]] = await effects(page, 'today', '[data-month]');
  assert.equal(forward.duration, motion.calendarMs);
  assert.match(forward.from.transform, /translateX\(\d/);
  assert.equal(await page.locator('[data-month]').getAttribute('data-month'), initial);

  // Switch to the bank that met today's goal, then switch tabs during that
  // same flight. Compare canvas identity, not just the number of elements.
  const flight = await page.evaluate(() => {
    const stage = () => document.querySelector('canvas.hoho-confetti');
    const tab = name => document.querySelector('[data-action="tab:' + name + '"]').click();
    const toggle = () => document.querySelector('#motion-enabled').click();
    const bank = document.querySelector('#bank');
    const original = bank.value;
    bank.value = '达标题库';
    bank.dispatchEvent(new Event('change', { bubbles: true }));
    const first = stage();
    if (!first) throw Error('Expected a celebration at 30 answers');
    const sticky = ['settings', 'home', 'review', 'home', 'settings'].every(name => {
      tab(name);
      return stage() === first && document.querySelectorAll('.hoho-confetti').length === 1;
    });
    toggle();
    first.width = 1;
    window.dispatchEvent(new Event('resize'));
    const released = !first.isConnected && !stage() && first.width === 1;
    tab('home');
    const suppressed = !stage();
    tab('settings');
    toggle();
    tab('home');
    const restarted = !!stage() && stage() !== first;
    tab('settings');
    toggle();
    const selector = document.querySelector('#bank');
    selector.value = original;
    selector.dispatchEvent(new Event('change', { bubbles: true }));
    toggle();
    tab('home');
    return { sticky, released, suppressed, restarted };
  });
  assert.deepEqual(flight, { sticky: true, released: true, suppressed: true, restarted: true });
  assert.equal(await page.locator('.hoho-confetti').count(), 0);
}

async function motionGuide(page) {
  const guide = page.locator('#motion-preferences details');
  await guide.locator('summary').click();
  const text = await guide.innerText();
  assert.match(text, /HOHO Motion Design System/);
  assert.match(text, /礼花.*不重复/);
  for (const [label, duration] of [
    [Math.round(motion.pressScale * 100)+'%', motion.pressMs], ['选项', motion.optionMs],
    ['导航', motion.tabMs], ['切题', motion.questionMs], ['弹窗', motion.dialogMs],
    ['日历', motion.calendarMs], ['统计', motion.numberMs], ['进度', motion.progressMs], ['答对', motion.checkMs],
  ]) {
    assert.match(text, new RegExp(label + '.* ' + duration + ' 毫秒'));
  }
  await guide.locator('summary').click();
}

async function constrainedDevice(page) {
  // The motion bundle reads the hardware profile during module initialization.
  // Reload only the isolated renderer and leave the Windows settings alone.
  await page.addInitScript(() => Object.defineProperty(navigator, 'hardwareConcurrency', {value: 2}));
  await page.reload();
  await page.locator('[data-action="tab:settings"]').click();
  await page.locator('#motion-enabled').check();
  assert.match(await page.locator('#motion-hint').innerText(), /设备资源受限/);
  const [transition] = await effects(page, 'tab:home', '#main-content');
  assert.deepEqual(transition, []);
  await page.locator('#bank').selectOption('达标题库');
  assert.equal(await page.locator('html').getAttribute('data-motion'), 'off');
  assert.equal(await page.locator('[data-counter]').textContent(), '80');
  assert.equal(await page.locator('.hoho-confetti, .nav-slider').count(), 0);
}

async function test() {
  const { fromBackup, localDate } = await import('../core.mjs');
  if (packaged) {
    // Verify a pristine first launch without a pre-seeded backup or a developer dependency.
    const clean = await launch();
    assert.equal(await app.evaluate(({ app }) => app.isPackaged), true);
    const original = await clean.evaluate(() => window.hoho.load());
    assert.equal(original.questions.length, 0);
    assert.equal(original.questions.filter(q => q.isError).length, 0);
    assert.equal(original.examResults.length, 0);
    assert.equal(original.studyDays.length, 0);
    await app.close(); app = null;
  }
  const fixture = fromBackup({ schemaVersion: 4, settings: {customBanks: ['达标题库']},
    studyDays: [{bank: '达标题库', dateKey: localDate(), answeredCount: 30, correctCount: 24, examCount: 0}], questions: [
    { text: '正弦波发生平移时，相位是否变化？', options: ['变化', '不变'], correctAnswer: '变化', answeredCount: 10, correctCount: 8, isError: true, errorCount: 2,
      explanation: '正弦波的水平平移对应相位的改变。' },
    { text: '选择偶数', options: ['2', '3', '4'], type: 'multiple', correctAnswer: 'AC' },
    { text: '1 + 1 = 2', options: ['对', '错'], type: 'true_false', correctAnswer: '对' },
  ] });
  fs.writeFileSync(path.join(directory, 'hoho.json'), JSON.stringify(fixture));
  let page = await launch();
  const click = action => page.locator(`[data-action="${action}"]`).first().click();
  const media = {};
  await page.waitForFunction(() => document.querySelector('[data-counter]').textContent === '80');
  assert.equal(await page.evaluate(() => typeof require), 'undefined');
  await homeMotion(page);
  const [transition, [slider]] = await effects(page, 'tab:practice', '#main-content', '.nav .active .nav-slider');
  assert.deepEqual(transition.map(a => a.duration), [motion.questionMs, motion.questionMs]);
  assert.equal(slider.duration, motion.tabMs);
  assert.match(slider.from.transform, /translateY\(-/);
  const [[option], [letter], [icon]] = await effects(page, 'pick:0', '.option.correct', '.option.correct .letter', '.option.correct svg');
  for (const effect of [option, letter, icon]) assert.equal(effect.duration, motion.optionMs);
  assert.ok(option.from.backgroundColor && letter.from.backgroundColor);
  assert.equal(Number(icon.from.opacity), 0);
  await page.locator('.answer-check .player svg path').first().waitFor({ state: 'attached' });
  await page.waitForFunction(() => document.querySelectorAll('.option.correct').length && !document.getAnimations().length);
  await page.screenshot({ path: path.join(output, 'check.png') });
  const [[dialog]] = await effects(page, 'explain', '#explanation-dialog[open]');
  assert.equal(dialog.duration, motion.dialogMs);
  assert.equal(dialog.from.transform, 'scale(' + motion.dialogScale + ')');
  assert.equal(await page.locator('#explanation-dialog p').textContent(), await page.locator('.answer-panel .explanation + p').textContent());
  await page.keyboard.press('Escape');
  if (checkMedia) media.sine = await lesson(page, 'sine');
  const ratio = await page.evaluate(() => {
    document.querySelector('[data-action="next"]').click();
    return new DOMMatrixReadOnly(getComputedStyle(document.querySelector('.progress-fill')).transform).a;
  });
  assert.ok(Math.abs(ratio - 1 / 3) < .01, `Unexpected progress start ${ratio}`);
  await page.waitForFunction(() => Math.abs(new DOMMatrixReadOnly(getComputedStyle(document.querySelector('.progress-fill')).transform).a - 2 / 3) < .001);
  await page.keyboard.press('1'); await page.keyboard.press('3'); await page.keyboard.press('Enter');
  await page.locator('.result.good').waitFor();
  await click('previous');
  assert.equal(await page.locator('.answer-check .player svg').count(), 0, 'Revisiting should not replay check');
  await page.evaluate(() => { for (const action of ['next', 'next', 'previous', 'next']) document.querySelector(`[data-action="${action}"]`).click(); });
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.locator('html[data-motion="off"]').waitFor();
  assert.equal(await page.locator('.progress-fill').evaluate(element => new DOMMatrixReadOnly(getComputedStyle(element).transform).a), 1);
  await click('pick:0');
  assert.equal(await page.locator('.answer-check .player svg').count(), 0);
  assert.equal(await page.locator('.answer-check svg').isVisible(), true);
  await click('tab:exam');
  await click('exam-start');
  await click('pick:0');
  assert.equal(await page.locator('.answer-check').count(), 0, 'No correctness hints during an exam');
  await click('exam-finish');
  await page.locator('#cancel-dialog').click();
  await page.locator('#timer').waitFor();
  await click('tab:settings');
  assert.equal(await page.locator('[data-action="video:sine"]').count(), 0);
  assert.equal(await page.locator('[data-action="video:guide"]').count(), 1);
  assert.match(await page.locator('#motion-hint').textContent(), /Windows/);
  await motionGuide(page);
  await page.emulateMedia({ reducedMotion: 'no-preference' });
  await page.locator('html[data-motion="on"]').waitFor();
  await page.locator('#theme').selectOption('DARK');
  await page.locator('#motion-enabled').uncheck();
  await page.locator('html[data-motion="off"][data-theme="dark"]').waitFor();
  await page.screenshot({ path: path.join(output, 'settings.png') });
  if (checkMedia) {
    await app.evaluate(({ BrowserWindow }) => BrowserWindow.getAllWindows()[0].setSize(850, 640));
    media.guide = await lesson(page, 'guide');
  }
  await page.waitForFunction(async () => (await window.hoho.load()).ui.motionEnabled === false);
  await app.close();
  page = await launch();
  assert.equal(await page.locator('#motion-enabled').isChecked(), false);
  await click('tab:home');
  assert.equal(await page.locator('[data-counter]').textContent(), '84'); // floor(11 / 13 × 100), same as Android.
  assert.equal(await page.evaluate(() => document.getAnimations().length), 0);
  await click('tab:exam');
  await click('exam-finish');
  await page.locator('#accept-dialog').click();
  await page.locator('.notice [data-counter]').waitFor();
  const correct = await page.locator('.notice [data-counter]').textContent();
  assert.equal(correct, (await page.locator('.history-row > strong').textContent()).split(' / ')[0]);
  await page.waitForFunction(async () => (await window.hoho.load()).examResults.length === 1);
  await constrainedDevice(page);
  await app.close(); app = null;
  const stored = JSON.parse(fs.readFileSync(path.join(directory, 'hoho.json'), 'utf8'));
  assert.ok(stored.questions[0].errorCount >= 2);
  assert.equal(stored.questions[0].isError, true);
  assert.deepEqual(errors, []);
  console.log(JSON.stringify({ packaged, media, passed: true, screenshots: output }, null, 2));
}
test().catch(error => { console.error(error, errors); process.exitCode = 1; }).finally(async () => { if (app) await app.close(); });
