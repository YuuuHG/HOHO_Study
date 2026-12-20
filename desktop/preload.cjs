const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('hoho', {
  info: () => ipcRenderer.invoke('app:info'),
  load: () => ipcRenderer.invoke('state:load'),
  save: value => ipcRenderer.invoke('state:save', value),
  exportBackup: errorsOnly => ipcRenderer.invoke('backup:export', Boolean(errorsOnly)),
  importBackup: () => ipcRenderer.invoke('backup:import'),
  openData: () => ipcRenderer.invoke('data:open'),
});
