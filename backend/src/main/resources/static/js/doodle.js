/**
 * Interactive HTML5 Canvas Doodle Board:
 * Supports mouse & touch pointer events, color picker, swatches, brush size, eraser, undo stack, clear, and PNG export.
 */
document.addEventListener('DOMContentLoaded', async () => {
  const status = await window.Psyra.requireAuth();
  if (!status) return;

  window.Psyra.renderAppNavbar('doodle');
  window.Psyra.renderFooter();

  const canvas = document.getElementById('doodleCanvas');
  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  const colorPicker = document.getElementById('colorPicker');
  const brushSize = document.getElementById('brushSize');
  const brushSizeLabel = document.getElementById('brushSizeLabel');
  const eraserBtn = document.getElementById('eraserBtn');
  const undoBtn = document.getElementById('undoBtn');
  const clearCanvasBtn = document.getElementById('clearCanvasBtn');
  const downloadPngBtn = document.getElementById('downloadPngBtn');
  const swatches = document.querySelectorAll('.color-swatch');

  let currentColor = colorPicker.value;
  let currentSize = Number(brushSize.value);
  let isEraser = false;
  let isDrawing = false;
  let lastPoint = null;
  const undoStack = [];
  const MAX_UNDO = 25;

  function fillWhiteBackground() {
    ctx.save();
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.restore();
  }

  function resizeCanvasPreservingContent() {
    const rect = canvas.getBoundingClientRect();
    const targetW = Math.max(300, Math.floor(rect.width));
    const targetH = Math.max(300, Math.floor(rect.height));
    if (canvas.width === targetW && canvas.height === targetH) return;

    let snapshot = null;
    if (canvas.width > 0 && canvas.height > 0) {
      snapshot = document.createElement('canvas');
      snapshot.width = canvas.width;
      snapshot.height = canvas.height;
      snapshot.getContext('2d').drawImage(canvas, 0, 0);
    }

    canvas.width = targetW;
    canvas.height = targetH;
    fillWhiteBackground();
    if (snapshot) {
      ctx.drawImage(snapshot, 0, 0);
    }
  }

  function pushUndoState() {
    if (undoStack.length >= MAX_UNDO) {
      undoStack.shift();
    }
    undoStack.push(ctx.getImageData(0, 0, canvas.width, canvas.height));
    undoBtn.disabled = undoStack.length === 0;
  }

  function getPoint(event) {
    const rect = canvas.getBoundingClientRect();
    const scaleX = canvas.width / rect.width;
    const scaleY = canvas.height / rect.height;
    return {
      x: (event.clientX - rect.left) * scaleX,
      y: (event.clientY - rect.top) * scaleY
    };
  }

  function startStroke(e) {
    if (e.button !== undefined && e.button !== 0 && e.pointerType === 'mouse') return;
    canvas.setPointerCapture?.(e.pointerId);
    pushUndoState();
    isDrawing = true;
    lastPoint = getPoint(e);

    ctx.beginPath();
    ctx.arc(lastPoint.x, lastPoint.y, (isEraser ? currentSize * 1.6 : currentSize) / 2, 0, Math.PI * 2);
    ctx.fillStyle = isEraser ? '#ffffff' : currentColor;
    ctx.fill();
  }

  function moveStroke(e) {
    if (!isDrawing || !lastPoint) return;
    const pt = getPoint(e);
    ctx.beginPath();
    ctx.moveTo(lastPoint.x, lastPoint.y);
    ctx.lineTo(pt.x, pt.y);
    ctx.strokeStyle = isEraser ? '#ffffff' : currentColor;
    ctx.lineWidth = isEraser ? currentSize * 1.6 : currentSize;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.stroke();
    lastPoint = pt;
  }

  function endStroke(e) {
    if (!isDrawing) return;
    isDrawing = false;
    lastPoint = null;
    canvas.releasePointerCapture?.(e.pointerId);
  }

  resizeCanvasPreservingContent();
  window.addEventListener('resize', resizeCanvasPreservingContent);

  canvas.addEventListener('pointerdown', startStroke);
  canvas.addEventListener('pointermove', moveStroke);
  canvas.addEventListener('pointerup', endStroke);
  canvas.addEventListener('pointercancel', endStroke);

  colorPicker.addEventListener('input', (e) => {
    currentColor = e.target.value;
    isEraser = false;
    eraserBtn.textContent = 'Eraser: Off';
    eraserBtn.className = 'btn btn-secondary btn-sm';
    swatches.forEach((s) => s.classList.remove('active'));
  });

  swatches.forEach((swatch) => {
    swatch.addEventListener('click', () => {
      currentColor = swatch.getAttribute('data-color');
      colorPicker.value = currentColor;
      isEraser = false;
      eraserBtn.textContent = 'Eraser: Off';
      eraserBtn.className = 'btn btn-secondary btn-sm';
      swatches.forEach((s) => s.classList.toggle('active', s === swatch));
    });
  });

  brushSize.addEventListener('input', (e) => {
    currentSize = Number(e.target.value);
    brushSizeLabel.textContent = String(currentSize);
  });

  eraserBtn.addEventListener('click', () => {
    isEraser = !isEraser;
    eraserBtn.textContent = isEraser ? 'Eraser: On' : 'Eraser: Off';
    eraserBtn.className = isEraser ? 'btn btn-primary btn-sm' : 'btn btn-secondary btn-sm';
  });

  undoBtn.addEventListener('click', () => {
    if (undoStack.length === 0) return;
    const prev = undoStack.pop();
    ctx.putImageData(prev, 0, 0);
    undoBtn.disabled = undoStack.length === 0;
  });

  clearCanvasBtn.addEventListener('click', () => {
    pushUndoState();
    fillWhiteBackground();
    window.Psyra.showToast('Canvas cleared (use Undo to restore).');
  });

  downloadPngBtn.addEventListener('click', () => {
    const link = document.createElement('a');
    link.download = `psyra-doodle-${new Date().toISOString().slice(0, 10)}.png`;
    link.href = canvas.toDataURL('image/png');
    link.click();
    window.Psyra.showToast('Doodle downloaded as PNG!');
  });
});
