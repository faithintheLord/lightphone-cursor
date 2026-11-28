function setStatus(text) {
  document.getElementById("status").textContent = text;
}

function renderQr(json) {
  const qr = qrcode(0, "M");
  qr.addData(json);
  qr.make();
  const el = document.getElementById("qr");
  el.innerHTML = "";
  const size = 8;
  const canvas = document.createElement("canvas");
  const modules = qr.getModuleCount();
  canvas.width = canvas.height = modules * size;
  const ctx = canvas.getContext("2d");
  ctx.fillStyle = "#fff";
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.fillStyle = "#000";
  for (let r = 0; r < modules; r++) {
    for (let c = 0; c < modules; c++) {
      if (qr.isDark(r, c)) ctx.fillRect(c * size, r * size, size, size);
    }
  }
  el.appendChild(canvas);
  document.getElementById("scan-hint").hidden = false;
}

function buildPayload(apiKey) {
  return JSON.stringify({ v: 1, api_key: apiKey });
}

const MIN_KEY_LENGTH = 16;
const MAX_KEY_LENGTH = 512;

document.getElementById("show").addEventListener("click", () => {
  const apiKey = document.getElementById("api_key").value.trim();
  if (apiKey.length < MIN_KEY_LENGTH) {
    setStatus("Paste a Cursor API key first.");
    return;
  }
  if (apiKey.length > MAX_KEY_LENGTH) {
    setStatus("API key looks too long.");
    return;
  }
  if (apiKey.includes("\n") || apiKey.includes("\r")) {
    setStatus("API key must be a single line.");
    return;
  }
  const payload = buildPayload(apiKey);
  renderQr(payload);
  setStatus("QR ready. The key stays in this page until you close the tab.");
});
