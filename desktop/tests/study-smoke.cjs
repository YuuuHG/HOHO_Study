// Exercise the desktop study workflow with no phone backup and no access to a user's data folder.
const { _electron: electron } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const os = require('node:os');

async function run() {
  const { fromBackup, localDate } = await import('../core.mjs');
  const root = path.resolve(__dirname, '..');
  const output = path.join(root, 'test-results', 'study');
  fs.mkdirSync(output,{recursive:true});
  const directory = fs.mkdtempSync(path.join(os.tmpdir(),'hoho-study-'));
  const explanation = '完整解析\n' + '示例段落，文字很长也不折叠，包含换行、空格与特殊符号 < > &。\n'.repeat(24) + '最后一行';
  const long = '名篇欣赏 · 诗词与阅读专项训练题库'.repeat(3);
  const state = fromBackup({
    questions: [
      {bank:'数学', text:'一加一', options:['二','三'], correctAnswer:'二', isError:true, errorCount:2, explanation},
      {bank:'数学', text:'一加二', options:['三','四'], correctAnswer:'三', isError:true, errorCount:5, explanation},
      {bank:'数学', text:'1+1=2', type:'true_false', options:['正确','错误'], correctAnswer:'正确', explanation},
      {bank:'数学', text:'哪些是偶数？', type:'multiple', options:['2','3','4'], correctAnswer:'AC', explanation},
      {bank:long, text:'春眠不觉晓，________。', options:['处处闻啼鸟','花落知多少'], correctAnswer:'处处闻啼鸟', explanation}
    ],
    settings:{customBanks:['英语'], fontScale:1.3, themeMode:'DARK'},
    studyDays:[
      {bank:'数学', dateKey:localDate(), answeredCount:100, correctCount:29, examCount:3},
      {bank:long, dateKey:localDate(), answeredCount:6, correctCount:5, examCount:0}
    ]
  });
  const file = path.join(directory,'hoho.json');
  fs.writeFileSync(file,JSON.stringify(state));
  const env = {...process.env,HOHO_DATA_DIR:directory};
  delete env.ELECTRON_RUN_AS_NODE;
  const app = await electron.launch({executablePath:path.join(root,'node_modules/electron/dist/electron.exe'),args:[root],env});
  const errors = [];
  try {
    const page = await app.firstWindow();
    page.setDefaultTimeout(7000);
    page.on('pageerror',error=>errors.push(error.message));
    page.on('console',m=>{ if (m.type() === 'error') errors.push(m.text()); });
    await app.evaluate(({BrowserWindow})=>BrowserWindow.getAllWindows()[0].setSize(850,640));
    await page.emulateMedia({reducedMotion:'reduce'});
    await page.locator('html[data-motion=off]').waitFor();
    const click = action=>page.locator('[data-action="'+action+'"]').first().click();
    const shot = async name=>{
      await page.screenshot({path:path.join(output,name+'.png'),scale:'css'});
      const overflow = await page.evaluate(()=>Array.from(document.querySelectorAll('.app-shell,.sidebar,.nav,.content,.topbar,.reader,.question-footer,.calendar-layout,.hero,.exam-plan,.review-toolbar'))
        .filter(el=>el.scrollWidth>el.clientWidth+1).map(el=>[el.className,el.clientWidth,el.scrollWidth]));
      assert.deepEqual(overflow,[],name+': unintended horizontal scrolling');
    };
    const verifyExplanation = async (selector,btn)=>{
      const inline = page.locator(selector).first();
      assert.ok((await inline.textContent()).endsWith(explanation));
      assert.ok(await inline.evaluate(p=>p.scrollHeight<=p.clientHeight+1 && p.scrollWidth<=p.clientWidth+1));
      await page.locator(btn).first().click();
      const copy = page.locator('#explanation-dialog[open] p');
      assert.equal(await copy.textContent(),explanation);
      await page.keyboard.press('Escape');
    };
    await page.locator('.bank-name.long-name').first().waitFor();
    assert.equal(await page.locator('[data-counter]').first().textContent(),'29');
    assert.equal(await page.locator('.bank-entry').count(),3);
    await shot('01-calendar');
    await page.locator('#calendar-bank').selectOption('');
    assert.match(await page.locator('.month-totals').textContent(),/106 题/);
    await click('month:-1');
    assert.notEqual(await page.locator('.month-grid').getAttribute('data-month'),localDate().slice(0,7));
    await click('today');
    await page.locator('#calendar-bank').selectOption(long);
    assert.equal(await page.locator('#bank').inputValue(),long);
    await shot('02-bank');
    await click('tab:practice');
    assert.match(await page.locator('.stem').textContent(),/春眠/);
    await page.locator('#bank').selectOption('数学');
    await click('pick:0');
    await verifyExplanation('.explanation + p','.explanation-link');
    await shot('03-explanation');
    await click('tab:review');
    await click('review-frequency');
    await shot('04-review');
    await click('review-start');
    assert.equal(await page.locator('.stem').textContent(),'一加二');
    await click('pick:0');
    await verifyExplanation('.explanation + p','.explanation-link');
    await click('review-back');
    await click('review-mode:mastered');
    assert.equal(await page.locator('.row-state').count(),2);
    await click('tab:exam');
    await click('less:single');
    assert.equal(await page.locator('#exam-count-single').inputValue(),'1');
    await click('more:single');
    await page.locator('#exam-count-single').fill('3');
    assert.equal(await page.locator('[data-action=exam-start]').isDisabled(),true);
    await page.locator('#exam-count-single').fill('1');
    await page.locator('#exam-points-single').fill('2.25');
    await page.locator('#exam-enable-true_false').uncheck();
    await page.locator('#exam-enable-multiple').uncheck();
    assert.match(await page.locator('#exam-total').textContent(),/共 1 题 · 总分 2.25 分/);
    await shot('05-exam');
    await click('exam-start');
    assert.ok(await page.locator('#bank').isDisabled());
    await click('pick:0');
    assert.equal(await page.locator('.answer-panel').count(),0);
    await click('exam-finish'); await page.locator('#accept-dialog').click();
    assert.match(await page.locator('.notice').textContent(),/2.25 \/ 2.25 分/);
    await page.locator('.history-row button').first().click();
    await verifyExplanation('.settings-section .prewrap + p','.explanation-link');
    await click('summary:missed');
    assert.equal(await page.locator('.settings-section').count(),0);
    await click('tab:settings');
    await shot('06-settings');
    await page.locator('#daily-reminder').check();
    await page.locator('#reminder-time').fill('07:42');
    await page.locator('#reminder-message').fill('一起加油');
    await page.keyboard.press('Tab');
    await click('create-bank');
    await page.locator('#bank-name').fill('地理');
    await page.locator('#bank-form [type=submit]').click();
    assert.equal(await page.locator('#bank').inputValue(),'地理');
    const chooser = page.waitForEvent('filechooser');
    await click('append');
    await (await chooser).setFiles({name:'sample.md',mimeType:'text/markdown',buffer:Buffer.from('题目：[判断题] 地球是行星\n答案：正确\n解析：地球绕太阳公转。')});
    await page.locator('.current-bank p').filter({hasText:'1 道题'}).waitFor();
    await click('rename-bank');
    await page.locator('#bank-name').fill('地理知识');
    await page.locator('#bank-form [type=submit]').click();
    await click('tab:practice'); await click('pick:0');
    await click('tab:home');
    assert.equal(await page.locator('.bank-entry').count(),4);
    await page.waitForFunction(async()=> (await window.hoho.load()).ui.tab==='home');
    const saved = JSON.parse(fs.readFileSync(file,'utf8'));
    assert.equal(saved.settings.dailyReminder,true);
    assert.equal(saved.settings.reminderHour,7); assert.equal(saved.settings.reminderMinute,42);
    assert.equal(saved.settings.customReminderMessage,'一起加油');
    assert.equal(saved.questions.at(-1).bank,'地理知识');
    assert.equal(saved.studyDays.at(-1).answeredCount,1);
    assert.deepEqual(errors,[]);
    console.log(JSON.stringify({passed:true, window:[850,640], font:'130%', theme:'dark', output}));
  } finally { await app.close(); }
}
run().catch(error=>{console.error(error); process.exitCode=1;});
