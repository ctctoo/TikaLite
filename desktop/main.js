const { app, BrowserWindow, dialog } = require('electron');
const { spawn } = require('child_process');
const path = require('path');
const fs = require('fs');
const http = require('http');

const RES = process.resourcesPath;
const JAR = path.join(RES, 'tikalite-backend-0.1.0.jar');

function javaExe() {
  const bundled = path.join(RES, 'jre', 'bin', 'java.exe');
  if (fs.existsSync(bundled)) return bundled;
  return 'java';
}

function waitForServer(url, timeoutMs) {
  const deadline = Date.now() + timeoutMs;
  return new Promise((resolve, reject) => {
    const tick = () => {
      const req = http.get(url, (res) => {
        res.resume();
        resolve();
      });
      req.on('error', () => {
        if (Date.now() > deadline) reject(new Error('后端启动超时'));
        else setTimeout(tick, 500);
      });
      req.setTimeout(2000, () => req.destroy());
    };
    tick();
  });
}

let serverProc = null;

async function startBackend() {
  if (!fs.existsSync(JAR)) {
    dialog.showErrorBox('缺少后端', '未找到后端 jar：\n' + JAR);
    app.quit();
    return;
  }
  serverProc = spawn(javaExe(), ['-jar', JAR], { stdio: 'ignore', windowsHide: true });
  serverProc.on('error', (err) => {
    dialog.showErrorBox('无法启动 Java', String(err));
    app.quit();
  });
  await waitForServer('http://localhost:8080/', 90000);
}

function createWindow() {
  const win = new BrowserWindow({
    width: 1280,
    height: 860,
    minWidth: 900,
    minHeight: 600,
    show: false,
    backgroundColor: '#f1f5f9',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });
  win.loadURL('http://localhost:8080/');
  win.once('ready-to-show', () => win.show());
  win.on('closed', () => { /* 进程退出时统一回收 */ });
}

app.whenReady().then(async () => {
  try {
    await startBackend();
  } catch (e) {
    dialog.showErrorBox('启动失败', String(e && e.message ? e.message : e));
    app.quit();
    return;
  }
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

function shutdown() {
  if (serverProc) {
    try { serverProc.kill(); } catch (_) { /* ignore */ }
    serverProc = null;
  }
}

app.on('window-all-closed', () => {
  shutdown();
  if (process.platform !== 'darwin') app.quit();
});

app.on('before-quit', shutdown);
