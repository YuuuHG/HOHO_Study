const path = require('node:path');
const fs = require('node:fs');
const os = require('node:os');
const { stageFiles, verifyArchive } = require('./release-files.cjs');
(async () => {
  const root = path.resolve(__dirname, '..');
  const { name, version, main } = require('../package.json');
  const stage = fs.mkdtempSync(path.join(os.tmpdir(), 'hoho-blank-'));
  for (const relative of stageFiles) {
    const target = path.join(stage, relative);
    fs.mkdirSync(path.dirname(target), {recursive:true});
    fs.copyFileSync(path.join(root,relative),target);
  }
  fs.writeFileSync(path.join(stage,'package.json'),JSON.stringify({name,version,main}));
  const { packager } = await import('@electron/packager');
  const results = await packager({
    dir: stage, out: path.join(root, 'dist', version), name: 'HOHO', executableName: 'HOHO',
    platform: 'win32', arch: 'x64', electronVersion: require('electron/package.json').version,
    ...(fs.existsSync(path.join(root, '../work-electron-cache/electron-v45.8.1-win32-x64.zip'))
      ? { electronZipDir: path.join(root, '../work-electron-cache') } : {}),
    icon: path.join(root, 'assets/hoho.ico'),
    appVersion: version, appCopyright: 'HOHO', overwrite: false, prune: false, asar: { unpack: '**/ui/media/*.mp4' },
    win32metadata: { CompanyName: 'HOHO', FileDescription: 'HOHO 离线学习', ProductName: 'HOHO Desktop' },
  });
  if (results.length !== 1) throw Error('请先移走旧版 dist 输出目录，再重新构建。');
  for (const directory of results) {
    await verifyArchive(directory);
    fs.copyFileSync(path.join(root, 'ui/build/THIRD-PARTY-NOTICES.txt'), path.join(directory, 'HOHO-THIRD-PARTY-NOTICES.txt'));
  }
  console.log(JSON.stringify(results));
})().catch(error => { console.error(error); process.exitCode = 1; });
