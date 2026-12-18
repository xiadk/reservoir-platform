/* ============================================================
   auth.js — 本机演示登录门
   注意：账号仅保存在本机浏览器，不具备真实鉴权安全性。
   ============================================================ */
(function (global) {
  'use strict';

  const ACCOUNTS_KEY = 'sz_reservoir_accounts_v1';
  const SESSION_KEY = 'sz_reservoir_session_v1';
  const MIN_LEN = 6;

  function readAccounts() {
    try { return JSON.parse(localStorage.getItem(ACCOUNTS_KEY)) || []; }
    catch (e) { return []; }
  }
  function writeAccounts(list) {
    localStorage.setItem(ACCOUNTS_KEY, JSON.stringify(list));
  }
  function readSession() {
    try { return JSON.parse(sessionStorage.getItem(SESSION_KEY)) || null; }
    catch (e) { return null; }
  }
  function writeSession(username) {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify({ username, ts: Date.now() }));
  }
  function clearSession() {
    sessionStorage.removeItem(SESSION_KEY);
  }

  function toHex(buf) {
    return Array.from(new Uint8Array(buf)).map(b => b.toString(16).padStart(2, '0')).join('');
  }
  function randomSalt() {
    const arr = new Uint8Array(16);
    if (global.crypto && global.crypto.getRandomValues) global.crypto.getRandomValues(arr);
    else for (let i = 0; i < arr.length; i++) arr[i] = Math.floor(Math.random() * 256);
    return toHex(arr);
  }
  /* 纯 JS 回退哈希，保证 file:// 等非安全上下文也能工作（仅演示用途） */
  function fallbackHash(str) {
    let h1 = 0x811c9dc5, h2 = 0x01000193;
    for (let i = 0; i < str.length; i++) {
      h1 = Math.imul(h1 ^ str.charCodeAt(i), 0x01000193) >>> 0;
      h2 = Math.imul(h2 + h1, 0x85ebca6b) >>> 0;
    }
    return h1.toString(16).padStart(8, '0') + h2.toString(16).padStart(8, '0');
  }
  async function hashPassword(password, salt) {
    const material = salt + ':' + password;
    if (global.crypto && global.crypto.subtle && global.crypto.subtle.digest) {
      try {
        const buf = await global.crypto.subtle.digest('SHA-256', new TextEncoder().encode(material));
        return toHex(buf);
      } catch (e) { /* 落到回退 */ }
    }
    return fallbackHash(material);
  }

  let onLoginCb = null;
  let mode = 'login'; // 'login' | 'register'

  function $(s) { return document.querySelector(s); }

  function setMode(next) {
    mode = next;
    const isReg = mode === 'register';
    $('#login-title').textContent = isReg ? '创建本机账号' : '登录以继续';
    $('#login-sub').textContent = isReg
      ? '账号仅保存在当前浏览器，用于本机演示。'
      : '请输入本机账号的用户名与密码。';
    $('#login-submit').textContent = isReg ? '创建账号' : '登录';
    $('#login-confirm-field').hidden = !isReg;
    $('#login-toggle').textContent = isReg ? '已有账号？返回登录' : '还没有账号？创建一个本机账号';
    $('#login-password').autocomplete = isReg ? 'new-password' : 'current-password';
    $('#login-error').hidden = true;
  }

  function showError(msg) {
    const el = $('#login-error');
    el.textContent = msg;
    el.hidden = false;
  }

  async function submit(e) {
    e.preventDefault();
    const username = $('#login-username').value.trim();
    const password = $('#login-password').value;
    const confirm = $('#login-confirm').value;
    const errEl = $('#login-error');
    errEl.hidden = true;
    if (!username) { showError('请输入用户名。'); return; }
    if (password.length < MIN_LEN) { showError(`密码至少需要 ${MIN_LEN} 位。`); return; }

    const accounts = readAccounts();
    if (mode === 'register') {
      if (password !== confirm) { showError('两次输入的密码不一致。'); return; }
      if (accounts.some(a => a.username.toLowerCase() === username.toLowerCase())) {
        showError('该用户名已存在，请直接登录。'); return;
      }
      const salt = randomSalt();
      const hash = await hashPassword(password, salt);
      accounts.push({ username, salt, hash, createdAt: new Date().toISOString() });
      writeAccounts(accounts);
      writeSession(username);
      if (onLoginCb) onLoginCb(username);
    } else {
      const acc = accounts.find(a => a.username.toLowerCase() === username.toLowerCase());
      if (!acc) { showError('账号不存在，请先创建本机账号。'); return; }
      const hash = await hashPassword(password, acc.salt);
      if (hash !== acc.hash) { showError('密码不正确，请重试。'); return; }
      writeSession(username);
      if (onLoginCb) onLoginCb(acc.username);
    }
  }

  function init(options) {
    onLoginCb = options && options.onLogin;
    setMode(readAccounts().length ? 'login' : 'register');
    $('#login-form').addEventListener('submit', submit);
    $('#login-toggle').addEventListener('click', () => setMode(mode === 'login' ? 'register' : 'login'));
    $('#login-username').addEventListener('input', () => { $('#login-error').hidden = true; });
  }

  global.LocalAuth = {
    init,
    isLoggedIn: () => { const s = readSession(); return !!(s && s.username); },
    currentUser: () => { const s = readSession(); return s ? s.username : null; },
    logout: clearSession,
    resetForm: () => {
      $('#login-username').value = '';
      $('#login-password').value = '';
      $('#login-confirm').value = '';
      $('#login-error').hidden = true;
      setMode(readAccounts().length ? 'login' : 'register');
    },
  };
})(window);
