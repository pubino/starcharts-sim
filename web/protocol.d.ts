export type Point = [x: number, y: number];
export type Star = [x: number, y: number, radius: number, spectrum: string, shift: number, name: string, hr: number];
export type Nebula = [x: number, y: number, name: string, kind: string, align: string];
export interface Chart {
  name: string;
  stars: Star[];
  edges: Point[][];
  lines: Point[][];
  center: Point;
  radius: number;
  labels: [number, number, string][];
  nebulae: Nebula[];
  grid: Point[][];
  ecliptic: Point[][];
  milky: Point[][];
}
export interface Request { chart: number; stereo: number; sun: number; lines: boolean; nebulae: boolean; milky: boolean }
export type Reply =
  | { type: "ready"; names: string[] }
  | { type: "result"; result: Chart }
  | { type: "failed"; message: string }
  | { type: "fatal" };
export interface WorkerScope {
  importScripts(url: string): void;
  location: Location;
  loadPyodide(options: { indexURL: string }): Promise<{
    FS: { mkdir(path: string): void; writeFile(path: string, contents: Uint8Array | string): void };
    loadPackage(name: "numpy"): Promise<void>;
    runPython(code: string): unknown;
  }>;
  onmessage: (event: MessageEvent<Request>) => void;
  postMessage(message: Reply): void;
}
