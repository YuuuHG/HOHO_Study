import {execFileSync} from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import {verifyArchive} from './release-files.cjs';
import pkg from '../package.json' with {type:'json'};

const output = path.resolve(import.meta.dirname,'..','dist',pkg.version);
const source = path.join(output,'HOHO-win32-x64');
const base = path.join(output,'HOHO-Windows-'+pkg.version+'-x64');
const zip = base+'-Portable.zip', setup = base+'-Setup.exe';
const files = fs.readdirSync(source,{recursive:true,withFileTypes:true});
const allowed = new Set([
  'chrome_100_percent.pak','chrome_200_percent.pak','d3dcompiler_47.dll','dxcompiler.dll',
  'electron_wer.dll','ffmpeg.dll','HOHO.exe','icudtl.dat','LICENSE','LICENSES.chromium.html',
  'resources.pak','snapshot_blob.bin','v8_context_snapshot.bin','version','vk_swiftshader_icd.json',
  'vk_swiftshader.dll','vulkan-1.dll','HOHO-THIRD-PARTY-NOTICES.txt','resources/app.asar',
  'resources/app.asar.unpacked/ui/media/hoho-guide.mp4','resources/app.asar.unpacked/ui/media/sine.mp4',
]);
const folders = new Set(['locales','resources','resources/app.asar.unpacked',
  'resources/app.asar.unpacked/ui','resources/app.asar.unpacked/ui/media']);
const payload = [];
for (const entry of files) {
  const rel = path.relative(source,path.join(entry.parentPath,entry.name)).replaceAll('\\','/');
  if (entry.isDirectory() && folders.has(rel)) continue;
  if (!entry.isFile() || !(allowed.delete(rel) || /^locales\/[a-z]{2,3}(-[A-Z]{2}|-419)?\.pak$/.test(rel)))
    throw Error('禁止随发行包分发的文件或目录：'+rel);
  payload.push(rel.replaceAll('/','\\'));
}
if (allowed.size) throw Error('缺少文件：'+[...allowed]);
await verifyArchive(source);
const setupOnly = process.argv.includes('--setup-only');
if (fs.existsSync(setup) || (!setupOnly && fs.existsSync(zip))) throw Error('请先移走已存在的发行包');
const temp = fs.mkdtempSync(path.join(os.tmpdir(),'hoho-nsis-'));
const lines = payload.map(f => 'Delete "$INSTDIR\\' + f + '"');
for (const dir of [...folders].reverse()) lines.push('RMDir "$INSTDIR\\' + dir.replaceAll('/','\\') + '"');
const manifest = path.join(temp,'remove-program-files.nsh');
fs.writeFileSync(manifest,lines.join('\r\n'));
if (!setupOnly) execFileSync('powershell.exe',['-NoProfile','-NonInteractive','-Command',
  "$ErrorActionPreference = 'Stop'\nAdd-Type -AssemblyName System.IO.Compression.FileSystem\n[IO.Compression.ZipFile]::CreateFromDirectory($env:HOHO_SOURCE,$env:HOHO_ZIP)"],
  {windowsHide:true,stdio:'inherit',env:{...process.env,HOHO_SOURCE:source,HOHO_ZIP:zip}});
if (!setupOnly) console.log(zip,fs.statSync(zip).size);
const nsisEnv = {...process.env};
if (nsisEnv.MAKENSIS && fs.existsSync(path.join(path.dirname(nsisEnv.MAKENSIS),'Stubs')))
  nsisEnv.NSISDIR = path.dirname(nsisEnv.MAKENSIS);
execFileSync(process.env.MAKENSIS || 'makensis.exe', ['/V2','/INPUTCHARSET','UTF8',
  '/DVER='+pkg.version,'/DOUTPUT='+setup,'/DSOURCE='+source,'/DMANIFEST='+manifest,
  path.join(import.meta.dirname,'installer.nsi')], {windowsHide:true,stdio:'inherit',env:nsisEnv});
console.log(setup,fs.statSync(setup).size);
