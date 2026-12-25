app: files
name: Files (file manager)
names: nautilus, org.gnome.nautilus, file manager, file browser, gnome files, folders, folder

## Essentials
~ recognise layout overview basics
GNOME Files: sidebar at the left (Home, Starred, Trash, folders), folder path in the header bar, magnifier for search.
Keys: ctrl+l type a path, alt+up parent folder, alt+left back, Enter open, ctrl+f search here, ctrl+shift+f search everywhere, ctrl+h hidden files, f2 rename, Delete to trash, ctrl+shift+n new folder, ctrl+1 list, ctrl+2 grid.
Trap: a single click only selects; open with a double-click or Enter. To move or read files the file tools are quicker.

## Go to a folder or open a path
~ open folder location address path navigate directory downloads documents home
Quickest: run_command nautilus /full/path (or nautilus --select FILE to show one file). In the window: ctrl+l, type the path (~ is the home folder), Enter. alt+home goes home, alt+up one folder up.

## Find a file
~ search look for file by name
ctrl+f searches the current folder and below; ctrl+shift+f everywhere. Just typing letters also starts a search. Esc ends it. The filter button beside the search box narrows by date and type.

## Copy, move, rename, delete
~ cut paste trash remove restore duplicate rename file
Select, then ctrl+c or ctrl+x, go to the target folder, ctrl+v. f2 renames, Enter confirms. Delete moves to Trash (ctrl+z undoes it). shift+Delete removes for good: ask the user first. ctrl+a selects all, ctrl+click adds single files, ctrl+s selects by pattern such as *.pdf.

## New folder, compress, extract, properties
~ create folder zip archive unzip details size open with
ctrl+shift+n new folder. Right-click a file: "Open With…", "Compress…", "Extract", "Copy to…", "Move to…", "Properties" (alt+Enter). Right-click an empty place for "New Folder…" and "Open in Terminal" / "Open in Console".

## Tabs, view and hidden files
~ list view grid view icons sort hidden dotfiles new tab
ctrl+t new tab, ctrl+w close, ctrl+page_down / page_up next / previous tab. ctrl+1 list view, ctrl+2 grid view, ctrl+h shows hidden files, ctrl+plus / minus icon size, f5 reload. Sorting: arrow next to the view button.

## USB sticks and drives
~ eject unmount usb external drive removable
They appear in the sidebar under the folders. Click the eject sign beside the name before unplugging.

<!-- Checked against: the shortcuts dialog and menus inside the installed Nautilus 50 (gresource), nautilus --help, GNOME Help "Search for files". -->
