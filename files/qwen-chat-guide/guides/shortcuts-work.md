<!-- Default Linux/Windows shortcuts of popular apps and sites. Where a site or version differs, "?" or the app's own shortcut list is right. -->

app: vscode
name: Visual Studio Code
names: vs code, vscode, code editor, com.visualstudio.code, cursor, vscodium

## Essentials
~ recognise layout shortcuts keys overview
Left: icons for Explorer, Search, Source Control. Middle: the code. Bottom: terminal and status bar.
Keys: ctrl+shift+p all commands, ctrl+p open file, ctrl+shift+f search in all files, ctrl+` terminal, ctrl+b side bar, ctrl+s save, ctrl+/ comment line, f5 run and debug.
Trap: many keys act only when the editor has the focus: ctrl+1 puts it there.
Checked for VS Code itself; Cursor and VSCodium may differ.

## All shortcuts for files, tabs and windows
~ keyboard shortcuts hotkeys file open close tab switch split save
ctrl+n new file, ctrl+o open, ctrl+k then ctrl+o open folder, ctrl+r recent folders, ctrl+s save, ctrl+shift+s save as, ctrl+w close tab, ctrl+k then ctrl+w close all tabs, ctrl+shift+t reopen tab, ctrl+tab switch tab, ctrl+pagedown / ctrl+pageup next / previous tab, ctrl+\ split editor, ctrl+1 / 2 / 3 go to editor group, ctrl+shift+n new window, ctrl+shift+w close window, ctrl+, settings, ctrl+k then ctrl+s list of all shortcuts, ctrl+k then z zen mode, ctrl+= / ctrl+- zoom, ctrl+q quit.

## All shortcuts for editing code
~ keyboard shortcuts hotkeys edit line move copy delete multi cursor format rename indent
alt+up / alt+down move line, ctrl+shift+k delete line, ctrl+enter line below, ctrl+shift+enter line above, ctrl+] / ctrl+[ indent / outdent, ctrl+/ line comment, ctrl+shift+a block comment, ctrl+d select next same word, ctrl+shift+l select all same words, ctrl+l select line, shift+alt+up / shift+alt+down another cursor above / below, ctrl+u undo cursor, f2 rename symbol, ctrl+space suggestions, ctrl+. quick fix, ctrl+shift+i format file, ctrl+k then ctrl+f format selection, alt+z word wrap, ctrl+z undo, ctrl+shift+z or ctrl+y redo.
Trap: shift+alt+up / down copies a line only on Windows; on Linux it adds cursors. The Linux keys for copying a line, ctrl+shift+alt+up / down, are also a GNOME workspace shortcut, so use ctrl+shift+p and type copy line down.

## All shortcuts for finding and moving
~ keyboard shortcuts hotkeys search replace go to line definition symbol
ctrl+f find, ctrl+h replace, f3 / shift+f3 next / previous, ctrl+shift+f find in files, ctrl+shift+h replace in files, ctrl+g go to line, ctrl+shift+o symbol in file, ctrl+t symbol in project, f12 definition, ctrl+shift+f10 peek definition, shift+f12 references, ctrl+alt+- back, ctrl+shift+- forward, ctrl+shift+\ matching bracket, ctrl+shift+m problems, f8 / shift+f8 next / previous problem, ctrl+home / ctrl+end start / end of file.

## All shortcuts for panels, terminal and debugging
~ keyboard shortcuts hotkeys side bar explorer git terminal debug breakpoint
ctrl+shift+e explorer, ctrl+shift+g source control, ctrl+shift+d debug, ctrl+shift+x extensions, ctrl+j panel, ctrl+` terminal, ctrl+shift+` new terminal, ctrl+shift+c / ctrl+shift+v copy / paste in the terminal, ctrl+shift+v markdown preview in the editor, ctrl+shift+b build, f9 breakpoint, f5 start or continue, ctrl+f5 run without debugging, shift+f5 stop, f10 step over, f11 step into, shift+f11 step out.

<!-- Checked against: Microsoft vscode-docs, default keybindings for Linux (doc.keybindings.linux.json, main branch, December 2026); GNOME conflicts from the Ubuntu 26.04 desktop settings -->

app: jetbrains
name: JetBrains IDEs and Android Studio
names: intellij, intellij idea, pycharm, webstorm, clion, android studio, rider, goland

## Essentials
~ all shortcuts keys hotkeys overview
Press shift twice: search everything. ctrl+shift+a find action, ctrl+e recent files, ctrl+n class, ctrl+shift+n file, ctrl+shift+f find in files, ctrl+b definition, shift+f6 rename, alt+enter fix, ctrl+alt+l format, ctrl+/ comment, ctrl+d duplicate line, ctrl+y delete line, ctrl+w grow selection, shift+f10 run, shift+f9 debug, alt+1 project, alt+f12 terminal, ctrl+k commit, ctrl+shift+k push, ctrl+alt+s settings.
Trap: on GNOME alt+f7 moves the window, so find usages is shift+alt+7. ctrl+y deletes a line; redo is ctrl+shift+z.

## All shortcuts for editing code
~ keyboard shortcuts hotkeys edit line move select comment refactor extract generate undo
ctrl+z undo, ctrl+shift+z redo, ctrl+space completion, ctrl+shift+enter complete statement, ctrl+p parameters, ctrl+q documentation, alt+insert generate, ctrl+shift+/ block comment, ctrl+shift+up / ctrl+shift+down move statement, ctrl+shift+j join lines, shift+enter new line below, ctrl+shift+w shrink selection, alt+j select next same word, ctrl+shift+v paste from history, ctrl+alt+o tidy imports, ctrl+alt+v extract variable, ctrl+alt+m extract method, ctrl+alt+n inline, f6 move, ctrl+f6 change signature, ctrl+alt+shift+b surround with.

## All shortcuts for finding and moving
~ keyboard shortcuts hotkeys search replace go to line tab back forward error
ctrl+f find, ctrl+r replace, ctrl+shift+r replace in files, f3 / shift+f3 next / previous, ctrl+g go to line, ctrl+f12 file structure, ctrl+alt+shift+n symbol, ctrl+alt+b implementation, ctrl+u super method, shift+alt+left / shift+alt+right back / forward on GNOME, ctrl+shift+backspace last edit, f2 / shift+f2 next / previous error, alt+left / alt+right previous / next tab, ctrl+f4 close tab, ctrl+tab switcher, esc back to the editor.

## All shortcuts for running, debugging and tool windows
~ keyboard shortcuts hotkeys run debug breakpoint step build git window panel
ctrl+f9 build, shift+f10 run, shift+f9 debug, ctrl+f2 stop, ctrl+f8 breakpoint, f8 step over, f7 step into, shift+f8 step out, f9 continue, shift+alt+8 evaluate on GNOME, shift+alt+9 run to cursor, ctrl+t update project from git, alt+4 run window, alt+5 debug window, alt+7 structure, alt+9 version control, shift+esc hide the tool window, ctrl+shift+f12 only the editor.
Trap: never press ctrl+alt with an f key on Linux, it switches to a text console.

<!-- Checked against: JetBrains intellij-community keymaps $default, Default for XWin and Default for GNOME (master, December 2026; GNOME keymap is the default on GNOME); JetBrains IntelliJ IDEA keymap page; Android Studio keyboard shortcuts page -->

app: obsidian
name: Obsidian
names: md.obsidian.obsidian

## Essentials
~ all shortcuts keys hotkeys note link search
ctrl+p all commands, ctrl+o open note, ctrl+n new note, ctrl+t new tab, ctrl+shift+f search all notes, ctrl+f find in note, ctrl+e reading / editing, ctrl+click follow link, ctrl+b bold, ctrl+; add property, ctrl+z undo, ctrl+shift+z or ctrl+y redo, ctrl+shift+t reopen closed tab.
For anything else, such as graph view, settings or ticking a task, press ctrl+p and type its name; the list also shows its key.

## All shortcuts for tabs and text
~ keyboard shortcuts hotkeys tab switch paste delete line cursor
ctrl+tab / ctrl+shift+tab next / previous tab, ctrl+1 to ctrl+8 that tab, ctrl+9 last tab, ctrl+enter in the ctrl+o list opens the note in a new tab, ctrl+shift+v paste without formatting, ctrl+shift+k delete line, ctrl+backspace / ctrl+delete delete previous / next word, ctrl+home / ctrl+end start / end of note, alt+click another cursor, ctrl+a select all.

<!-- Checked against: Obsidian Help source (obsidianmd/obsidian-help, master, December 2026): Editing shortcuts, Tabs, Command palette, Quick switcher, Search, Views and editing mode, Properties -->

app: gimp
name: GIMP
names: gimp, org.gimp.gimp, photo editor

## Essentials
~ all shortcuts keys hotkeys tools layer select brush zoom export
/ search all commands. Tools: r rectangle select, e ellipse, f free select, u fuzzy select, shift+c crop, m move, shift+s scale, shift+r rotate, p brush, shift+e eraser, shift+b fill, o colour picker, t text. x swap colours, d default colours, [ / ] brush size. ctrl+a all, ctrl+shift+a none, ctrl+z / ctrl+y undo / redo, plus / minus zoom, 1 zoom 100 %, ctrl+shift+j fit window, ctrl+s save project, ctrl+shift+e export picture.
Trap: ctrl+s writes only GIMP's own xcf format; for png or jpg use export. Single keys type letters while the text tool is editing.

## All shortcuts for tools
~ keyboard shortcuts hotkeys tool brush paint select transform retouch
shift+o select by colour, i scissors select, b paths, q align, z zoom, shift+m measure, shift+t unified transform, shift+f flip, shift+p perspective, shift+h shear, w warp, n pencil, a airbrush, k ink, y mypaint brush, g gradient, c clone, h heal, s smudge, shift+u blur / sharpen, shift+d dodge / burn, shift+x last tool.

## All shortcuts for files, layers, selection and view
~ keyboard shortcuts hotkeys new open close layer duplicate merge invert fill fullscreen
ctrl+n new image, ctrl+o open, ctrl+alt+o open as layers, ctrl+shift+s save as, ctrl+e export again, ctrl+w close, ctrl+q quit, ctrl+x / ctrl+c / ctrl+v cut / copy / paste, ctrl+shift+v paste as new image, ctrl+alt+v paste in place, delete clear, ctrl+, fill with foreground colour, ctrl+. fill with background colour, ctrl+i invert selection, ctrl+shift+n new layer, ctrl+shift+d duplicate layer, ctrl+d duplicate image, ctrl+m merge visible layers, ctrl+h anchor floating layer, ctrl+l layers panel, f11 full screen.

<!-- Checked against: GIMP source, branch gimp-3-2 (app/actions and app/tools), GIMP 3.2 -->

app: inkscape
name: Inkscape
names: org.inkscape.inkscape, vector drawing

## Essentials
~ all shortcuts keys hotkeys tools path group align
? search all commands. s select, n nodes, r rectangle, e ellipse, * star, b pen, p pencil, t text, g gradient, d colour picker, ctrl+g group, ctrl+shift+g ungroup, ctrl+shift+f fill and stroke, ctrl+shift+a align, ctrl+shift+c object to path, ctrl+plus union, ctrl+minus difference, pageup / pagedown raise / lower, ctrl+d duplicate, ctrl+z undo, ctrl+shift+z redo, 1 zoom 100 %, 3 zoom to selection, 4 zoom to drawing, 5 zoom to page, ctrl+s save, ctrl+shift+e export.
Trap: single keys type letters while the text tool is editing.

## All shortcuts for objects and paths
~ keyboard shortcuts hotkeys path combine clone flip rotate clip layer paste select
ctrl+a select all, esc select none, ctrl+c / ctrl+v copy / paste, ctrl+shift+v paste style, ctrl+alt+v paste in place, home / end to the top / bottom, h flip left-right, v flip up-down, ctrl+] / ctrl+[ rotate 90 degrees, ctrl+* intersection, ctrl+/ division, ctrl+k combine, ctrl+shift+k break apart, ctrl+l simplify, ctrl+alt+c stroke to path, alt+d clone, ctrl+m clip, alt+m release clip, ctrl+shift+r fit page to selection, ctrl+shift+n new layer.

## All shortcuts for files, panels and view
~ keyboard shortcuts hotkeys open import dialog document preferences zoom grid
ctrl+n new, ctrl+o open, ctrl+i import, ctrl+shift+s save as, ctrl+w close, ctrl+shift+l layers and objects, ctrl+shift+t text panel, ctrl+shift+m transform, ctrl+shift+d document properties, ctrl+shift+p preferences, ctrl+shift+x xml editor, ctrl+f find, f12 show or hide panels, plus / minus zoom, # grid, z zoom tool, m measure, i spiral, u paint bucket, shift+e eraser, f11 full screen.

<!-- Checked against: Inkscape source, share/keys/inkscape.xml, branch 1.4.x, Inkscape 1.4 -->

app: blender
name: Blender
names: org.blender.blender, 3d

## Essentials
~ all shortcuts keys hotkeys move rotate scale extrude view render
f3 search all commands. The pointer must be over the area you mean. g move, r rotate, s scale, then x / y / z for one axis and a number, enter confirms. tab edit mode, a all, alt+a none, b box select, shift+a add, x delete, shift+d duplicate, h hide, alt+h show, numpad 1 / 3 / 7 front / right / top, numpad 0 camera, numpad . to the selection, home show all, z shading menu, space play, n side panel, t tools, f12 render picture, ctrl+s save, ctrl+z undo, ctrl+shift+z redo.

## All shortcuts for edit mode
~ keyboard shortcuts hotkeys mesh points edges faces extrude bevel loop cut knife
1 / 2 / 3 points / edges / faces, l select linked under the pointer, ctrl+l select linked, ctrl+i invert selection, e extrude, i inset, ctrl+b bevel, ctrl+r loop cut, k knife, f make edge or face, alt+f fill, m merge, alt+m split, p separate, j connect points, v rip, u uv menu, ctrl+x dissolve, shift+n recalculate normals.

## All shortcuts for objects, animation and view
~ keyboard shortcuts hotkeys object apply join parent collection keyframe timeline window
ctrl+a apply, ctrl+j join, ctrl+p set parent, alt+p clear parent, alt+g / alt+r / alt+s reset place / rotation / scale, m move to collection, shift+s snap menu, i insert keyframe, alt+i delete keyframe, left / right one frame, up / down previous / next keyframe, ctrl+f12 render animation, f11 show render, numpad 5 perspective, numpad / only the selection, alt+z see-through, ctrl+tab mode menu, ctrl+space enlarge area, f9 change the last action, f2 rename, ctrl+, preferences, ctrl+n new, ctrl+o open, ctrl+shift+s save as, ctrl+q quit.

<!-- Checked against: Blender source, default keymap blender_default.py and Blender.py, branch blender-v5.0-release, Blender 5.0 -->

app: vim
name: Vim
names: vi, neovim, nvim, gvim

## Essentials
~ all shortcuts keys hotkeys quit save insert copy paste delete search
esc normal mode, where the keys below work. i write before, a write after, o new line below. Type :w save, :q quit, :wq save and quit, :q! quit without saving, then enter. h j k l move, w / b word, 0 / $ line start / end, gg / shift+g file start / end, :12 line 12, x delete letter, dd delete line, yy copy line, p paste, u undo, ctrl+r redo, v select, shift+v select lines, ciw change word, /text then enter search, n / shift+n next / previous, :%s/old/new/g replace all, >> indent.

## More keys for moving, editing and windows
~ keyboard shortcuts hotkeys scroll split window tab block repeat macro
ctrl+f / ctrl+b page down / up, ctrl+d / ctrl+u half page down / up, % matching bracket, { / } paragraph, ctrl+o / ctrl+i back / forward, zz centre the line, shift+i / shift+a write at line start / end, shift+o new line above, cc change line, shift+d delete to line end, shift+j join lines, r replace one letter, . repeat, ctrl+v block select, << outdent, :e name open file, :split and :vsplit split, ctrl+w then h / j / k / l go to window, ctrl+w then c close window, :tabnew new tab, gt next tab, :noh clear search marks.

<!-- Checked against: Vim 9.1 documentation (index.txt, quickref.txt at v9.1.2141) -->

app: nano
name: nano
names: gnu nano

## Essentials
~ all shortcuts keys hotkeys quit save search
ctrl+s save, ctrl+o then enter save as, ctrl+x leave, ctrl+w or ctrl+f search, alt+w next match, ctrl+\ or alt+r replace, ctrl+k cut line, ctrl+u paste, alt+6 copy, alt+a start marking, alt+u undo, alt+e redo, alt+g go to line, ctrl+g help, ctrl+c cancel a question or show the position.
Trap: ctrl+v is page down and ctrl+z does not undo. To paste from another app use the terminal's ctrl+shift+v.

## More keys for moving and editing
~ keyboard shortcuts hotkeys start end page word comment indent line numbers
ctrl+a / ctrl+e line start / end, ctrl+y / ctrl+v page up / down, alt+\ / alt+/ file start / end, ctrl+left / ctrl+right word, alt+q previous match, alt+3 comment, alt+} / alt+{ indent / outdent, ctrl+] complete word, alt+n line numbers, alt+s soft wrap, ctrl+r insert file, alt+, / alt+. previous / next open file, alt+t cut to the end of the file.

<!-- Checked against: GNU nano 8.7.1 source (src/global.c) and the nano manual installed with Ubuntu 26.04 -->

app: shell
name: Bash command line and tmux
names: bash, command line, prompt, tmux, zsh

## Essentials
~ all shortcuts keys hotkeys history clear cancel line edit
ctrl+c stop, ctrl+d end or leave, ctrl+z pause (fg goes on), ctrl+l clear, ctrl+r search history, up / down history, tab complete, ctrl+a / ctrl+e start / end, alt+b / alt+f word back / on, ctrl+u delete to start, ctrl+k to end, ctrl+w word before, alt+d word after, ctrl+y put back, alt+. last argument, ctrl+_ undo, ctrl+x then ctrl+e edit in the editor, !! last command. In the Ubuntu terminal window copy is ctrl+shift+c, paste ctrl+shift+v, find ctrl+shift+f, new tab ctrl+shift+t, close tab ctrl+shift+w.
Checked for bash; zsh may differ.

## tmux
~ split pane window session detach
First ctrl+b, then: c new window, n / p next / previous, 0-9 window, w list of windows, s list of sessions, % split left-right, " split top-bottom, arrow keys move, o next pane, z zoom, x close pane, & close window, d leave it running, [ scroll (q ends), ] paste, , rename window, $ rename session, space next layout, ctrl+arrow keys resize, ? all keys. tmux attach goes back in.

<!-- Checked against: bash 5.3 manual page; tmux 3.6a source (key-bindings.c); Ptyxis settings of Ubuntu 26.04 -->

app: krita
name: Krita
names: org.kde.krita, digital painting, drawing app

## Essentials
~ all shortcuts keys hotkeys brush eraser layer colour zoom select
ctrl+enter search all actions. b brush, e eraser on / off, [ / ] brush size, i / o opacity down / up, k / l colour darker / lighter, x swap colours, d black and white, p colour picker, f fill, g gradient, t move, ctrl+t transform, c crop, ctrl+r rectangle select, j ellipse select, ctrl+a all, ctrl+shift+a none, insert new layer, ctrl+z undo, ctrl+shift+z redo, ctrl+= / ctrl+- zoom, ctrl+0 zoom 100 %, m mirror view, tab only the canvas, ctrl+s save.
Trap: ctrl+y is not redo, it turns soft proofing on.

## All shortcuts for files, layers and filters
~ keyboard shortcuts hotkeys layer duplicate merge group invert levels size canvas
ctrl+n new, ctrl+o open, ctrl+shift+s save as, ctrl+w close, ctrl+q quit, ctrl+shift+n paste as new image, ctrl+j duplicate layer, ctrl+e merge with layer below, ctrl+shift+e flatten image, ctrl+g group, shift+delete remove layer, f2 rename layer, f3 layer properties, pageup / pagedown layer above / below, ctrl+pageup / ctrl+pagedown move layer up / down, ctrl+shift+i invert selection, ctrl+shift+d reselect, shift+backspace fill with foreground colour, ctrl+l levels, ctrl+m curves, ctrl+u hue and saturation, ctrl+i invert colours, ctrl+alt+i scale image, ctrl+alt+c canvas size, ctrl+[ / ctrl+] rotate view, f5 brush editor, f6 brush presets, ctrl+shift+f full screen.

<!-- Checked against: Krita source v6.0.1 (krita.action, kritamenu.action and the tool .action files), Krita 6.0 -->

app: kdenlive
name: Kdenlive
names: org.kde.kdenlive, video editor, video editing

## Essentials
~ all shortcuts keys hotkeys cut clip timeline play render zoom
ctrl+alt+i find action. space play / stop, j / k / l rewind / pause / forward, left / right one frame, shift+left / shift+right one second, home / end clip start / end, ctrl+home / ctrl+end project start / end, shift+r cut clip at the playhead, delete remove clip, s selection tool, x razor tool, m spacer tool, i / o set zone in / out, g add or remove marker, ctrl+z undo, ctrl+shift+z redo, ctrl+s save, ctrl+enter render.

## All shortcuts for the timeline
~ keyboard shortcuts hotkeys group insert overwrite mix track snap subtitle zone
v insert zone, b overwrite zone, shift+delete remove clip and close the gap, shift+x extract zone, z lift zone, u mix clips, ctrl+g group, ctrl+shift+g ungroup, ctrl+shift+r cut all clips, ( / ) set clip start / end to the playhead, shift+g grab clip, alt+left / alt+right previous / next snap point, ctrl+left / ctrl+right previous / next marker, shift+s subtitle, shift+h track off / on, shift+l lock track, a track active, t switch monitor, ctrl+space play zone, p playhead to the pointer, ctrl+a select all, ctrl+c / ctrl+v copy / paste, ctrl+plus / ctrl+minus zoom.

<!-- Checked against: Kdenlive manual 26.12 (Shortcuts page) and Kdenlive source, branch release/25.12 (mainwindow.cpp) -->
