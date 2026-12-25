app: app-center
name: App Center
names: snap-store, snap-store_snap-store, software center, ubuntu software, app store, install apps

## Essentials
~ recognise layout overview basics install app uninstall remove update
Orange-grey store window: search box, categories and "Manage" at the left.
Install: search, open the app's page, click Install. Remove or update: Manage, then the app.
Installing, removing or updating software changes the system and usually asks for the user's password: do it only when the user asked, and let the user type the password.

app: software-updater
name: Software Updater
names: update-manager, system updates, upgrade, software-properties-gtk, software and updates

## Essentials
~ recognise layout overview basics install updates upgrade system drivers
update-manager looks for system updates, then offers "Install Now" / "Remind Me Later". It needs the user's password; a restart may follow. "Software & Updates" (software-properties-gtk) sets sources, extra drivers and how often to check. See what is waiting without changing anything: run_command apt list --upgradable.

app: steam
name: Steam
names: steam_steam, valve, games, game library

## Essentials
~ recognise layout overview basics
Dark window with STORE, LIBRARY, COMMUNITY along the top. Library: games at the left with a search box; the chosen game has a green PLAY or blue INSTALL button.
Go straight there with run_command: steam steam://open/games (library), steam://store (shop), steam://open/downloads, steam://open/settings, steam://open/friends.
Traps: starting takes long and shows small update windows first; news popups open on top, close them. Never buy anything without the user's yes.

## Start or install a game
~ play launch game install download uninstall
Library, type the name in the search box at the left, click the game, then PLAY or INSTALL. Start by number: steam steam://rungameid/APPID. Uninstall and properties: right-click the game. Progress: "Downloads" at the bottom.

app: thunderbird
name: Thunderbird
names: thunderbird_thunderbird, thunderbird mail, mail, email, e-mail

## Essentials
~ recognise layout overview basics
Icon bar at the far left (mail, address book, calendar), then folders, message list, message.
Keys: ctrl+n or ctrl+m write, ctrl+r reply, ctrl+shift+r reply all, ctrl+l forward, ctrl+k search, f5 or f9 get mail, a archive, Delete delete, alt+1 to alt+8 tabs.
Traps: single letters act on the selected message (a archives, j marks as junk), so click a text field before typing. Never send without the user's yes.

## Write and send a message
~ compose new email attach file recipient subject reply
ctrl+n, type the address in To, Tab to the subject, Tab to the text. Attach: the Attach button. ctrl+Enter or the Send button sends: show the user the text first and wait for a yes.

## Find a message
~ search mail unread filter
ctrl+k goes to the search box at the top; type words, Enter opens the results in a new tab. The Quick Filter bar above the list narrows the current folder (unread, starred, attachment).

app: kdeconnect
name: KDE Connect
names: org.kde.kdeconnect.app, kdeconnect-app, kde connect, phone link

## Essentials
~ recognise layout overview basics phone send file clipboard pair ring find my phone
Devices at the left; the chosen device's actions at the right. Commands are quicker (run_command):
kdeconnect-cli -a lists reachable phones with their ids.
kdeconnect-cli -d ID --share FILE sends a file, --share-text TEXT a text, --send-clipboard the clipboard, --ping-msg TEXT a message, --ring lets it ring.
The phone must be on the same network with KDE Connect open. Pairing must be accepted on the phone. Send SMS only with the user's yes.

app: rog
name: ROG Control Center
names: rog-control-center, org.opengamingcollective.rog-control-center, asusctl, asus, armoury, fan control, keyboard light

## Essentials
~ recognise layout overview basics fan performance profile battery charge limit keyboard colour rgb aura gpu
Pages at the left: System Control (performance profile, charge limit), Keyboard Aura (keyboard light), AniMe Matrix or Slash Lighting if the laptop has it, Fan Curves, GPU Configuration, Battery Info, App Settings.
Power mode alone is quicker in quick settings (super+s). Changing GPU mode may need a restart: ask the user. Do not change fan curves or power limits unless asked.

app: remmina
name: Remmina
names: org.remmina.remmina, remote desktop, rdp, vnc

## Essentials
~ recognise layout overview basics connect remote computer
List of saved connections: double-click one to connect. Quick connect: choose RDP, VNC or SSH beside the address line at the top, type the server, Enter. The + button makes a saved connection.
While connected, keys go to the remote computer, including super and alt+tab, if keyboard grab is on. The toolbar at the top of the window has full screen, grab and disconnect. Passwords: the user types them.

app: rhythmbox
name: Rhythmbox
names: org.gnome.rhythmbox3, music library, mp3, radio, podcasts

## Essentials
~ recognise layout overview basics play music next previous volume shuffle
Player for music files, radio and podcasts. Sources at the left, songs in the middle: double-click one to play.
Keys: ctrl+p play/pause, ctrl+right / ctrl+left next / previous, ctrl+up / ctrl+down volume, ctrl+u shuffle, ctrl+r repeat, alt+s search, ctrl+j current song.
Commands: rhythmbox-client --play-pause, --next, --previous, --print-playing. Spotify playlists are not here: use the Spotify app.

app: shotwell
name: Shotwell
names: org.gnome.shotwell, photo manager, photos

## Essentials
~ recognise layout overview basics import photos crop rotate enhance export
Photo library sorted by events and tags at the left, pictures at the right. Import: File > Import From Folder…. Double-click a photo to open it: Rotate, Crop, Straighten, Red-eye, Adjust, Enhance at the bottom. ctrl+f searches. Changes are not written to the original file: use File > Export… for a changed copy. f5 slideshow.

app: transmission
name: Transmission
names: transmission-gtk, torrent, bittorrent, magnet

## Essentials
~ recognise layout overview basics add torrent magnet pause remove
Keys: ctrl+o open a torrent file, ctrl+u add a link or magnet, ctrl+s start, ctrl+p pause, alt+Enter properties, ctrl+e open folder, Delete remove from the list, shift+Delete remove and erase the files (ask the user first).

app: opencode
name: OpenCode
names: ai.opencode.desktop, opencode-desktop, coding agent

## Essentials
~ recognise layout overview basics new session command palette model
AI coding app: projects and sessions at the left, conversation in the middle, prompt box at the bottom. Type the request, Enter sends it.
In the prompt: / lists the commands (/new, /sessions, /models, /undo), @ attaches a file, ! runs a shell command. ctrl+shift+p opens the command palette with every action and its key.
Trap: it may ask before it changes files or runs commands: let the user decide.

app: jan
name: Jan
names: jan-desktop, jan.ai, local chat, local ai

## Essentials
~ recognise layout overview basics new chat model download
Chat app for local AI models: chats at the left, conversation in the middle, model choice at the message box. ctrl+n new chat. The Hub downloads models (many GB: ask the user first). Settings is at the bottom left; it has a Shortcuts page with all keys.
Trap: loading a second model can use up the graphics memory.

<!-- Checked against: labels and key lists inside the installed programs (Thunderbird snap messenger.xhtml/.dtd, transmission-gtk and shotwell resources, rog-control-center strings, Steam's desktop file actions, rhythmbox-client - kdeconnect-cli - remmina help output), installed Rhythmbox help, opencode.ai docs (tui, keybinds), jan.ai docs via search results, Valve wiki via search results (steam://open/downloads, rungameid from general knowledge). -->
