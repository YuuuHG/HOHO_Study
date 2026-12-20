const { spawn } = require('node:child_process');
const path = require('node:path');
const root = path.resolve(__dirname, '..');
const executable = path.join(root, 'node_modules/electron/dist/electron.exe');
const environment = { ...process.env };
delete environment.ELECTRON_RUN_AS_NODE;
spawn(executable, [root], { stdio: 'inherit', env: environment, windowsHide: true }).on('exit', code => process.exit(code || 0));
