# Juno: a private AI laptop

A local assistant that chats, writes code, reads mail, uses the laptop's screen by voice or text, and makes pictures and videos. The models run on one Ubuntu laptop with an 8 GB graphics card. Juno, an app for the laptop and for Android, uses all of it, from your phone over an encrypted link, with no open ports.

[![Watch the demo: Juno opens Chrome and plays a song, steered by voice from the phone](docs/juno-demo.jpg)](docs/juno-demo.mp4)

*Demo, 2:13. Prompts play at normal speed, and Juno's work is sped up. The song was replaced for copyright.*

```
 Phone (Juno)            Laptop: OpenSky, OpenCode, Jan, Zed
       │ encrypted link            │
       ▼                           ▼
 ┌──────────── the lock, 127.0.0.1:8090 ───────────┐
 │ one line for everybody, one model at a time     │
 └──────┬──────────────────────────────────┬───────┘
        ▼                                  ▼
 Strata or llama.cpp                    ComfyUI
 Qwen4-35B, NemoChonk, Gemma 4,         Z-Image, FLUX.2 Klein,
 Nemotron Bolt, Qwen3-VL 2B             Wan 2.2
```

## What it does

- **Chats, codes, reads mail and makes pictures and videos**, all with models on the laptop.
- **Uses the screen for you.** You see its name at the pointer and each click. Touch the mouse or a key and it stops at once.
- **Asks before it matters.** Money, deleting, sending and private details are asked twice. You can answer from a notification on the phone.
- **Manages its models.** Load, unload, download and delete them in the app, on the laptop or the phone.
- **Answers in your style.** Creative, Balanced or Precise for each chat, or your own temperature.
- **Has a test bench.** One model or all of them get random tasks on practice websites and apps, such as booking a hotel or sorting files, on screen or silently, with a scoreboard at the end.

## Start

You need Ubuntu 26.04 with GNOME, an NVIDIA card with 8 GB or more, 32 GB of memory and about 115 GB of free space, or 195 GB for everything.

```bash
git clone https://github.com/sravannotshravan/juno.git ~/QwenSetup
cd ~/QwenSetup
./setup.sh          # shows the steps and what is done
./setup.sh all      # runs what is missing, asking before each step
```

Clone it to `~/QwenSetup`: some parts expect it there. Every step can be run again.

| Step | What it sets up | Size | sudo |
|---|---|---|---|
| 01 | NVIDIA driver, Ubuntu packages | | yes |
| 02 | Strata and Qwen4-35B | 38 GB | |
| 03 | OpenCode | 0.3 GB | yes |
| 04 | The assistant: the lock, phone links, mail, guides | small | |
| 05 | Pictures and videos with ComfyUI | 42 GB | |
| 06 | Gemma 4, Nemotron Bolt, Qwen3-VL 2B; `--nemochonk` for NemoChonk | 36 GB, +38 GB | |
| 07 | OpenSky with voice and shortcuts | 0.4 GB | once |
| 08 | Jan and Zed | 0.8 GB | |
| 09 | Builds the phone app | 1 GB | |
| 10 | Clock for dual boot, ASUS controls | | yes |

Steps 01 to 04 give you a working assistant. The others are optional.

## Read on

- [docs/GUIDE.md](docs/GUIDE.md): setting up, everyday use, changing things, when something goes wrong
- [Juno-setup.pdf](Juno-setup.pdf): the same with the architecture, all benchmarks, sources and licences
- [CLAUDE.md](CLAUDE.md): for Claude Code, when it sets this up or changes it for you
- [AGENTS.md](AGENTS.md): the rules for any model that works on this folder

## Good to know

- **Built and tested on one laptop**, an ASUS TUF A14 with an RTX 4060. The scripts were tested in an empty home folder, but the whole setup has not been run on a freshly installed laptop yet.
- **It is powerful.** It can run commands, read your files and mail, and use your screen. It asks first by default. Read the part on safety in the guide before you turn that off.
- **No models are in here.** The scripts fetch them from their makers. Each has its own licence, listed in the PDF.
- **Nothing private belongs in here**: no keys, mail, chats or memories.

## Licence

The code is under the [MIT licence](LICENSE). Parts from other projects keep their own: the Ubuntu fonts in the phone app ([their licence](files/phone-app/UBUNTU-FONT-LICENCE.txt)), the patch for [asusctl](https://github.com/OpenGamingCollective/asusctl) in `files/asus` (MPL 2.0), and the ComfyUI and OpenSky icons.
