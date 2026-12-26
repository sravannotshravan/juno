app: spotify
name: Spotify
names: spotify_spotify, spotify music, music player, com.spotify.client

## Essentials
~ recognise layout overview basics
Black window. Left: Your Library (playlists). Top centre: Home and the search box. Bottom bar: song at the left, previous / play / next in the middle, volume at the right. Right: Now Playing panel.
Keys: ctrl+k Quick Search, ctrl+l search page, space play/pause, ctrl+s shuffle, ctrl+r repeat, alt+shift+0 library, alt+shift+h home, m mute, ctrl+/ all shortcuts.
Search: always ctrl+l, then type. Do not click the search box.
Traps: space pauses the music unless a text box has the focus, so typing a title like "Blinding Lights" outside the box stops it: put the cursor in the box first. The green bar at the very bottom, "Playing on ...", means the sound comes from another device. If you lose the window, use open_app spotify, not alt+tab.

## Play a playlist (for example On Repeat, Discover Weekly, Liked Songs)
~ play my playlist start on repeat made for you daily mix release radar liked songs music
1. open_app spotify, so its window has the focus.
2. Press ctrl+k, type the playlist's name (for example On Repeat), wait a second for results.
3. Pick the right row with the arrow keys and press Enter, or click it. On Repeat, Discover Weekly and Daily Mix say "Made for" the user or "Spotify"; other people have playlists with the same name.
4. On the playlist's page click the big green round play button.
5. Check: the bottom bar shows a song and the pause sign.
Liked Songs: alt+shift+s, then the green button. Made For You: alt+shift+m.

## Search for a song, artist or album
~ find track music look up quick search
ctrl+k opens Quick Search in the middle: type, choose with the arrows, Enter. ctrl+l goes to the search page with Songs, Artists, Playlists, Albums filters along the top. Double-click a song row to play it; hovering a row shows a play sign at its left.
By link: open_link with spotify:search:WORDS (spaces as %20) opens the results in the app.

## Play, pause, next, previous
~ skip song resume stop playing controls media track back
In the app: space plays or pauses; the next and previous arrows are in the bottom bar.
From anywhere, without touching the window (surest), use run_command:
busctl --user call org.mpris.MediaPlayer2.spotify /org/mpris/MediaPlayer2 org.mpris.MediaPlayer2.Player PlayPause
Replace PlayPause with Play, Pause, Next or Previous. Spotify must be running. super+v also shows music controls in the notification list.

## Which song is playing
~ current track title artist now playing what is this song
Read the bottom left of the Spotify window, or run:
busctl --user get-property org.mpris.MediaPlayer2.spotify /org/mpris/MediaPlayer2 org.mpris.MediaPlayer2.Player Metadata

## Your Library: find a playlist in the left column
~ my playlists sidebar albums artists filter library collapsed icons only
alt+shift+0 opens the library, alt+shift+1 playlists. The column can be collapsed to covers only: alt+shift+l or its top icon widens it. Use the magnifier in the column ("Search in Your Library") or scroll with the pointer over the column.

## Shuffle, repeat, queue, volume, like
~ random loop add to queue louder mute favourite heart lyrics devices
ctrl+s shuffle, ctrl+r repeat (again for one song), m mute, alt+shift+q queue, alt+shift+b like the current song, alt+shift+j now playing. Right-click a song > "Add to queue" or "Add to playlist". Volume slider at the right end of the bottom bar. The device icon next to it chooses where the sound plays: if there is no sound, check that it says this computer.

## Make a playlist
~ create new playlist name rename private
Click + ("Create") at the top of Your Library > "Playlist". On its page: "Name & details", then type the name with into: the name field, and Enter. Private: the "..." under the title > "Make private".

## Add songs to a playlist (quickest way that works)
~ add song to playlist popular songs by an artist several songs duplicate twice
For each song:
1. ctrl+l, type the title and the artist, Enter.
2. Right-click the song's row > "Add to playlist" > click the playlist in the list that opens. The song that is playing can be right-clicked in the panel at the right.
3. Look for the message "Added to ..." and check that it is the right song. If Spotify says it is already there, do not add it again.
At the end open the playlist and read its rows: they are the truth, not what you remember.
On the playlist's own page, "Let's find something for your playlist" has an "Add" button in each row. The rows move down after each Add, and all buttons look the same: name the song and look again before every click. An album or artist name in a row is a link and opens another page: do not click it.
A song is there twice: right-click the lower one > "Remove from this playlist".

## Play on this computer instead of the phone (or the other way round)
~ switch playback device phone laptop speaker connect playing on
Look at the bottom right: a small icon left of the volume bar shows the device (a phone, a computer or a speaker). A green bar "Playing on NAME" at the very bottom means another device plays. Read NAME with screen_zoom; do not guess it. Click the green bar, or the icon: the "Connect" panel opens at the right. Click "This computer". Do not click the speaker sign in the black bar at the top of the screen: that is Ubuntu's own sound menu.

## Lost the Spotify window
~ window disappeared hidden find spotify again wrong window alt tab
Use open_app spotify again: it brings the running window to the front. Or press super, type spotify, Enter. Music goes on when the window is hidden. Do not press alt+tab repeatedly.

<!-- Checked against: Spotify Support "Keyboard shortcuts" (Windows column; Linux is not listed separately); labels in the installed snap 1.2.95 (xpui.spa i18n/en.json); the snap declares the MPRIS name org.mpris.MediaPlayer2.spotify and contains the spotify:search: address form. The parts on adding songs, devices and ctrl+l were seen in a real run on 26 December 2026. Not confirmed: ctrl+left/right (previous/next), ctrl+up/down (volume), shift+left/right (seek): left out. -->
