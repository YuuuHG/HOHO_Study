const path = require('node:path');
const assert = require('node:assert/strict');
const fs = require('node:fs');
// Only these files enter the application archive. Do not copy a development tree.
const stageFiles = [
  'main.cjs', 'preload.cjs', 'storage.cjs', 'core.mjs', 'study.mjs', 'questions.mjs', 'assets/hoho.ico',
  'ui/index.html', 'ui/app.js', 'ui/study.js', 'ui/lessons.js', 'ui/style.css', 'ui/study.css', 'ui/motion.css',
  'ui/build/motion.js', 'ui/media/hoho-guide.mp4', 'ui/media/sine.mp4',
];
async function verifyArchive(directory) {
  const {listPackage, extractFile} = await import('@electron/asar');
  const archive = path.join(directory,'resources','app.asar');
  const allowed = new Set(['package.json',...stageFiles]);
  for (const file of stageFiles) {
    for (let d = path.posix.dirname(file); d!=='.'; d = path.posix.dirname(d)) allowed.add(d);
    assert.ok(extractFile(archive,path.normalize(file)).equals(fs.readFileSync(path.join(__dirname,'..',file))), file + ' 与源码不符');
  }
  const paths = listPackage(archive).map(name => name.replaceAll('\\','/').replace(/^\//,''));
  assert.deepEqual(paths.sort(),Array.from(allowed).sort());
}
module.exports = {stageFiles, verifyArchive};
