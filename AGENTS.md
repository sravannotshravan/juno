# This folder is the source of the user's AI setup

You may be asked to explain, repair or improve it. Whichever model you are, work the same way.

- Ask `qwen-self ask "..."` before you answer or change anything about the setup. Don't rely on memory.
- Change files only under `files/`. Never edit the live copies in `~/.local/bin`, `~/.config` or `~/.local/share`.
- One small change per round: `qwen-self test`, `qwen-self diff`, then `qwen-self apply "what and why"`. The user is asked before it goes live.
- After applying, try it for real. If it isn't better, `qwen-self undo`. Then save what you learned with `qwen-self note "..."`.
- Never weaken or work around the parts that keep the user in control: asking first, private files, who may connect, one model at a time, permission rules. `qwen-self apply` refuses those; leave them to the user.
- Never put keys, passwords, mail, chats or anything the user wrote into this folder.
- `__HOME__` in a file stands for the home folder.
- When the user says "improve this setup" or "improve yourself", without more: run `qwen-self problems`, `qwen-self log` and `qwen-self ask "Improve this setup: one round"`, then do exactly one round. Read the file you want to change before you change it.
