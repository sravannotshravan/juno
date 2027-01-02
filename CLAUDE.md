# Working on this repository

@AGENTS.md

This is the source of a private AI setup for one Ubuntu laptop and one Android phone. The live files are copies: `~/.local/bin`, `~/.config`, `~/.local/share`. It is expected at `~/QwenSetup`.

## When the user wants it set up

1. Run `./setup.sh`. It shows the steps and which are done. Do them in order; 01 to 04 are enough for a working assistant.
2. Before a step, tell the user its size and what it will ask. Get their OK before each big download (02: 38 GB, 05: 42 GB, 06: 36 GB, `--nemochonk`: 38 GB).
3. The scripts ask questions and use `sudo`, so have the user run 01, 02, 03, 07, 09, 10 and 11 in their own terminal: `./setup.sh 01`. You can run 04, 05, 06, 08, 12 and 13. Start the big ones in the background.
4. Only the user can do these: type passwords, accept licences, click **Share** with **Allow Remote Interaction** in GNOME's window, scan pairing codes, sign in to mail. Say exactly where to click.
5. After 01 with a new driver the laptop has to be restarted before 02.
6. End with `./install.sh check`, and report every line that says MISSING.

If hardware or Ubuntu version differ from the README, say so first. With less than 8 GB of graphics memory or 32 GB of memory, Qwen4-35B is not a good choice: suggest step 06 and Gemma 4 E2B instead.

## When the user wants something changed

- Edit under `files/`, then `qwen-self test`, `qwen-self diff`, `qwen-self apply "what and why"`. `apply` commits and restarts what it must. `qwen-self undo` goes back.
- `qwen-self ask "..."` searches the guide and the code. The guide is `files/qwen-self/guides/this-setup.md`: update it with every change that a user would notice.
- `apply` refuses changes to lines that keep the user in control (`GUARDS` in `files/bin/qwen-self`). Don't work around that. The user runs `qwen-self apply --safety` themselves.
- `docs/build.sh` rebuilds the PDF from `docs/doc.py`. Measure before you write a number.

## Things that break easily

- **One model at a time.** Everything talks to port 8090. Nothing may start a model by itself, except the one the user picked under "Load when the laptop starts", or use 8080 directly.
- **Applying restarts services**, which cuts off an answer that is being given. Look at `curl -s 127.0.0.1:8090/state` first, and wait while `answers`, `pictures` or `waiting` is above 0.
- **Memory.** Qwen takes about 14 GB of ordinary memory. Don't run an Android emulator or a big build next to it: unload the model first if it is idle, use `nice`, and do one heavy thing at a time.
- **Screen control.** GNOME ends a pointer jump too early on scaled screens. `qwen-chat-screen` corrects it; test with `qwen-chat-calibrate --test`, which takes over the screen, so ask first.
- **Aim.** The first look is the whole screen, the second a close-up that is never a flat strip: in those the model gets the height wrong. When they disagree, the picture for the check is as wide as the screen, so that the name of the row is on it. After a change run `sim/aimpages.py` and `sim/aim.py`: the number of wrong clicks must not go up.
- **Two apps, one service.** The phone app (`files/phone-app`) and the laptop app (`files/juno`) use the same requests in `qwen-chat-link`. Change both, and keep names and wording the same.
- **Asked twice.** Money and whatever can't be undone goes through `twice()`. New tools that delete, pay or send must use it. `files/tests/test_confirm.py` covers it.
- **Messages to people.** One OK for the first, by the user's own decision; `Talk.may_text` checks the person before each send. Mail stays at two. `files/tests/test_texting.py` covers it.
- **The shared shell.** `files/bin/juno-shell` only runs the terminal; who may type what is decided in `Talk.shell`. Juno must never see or type a password there. `files/tests/test_shell.py` covers it.
- **Skills and MCP.** Everything from outside is in `files/bin/juno-extras`. Keep the order: fetch, scan, show, then install. Server programs run only through `walled` and `fence`, tools ask in `Talk.plugged`, and changed tools wait until the user saw them. `files/tests/test_extras.py` covers it.
- **Settings by words.** `Talk.adjust` may make a chat stricter by itself, never less strict without `proof` in `op_decide`. `files/tests/test_settings.py` covers it.
- **Colours.** `THEMES` and `palette` in `files/juno/app.js` and `Theme.kt` have to be the same, and `THEMES` and `css` in `files/bin/qwen-mail-app` too.
- **Removing mail.** Only to the trash of the account, only what the user saw in the list, and only after two questions. No tool of a model may lead to `trash` in `files/bin/qwen-mail`. `files/tests/test_mail_trash.py` covers it, with a made-up mail server.
- **Practice before you ship.** After changes to screen control or the questions, run `sim/run.sh` (about 12 minutes, real model, hidden desktop). Add a task for every mistake that happened for real.
- **Test bench.** `files/bin/juno-bench` answers Juno's questions by itself, so it may do that only in its own practice windows (`ours`, `mine`). `files/tests/test_bench.py` covers it. Its on-screen mode takes over the screen, so ask first, or use Silent.
- **Deleting models.** `juno-models` deletes only what `parts()` names: files in the models' folders that no other model needs. `files/tests/test_models.py` covers it, in folders of its own.
- **Pointer name.** GNOME loads changes to `files/gnome-shell` only at the next login. Try them in a separate headless GNOME first.
- **OpenSky.** Never start it with `--no-sandbox`. After an update run `files/opensky/patch.py`; it stops if the version doesn't fit.
- **Phone app.** `applicationId` stays `local.qwen.mail`, or the app can't be updated. Raise `versionCode`.

## Never

- Read, print, copy or commit `~/.config/qwen-chat`, `~/.config/qwen-mail`, `~/.local/share/qwen-chat`, `~/.local/share/qwen-mail-link` or the memories in `~/.config/opencode/AGENTS.md`, unless the user asks for exactly that. They hold keys, mail and chats.
- Send mail, or use the user's mail accounts for a test.
- Commit models, APKs, keys, or anything the user wrote.
