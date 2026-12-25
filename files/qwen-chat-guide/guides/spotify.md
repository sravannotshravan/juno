app: spotify
name: Spotify
names: spotify_spotify, spotify music, music player, com.spotify.client

## Essentials
~ recognise layout overview basics
Black window. Left: Your Library (playlists). Top centre: Home and the search box. Bottom bar: song at the left, previous / play / next in the middle, volume at the right. Right: Now Playing panel.
Keys: ctrl+k Quick Search, ctrl+l search page, space play/pause, ctrl+s shuffle, ctrl+r repeat, alt+shift+0 library, alt+shift+h home, m mute, ctrl+/ all shortcuts.
Traps: space types a space while a text box has focus. If you lose the window, use open_app spotify, not alt+tab.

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

## Make a playlist or add songs
~ create new playlist add song to playlist
Click + ("Create") at the top of Your Library > Playlist. Add songs: right-click a song > "Add to playlist" > name.

## Lost the Spotify window
~ window disappeared hidden find spotify again wrong window alt tab
Use open_app spotify again: it brings the running window to the front. Or press super, type spotify, Enter. Music goes on when the window is hidden. Do not press alt+tab repeatedly.

<!-- Checked against: Spotify Support "Keyboard shortcuts" (Windows column; Linux is not listed separately); labels in the installed snap 1.2.95 (xpui.spa i18n/en.json); the snap declares the MPRIS name org.mpris.MediaPlayer2.spotify and contains the spotify:search: address form. Not confirmed: ctrl+left/right (previous/next), ctrl+up/down (volume), shift+left/right (seek): left out. -->
