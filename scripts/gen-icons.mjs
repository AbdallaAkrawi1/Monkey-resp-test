// One-off generator for the app's PWA/Android launcher icons.
// No image libraries are available in this environment, so this writes
// raw PNG bytes (zlib for IDAT, hand-rolled CRC32) instead of pulling in
// an image dependency just to draw a flat pin glyph.
import { deflateSync } from "node:zlib";
import { writeFileSync } from "node:fs";

const BG = [15, 23, 42, 255]; // #0f172a
const ACCENT = [56, 189, 248, 255]; // #38bdf8

let crcTable;
function crc32(buf) {
  if (!crcTable) {
    crcTable = new Uint32Array(256);
    for (let n = 0; n < 256; n++) {
      let c = n;
      for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
      crcTable[n] = c >>> 0;
    }
  }
  let crc = 0xffffffff;
  for (let i = 0; i < buf.length; i++) crc = crcTable[(crc ^ buf[i]) & 0xff] ^ (crc >>> 8);
  return (crc ^ 0xffffffff) >>> 0;
}

function chunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length, 0);
  const typeBuf = Buffer.from(type, "ascii");
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(Buffer.concat([typeBuf, data])), 0);
  return Buffer.concat([len, typeBuf, data, crc]);
}

function encodePNG(width, height, rgba) {
  const sig = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(width, 0);
  ihdr.writeUInt32BE(height, 4);
  ihdr[8] = 8; // bit depth
  ihdr[9] = 6; // color type: RGBA
  const stride = width * 4;
  const raw = Buffer.alloc((stride + 1) * height);
  for (let y = 0; y < height; y++) {
    raw[y * (stride + 1)] = 0; // filter: none
    rgba.copy(raw, y * (stride + 1) + 1, y * stride, y * stride + stride);
  }
  const idat = deflateSync(raw, { level: 9 });
  return Buffer.concat([sig, chunk("IHDR", ihdr), chunk("IDAT", idat), chunk("IEND", Buffer.alloc(0))]);
}

function drawPin(size) {
  const rgba = Buffer.alloc(size * size * 4);
  const cx = size / 2;
  const headCy = size * 0.42;
  const headR = size * 0.27;
  const tailBaseY = headCy + headR * 0.55;
  const tailTipY = size * 0.8;
  const dotR = headR * 0.38;

  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const dx = x - cx;
      const dy = y - headCy;
      const distHead = Math.sqrt(dx * dx + dy * dy);
      const insideHead = distHead <= headR;

      let insideTail = false;
      if (y >= tailBaseY && y <= tailTipY) {
        const t = (y - tailBaseY) / (tailTipY - tailBaseY);
        const halfWidth = headR * 0.85 * (1 - t);
        insideTail = Math.abs(dx) <= halfWidth;
      }

      const distCenterDot = Math.sqrt(dx * dx + dy * dy);
      const insideDot = distCenterDot <= dotR;

      let color = BG;
      if ((insideHead || insideTail) && !insideDot) color = ACCENT;

      const i = (y * size + x) * 4;
      rgba[i] = color[0];
      rgba[i + 1] = color[1];
      rgba[i + 2] = color[2];
      rgba[i + 3] = color[3];
    }
  }
  return rgba;
}

for (const size of [192, 512]) {
  const png = encodePNG(size, size, drawPin(size));
  const path = new URL(`../public/icons/icon-${size}.png`, import.meta.url);
  writeFileSync(path, png);
  console.log(`wrote ${path.pathname} (${png.length} bytes)`);
}
