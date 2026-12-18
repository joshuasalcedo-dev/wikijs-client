// Reads a list of diagrams, and says for each which type it is, or what is wrong. Made by "wikijs"; changes are lost.
import { JSDOM } from 'jsdom';
const { window } = new JSDOM('');
globalThis.window = window; globalThis.document = window.document;
const { default: mermaid } = await import('mermaid');
let text = '';
for await (const part of process.stdin) text += part;
const results = [];
for (const diagram of JSON.parse(text)) {
  try { results.push({ type: (await mermaid.parse(diagram)).diagramType }); }
  catch (error) { results.push({ error: String(error.message ?? error) }); }
}
console.log(JSON.stringify(results));
process.exit(0);
