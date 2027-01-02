# Guide

## 1. Set it up

Run `./setup.sh` to see the steps, and `./setup.sh 01` and so on to run one. What each step needs from you:

1. **01 System.** Your password. If the driver was missing, restart before you go on.
2. **02 Strata and Qwen.** Shows you where Strata's installer is before it runs, then downloads 38 GB.
3. **03 OpenCode.** Your password, for the desktop app. OpenCode's settings also name a tool called `browse`, for using your own browser. It isn't installed here; without it, only that tool is missing.
4. **04 Assistant.** Nothing. At the end it lists what is there and what is missing.
5. **05 Pictures and videos.** Nothing but time: 42 GB.
6. **06 More models.** 36 GB. It goes on where it stopped if you interrupt it. `./setup.sh 06 --nemochonk` also fetches NemoChonk.
7. **07 OpenSky.** Your password once, for a rule that lets it keep its sandbox on.
8. **08 Zed.** In Zed, give “Local AI” any word as its key.
9. **09 Phone app.** Accept Google's licences for the build tools. It makes a signing key in `~/.local/share/qwen-mail-link/android-signing`. **Keep a private copy**: without it, updates won't install over the app.
10. **10 Extras.** Asks before each one.
11. **11 Search engine.** Your password, because it runs in Docker. Then Juno searches with its own SearXNG on this laptop. Without this step it searches with Exa.

Then connect the phone:

1. Send `Juno-….apk` to the phone and install it.
2. On the laptop open **Juno**, go to **Settings**, choose **Pair a phone**, and scan the code in the app.
3. For screen control switch on **Screen control** there, pick your screens and turn on **Allow Remote Interaction**.
   Log out and in once, so that GNOME shows Juno's name at the pointer.
4. For mail, open **Qwen Mail**, add an account under **Accounts…**, then **Phone…** in the menu, and scan that code in the Mail part of the app. Gmail, Yahoo and iCloud need an app password.

Check everything with `./install.sh check`.

## 2. Use it

| To do this | Do this |
|---|---|
| Chat or code, on the phone or the laptop | Open Juno. Both show the same chats. The switch goes between **Chat** and **Code**. |
| Use Claude, OpenAI or another online model | **Settings**, **Add a key**. They cost money and aren't private, so Juno asks twice in each chat. |
| Get reminded, or have something done regularly | Ask: “remind me tomorrow at 6”, “every weekday at 8, tell me the tech news”. See them under **Learned**, **Planned**. |
| A PDF, Word, PowerPoint or Excel file, or a graph | Just ask, and say where to save it. |
| Change what you wrote | Hold your message on the phone, or the pencil under it on the laptop. |
| Make or change a picture or video | Just ask. It asks before it switches to image mode. |
| Use the laptop by voice | **Super + Alt + O**, and talk. **Super + Alt + Esc** stops it. |
| Put an app on a certain screen | Say which: “on the laptop screen”, “on the Acer”, “on my other screen”. It knows them by maker and by which one is built in. |
| Switch the model | Tap its name in the app. All tools and memories stay the same. |
| See what it has learned | Menu, then **Learned**: memories, lessons, shortcuts and tools. Delete what is wrong. |
| Go on with a task that got stuck | **Continue**, or tell it what to do. |
| Load, unload, get or delete a model | **Settings**, **Models**. The bin deletes a model with its files. |
| Make answers freer or stricter | Under the message box, click the model's name (laptop) or tap the options button (phone), **Style of the answers**: **Creative**, **Balanced** or **Precise**, or set the temperature yourself. |
| See how full a chat is, and change the limits | Click or tap the small ring with the percentage, or open **Settings**, **Length of chats**: **Context limit** and **Compaction limit**. They count for all chats, on the laptop and the phone. |
| Send a message to somebody, or to a list of people | Just ask, and name them exactly. Juno asks once, for the first message. The others you named get theirs without a question. Whoever it can't find exactly is left out, and named at the end. |
| Keep a chat private | The lock: **Privacy** at the top (laptop), or at the bottom right of a new chat (phone). It saves no memories, and is deleted or encrypted when you leave it. |
| Switch off what Juno can reach | In the same place: online, files and commands, desktop, mail, memories, lessons, or **Everything**. For that chat only. |
| Change a chat's settings by saying it | “Don't look anything up”, “this stays between us”, “answer without thinking first”. Stricter happens at once or after a tap. Less strict needs your fingerprint (phone) or the passphrase of your private chats (laptop). |
| Use a command | Type `/` in the message box. Your own commands are under **Settings**, **Make it yours**. |
| Add a skill | **Skills and MCP** (laptop) or **Skills** in the menu (phone), then **Find skills** or **Add from a link**. You see what the scan found before you install it. From a bundle you pick the ones you want. If the scan advises against one, Juno asks twice. |
| Use one MCP server | Type `/` and its name, such as `/weather will it rain tomorrow`. Its ready-made prompts are in the same list. |
| Put Juno on your phone's home screen | **Settings**, **Make it yours**, **Widgets**: one to ask, talk and open things, one to load models and see how busy the laptop is. |
| Remove emails | In **Mail**, **Select** some, or use the bin above an open one. Juno asks twice, and they go to the trash of that account. |
| Remove an email account | The bin next to it: on the laptop in the mail window, on the phone in **Mail**, **Laptop**. Your mailbox stays as it is. |
| Connect an MCP server | On the same page: **Find servers** or **Add your own**, with an address, a command, a GitHub link or the “mcpServers” text from a guide. If it wants a sign-in, its own page opens in your browser. |
| Change colours, text size or how Juno talks | **Settings**, **Make it yours**. It counts for both apps. |
| Dictate in another language | **Settings**, **Dictation** (laptop): **TinyASR** or **Whisper**, and the language you speak. |
| Give a chat another name | Juno names it by itself after the first answer. **Rename** is in the menu next to the chat. |
| Work in a terminal together with Juno | The **Shell** button at the top (laptop), or **+**, then **Shell** (phone). Both of you type in the same one. |
| Read further up while an answer is being written | Scroll up. To follow the newest text again, scroll back down or tap the arrow. |
| Get a screenshot | Ask for it, or use the plus button. It is saved in Pictures/Screenshots. |
| See how well a model uses the screen | **Settings**, **Test bench**. One model or all get random tasks on practice websites and apps, on screen or silently. Then you see a scoreboard. |
| Stop Juno while it uses the screen | Move the mouse or press a key, or the red **Stop** in the bar at the top of the app. |
| Answer Juno's questions from the phone | Tap an answer on the notification. The phone has to be unlocked. They come at any time while **Settings**, **Always listen** is on, which uses some battery. |
| See what a step brings out | **Show output**, under the star while Juno works |
| Find something from an earlier chat | Just ask, such as "what did we find about the cow plushie?" |
| See what Juno is doing, on the phone | The live notification shows each step, with **Stop**. On a Galaxy it is in the Now Bar from One UI 8.5 on. |
| Have it play a game | Just ask. It doesn't check each move, only what costs money, signs in or shares something. |
| Free the graphics card, for a game | `qwen stop`, and close the ComfyUI window. |

While Juno uses the screen, its name is at the pointer and each click is shown there. When you take over the mouse or keyboard, it stops at once and says **Manual takeover**. Write “continue” to let it go on.

Anything about money, or that deletes, overwrites, sends mail or shares private details, is asked twice, whatever you have switched off. Messages you asked for, such as on Teams or WhatsApp, are asked once, for the first one. If the page says that something costs nothing, once is enough. Searching, filtering and refusing cookies are not asked about.

A long task doesn't stop by itself after some steps: the model writes notes on what is done and goes on from them.

## 3. How it fits together

**One model at a time.** Every prompt, text, picture or video, goes through the lock (`files/strata-ondemand/ondemand.py`, port 8090). The next one starts only when the last one is done and its model is confirmed gone from the graphics card. A model nobody uses is unloaded after 15 minutes. Point every app at `http://127.0.0.1:8090/v1`, never at 8080.

| Folder | What is in it |
|---|---|
| `setup.sh`, `setup/` | The steps |
| `install.sh` | Puts files in place, fetches models, checks |
| `files/bin` | The programs: chat link, mail, pictures, screen control, `qwen-self` |
| `files/strata-ondemand` | The lock, and `models.json`: how each model is started |
| `files/systemd` | The services |
| `files/qwen-chat-guide/guides` | How to use apps on the screen, with their shortcuts |
| `files/qwen-self/guides` | What the assistant knows about this setup |
| `files/opensky` | OpenSky's fixes, shortcuts and click test |
| `files/opencode`, `files/ai-memory` | OpenCode's settings, and the memory all apps share |
| `files/comfyui` | Workflows, and the part that makes ComfyUI wait for its turn |
| `files/phone-app` | The Android app |
| `files/juno`, `files/bin/juno` | The app on the laptop |
| `files/gnome-shell` | Juno's name and glow at the pointer |
| `files/bin/juno-bench`, `files/juno/practice.html` | The test bench in the app: practice websites and apps, tasks, scoreboard |
| `sim` | More practice tasks for developers, in a hidden desktop, scored by what really happened |
| `files/tests` | Tests, run before every change goes live |
| `docs` | This guide, and the source of the PDF (`docs/build.sh`) |

`__HOME__` in a file stands for your home folder. It is filled in when the file is put in place.

## 4. Change it

Change the copy in this folder, never the live files:

```bash
qwen-self test                      # checks and tests what you changed
qwen-self diff                      # shows what would change
qwen-self apply "what and why"      # switches it on, and takes it back if something doesn't start
qwen-self undo                      # back to the version before
```

- **Another model for llama.cpp:** add it to `files/strata-ondemand/models.json` and to `files/opencode/opencode.json`. For a model without tool calls or with weak ones, `"small": true` holds it to a strict form in OpenSky.
- **Another task for the test bench:** write a function for it in `files/bin/juno-bench`, add it to `KINDS`, and what it needs to `files/juno/practice.html`. `files/tests/test_bench.py` tries 60 random versions of each.
- **Another app for the screen guide:** add it to a file in `files/qwen-chat-guide/guides`, with a line that starts with `Keys:`.
- **Another app for OpenSky to open:** add it in `files/opensky/patch.py`, close OpenSky, run the file.
- **The phone app:** change it, raise `versionCode`, run `./setup.sh 09`.
- **Or ask it:** open Code in the app with this folder and write “Improve this setup”.

## 5. Stay safe

- It asks before it changes files, runs commands or uses the screen. Risky commands always ask.
- In the shared shell the same questions come for Juno's commands, and administrator commands (`sudo`) are always asked twice. Juno can neither see nor type your passwords. If you typed in the shell first, it asks before it joins in, because it can read what is there.
- Mail can carry text that tries to give the model orders. Once a chat has read mail, every step on the screen or in files needs your OK.
- Only paired phones get in, each with its own key. Remove one in **Juno** and in **Qwen Mail**.
- What leaves the laptop: search words (to public search engines), web pages it opens, mail you send, and everything in **OpenSky (Claude)** if you use that entry with a key of your own.
- Never put these in a repository: `~/.config/qwen-chat`, `~/.config/qwen-mail`, `~/.local/share/qwen-chat`, `~/.local/share/qwen-mail-link`, `~/.config/opencode/AGENTS.md`.

**Skills and MCP servers come from strangers.** A clean scan doesn't prove that a skill is harmless, and nobody has checked the servers in the public list. Add only what you need, and give a server's program no folder unless it needs one. What you ask a server on the internet goes to whoever runs it.

## 6. When something goes wrong

| What you see | What to do |
|---|---|
| Anything | `./install.sh check`, then `qwen-self problems` |
| The model doesn't answer | `systemctl --user restart strata-ondemand`, then `journalctl --user -u strata-ondemand -n 50` |
| The phone can't connect | The laptop must be on, awake and online. `systemctl --user restart qwen-chat-link` |
| “The Strata app has a model loaded” | Unload it in the Strata app. The lock can't manage that one. |
| Juno stops by itself while it uses the screen | It takes any real mouse, touchpad or key as you taking over. Look for something that touches them. |
| Online search finds nothing | `sudo docker restart juno-search`, or `./setup.sh 11` |
| The shell doesn't react | Something may still be running in it: press **Ctrl+C**, on the phone **^C**. Or end it and open a new one. |
| No questions on the phone | In the app: **Settings**, **Notifications**. Allow them and switch on **Always listen**. If they come late, set Juno's battery use to Unrestricted. |
| Clicks land in the wrong place | Right-click **Juno**, **Calibrate the screens** |
| OpenSky doesn't start | `./setup.sh 07` |
| OpenSky looks at the wrong screen | Right-click its icon, **Choose the screen again** |
| The laptop gets very slow | A model needs up to 28 GB of memory. Close big apps, or use Gemma 4 E2B. |
| A change made it worse | `qwen-self undo` |

The PDF has more of these, and all the measurements.
