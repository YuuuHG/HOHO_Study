const fs = require('node:fs');
const path = require('node:path');
const { buildSync } = require('esbuild');

const root = path.resolve(__dirname, '..');
const { metafile } = buildSync({
  absWorkingDir: root,
  entryPoints: ['ui/motion.js'],
  outfile: 'ui/build/motion.js',
  bundle: true, minify: true, format: 'esm', platform: 'browser', target: 'es2022',
  metafile: true, legalComments: 'eof', logLevel: 'info',
});

// Include the installed licenses of the packages actually shipped in the browser bundle.
const packages = new Set(['node_modules/motion']); // motion/mini re-exports framer-motion.
for (const output of Object.values(metafile.outputs)) {
  for (const [input, info] of Object.entries(output.inputs)) {
    const pkg = input.match(/^.*node_modules\/(?:@[^/]+\/)?[^/]+/);
    if (pkg && info.bytesInOutput) packages.add(pkg[0]);
  }
}
const notices = [...packages].sort().map(dir => {
  const folder = path.join(root, dir);
  const { name, version } = JSON.parse(fs.readFileSync(path.join(folder, 'package.json'), 'utf8'));
  const license = fs.readdirSync(folder).find(file => /^licen[sc]e(\.md|\.txt)?$/i.test(file));
  if (!license) throw Error(`Missing license file for ${name}`);
  return `${name} ${version}\n\n${fs.readFileSync(path.join(folder, license), 'utf8')}`;
});
fs.writeFileSync(path.join(root, 'ui/build/THIRD-PARTY-NOTICES.txt'), notices.join('\n\n'));
