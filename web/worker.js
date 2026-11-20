const scope = /** @type {import("./protocol").WorkerScope} */ (/** @type {unknown} */ (self));

/** @param {string} file */
async function read(file) {
  const response = await fetch(new URL(file, scope.location.href));
  if (!response.ok) throw new Error(`Could not load ${file}.`);
  return response;
}

async function initialize() {
  const vendor = new URL("./vendor/", scope.location.href).href;
  scope.importScripts(new URL("pyodide.js", vendor).href);
  const files = ["catalog", "notes", "DefaultConstL.cln", "constb.cby", "CONSTLABEL.CLA", "NebulaNames.txt",
    "mw_sh1.dat", "mw_sh2.dat", "mw_sh3.dat", "mw_sh4.dat", "mw_sh5.dat"];
  const [python, source, entries] = await Promise.all([
    scope.loadPyodide({ indexURL: vendor }), read("simulation.py").then((r) => r.text()),
    Promise.all(files.map(async (name) => [name, await (await read(`data/${name}`)).arrayBuffer()])),
  ]);
  await python.loadPackage("numpy");
  python.FS.writeFile("/home/pyodide/simulation.py", source);
  python.FS.mkdir("/home/pyodide/data");
  files.forEach((name, index) => {
    python.FS.writeFile(`/home/pyodide/data/${name}`, new Uint8Array(/** @type {ArrayBuffer} */ (entries[index][1])));
  });
  const names = python.runPython("from simulation import load\nsky = load('/home/pyodide/data')\nsky.names()");
  if (typeof names !== "string") throw new Error("Chart names unavailable.");
  const render = /** @type {(parameters: string) => string} */ (python.runPython("sky.render"));
  scope.onmessage = ({ data }) => {
    try {
      scope.postMessage({ type: "result", result: JSON.parse(render(JSON.stringify(data))) });
    } catch (error) {
      const message = String(error).match(/ValueError: ([^\r\n]+)/)?.[1];
      scope.postMessage({ type: "failed", message: message ?? "The chart could not be rendered." });
    }
  };
  scope.postMessage({ type: "ready", names: JSON.parse(names) });
}

initialize().catch(() => scope.postMessage({ type: "fatal" }));
