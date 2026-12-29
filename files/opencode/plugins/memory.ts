// Long-term memory for the local model. Memories are "- " lines under
// "## Saved memories" in the global AGENTS.md, which OpenCode loads into every session.
import { Plugin } from "@opencode/plugin"
import fs from "node:fs"
import os from "node:os"
import path from "node:path"

const FILE = path.join(os.homedir(), ".config", "opencode", "AGENTS.md")
const HEADING = "## Saved memories"
const MAX_ENTRY = 400
const MAX_ENTRIES = 150

// Reads the memories, and the text above them, which is left alone.
function load() {
  const text = fs.existsSync(FILE) ? fs.readFileSync(FILE, "utf8") : ""
  const at = text.indexOf(HEADING)
  const head = at < 0 ? text.trimEnd() + "\n\n" : text.slice(0, at)
  const body = at < 0 ? "" : text.slice(at + HEADING.length)
  return { head, items: body.split("\n").filter((l) => l.startsWith("- ")).map((l) => l.slice(2).trim()) }
}

// Writes the memories back in one go, below the same text.
function store(head: string, items: string[]) {
  const tmp = `${FILE}.${process.pid}.tmp`
  fs.writeFileSync(tmp, `${head}${HEADING}\n\n${items.map((i) => `- ${i}\n`).join("")}`)
  fs.renameSync(tmp, FILE)
}

// Lists, saves or deletes a memory, for OpenCode.
function run(args: { action: string; text?: string }): string {
  const { head, items } = load()
  if (args.action === "list") return items.length ? items.map((i) => `- ${i}`).join("\n") : "No saved memories."
  const text = (args.text ?? "").replace(/\s+/g, " ").trim()
  if (!text) return "Error: text is required."
  if (args.action === "save") {
    if (text.length > MAX_ENTRY) return `Error: too long, keep it under ${MAX_ENTRY} characters.`
    if (items.some((i) => i.toLowerCase() === text.toLowerCase())) return "Already saved."
    if (items.length >= MAX_ENTRIES) return "Error: memory is full. Forget something outdated first."
    store(head, [...items, text])
    return `Saved: ${text}`
  }
  const hits = items.filter((i) => i.toLowerCase().includes(text.toLowerCase()))
  if (hits.length === 0) return "No matching memory. Use list to see them."
  if (hits.length > 1) return `Error: ${hits.length} memories match, be more specific:\n${hits.map((i) => `- ${i}`).join("\n")}`
  store(head, items.filter((i) => i !== hits[0]))
  return `Forgot: ${hits[0]}`
}

export default Plugin.define({
  id: "local-memory",
  // Adds the memory tool to OpenCode.
  async setup(ctx) {
    await ctx.tool.transform((editor) => {
      editor.add({
        name: "memory",
        description: "Long-term memory that persists between chats. Use 'save' when the user asks you to remember something or states a lasting preference or fact, 'forget' to delete one, 'list' to show all.",
        input: {
          type: "object",
          properties: {
            action: { type: "string", enum: ["save", "forget", "list"], description: "What to do" },
            text: {
              type: "string",
              description: "save: one short self-contained sentence. forget: words found in the memory to delete.",
            },
          },
          required: ["action"],
          additionalProperties: false,
        },
        async execute(input) {
          return { content: run(input as { action: string; text?: string }) }
        },
      })
    })
  },
})
