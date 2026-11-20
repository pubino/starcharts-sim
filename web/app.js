import { draw, find } from "./view.js";

const settings = find("settings", HTMLFormElement);
const inputs = find("inputs", HTMLFieldSetElement);
const chart = find("chart", HTMLSelectElement);
const stereo = find("stereo", HTMLInputElement);
const sun = find("sun", HTMLInputElement);
const lines = find("lines", HTMLInputElement);
const nebulae = find("nebulae", HTMLInputElement);
const milky = find("milky", HTMLInputElement);
const previous = find("previous", HTMLButtonElement);
const next = find("next", HTMLButtonElement);
const left = find("left", HTMLCanvasElement);
const right = find("right", HTMLCanvasElement);
const status = find("status", HTMLElement);
const error = find("error", HTMLElement);
const retry = find("retry", HTMLButtonElement);
const worker = new Worker(new URL("./worker.js", import.meta.url));

function request() {
  if (inputs.disabled || !settings.reportValidity()) return;
  inputs.disabled = true;
  error.hidden = true;
  status.textContent = "Projecting the chart…";
  worker.postMessage({
    chart: chart.selectedIndex, stereo: stereo.valueAsNumber, sun: sun.valueAsNumber,
    lines: lines.checked, nebulae: nebulae.checked, milky: milky.checked,
  });
}

function fail() {
  worker.terminate();
  inputs.disabled = true;
  status.textContent = "";
  error.textContent = "Python could not load the charts. Reload to try again.";
  error.hidden = retry.hidden = false;
}

worker.onerror = fail;
worker.onmessage = (/** @type {MessageEvent<import("./protocol").Reply>} */ { data }) => {
  if (data.type === "ready") {
    for (const name of data.names) chart.add(new Option(name));
    inputs.disabled = false;
    request();
  } else if (data.type === "result") {
    draw(left, data.result, -1);
    draw(right, data.result, 1);
    inputs.disabled = false;
    status.textContent = data.result.name;
  } else if (data.type === "failed") {
    inputs.disabled = false;
    status.textContent = "";
    error.hidden = false;
    error.textContent = data.message;
  } else fail();
};
settings.addEventListener("submit", (event) => { event.preventDefault(); request(); });
for (const control of [chart, lines, nebulae, milky]) control.addEventListener("change", request);
previous.addEventListener("click", () => {
  chart.selectedIndex = (chart.selectedIndex - 1 + chart.length) % chart.length;
  request();
});
next.addEventListener("click", () => {
  chart.selectedIndex = (chart.selectedIndex + 1) % chart.length;
  request();
});
retry.addEventListener("click", () => window.location.reload());
