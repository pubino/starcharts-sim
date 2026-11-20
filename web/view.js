/**
 * @template {Element} T
 * @param {string} id
 * @param {{new(): T}} constructor
 */
export function find(id, constructor) {
  const element = document.getElementById(id);
  if (!(element instanceof constructor)) throw new Error(`Missing element ${id}`);
  return element;
}

/** @type {Record<string, string>} */
const spectra = {
  W: "#9eb5ff", O: "#9eb5ff", B: "#b3c4ff", A: "#c4d1ff", F: "#f2f2ff",
  G: "#ffebd6", K: "#ffe3c4", M: "#ffd6a1", C: "#ffd6a1", S: "#ffd6a1",
};

/** @param {HTMLCanvasElement} canvas @param {import("./protocol").Chart} chart @param {number} eye */
export function draw(canvas, chart, eye) {
  const context = canvas.getContext("2d");
  if (!context) throw new Error("Canvas unavailable.");
  const pen = context;
  const { width, height } = canvas;
  const scale = width / (2 * chart.radius);
  const [cx, cy] = chart.center;
  /** @param {number} x @param {number} y @returns {[number, number]} */
  const xy = (x, y) => [width / 2 + (x - cx) * scale, height / 2 - (y - cy) * scale];
  /** @param {import("./protocol").Point[][]} groups @param {string} color */
  function strokes(groups, color) {
    pen.lineWidth = 1;
    pen.strokeStyle = color;
    pen.beginPath();
    for (const points of groups) {
      if (points.length === 0) continue;
      pen.moveTo(...xy(...points[0]));
      for (const point of points.slice(1)) pen.lineTo(...xy(...point));
    }
    pen.stroke();
  }

  pen.fillStyle = "#000000";
  pen.fillRect(0, 0, width, height);
  chart.milky.forEach((layer, index) => {
    const gray = Math.round(255 * (0.116 + index * 0.02));
    pen.fillStyle = `rgb(${gray} ${gray} ${gray})`;
    pen.beginPath();
    for (const [x, y] of layer) {
      const [xx, yy] = xy(x, y);
      pen.moveTo(xx + 0.011 * scale, yy);
      pen.arc(xx, yy, 0.011 * scale, 0, 2 * Math.PI);
    }
    pen.fill();
  });
  strokes(chart.ecliptic, "#666600");
  strokes(chart.grid, "#404040");
  strokes(chart.lines, "#000080");
  strokes(chart.edges, "#008080");
  pen.textBaseline = "middle";
  pen.textAlign = "center";
  pen.font = "12px system-ui";
  pen.fillStyle = "#ffff00";
  for (const [x, y, name] of chart.labels) pen.fillText(name, ...xy(x, y));

  pen.font = "10px system-ui";
  for (const [x, y, name, kind, align] of chart.nebulae) {
    const [xx, yy] = xy(x, y);
    const large = 0.01 * scale, small = 0.006 * scale;
    pen.fillStyle = "#999999";
    pen.textAlign = align === "L" ? "left" : align === "R" ? "right" : "center";
    pen.fillText(name, xx + (align === "R" ? -large : large), yy);
    pen.beginPath();
    pen.fillStyle = kind === "Gal" ? "#a33d45" : kind === "GC" || kind === "OC" ? "#999900" : "#009900";
    pen.ellipse(xx, yy, kind === "PN" ? small : large, kind === "Gal" || kind === "PN" ? small : large, 0, 0, 2 * Math.PI);
    pen.fill();
    if (kind === "GC") {
      pen.strokeStyle = "#000000";
      pen.beginPath();
      pen.moveTo(xx - large, yy);
      pen.lineTo(xx + large, yy);
      pen.moveTo(xx, yy - large);
      pen.lineTo(xx, yy + large);
      pen.stroke();
    } else if (kind === "PN") {
      pen.strokeStyle = "#009900";
      pen.beginPath();
      pen.moveTo(xx - large, yy);
      pen.lineTo(xx + large, yy);
      pen.stroke();
    }
  }

  pen.textAlign = "left";
  for (const [x, y, radius, spectrum, shift, name] of chart.stars) {
    const [xx, yy] = xy(x + eye * shift, y);
    pen.fillStyle = spectra[spectrum] ?? "#ffffff";
    for (let j = 0; j < 10; j++) {
      pen.globalAlpha = 1 / (10 - j);
      pen.beginPath();
      pen.arc(xx, yy, scale * radius * (10 - j) / 10, 0, Math.PI * 2);
      pen.fill();
    }
    pen.globalAlpha = 1;
    if (name) {
      pen.fillStyle = "#ffffff";
      pen.fillText(name, xx + 0.01 * scale, yy);
    }
  }
}
