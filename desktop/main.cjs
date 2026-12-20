const { app, BrowserWindow, ipcMain, dialog, shell, session } = require('electron');
const path = require('node:path');
const fs = require('node:fs');
const { Storage } = require('./storage.cjs');

const program = app.isPackaged ? path.dirname(app.getPath('exe')) : __dirname;
const installed = app.isPackaged && fs.existsSync(path.join(program, 'installed.flag'));
const base = process.env.HOHO_DATA_DIR || (installed
  ? path.join(process.env.LOCALAPPDATA || app.getPath('appData'), 'HOHO', 'data')
  : path.join(program, 'data'));
app.setPath('userData', path.join(base, 'runtime'));
app.setPath('sessionData', path.join(base, 'runtime'));
let store;
if (!app.requestSingleInstanceLock()) app.quit();
else app.whenReady().then(async () => {
  try {
    const { emptyState, validateState, fromBackup, toBackup } = await import('./core.mjs');
    store = new Storage(base);
    let state = store.read();
    if (!fs.existsSync(store.file)) {
      state = emptyState();
      store.write(state);
    }
    validateState(state);
    session.defaultSession.webRequest.onBeforeRequest((details, callback) => callback({ cancel: !details.url.startsWith('file:') && !details.url.startsWith('devtools:') }));
    ipcMain.handle('app:info', () => ({ installed, version: app.getVersion() }));
    ipcMain.handle('state:load', () => store.read());
    ipcMain.handle('state:save', (_, value) => { validateState(value); store.write(value); return true; });
    ipcMain.handle('backup:export', async (_, errorsOnly) => {
      const current = store.read();
      const backup = toBackup(current);
      if (errorsOnly) backup.questions = backup.questions.filter(q => q.isError);
      if (!backup.questions.length) throw Error('还没有错题可供导出');
      const result = await dialog.showSaveDialog({ defaultPath: errorsOnly ? 'HOHO-错题.json' : 'HOHO-完整备份.json', filters: [{ name: 'JSON 备份', extensions: ['json'] }] });
      if (result.canceled) return false;
      fs.writeFileSync(result.filePath, JSON.stringify(backup, null, 2), 'utf8');
      return true;
    });
    ipcMain.handle('backup:import', async () => {
      const selected = await dialog.showOpenDialog({ properties: ['openFile'], filters: [{ name: 'HOHO 备份', extensions: ['json'] }] });
      if (selected.canceled) return null;
      const candidate = fromBackup(JSON.parse(fs.readFileSync(selected.filePaths[0], 'utf8')));
      const answer = await dialog.showMessageBox({ type: 'warning', buttons: ['取消', '备份后替换'], defaultId: 0, cancelId: 0,
        message: `导入 ${candidate.questions.length} 道题（${candidate.questions.filter(q => q.isError).length} 道错题）？`,
        detail: '这是完整替换，不是双向合并。当前全部记录会先保存为 data/import-before-时间戳.json。手机数据不会修改。' });
      if (answer.response !== 1) return null;
      fs.writeFileSync(path.join(base, `import-before-${Date.now()}.json`), JSON.stringify(store.read(), null, 2));
      store.write(candidate);
      return candidate;
    });
    ipcMain.handle('data:open', () => shell.openPath(base));
    const win = new BrowserWindow({ width: 1280, height: 900, minWidth: 850, minHeight: 640,
      icon: path.join(__dirname, 'assets/hoho.ico'),
      title: 'HOHO · 离线学习', backgroundColor: '#f8fafc', autoHideMenuBar: true,
      webPreferences: { preload: path.join(__dirname, 'preload.cjs'), contextIsolation: true, nodeIntegration: false, sandbox: true } });
    win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
    win.webContents.on('will-navigate', event => event.preventDefault());
    win.webContents.session.setPermissionRequestHandler((_, __, callback) => callback(false));
    app.on('second-instance', () => { if (win.isMinimized()) win.restore(); win.focus(); });
    await win.loadFile(path.join(__dirname, 'ui/index.html'));
  } catch (error) {
    dialog.showErrorBox('HOHO 无法读取数据', `${error.message}\n\n未覆盖现有数据。请确认程序位于可写目录；如果数据损坏，请保留 data 文件夹并从备份恢复。`);
    app.quit();
  }
});
app.on('window-all-closed', () => app.quit());
