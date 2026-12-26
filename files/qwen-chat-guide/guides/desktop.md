app: gnome
name: GNOME desktop
names: gnome shell, desktop, ubuntu, ubuntu desktop, gnome-shell, dock, top bar, shell, overview, window, windows, screen

## Find, open or switch to an app or window: always the super key
~ switch app window find open bring front hidden behind lost alt tab dock launch start search overview running
Always use open_app, or super. Super opens the overview: all open windows on both screens, and a search. Click a window, or type an app's name and press enter: that starts it, or brings it to the front if it runs already. Never alt+tab, never the dock.
An open menu, such as the quick settings at the top right, keeps the keys to itself: press escape first.

## The empty desktop is not a loading screen
~ wallpaper raccoon ring circle lines grey dark background loading spinner splash empty
A dark grey screen with a raccoon face in a ring of thin lines is Ubuntu's wallpaper (Resolute Raccoon). Nothing is loading: no window is on that screen. Look at the other screen or use open_app.

## Essentials
~ recognise layout overview basics
Ubuntu with GNOME: black top bar (Activities at the left, clock in the middle, system menu at the right), dock with app icons down the left edge.
Keys: super overview (then type an app or file name, Enter), super+up maximise, super+left / right half screen, super+shift+left / right other monitor, alt+f4 close, super+s quick settings, super+v notifications, super+d show desktop.
Traps: do not use alt+tab, it only goes to the last used window; the top bar is on the main monitor only.

## Lessons from earlier tasks: how not to get stuck
~ mistakes lessons learned stuck cannot find click missed repeated wrong screen typed nothing happened
- Shortcut first, then click. Tabs: ctrl+tab and ctrl+shift+tab. Address or search: ctrl+l.
- Type with into, so that the field is clicked and emptied first. Then check that the words are in it.
- "ok" means that a click was made, not that it had the right effect. Look for the change before you go on.
- A button that every row has: name the row, such as: the Add button in the row Blinding Lights. One name is enough; an album or artist name in the same sentence can lead to the wrong place.
- Not found twice: do not reword it a third time. Use screen_zoom to read what is really there, use a shortcut or the right-click menu, or how_to.
- To put an app on a certain screen: open_app, then screen_move_window with its name, such as laptop, other or the monitor's maker. The next picture shows that screen.
- Never answer that something is done from memory. Read the final state from the screen.

## Parts of the screen
~ top bar layout where is system menu clock activities dock
- Top bar: Activities (workspace dots) at the far left, clock and calendar in the middle, system menu with network, sound and battery icons at the far right.
- Dock: column of app icons at the left edge. Dots beside an icon mean it is running. The 9-dot icon shows all apps; the bin is Trash.
- Icons on the wallpaper belong to the desktop, for example the Home folder.
GNOME has no taskbar, no Start menu and no window list. Minimised windows are found through the overview: press super.

## Open an app
~ start launch run program find application
Best: the open_app tool. By keyboard: press super, type the first letters of the name, wait for the result, press Enter. super+a shows all apps in a grid. super+1 to super+9 start or focus the 1st to 9th app in the dock. ctrl+alt+t opens a terminal. alt+f2 runs a typed command.

## Switch to another window
~ change app go to bring to front lost window find window focus behind hidden
- One particular app: open_app again, or super and type its name. If it has several windows, press super and click the right one.
- super+tab goes by app; super+` (key above Tab) goes through windows of the same app.
- Lost a window: press super once. All windows of this workspace are shown small; click the wanted one. Do not press alt+tab at random.

## Activities overview and search
~ super key search apps files settings show all windows exposé
Press super (or click the top left corner of the top bar). It shows all open windows and a search box; just type: apps, settings panels, files and calculations are found. Enter opens the first result, arrow keys choose another. Esc once clears the search, again leaves the overview.

## Close a window
~ quit exit app
alt+f4, or the x at the top right of the window. A question about unsaved work may follow: read it. ctrl+q quits many apps, ctrl+w often closes only the tab.

## Minimise, maximise, restore a window
~ minimize maximize full size bigger smaller hide window unmaximize
super+up maximise, super+down back to the normal size, super+h minimise. Double-clicking the title bar switches between maximised and normal. alt+f10 does the same. Click the app's dock icon to bring a minimised window back. f11 is full screen in most apps (press again to leave).

## Put windows side by side (tiling)
~ split screen snap half left right quarter two windows next to each other tile
1. Focus the first window, press super+left (left half) or super+right (right half).
2. Small pictures of other windows appear in the empty half: click one to fill it, or press Esc.
super+down undoes it. Quarters: super with number pad 7, 9, 1, 3; top and bottom half: number pad 8 and 2. Dragging a title bar to a screen edge or corner does the same.

## Move a window to the other monitor
~ second screen display external monitor two monitors send window across dual
Focus the window, then super+shift+left or super+shift+right (super+shift+up / down if the monitors are stacked). It keeps its size. Try the other direction if nothing moves.

## Working with two monitors
~ second screen dual display where is the window multiple
A screenshot may show both monitors next to each other. The top bar and dock are on the main one. A new window usually opens on the monitor with the pointer or the active window. If an app seems not to open, look at the other monitor. super+p chooses mirror, extend or one screen; arrangement: gnome-control-center display.

## Move or resize a window
~ drag position reposition size
Hold super and drag anywhere inside a window to move it. alt+f7 moves and alt+f8 resizes with the arrow keys; Enter to finish, Esc to cancel. A maximised or tiled window must be restored first (super+down) to resize by its edges.

## Workspaces
~ virtual desktop switch workspace move window to other workspace
super+page_down next workspace (right), super+page_up previous. With shift added the window comes along: super+shift+page_down / page_up. super+home first, super+end last. They are created as needed: there is always one empty at the end. Workspaces change on the main monitor only; windows on the second monitor stay.

## Quick settings (system menu)
~ wifi wi-fi bluetooth volume sound brightness dark mode night light power airplane battery system menu top right
Press super+s or click the icons at the right end of the top bar. Inside: volume and brightness sliders, tiles for Wi-Fi, Bluetooth, power mode, Night Light, dark style, Do Not Disturb, airplane mode (only what this laptop has). Clicking a tile turns it on or off; the arrow on a tile opens its list (for example the Wi-Fi networks). Icons along the top: screenshot, settings (gear), lock, power. Esc closes.

## Change the sound volume or mute it
~ turn volume up down louder quieter audio output speaker headphones microphone
super+s and drag the volume slider; the arrow next to it chooses speakers or headphones; the speaker icon mutes. By command: wpctl set-volume @DEFAULT_AUDIO_SINK@ 40% and wpctl set-mute @DEFAULT_AUDIO_SINK@ toggle. Per-app volume: gnome-control-center sound.

## Notifications and calendar
~ message list do not disturb clear notification popup
super+v (or click the clock) opens the notification list and calendar; music controls appear there too. "Clear" empties it. Do Not Disturb is a tile in quick settings (super+s). super+n goes to the notification banner on screen. Esc closes. Banners at the top centre vanish after a few seconds and may cover a window's title bar.

## Take a screenshot
~ capture area region selection screen window print screen picture record video screencast
1. Press print. The screenshot tool opens with Selection, Screen and Window buttons (keys s, c, w).
2. For an area choose Selection and drag the frame's corners. For a window click it.
3. Press Enter or click the round button.
At once, without the tool: shift+print whole screen, alt+print current window. The picture goes to the clipboard and to Pictures/Screenshots. Video: ctrl+shift+alt+r opens the tool in recording mode; stop with the red mark in the top bar.

## Lock the screen, log out, shut down, restart, suspend
~ power off reboot sleep
super+l locks: then only the user can unlock it, so do not lock during a task. ctrl+alt+delete opens log out. Power button in quick settings (super+s, top right) has Suspend, Restart, Power Off, Log Out. Ask the user before any of these.

## Icons on the desktop
~ desktop files folder wallpaper right click new folder home
Press super+d to hide all windows and see the desktop; press it again to bring them back. Double-click opens an icon, right-click gives its menu. Right-click on empty wallpaper: New Folder, Paste, Change Background, Display Settings. The files are in the Desktop folder, so the file tools work too and are more reliable.

## Dock: use and add apps
~ pin favourite launcher taskbar icons right click new window trash
Click an icon to open or focus the app; middle-click or shift+click opens a new window; right-click shows its windows, actions and "Pin to Dock" / "Unpin". super+q shows the dock when it is hidden and numbers its icons. Dock look and place: gnome-control-center ubuntu.

## Open and save dialogs (file chooser)
~ choose file browse upload attach save as folder path file picker
1. Press ctrl+l, or type /, to get a line for the path. Type the folder's path, for example ~/Documents, press Enter, then double-click the file. Typing the start of its name searches for it.
2. Saving: the name box at the top is ready; type the name and pick the folder with ctrl+l. Then Enter or "Save".
The sidebar has Home, Documents, Downloads. If the wanted file is missing, check the file type list at the bottom. "Replace?" means the file exists: ask the user before overwriting.

## Header bar, hamburger menu, and where buttons are in GNOME apps
~ gtk gtk4 menu three lines main menu primary menu no menu bar file edit view header
GNOME apps have no File / Edit / View menus. Everything is in the header bar at the top of the window: a back arrow or + at the left, a magnifier for search, a three-line button (main menu) or three dots near the right. f10 opens the main menu. ctrl+comma opens Preferences, ctrl+question the list of shortcuts (hold ctrl+shift and the ? key), f1 help. In narrow windows the sidebar hides: use the sidebar button or widen the window.

## Use a window with the keyboard
~ focus button press without mouse navigate menu context menu
Tab and shift+tab move between controls, arrows inside a list, space presses the focused button or ticks a box, Enter confirms, Esc cancels. shift+f10 opens the right-click menu. alt+down opens a drop-down list. alt+space opens the window menu.

## Copy, paste, undo, select
~ clipboard cut text
ctrl+c copy, ctrl+x cut, ctrl+v paste, ctrl+z undo, ctrl+a select all. In the terminal: ctrl+shift+c and ctrl+shift+v. ctrl+shift+v pastes without formatting in most browsers. ctrl+semicolon opens the emoji picker in GTK apps.

## "Not responding" and frozen windows
~ frozen hung app force quit crashed stuck
A window that hangs shows "is not responding" with Force Quit and Wait. Choose Wait first. Otherwise force quit loses unsaved work: ask the user. Check load with the Resources app.

## Password and permission windows
~ authentication required sudo admin password prompt permission allow
"Authentication required" asks for the user's password. Never type it: tell the user and wait. App permission windows (snap prompts: "allow access to ...") are also the user's choice. Everything else is blocked until the window is closed; Esc cancels.

<!-- Checked against: installed GNOME Help 50 (/usr/share/help/C/gnome-help: shell-keyboard-shortcuts, shell-windows-tiled, screen-shot-record, shell-workspaces-switch, shell-notifications, keyboard-nav, tips-specialchars); GNOME Shell 50.1's own code (screenshot keys, Do Not Disturb tile, Force Quit dialog, dock and desktop icon menus); live gsettings of wm.keybindings, shell.keybindings, media-keys, mutter, tiling-assistant, dash-to-dock, ding on this machine. The tiling popup is the tiling-assistant setting enable-tiling-popup. -->
