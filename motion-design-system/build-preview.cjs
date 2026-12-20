// Build one double-clickable offline file with the production desktop motion controller.
const {buildSync} = require('../desktop/node_modules/esbuild');
const fs = require('node:fs');
const path = require('node:path');
const read = file => fs.readFileSync(path.join(__dirname, file), 'utf8');
const js = buildSync({entryPoints:[path.join(__dirname,'preview.js')], platform:'browser',
  format:'iife', bundle:true, minify:true, legalComments:'eof', write:false}).outputFiles[0].text;
const html = read('preview.template.html')
  .replace('/* MOTION */', () => read('../desktop/ui/motion.css'))
  .replace('/* BUNDLE */', () => js.replace(/<\/script/gi, '<\\/script'));
fs.writeFileSync(process.argv[2] || path.join(__dirname,'preview.html'), html);
