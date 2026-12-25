app: writer
name: LibreOffice Writer
names: libreoffice-writer, libreoffice writer, word processor, word, docx, odt, libreoffice, soffice

## Essentials
~ recognise layout overview basics
Word processor with a menu bar (File, Edit, View, Insert, Format...), toolbars, white page, sidebar at the right.
Keys: ctrl+s save, ctrl+shift+s save as, ctrl+f find bar, ctrl+h find & replace, ctrl+b / i / u bold / italic / underline, ctrl+Home / End start / end, ctrl+Enter page break, ctrl+z undo, f10 menu bar, ctrl+p print.
Traps: saving a .docx asks "Use Word format or ODF": Enter keeps the shown choice; "Tip of the Day" and "Document recovery" windows must be closed first.

## Save, save as, export to PDF
~ pdf docx convert file format keep
ctrl+s saves, ctrl+shift+s saves under a new name or type. PDF: File > Export As > Export as PDF. Without opening the window: run_command libreoffice --headless --convert-to pdf FILE (works for docx, xlsx, pptx to pdf while LibreOffice is not already open).

## Headings, styles, lists, alignment
~ title heading bullet numbered list format paragraph center font size
ctrl+1 to ctrl+5 Heading 1 to 5, ctrl+0 Body Text. shift+f12 bullet list, f12 numbered list. ctrl+l left, ctrl+e centre, ctrl+r right, ctrl+j justified. f11 Styles list. Clear formatting: ctrl+m.

## Insert table, picture, page number, page break, header
~ image link column row footer
Table: ctrl+f12 or Table > Insert Table. Picture: Insert > Image. Page number: Insert > Page Numbers. New page: ctrl+Enter. Header or footer: Insert > Header and Footer. Link: ctrl+k.

## Find and replace, go to a page, spelling
~ search word count navigate
ctrl+f opens a search bar at the bottom, ctrl+h the replace window, ctrl+shift+f5 go to page (Navigator), f7 spelling. Word count is in the bar at the bottom.

app: calc
name: LibreOffice Calc
names: libreoffice-calc, libreoffice calc, spreadsheet, excel, xlsx, csv, ods

## Essentials
~ recognise layout overview basics
Spreadsheet: grid, formula line above it, Name Box (cell address) at its left, sheet tabs at the bottom.
Keys: type the address in the Name Box + Enter to jump, f2 edit cell, Tab right, Enter down, ctrl+Home A1, ctrl+End last cell, ctrl+arrow edge of data, ctrl+page_down / page_up next / previous sheet, ctrl+1 cell format, ctrl+s save.
Trap: typing in a selected cell replaces it; Esc cancels. When a CSV opens, a Text Import window comes first: check the separator, then OK.

## Go to a cell and enter data or a formula
~ jump select cell type value formula sum name box
Click the Name Box at the top left (or ctrl+shift+t), type B12, Enter. Then type the value and press Tab (next column) or Enter (next row). Formulas start with =, for example =SUM(B2:B11). Selecting a range: type B2:D20 in the Name Box.

## Copy a formula down, fill a series
~ autofill drag fill handle repeat
Select the formula cell together with the cells below, then ctrl+d fills down. By mouse: double-click or drag the small square at the cell's lower right corner. f4 while editing switches A1, $A$1, A$1, $A1.

## Sort and filter
~ autofilter order rows ascending descending
Click inside the data. Data > AutoFilter puts arrows in the header row. Data > Sort opens the sort window.

## Rows, columns, sheets, chart, column width
~ insert delete row column add sheet rename graph width freeze
Right-click a row number or column letter to insert or delete. Double-click the border between two column letters to fit the width. Right-click a sheet tab to rename, insert or delete. Insert > Chart makes a chart of the selected cells. View > Freeze Cells keeps the top row visible. ctrl+plus inserts cells, ctrl+minus deletes them.

app: impress
name: LibreOffice Impress
names: libreoffice-impress, libreoffice impress, presentation, slides, powerpoint, pptx, slideshow

## Essentials
~ recognise layout overview basics
Slides: small slide list at the left, current slide in the middle, Properties sidebar at the right. On start a template window appears: press Esc or choose one.
Keys: f5 start show, Esc end it, ctrl+m new slide, f2 or double-click edit text, Esc leave the text, ctrl+s save.
Trap: click a text box once to select it, double-click to type in it.

## Add a slide and text
~ new slide layout title content
ctrl+m adds a slide after the current one. Choose the layout in the sidebar (Properties > Layouts). Double-click "Click to add Title" and type; ctrl+Enter goes to the next text box.

## Start the slideshow (show the presentation)
~ present next previous exit
f5 starts at the first slide. space, right or Enter next; left or Backspace previous; number then Enter jumps to a slide; b black screen; Esc ends.

app: draw
name: LibreOffice Draw
names: libreoffice-draw, libreoffice draw, edit pdf

## Essentials
~ recognise layout overview basics edit pdf
Drawing program that can also open and change PDF pages: libreoffice --draw FILE.pdf. Double-click text to edit it, then File > Export As > Export as PDF. Text may shift slightly: check the page.

<!-- Checked against: the installed LibreOffice 26.2 help (shared/04, swriter/04, scalc/04, simpress/04 shortcut pages, page numbers guide, AutoFilter page). ctrl+m in Impress, ctrl+d fill down and ctrl+k link are standard defaults; see report. -->
