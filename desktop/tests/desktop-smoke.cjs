const { _electron: electron } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const os = require('node:os');

(async () => {
  const { fromBackup } = await import('../core.mjs');
  const root = path.resolve(__dirname, '..');
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'hoho-ui-test-'));
  const output = path.join(root, 'test-results', 'desktop-ui');
  fs.mkdirSync(output, { recursive: true });
  const source = { schemaVersion: 4, questions: Array.from({length:40}, (_, i) => ({
      text: '测试项 ' + i, options: ['甲','乙'], correctAnswer:'甲', explanation: '测试说明',
      isError: i < 32, isMastered: i < 3, errorCount: i < 32 ? 1 : 0,
    })) };
  const seeded = fromBackup(source);
  fs.writeFileSync(path.join(directory, 'hoho.json'), JSON.stringify(seeded));
  const errors = [];
  let application;
  const environment = { ...process.env, HOHO_DATA_DIR: directory };
  delete environment.ELECTRON_RUN_AS_NODE;
  async function launch() {
    application = await electron.launch({ executablePath: path.join(root, 'node_modules/electron/dist/electron.exe'), args: [root], env: environment, timeout: 40000 });
    const page = await application.firstWindow();
    page.on('pageerror', error => errors.push(error.message));
    await page.locator('#main-content').waitFor({ timeout: 10000 });
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await page.locator('html[data-motion="off"]').waitFor({ timeout: 5000 });
    return page;
  }
  try {
    let page = await launch();
    assert.ok((await page.locator('.stat').last().innerText()).includes(String(source.questions.filter(q => q.isError).length)));
    await page.screenshot({ path: path.join(output, '01-home.png') });
    await page.getByRole('button', { name: '复习', exact: true }).click();
    const errorRows = source.questions.filter(q => q.isError && !q.isMastered).length;
    assert.equal(await page.locator('.question-row').count(), errorRows);
    await page.screenshot({ path: path.join(output, '02-review.png') });
    await page.locator('.question-row').nth(Math.min(8, errorRows - 1)).click();
    await page.getByRole('button', { name: '查看答案', exact: true }).click();
    await page.getByRole('heading', { name: '参考答案', exact: true }).waitFor();
    await page.screenshot({ path: path.join(output, '03-review-detail.png') });
    await page.getByRole('button', { name: '下一题', exact: true }).click();
    await page.getByRole('button', { name: '上一题', exact: true }).click();
    await page.getByRole('button', { name: '返回列表', exact: false }).click();
    await page.getByRole('button', { name: '练习', exact: true }).click();
    await page.getByRole('button', { name: '随机', exact: true }).click();
    await page.locator('#accept-dialog').click();
    const firstStem = await page.locator('.stem').innerText();
    await page.locator('.option').first().click();
    if (await page.getByRole('button', { name: '确认答案', exact: true }).count()) await page.getByRole('button', { name: '确认答案', exact: true }).click();
    await page.locator('.result').waitFor();
    await page.getByRole('button', { name: '下一题', exact: true }).click();
    await page.getByRole('button', { name: '上一题', exact: true }).click();
    assert.equal(await page.locator('.stem').innerText(), firstStem);
    await page.locator('.result').waitFor();
    await page.getByRole('button', { name: '重新开始', exact: true }).click();
    await page.locator('#accept-dialog').click();
    const resetStem = await page.locator('.stem').innerText();
    assert.equal(await page.locator('.result').count(), 0);
    await page.waitForTimeout(300);
    await application.close();
    page = await launch();
    assert.equal(await page.locator('.stem').innerText(), resetStem);
    assert.equal(await page.locator('.result').count(), 0);
    await page.getByRole('button', { name: '模拟考试', exact: true }).click();
    await page.getByRole('button', { name: '开始考试', exact: true }).click();
    await page.locator('#timer').waitFor();
    await page.locator('.option').first().click();
    assert.equal(await page.locator('.answer-panel').count(), 0);
    await page.getByRole('button', { name: '交卷', exact: true }).click();
    await page.locator('#accept-dialog').click();
    await page.getByRole('button', { name: '逐题复盘', exact: true }).first().click();
    await page.getByRole('heading', { name: '考试复盘', exact: true }).waitFor();
    await page.screenshot({ path: path.join(output, '04-exam-result.png') });
    await page.getByRole('button', { name: '设置与数据', exact: true }).click();
    await page.locator('#theme').selectOption('DARK');
    assert.equal(await page.locator('html').getAttribute('data-theme'), 'dark');
    await page.getByRole('button', { name: '复习', exact: true }).click();
    await page.screenshot({ path: path.join(output, '05-dark.png') });
    assert.equal(await page.evaluate(() => typeof require), 'undefined');
    assert.deepEqual(errors, []);
    await page.waitForTimeout(300);
    await application.close(); application = null;
    const stored = JSON.parse(fs.readFileSync(path.join(directory, 'hoho.json'), 'utf8'));
    assert.equal(stored.questions.length, source.questions.length);
    assert.ok(stored.questions.filter(q => q.isError).length >= source.questions.filter(q => q.isError).length);
    const report = { passed: true, migrationCounts: { questions: source.questions.length, errors: source.questions.filter(q => q.isError).length, unmastered: errorRows }, checks: ['home', 'review-list', 'answer-and-explanation', 'question-navigation', 'random-order', 'answer-retention', 'reset-and-relaunch', 'exam-and-replay', 'light-and-dark', 'renderer-isolation'], pageErrors: errors, dataDirectory: directory };
    fs.writeFileSync(path.join(output, 'results.json'), JSON.stringify(report, null, 2));
    console.log(JSON.stringify(report, null, 2));
  } finally { if (application) await application.close(); }
})().catch(error => { console.error(error); process.exitCode = 1; });
