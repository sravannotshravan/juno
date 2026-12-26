<!-- Default Linux / Windows shortcuts of browsers and web apps, checked against the makers' help pages. Not Mac. If a key does nothing, the site's own shortcut list ("?" or ctrl+/) is right. -->

app: brave
name: Brave, Opera, Vivaldi and other Chromium browsers
names: brave, brave browser, opera, vivaldi, chromium browser, com.brave.browser

## Essentials
~ all shortcuts keys hotkeys tab address window private
Same in Brave, Opera and Vivaldi: ctrl+t new tab, ctrl+w CLOSES the tab, ctrl+shift+n private window, ctrl+h history, ctrl+click a link opens it in a background tab.
Same in Brave and Opera: ctrl+n new window, ctrl+shift+t reopen the closed tab, ctrl+tab / ctrl+shift+tab next / previous tab, ctrl+f find, ctrl+g / ctrl+shift+g next / previous match, ctrl+j downloads.

## Brave only
~ brave bookmarks bar developer tools clear data shortcuts settings
ctrl+page_down / ctrl+page_up next / previous tab, ctrl+shift+b bookmarks bar, f12 developer tools, ctrl+shift+delete opens the box to DELETE browsing data. The keys can be changed in Settings > System > Shortcuts.

## Vivaldi only
~ vivaldi quick commands cheat sheet closed tabs
f2 quick commands: type a command, open tab or bookmark, then enter. ctrl+f1 shows all shortcuts. shift+click a link opens it in a new tab in front, ctrl+shift+click in a new window (the other way round from Chrome).

## Opera only
~ opera search tabs settings quit exit extensions
ctrl+space search open and recently closed tabs, ctrl+l address, ctrl+r reload, alt+left / alt+right back / forward, alt+p settings, ctrl+shift+e extensions, ctrl+` previously active tab, f11 full screen, ctrl+plus / ctrl+minus / ctrl+0 zoom. ctrl+shift+x QUITS Opera with all its windows.

<!-- Checked against: Brave Help Center "What keyboard shortcuts can I use in Brave?" (read through search results only, the page refuses automated reading); Opera Help "Shortcuts" and "Features"; Vivaldi Help "Keyboard Shortcuts", "Quick Commands", "Opening and Closing Tabs", "Private Windows" -->

app: browser-all
name: Any browser: complete shortcut list
names: browser, web browser, any browser

## Essentials
~ all shortcuts keys hotkeys chrome edge firefox browser complete list
Same in Chrome, Edge and Firefox: ctrl+l address, ctrl+t new tab, ctrl+w CLOSES the tab, ctrl+shift+t reopen it, ctrl+page_down / ctrl+page_up next / previous tab, ctrl+n new window, ctrl+f find, ctrl+g / ctrl+shift+g next / previous match, ctrl+r or f5 reload, alt+left / alt+right back / forward, ctrl+d bookmark, ctrl+h history, ctrl+p print, ctrl+plus / ctrl+minus / ctrl+0 zoom, f11 full screen.
Different:
Tab by position: Chrome and Edge ctrl+1 to ctrl+8, ctrl+9 last. Firefox alt+1 to alt+8, alt+9 last.
Private window: Chrome and Edge ctrl+shift+n. Firefox ctrl+shift+p.
Downloads: Chrome and Edge ctrl+j. Firefox ctrl+shift+y.
More differences are in "Traps between browsers".

## Traps between browsers
~ firefox chrome edge difference same key other effect wrong quit
ctrl+shift+n: private window in Chrome and Edge; in Firefox it reopens the last closed window.
ctrl+shift+p: private window in Firefox; prints with the system dialog in Edge.
ctrl+shift+y: downloads in Firefox; Collections in Edge.
ctrl+j: downloads in Chrome and Edge; web search in Firefox.
ctrl+q QUITS Firefox with all its windows.
ctrl+shift+a: tab search in Chrome and in new Firefox versions; add-ons page in Firefox 154. In this Edge it opens a tab search that does not switch tabs.
ctrl+tab: next tab in Chrome and Edge; Firefox may go in recently used order, so use ctrl+page_down there.

## Tabs, windows and links
~ close window move tab middle click open link background new window reopen closed tab again
ctrl+t new tab, ctrl+shift+t reopen the tab that was closed last.
ctrl+w CLOSES the tab. ctrl+shift+w CLOSES the whole window with all its tabs, and so does alt+f4.
Move the tab: ctrl+shift+page_up / ctrl+shift+page_down (Chrome, Firefox).
Links (Chrome, Firefox): ctrl+click opens in a background tab, ctrl+shift+click in a new tab in front, shift+click in a new window.
Mute the tab: ctrl+m (Edge, Firefox). Duplicate the tab: ctrl+shift+k (Edge only).

## Page
~ scroll reload cache stop zoom source save caret cursor top bottom
space / shift+space or page_down / page_up one screen down / up, home / end top / bottom, tab / shift+tab next / previous link or field, esc stop loading, ctrl+shift+r reload without the cache, ctrl+s save the page, ctrl+o open a file, ctrl+u page source, f7 caret browsing on or off, f12 developer tools.
Reading view: f9 in Edge, ctrl+alt+r in Firefox.

## Address bar
~ url omnibox suggestion search engine new tab
ctrl+l or alt+d goes to the address and selects it. f6 also does in Chrome and Firefox; in Edge f6 moves between parts of the window, and f4 selects the address.
alt+enter opens what you typed in a new tab. ctrl+enter adds www. and .com. ctrl+k searches the web.
Chrome and Firefox: down to a suggestion, then shift+delete REMOVES it from the list.

## Bookmarks, history, menus, clearing data
~ favorites favourites bookmarks bar library sidebar settings menu delete history cookies
ctrl+d bookmark this page, ctrl+shift+d bookmark all open tabs, ctrl+shift+b show or hide the bookmarks bar, ctrl+shift+o bookmarks manager (Edge: Favorites, Firefox: Library).
ctrl+h opens History (in Firefox a sidebar; ctrl+shift+h is its full history). ctrl+b in Firefox opens the bookmarks sidebar.
ctrl+shift+delete opens the box to DELETE browsing data; nothing goes until it is confirmed there. Ask the user first.
Browser menu: alt+f or alt+e in Chrome and Edge.

<!-- Checked against: Google Chrome Help "Chrome keyboard shortcuts" (Windows & Linux) and "Manage tabs in Chrome"; Microsoft Support "Keyboard shortcuts in Microsoft Edge"; Mozilla Support "Keyboard shortcuts", "Mouse shortcuts" and "Address bar autocomplete" (through search results only) and Mozilla's Firefox source for Linux, browser-sets.inc.xhtml and browserSets.ftl, versions 154 and release. alt+enter in Edge from edge.md, ctrl+tab order from firefox.md -->

app: gmail
name: Gmail
names: mail.google.com, google mail

## Essentials
~ all shortcuts keys hotkeys compose reply archive search delete send
Single-letter keys work only when turned on: Settings (gear) > See all settings > Keyboard shortcuts on > Save Changes. Do not press them in a text field.
c compose, / search, j / k older / newer conversation, o or enter open, u back to the list, n / p next / previous message in a conversation, r reply, a reply all, f forward, x select, s star, l label, v move to, z undo, ? all shortcuts.
Removes mail from the list: e ARCHIVES, # DELETES, ! REPORTS AS SPAM, m mutes.
ctrl+enter SENDS the mail at once: only after the user has agreed.

## Writing a mail
~ cc bcc link bold format list text size
These work without turning anything on: ctrl+shift+c add cc, ctrl+shift+b add bcc, ctrl+k link, ctrl+b / ctrl+i / ctrl+u bold / italic / underline, ctrl+shift+7 numbers, ctrl+shift+8 bullets, ctrl+shift+9 quote, ctrl+] / ctrl+[ indent more / less, ctrl+\ remove formatting, ctrl+shift+plus / ctrl+shift+minus bigger / smaller text.

## Go to folders, select, mark
~ inbox sent drafts starred all mail unread read important snooze page
Press one key after the other. g then i inbox, g then s starred, g then t sent, g then d drafts, g then a all mail, g then b snoozed, g then l a label, g then n / p next / previous page.
* then a selects all, * then n none, * then u unread, * then r read.
shift+i mark read, shift+u mark unread, plus important, minus not important, b snooze.
] or [ ARCHIVES the conversation and goes to the previous / next one.

<!-- Checked against: Gmail Help "Keyboard shortcuts for Gmail" (Computer) -->

app: google-docs
name: Google Docs, Sheets and Slides
names: docs.google.com, google docs, google sheets, google slides, sheets.google.com

## Essentials
~ all shortcuts keys hotkeys document format heading comment
In all three: ctrl+/ list of shortcuts, alt+/ tool finder (type any command, enter): the surest way. ctrl+z undo, ctrl+b / ctrl+i / ctrl+u bold / italic / underline, ctrl+k link, ctrl+f find, ctrl+h find and replace, ctrl+\ clear formatting, alt+shift+5 strikethrough, ctrl+alt+m comment. Everything is saved by itself.
Docs: ctrl+alt+1 to ctrl+alt+6 heading, ctrl+alt+0 normal text, ctrl+shift+7 / 8 / 9 numbers / bullets / checklist, ctrl+shift+v paste without format, ctrl+enter page break.
Menus in Edge and Firefox: alt+shift+f file, alt+shift+e edit, alt+shift+v view, alt+shift+o format; in Chrome alt without shift. For insert and tools use alt+/ (alt+shift+i can open Edge's feedback box).

## Google Docs: more
~ align indent font size word count suggesting mode footnote spelling history
ctrl+shift+l / e / r / j left / centre / right / justified, ctrl+] / ctrl+[ indent more / less, ctrl+shift+. / ctrl+shift+, bigger / smaller text, ctrl+. / ctrl+, superscript / subscript, ctrl+alt+c / ctrl+alt+v copy / paste formatting, ctrl+shift+c word count, ctrl+alt+x or f7 spelling, ctrl+alt+f footnote, ctrl+y repeat the last action, ctrl+shift+z redo.
ctrl+alt+shift+x suggesting mode, ctrl+alt+shift+z editing mode, ctrl+alt+shift+c viewing mode, ctrl+alt+shift+h version history.

## Google Sheets
~ spreadsheet cell row column filter formula
ctrl+space column, shift+space row, ctrl+a all, ctrl+home / ctrl+end start / end of the sheet, ctrl+d fill down, ctrl+r fill right, ctrl+enter fill the range, ctrl+shift+v paste values only, ctrl+; date, ctrl+shift+; time.
Number format: ctrl+shift+1 decimal, 2 time, 3 date, 4 currency, 5 percent.
Sheets: alt+down / alt+up next / previous sheet, shift+f11 new sheet.
In a formula f4 changes A1 to $A$1; elsewhere f4 is redo. ctrl+~ shows all formulas.
Rows or columns: select them, then ctrl+alt+= INSERTS and ctrl+alt+- DELETES. ctrl+alt+9 hides rows, ctrl+alt+0 hides columns. shift+f2 note.

## Google Slides
~ presentation slide show present
ctrl+m new slide, ctrl+d duplicate, page_down / page_up next / previous slide, delete DELETES the selected slide or object, ctrl+alt+g group, ctrl+alt+shift+g ungroup, ctrl+up / ctrl+down bring forward / send backward, ctrl+shift+up / ctrl+shift+down to front / to back, ctrl+alt+shift+s speaker notes.
In the slide list ctrl+up / ctrl+down moves the slide.
ctrl+f5 present. While presenting: right / left next / previous, a number then enter goes to that slide, home / end first / last, s speaker notes, l laser pointer, b black, w white, esc stops.

<!-- Checked against: Google Docs Editors Help "Keyboard shortcuts for Google Docs", "... Google Sheets", "... Google Slides" (PC shortcuts). Edge counts as "other browsers" for the menu keys -->

app: google-calendar
name: Google Calendar and Drive
names: calendar.google.com, drive.google.com, google drive, google calendar

## Essentials
~ all shortcuts keys hotkeys event day week month file folder
Calendar (only when turned on: Settings > Enable keyboard shortcuts): c new event, e event details, t today, j or n next period, g go to a date, d day, w week, m month, a agenda, / search, esc back to the calendar, ctrl+s save the event, z undo, r refresh, s settings, ? all shortcuts. backspace or delete DELETES the selected event.
Drive: / search, enter open, f2 rename, ctrl+alt+a share, ctrl+alt+s star, ctrl+z undo, ctrl+/ all shortcuts. delete or # REMOVES the selected files.

## Google Drive: more
~ drive new document folder upload move copy link preview details list grid
New (press the first keys, then the letter): alt+c then t document, s spreadsheet, p presentation, f folder, o form, u upload a file, i upload a folder. alt+n opens the create menu.
Selected files: ctrl+enter open in a new tab, ctrl+alt+p preview, ctrl+alt+m move, ctrl+alt+l copy the link, ctrl+x cut, ctrl+shift+v paste, alt+a more actions.
shift+space select, ctrl+a select all, esc clear the selection. alt+v then d details, alt+v then l list or grid.

<!-- Checked against: Google Calendar Help "Use keyboard shortcuts in Google Calendar"; Google Drive Help "Keyboard shortcuts for Google Drive on the web" (Windows/ChromeOS) -->

app: github
name: GitHub
names: github.com

## Essentials
~ all shortcuts keys hotkeys repository file issue pull request search
Letters work only outside text fields, and can be turned off in the accessibility settings.
? all shortcuts on this page, / or s search. In a repository, one key after the other: g then c code, g then i issues, g then p pull requests, g then a actions, g then w wiki, g then g discussions. g then n notifications.
Files: t find a file, l go to a line, w switch branch or tag, y permanent link, b blame, e edit the file, . opens the web editor in this tab, > in a new tab.
In a list of issues: c new issue, o or enter open.
ctrl+enter POSTS the comment you are writing: only after the user has agreed.

## GitHub: writing, issues and lists
~ comment markdown bold link quote label assign reviewer filter notifications done palette
Writing: ctrl+b bold, ctrl+i italic, ctrl+e code, ctrl+k link, ctrl+shift+7 numbers, ctrl+shift+8 bullets, ctrl+shift+. quote, ctrl+shift+p write or preview. r quotes the selected text in a reply.
In an issue or pull request: l label, a assignee, m milestone, q reviewer, x link an issue. In a list: ctrl+/ search box, u author, l label, a assignee, m milestone.
Files changed: t filter files, ctrl+shift+enter SUBMITS a review comment.
Notifications: e marks as done, shift+i read, shift+u unread, shift+m UNSUBSCRIBES.
Command palette, where it is available: ctrl+k, or ctrl+alt+k while writing.

<!-- Checked against: GitHub Docs "Keyboard shortcuts" and "GitHub Command Palette" (Windows/Linux) -->

app: notion
name: Notion
names: notion.so, notion.com

## Essentials
~ all shortcuts keys hotkeys search find jump open page block heading todo
ctrl+p or ctrl+k search or jump to a page, ctrl+f find in the page, / then a word inserts anything (/todo, /h1, /page), ctrl+[ / ctrl+] back / forward.
Turn the line into: ctrl+shift+0 text, 1 to 3 headings, 4 to-do, 5 bullets, 6 numbers, 7 toggle, 8 code, 9 page.
Text selected: ctrl+b / ctrl+i / ctrl+u bold / italic / underline, ctrl+shift+s strikethrough, ctrl+e code, ctrl+k link, ctrl+shift+m comment.
tab / shift+tab indent / outdent, ctrl+enter tick a to-do, open a page or a toggle.
esc selects the block; then backspace or delete DELETES it.

## Notion: blocks and windows
~ move duplicate block menu colour dark mode new page tab toggle desktop app
Block selected: enter edit, ctrl+d duplicate, ctrl+/ change type, colour or move, ctrl+shift+up / ctrl+shift+down move it, shift+up / shift+down select more, ctrl+a select the block the cursor is in. shift+enter line break in a block.
ctrl+alt+t opens or closes all toggles by Notion's list, but Ubuntu opens a terminal with it: do not use it here.
ctrl+shift+l dark or light, ctrl+shift+u up one page level.
Only in the desktop app: ctrl+n new page, ctrl+t new tab, ctrl+shift+n new window. In a browser these keys belong to the browser.

<!-- Checked against: Notion Help Center "Keyboard shortcuts" (Windows and Linux) -->

app: figma
name: Figma
names: figma.com

## Essentials
~ all shortcuts keys hotkeys frame shape text zoom component
ctrl+k actions menu (type any command), ctrl+shift+? shortcut list.
Tools: v move, f frame, r rectangle, o ellipse, l line, shift+l arrow, p pen, t text, h hand (or hold space), k scale, i colour picker, c comment.
Zoom: shift+1 fit all, shift+2 fit the selection, ctrl+plus / ctrl+minus in / out.
ctrl+g group, ctrl+shift+g ungroup, ctrl+alt+g frame around the selection, shift+a auto layout, ctrl+alt+k component, ctrl+d duplicate a frame, ctrl+z undo. delete DELETES the selection.

## Figma: arrange, select, export
~ layer order forward back export image measure distance child parent section
ctrl+] / ctrl+[ forward / backward, ctrl+shift+] / ctrl+shift+[ to front / to back, alt+shift+a remove auto layout.
In a frame: enter selects what is inside, shift+enter the parent, tab / shift+tab the next / previous one.
Hold alt and point at another layer to see the distance. shift+s section, ctrl+shift+k place an image, ctrl+shift+e export, shift+d dev mode.

<!-- Checked against: Figma Learn (Windows keys): "Use Figma products with a keyboard", "Use the actions menu in Figma Design", "Adjust your zoom and view options", "Shape tools", "Explore design files", "Frames in Figma Design", "The difference between frames and groups", "Guide to auto layout", "Create components", "Adjust alignment, rotation, position, and dimensions", "Export static designs", "Measure distances", "Scale layers", "Eyedropper", "Edit vector layers", "Add comments to files" -->

app: maps
name: Google Maps
names: maps.google.com, google maps

## Essentials
~ all shortcuts keys hotkeys zoom move route
Press tab until the map is in focus (a square appears on it). Then: arrow keys move the map, shift+arrow moves it by one square, plus / minus zoom in / out, 1 to 7 opens the place with that number, 9 more places, 8 back to the earlier ones.
ctrl+/ shows all shortcuts. ctrl+plus / ctrl+minus / ctrl+0 enlarge, shrink or reset the whole page, not the map.
Search and routes: click the search box; "Directions" is a button.

<!-- Checked against: Google Maps Help "Accessibility in Google Maps" (Computer) -->

app: outlook-web
name: Outlook on the web
names: outlook web, outlook.com, outlook.live.com, outlook.office.com, outlook on the web, hotmail

## Essentials
~ all shortcuts keys hotkeys mail new reply forward archive delete send search
These are the keys of the "Outlook" set. Another set (Gmail, Yahoo) or none can be chosen: Settings > General > Accessibility > Keyboard shortcuts. ? shows the list that is active. Do not press single letters in a text field.
n new mail, r reply, shift+r reply all, shift+f forward, alt+q search, esc leave the search, shift+enter open the mail in a new window, q mark read, u mark unread, insert flag.
Removes mail: e ARCHIVES, delete DELETES, shift+delete DELETES FOR GOOD.
ctrl+enter SENDS the mail at once: only after the user has agreed.
ctrl+alt+1 mail, ctrl+alt+2 calendar, ctrl+alt+4 people.

## Outlook calendar and people
~ event appointment meeting today day week month view contact
Calendar: n new event, enter open, ctrl+s save, alt+shift+y today, shift+right / shift+left next / previous period, alt+shift+1 day, alt+shift+2 work week, alt+shift+3 week, alt+shift+4 month. delete DELETES the event. ctrl+enter or alt+s SENDS a meeting to the people invited.
People: shift+n new contact, shift+e edit, ctrl+s save, shift+l new contact list. delete DELETES the contact.

<!-- Checked against: Microsoft Support "Keyboard shortcuts for Outlook", tab "Outlook on the web" -->

app: word-web
name: Microsoft Word on the web
names: microsoft word, word online, word web, word for the web, microsoft 365 word, office online

## Essentials
~ all shortcuts keys hotkeys document format find replace comment
alt+q search for any command, then down and enter: the surest way. ctrl+z / ctrl+y undo / redo, ctrl+b / ctrl+i / ctrl+u bold / italic / underline, ctrl+f find, ctrl+h replace (when editing), ctrl+l / ctrl+e / ctrl+r / ctrl+j left / centre / right / justified, ctrl+] / ctrl+[ bigger / smaller text, ctrl+. bullets, ctrl+/ numbers, ctrl+home / ctrl+end start / end, ctrl+a all, ctrl+p print, ctrl+alt+m new comment.
Browser keys stay browser keys: ctrl+w CLOSES the tab, ctrl+o is not Word's Open.

## Word on the web: ribbon and comments
~ ribbon tabs file home insert layout review view access keys post comment
Press alt+. first, then the letter: f file, h home, n insert, a page layout, s references, r review, w view. (Microsoft also names alt+windows key; use alt+. here, the windows key belongs to the desktop.) ctrl+f3 hides or shows the ribbon, ctrl+f6 moves between ribbon and text.
In the comments pane: ctrl+enter POSTS the comment, esc DISCARDS the draft, down / up next / previous comment.

<!-- Checked against: Microsoft Support "Keyboard shortcuts in Word", tab "Web" -->

app: excel-web
name: Microsoft Excel on the web
names: microsoft excel, excel online, excel web, excel for the web, microsoft 365 excel

## Essentials
~ all shortcuts keys hotkeys spreadsheet cell row column formula filter sum
alt+q search for any command: the surest way. ctrl+g go to a cell (type B14, enter), f2 edit the cell, enter / tab finish and go down / right, esc cancel, alt+enter new line in the cell, ctrl+z / ctrl+y undo / redo, ctrl+f find.
ctrl+right / ctrl+left edge of the data, ctrl+home cell A1, ctrl+end last cell, ctrl+space column, shift+space row.
alt+= sum, f4 in a formula changes A1 to $A$1, ctrl+shift+l filter on or off, ctrl+; date, ctrl+shift+; time.
delete CLEARS the cell, backspace CLEARS it and starts editing. ctrl+w CLOSES the workbook.

## Excel on the web: format, rows, sheets
~ number currency percent date insert delete hide row column next sheet table chart
Format: ctrl+1 number format box, ctrl+shift+1 number, 2 time, 3 date, 4 currency, 5 percent, ctrl+b / ctrl+i / ctrl+u bold / italic / underline, ctrl+shift+7 outside border.
Select rows or columns first: ctrl+plus INSERTS, ctrl+minus DELETES. If the page zooms instead, click a cell and use alt+q. ctrl+9 / ctrl+0 hide rows / columns, ctrl+shift+9 / ctrl+shift+0 show them.
Sheets: ctrl+alt+page_down / ctrl+alt+page_up next / previous sheet, shift+f11 new sheet.
ctrl+l table, ctrl+k link, alt+f1 chart, shift+f3 function, ctrl+e flash fill, shift+f2 note, ctrl+f1 hides or shows the ribbon.
Do not use alt+f2 (Save As): the Ubuntu desktop takes it for its "run a command" box.

<!-- Checked against: Microsoft Support "Keyboard shortcuts in Excel", tab "Web"; alt+f2 and ctrl+alt+t from the GNOME key settings of this computer -->
