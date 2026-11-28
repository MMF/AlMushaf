/*
 * AlMushaf Cast receiver.
 *
 * The phone is the source of everything shown here: it sends the ayah's words, the page's
 * glyph codes and what is being recited. This receiver holds no Quran text of its own.
 * Recitation audio and page fonts are fetched by the TV, and each is checked against the
 * SHA-256 the phone sent before it is used; a file that does not match is refused.
 */
'use strict';

const NAMESPACE = 'urn:x-cast:com.almushaf.app';
/* Files larger than this cannot be held in memory on a Chromecast to be checked; they are refused. */
const MAX_VERIFY_BYTES = 260 * 1024 * 1024;

const context = cast.framework.CastReceiverContext.getInstance();
const playerManager = context.getPlayerManager();

const stage = document.getElementById('stage');
const ayahText = document.getElementById('ayah-text');
const translation = document.getElementById('translation');
const pageLines = document.getElementById('page-lines');
const surahName = document.getElementById('surah-name');
const ayahNumber = document.getElementById('ayah-number');
const reciter = document.getElementById('reciter');
const progressBar = document.getElementById('progress-bar');
const notice = document.getElementById('notice');

/** url -> {sha256, size}, sent by the phone before it asks for a file to be played. */
const pins = new Map();
let currentAyahKey = '';
let currentPage = 0;
let blobUrl = null;

function hex(buffer) {
  return Array.from(new Uint8Array(buffer)).map((b) => b.toString(16).padStart(2, '0')).join('');
}

/** Downloads a file and returns its bytes only if they match the expected SHA-256. */
async function fetchVerified(url, sha256) {
  const response = await fetch(url);
  if (!response.ok) throw new Error('HTTP ' + response.status);
  const bytes = await response.arrayBuffer();
  const actual = hex(await crypto.subtle.digest('SHA-256', bytes));
  if (actual !== sha256) throw new Error('checksum mismatch');
  return bytes;
}

function showNotice(text) {
  notice.textContent = text || '';
}

// ---- audio: verify before playing ------------------------------------------------------

playerManager.setMessageInterceptor(cast.framework.messages.MessageType.LOAD, async (request) => {
  const media = request.media || {};
  const url = media.contentUrl || media.contentId;
  const pin = pins.get(url);
  const fail = (reason) => {
    showNotice('This recitation could not be verified and was not played (' + reason + ').');
    const error = new cast.framework.messages.ErrorData(cast.framework.messages.ErrorType.LOAD_FAILED);
    error.reason = cast.framework.messages.ErrorReason.INVALID_REQUEST;
    return error;
  };
  if (!pin) return fail('no checksum');
  if (pin.size > MAX_VERIFY_BYTES) return fail('file too large for this device');
  try {
    const bytes = await fetchVerified(url, pin.sha256);
    if (blobUrl) URL.revokeObjectURL(blobUrl);
    blobUrl = URL.createObjectURL(new Blob([bytes], { type: 'audio/mpeg' }));
    request.media.contentUrl = blobUrl;
    request.media.contentType = 'audio/mpeg';
    showNotice('');
    return request;
  } catch (e) {
    return fail(e.message);
  }
});

// ---- display -----------------------------------------------------------------------------

function setMode(mode) {
  stage.classList.toggle('mode-ayah', mode !== 'page');
  stage.classList.toggle('mode-page', mode === 'page');
}

function setProgress(fraction, playing, reciterName) {
  progressBar.style.width = Math.round(Math.max(0, Math.min(1, fraction || 0)) * 1000) / 10 + '%';
  reciter.textContent = reciterName || '';
  stage.classList.toggle('paused', !playing);
}

/** Largest text that still lets the ayah fit the screen. */
function fitAyah() {
  const max = 13.5;
  const min = 3.6;
  let size = max;
  ayahText.style.fontSize = size + 'vh';
  const limit = window.innerHeight * (translation.textContent ? 0.50 : 0.62);
  while (ayahText.scrollHeight > limit && size > min) {
    size -= 0.5;
    ayahText.style.fontSize = size + 'vh';
  }
}

function showAyah(m) {
  stage.classList.remove('idle');
  const key = m.surah + ':' + m.ayah;
  if (key !== currentAyahKey) {
    currentAyahKey = key;
    ayahText.textContent = '';
    m.words.forEach((word, i) => {
      const span = document.createElement('span');
      span.className = 'w';
      span.dataset.position = String(i + 1);
      span.textContent = word;
      ayahText.appendChild(span);
      ayahText.appendChild(document.createTextNode(' '));
    });
    const marker = document.createElement('span');
    marker.className = 'marker';
    marker.textContent = m.marker || '';
    ayahText.appendChild(marker);
    surahName.textContent = m.surahName || '';
    ayahNumber.textContent = String(m.ayah);
  }
  translation.textContent = m.translation || '';
  fitAyah();
  ayahText.querySelectorAll('.w').forEach((el) => el.classList.toggle('now', Number(el.dataset.position) === m.word));
  setProgress(m.progress, m.playing, m.reciter);
}

/** The surah-name font maps surah N to U+E000 + N read as hexadecimal digits; U+E000 is the word "surah". */
function surahGlyphs(n) {
  return String.fromCodePoint(0xE000 + parseInt(String(n), 16)) + '';
}

async function showPage(m) {
  stage.classList.remove('idle');
  if (m.page === currentPage) return;
  let family;
  try {
    const bytes = await fetchVerified(m.fontUrl, m.fontSha256);
    family = 'Page' + m.page;
    const face = new FontFace(family, bytes);
    await face.load();
    document.fonts.add(face);
  } catch (e) {
    showNotice('This page could not be verified and was not shown (' + e.message + ').');
    return;
  }
  showNotice('');
  currentPage = m.page;
  currentAyahKey = '';
  pageLines.textContent = '';
  pageLines.style.fontFamily = family;
  const lineCount = Math.max(15, m.lines.length);
  // Fifteen lines fill the height; the width follows from the font.
  pageLines.style.fontSize = (76 / lineCount / 1.95) + 'vh';
  m.lines.forEach((line) => {
    const row = document.createElement('div');
    row.className = 'line';
    if (line.kind === 1) {
      row.classList.add('header');
      row.textContent = surahGlyphs(line.surah);
    } else if (line.kind === 2) {
      row.classList.add('basmala');
      row.textContent = m.basmala || '';
    } else {
      line.words.forEach((w) => {
        const span = document.createElement('span');
        span.className = 'g';
        span.textContent = w[0];
        span.dataset.ayah = String(w[1]);
        span.dataset.position = String(w[2]);
        row.appendChild(span);
      });
      if (line.words.length < 5 || m.page <= 2) row.classList.add('center');
    }
    pageLines.appendChild(row);
  });
  // The last word of each ayah is its marker.
  const all = pageLines.querySelectorAll('.g');
  all.forEach((el, i) => {
    const next = all[i + 1];
    if (!next || next.dataset.ayah !== el.dataset.ayah) el.classList.add('end');
  });
  surahName.textContent = m.surahName || '';
  ayahNumber.textContent = String(m.page);
}

function highlight(m) {
  pageLines.querySelectorAll('.g').forEach((el) => {
    const sameAyah = Number(el.dataset.ayah) === m.ayahId;
    el.classList.toggle('ayah-now', sameAyah);
    el.classList.toggle('word-now', sameAyah && Number(el.dataset.position) === m.word && !el.classList.contains('end'));
  });
  setProgress(m.progress, m.playing, m.reciter);
}

context.addCustomMessageListener(NAMESPACE, (event) => {
  const m = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
  switch (m.type) {
    case 'pins':
      m.files.forEach((f) => pins.set(f.url, { sha256: f.sha256, size: f.size }));
      break;
    case 'mode':
      setMode(m.mode);
      break;
    case 'ayah':
      setMode('ayah');
      showAyah(m);
      break;
    case 'page':
      setMode('page');
      showPage(m);
      break;
    case 'highlight':
      highlight(m);
      break;
    default:
      break;
  }
});

const options = new cast.framework.CastReceiverOptions();
options.customNamespaces = { [NAMESPACE]: cast.framework.system.MessageType.JSON };
// Reading without audio keeps the page on screen: do not close for lack of media.
options.disableIdleTimeout = true;
context.start(options);
