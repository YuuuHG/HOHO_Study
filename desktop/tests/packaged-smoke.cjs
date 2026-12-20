const { _electron: electron } = require('playwright');
const fs = require('node:fs');
const path = require('node:path');
const os = require('node:os');
const assert = require('node:assert/strict');
const {createHash} = require('node:crypto');
const {execFileSync} = require('node:child_process');
const {version} = require('../package.json');
const {verifyArchive} = require('../scripts/release-files.cjs');
const temp = fs.mkdtempSync(path.join(os.tmpdir(),'hoho-distribution-'));
const prefix = path.resolve(__dirname,'..','dist',version,'HOHO-Windows-'+version+'-x64');
const setup = prefix + '-Setup.exe';
const portable = path.join(temp,'便携 程序');
const installed = path.join(temp,'安装 程序');
const profile = path.join(temp,'本地 用户');
const errors = [];

async function verifyPayload(location,isInstalled) {
  const source = path.join(path.dirname(prefix),'HOHO-win32-x64');
  const files = root => fs.readdirSync(root,{recursive:true,withFileTypes:true})
    .filter(entry=>entry.isFile()).map(entry=>path.relative(root,path.join(entry.parentPath,entry.name)));
  const originals = files(source);
  const expected = isInstalled ? [...originals,'installed.flag','Uninstall.exe'] : originals;
  assert.deepEqual(files(location).sort(),expected.sort());
  const hash = async file => {
    const value = createHash('sha256');
    for await (const chunk of fs.createReadStream(file)) value.update(chunk);
    return value.digest('hex');
  };
  for (const file of originals) {
    const [before,after] = await Promise.all([source,location].map(dir=>hash(path.join(dir,file))));
    assert.equal(after,before,file);
  }
  await verifyArchive(location);
  console.log('PASS Exact payload: '+originals.length+' verified application files');
}

function install() {
  // NSIS must receive /D as the final, unquoted argument, even for a directory with spaces.
  execFileSync(setup,['/S','/NOREGISTER','/D='+installed],
    {windowsHide:true,windowsVerbatimArguments:true,timeout:120000});
  assert.equal(fs.readFileSync(path.join(installed,'installed.flag'),'utf8').replaceAll('\0',''),version);
}

async function run(location, isInstalled, fresh) {
  const env = {...process.env,LOCALAPPDATA:profile};
  delete env.HOHO_DATA_DIR;
  delete env.ELECTRON_RUN_AS_NODE;
  const application = await electron.launch({ executablePath:path.join(location,'HOHO.exe'),env,timeout:40000 });
  try {
    const page = await application.firstWindow();
    page.setDefaultTimeout(10000);
    page.on('pageerror',err=>errors.push(err.message));
    page.on('request',req=>{if(/^https?:/.test(req.url())) errors.push(req.url());});
    await page.locator('#main-content').waitFor();
    await page.emulateMedia({reducedMotion:'reduce'});
    assert.deepEqual(await page.evaluate(()=>window.hoho.info()),{installed:isInstalled,version});
    const original = await page.evaluate(()=>window.hoho.load());
    const click = action => page.locator('[data-action="'+action+'"]').first().click();
    if (fresh) {
      assert.deepEqual([original.questions,original.examResults,original.studyDays,original.settings.customBanks],[[],[],[],[]]);
      assert.equal(await page.locator('#bank').inputValue(),'我的题库');
      for (const tab of ['practice','review','exam','settings','home']) {
        await click('tab:'+tab);
        await page.locator('.nav .active[data-action="tab:'+tab+'"]').waitFor();
      }
      await click('create-bank');
      await page.locator('#bank-name').fill('独立验证');
      await page.locator('#bank-form button[type=submit]').click();
      assert.equal(await page.locator('#bank option').count(),1);
      const chooser = page.waitForEvent('filechooser');
      await click('append');
      await (await chooser).setFiles({name:'test.md',mimeType:'text/markdown',
        buffer:Buffer.from('1. [单选] 测试条目\nA. 甲\nB. 乙\n答案：A\n解析：测试')});
      await page.locator('[data-action="tab:practice"].primary').waitFor();
      await click('tab:practice');
      await click('pick:1');
      await page.locator('.result').waitFor();
      await page.waitForFunction(async()=> (await window.hoho.load()).questions[0]?.isError);
    } else {
      assert.equal(original.questions.length,1);
      assert.equal(original.questions[0].isError,true);
      assert.equal(original.ui.bank,'独立验证');
      await page.locator('.result').waitFor();
      const backupPath = path.join(temp,isInstalled ? 'installed.json' : 'portable.json');
      await application.evaluate(({dialog},file)=>{
        dialog.showSaveDialog = async()=>({canceled:false,filePath:file});
        dialog.showOpenDialog = async()=>({canceled:false,filePaths:[file]});
        dialog.showMessageBox = async()=>({response:1});
      },backupPath);
      await click('tab:settings');
      await click('export-all');
      await page.waitForFunction(()=>document.querySelector('#toast').textContent.includes('导出完成'));
      const backup = JSON.parse(fs.readFileSync(backupPath,'utf8'));
      assert.equal(backup.schemaVersion,4);
      assert.deepEqual(backup.questions,original.questions);
      assert.deepEqual(backup.studyDays,original.studyDays);
      await click('import');
      await page.waitForFunction(()=>document.querySelector('#toast').textContent.includes('备份已导入'));
      assert.deepEqual((await page.evaluate(()=>window.hoho.load())).questions,original.questions);
      const data = isInstalled ? path.join(profile,'HOHO','data') : path.join(location,'data');
      assert.ok(fs.readdirSync(data).some(f=>f.startsWith('import-before-')));
    }
    assert.deepEqual(errors,[]);
  } finally {await application.close();}
}

(async()=>{
  if (!process.argv.includes('--installed-only')) {
    execFileSync('powershell.exe',['-NoProfile','-NonInteractive','-Command',
      "$ErrorActionPreference = 'Stop'\nAdd-Type -AssemblyName System.IO.Compression.FileSystem\n[IO.Compression.ZipFile]::ExtractToDirectory($env:HOHO_ZIP,$env:HOHO_OUT)"],
      {windowsHide:true,stdio:'inherit',env:{...process.env,HOHO_ZIP:prefix+'-Portable.zip',HOHO_OUT:portable}});
    await verifyPayload(portable,false);
    assert.equal(fs.existsSync(path.join(portable,'data')),false);
    await run(portable,false,true);
    assert.ok(fs.existsSync(path.join(portable,'data','hoho.json')));
    const moved = path.join(temp,'迁移 后');
    for (let index=0;;index++) {
      try {fs.renameSync(portable,moved);break;}
      catch (err) {if(index>=10) throw err; await new Promise(resolve=>setTimeout(resolve,500));}
    }
    await run(moved,false,false);
    console.log('PASS Portable: fresh extraction, zero questions, all tabs, create, import, answer, move, relaunch, export, restore and snapshot');
    if (process.argv.includes('--portable-only')) return;
  }
  install();
  await verifyPayload(installed,true);
  await run(installed,true,true);
  const db = path.join(profile,'HOHO','data','hoho.json');
  assert.ok(fs.existsSync(db));
  assert.equal(fs.existsSync(path.join(installed,'data')),false);
  const sentinel = path.join(installed,'用户自建文件.txt');
  fs.writeFileSync(sentinel,'keep');
  install();
  await run(installed,true,false);
  const previous = fs.readFileSync(db);
  execFileSync(path.join(installed,'Uninstall.exe'),['/S','_?='+installed],
    {windowsHide:true,windowsVerbatimArguments:true,timeout:60000});
  assert.ok(previous.equals(fs.readFileSync(db)));
  assert.equal(fs.readFileSync(sentinel,'utf8'),'keep');
  assert.equal(fs.existsSync(path.join(installed,'HOHO.exe')),false);
  assert.equal(fs.existsSync(path.join(installed,'resources','app.asar')),false);
  console.log('PASS Setup: isolated install, zero questions, all tabs, create, import, answer, upgrade, uninstall, preserve profile and unrelated files');
})().catch(e=>{console.error(e);process.exitCode=1;});
