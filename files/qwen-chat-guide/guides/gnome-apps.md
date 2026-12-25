app: terminal
name: Terminal (Ptyxis)
names: ptyxis, org.gnome.ptyxis, gnome-terminal, console, shell, command line, bash

## Essentials
~ recognise layout overview basics
Dark window with a text prompt. The run_command tool is better for running commands and reading the output; open the terminal only when the user should see it.
Keys: ctrl+alt+t open, ctrl+shift+t new tab, ctrl+shift+w close tab, ctrl+shift+c copy, ctrl+shift+v paste, ctrl+c stop the running command, ctrl+l clear, ctrl+shift+f search, alt+1..9 tab.
Trap: ctrl+c does not copy, it stops programs.

## Tabs, copy, paste, search in the terminal
~ new tab switch tab clipboard find text zoom
ctrl+shift+t new tab, ctrl+page_down / ctrl+page_up next / previous tab, alt+1 to alt+9 by number, ctrl+shift+o overview of tabs, ctrl+shift+n new window. Copy ctrl+shift+c, paste ctrl+shift+v, select all ctrl+shift+a. Search ctrl+shift+f. Text size ctrl+plus / ctrl+minus / ctrl+0. Settings ctrl+comma.

## Stop a program, leave a pager or editor
~ stuck exit quit less man vim nano sudo password
ctrl+c stops, ctrl+d ends the shell or input, q leaves less and man pages, Esc then :q! Enter leaves vim without saving, ctrl+x leaves nano. If it asks for the sudo password, stop: that is for the user.

app: text-editor
name: Text Editor
names: gnome-text-editor, org.gnome.texteditor, gedit, notepad, notes, txt

## Essentials
~ recognise layout overview basics
Plain editor: Open button at the top left, tabs, three-line menu at the right.
Keys: ctrl+t new document, ctrl+o open, ctrl+k find a recent document by name, ctrl+s save, ctrl+shift+s save as, ctrl+f find, ctrl+h replace, ctrl+i go to line, ctrl+w close tab, ctrl+comma preferences.
Trap: old unsaved documents come back on start; press ctrl+t for an empty one before typing. For writing files the file tools are quicker.

## Find and replace, go to line, wrap
~ search text line number word wrap
ctrl+f find, Enter next match, Esc close. ctrl+h find and replace. ctrl+i then a number goes to that line. alt+w switches line wrapping.

app: papers
name: Document Viewer (Papers)
names: papers, org.gnome.papers, evince, pdf viewer, pdf reader, document viewer, pdf

## Essentials
~ recognise layout overview basics
Shows PDFs: page number box and search in the header bar, side pane with thumbnails at the left.
Keys: ctrl+f find, ctrl+page_down / ctrl+page_up next / previous page, f9 side pane, f5 slideshow, f11 full screen, ctrl+o open.
Traps: it cannot change the text of a PDF (use LibreOffice Draw). Scanned PDFs cannot be searched.

## Go to a page, find text, zoom
~ page number jump search bigger rotate night mode dual page
Click the page number in the header bar, type the number, Enter. ctrl+f, type, Enter for the next match. The zoom box in the header bar sets the size. The three-line menu has Night Mode, Dual Page, Rotate, Print and Present as Slideshow.

## Fill in a form, add notes and bookmarks
~ annotate highlight comment form sign bookmark
Click a form field and type; save a copy to keep the entries. Notes and highlights: the annotate button in the header bar. Bookmarks: side pane (f9) > Bookmarks > +.

app: loupe
name: Image Viewer (Loupe)
names: loupe, org.gnome.loupe, eog, image viewer, photo viewer, picture

## Essentials
~ recognise layout overview basics zoom rotate next previous delete
Shows one picture. left / right go through the pictures of the folder, scroll to zoom, double-click for full screen, drag to move. Buttons at the lower edge appear when the pointer moves. The bin button moves the picture to Trash (Undo follows), the i button shows size and camera data. The menu has rotate, print, set as background, and the edit button crops.

app: showtime
name: Video Player (Showtime)
names: showtime, org.gnome.showtime, totem, videos, movie player, video, mpv

## Essentials
~ recognise layout overview basics play pause subtitles volume seek full screen
Keys: ctrl+o open a video, space play/pause, left / right 10 seconds back / forward, up / down volume, m mute, f or f11 full screen, Esc leave it, ctrl+alt+s screenshot, q close.
The controls appear when the pointer moves. Subtitles, language, speed, repeat and rotate are in the options button (or shift+f10).

app: calculator
name: Calculator
names: gnome-calculator, org.gnome.calculator, calc app

## Essentials
~ recognise layout overview basics convert units mode
Type the sum on the keyboard and press Enter; Esc clears; ctrl+c copies the result. The mode button at the top changes Basic, Advanced, Financial, Programming, Conversion (units and currencies). ctrl+r root, ctrl+2 square, ctrl+p pi.
Quicker without the app: press super and type the sum, or run_command gnome-calculator -s "12*7.5".

app: calendar
name: Calendar
names: gnome-calendar, org.gnome.calendar, appointments, events

## Essentials
~ recognise layout overview basics add event appointment week month today
Keys: ctrl+n new event, alt+1 month view, alt+2 week view, ctrl+t today, alt+left / alt+right back / forward, ctrl+f search, f9 sidebar.

## Add an event
~ create appointment meeting reminder new
ctrl+n, type the title, set the start and end date and time, choose reminders, then "Add" or "Done". Or click the day in the month view and type the title. Click an event to edit or delete it.

app: clocks
name: Clocks
names: gnome-clocks, org.gnome.clocks, alarm, timer, stopwatch, world clock

## Essentials
~ recognise layout overview basics set timer alarm stopwatch countdown world
Four pages: alt+1 World, alt+2 Alarms, alt+3 Stopwatch, alt+4 Timer. ctrl+n adds a world clock, alarm or timer on the current page.
Timer: alt+4, choose a quick time (1 m to 1 h) or set hours, minutes, seconds, then Start. Alarm: alt+2, "Add Alarm…", time, days, "Add". Alarms ring only while the laptop is awake.

app: disks
name: Disks
names: gnome-disks, gnome-disk-utility, org.gnome.diskutility, disk utility, format usb

## Essentials
~ recognise layout overview basics format mount usb partition health
Drives at the left, the selected drive with its partitions at the right. Play button mounts, stop button unmounts, gears button has more. Drive health: three-dot menu > "SMART Data & Self-Tests…".
Danger: "Format" and "Restore Disk Image" erase data for good. Never click them without the user's clear yes and the exact drive name. For free space use the command df -h or the app Disk Usage Analyzer.

app: resources
name: Resources
names: net.nokyan.resources, system monitor, task manager, process manager, gnome-system-monitor

## Essentials
~ recognise layout overview basics cpu gpu memory ram processes kill app end process temperature
Left list: Apps, Processes, Processor, Memory, GPU, drives, network, battery. Click one for its graphs.
Keys: ctrl+f search, ctrl+e or Delete end the selected app, ctrl+k force quit it, ctrl+i details.
Ending an app loses unsaved work: ask the user first. For numbers the commands ps, free -h and nvidia-smi are quicker.

app: baobab
name: Disk Usage Analyzer
names: baobab, org.gnome.baobab, disk usage, disk space

## Essentials
~ recognise layout overview basics full disk what takes space
Click a drive or folder to scan; the largest folders are listed first. Command instead: du -h --max-depth=1 FOLDER | sort -h.

<!-- Checked against files on this machine: gsettings org.gnome.Ptyxis.Shortcuts; shortcuts dialogs and window labels in the installed gnome-text-editor, gnome-calculator, gnome-calendar, gnome-clocks, gnome-disks, resources, showtime (plus its Python source for the keys); installed help of Papers and Image Viewer. The user can change Ptyxis shortcuts; the live list is indexed separately. vim, nano and less keys are standard. -->
