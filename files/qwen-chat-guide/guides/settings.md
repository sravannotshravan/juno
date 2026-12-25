app: settings
name: Settings
names: gnome-control-center, org.gnome.settings, gnome settings, system settings, control center, control panel, preferences

## Essentials
~ recognise layout overview basics
List of panels at the left, the chosen panel at the right.
Quickest way in: run_command gnome-control-center PANEL, for example wifi, bluetooth, sound, display, power, background, notifications, keyboard, mouse, applications, privacy, system.
Keys: ctrl+f search, alt+left back, ctrl+q quit.
Traps: many rows open a sub-page (arrow at the right); go back with the arrow at the top left. Changes apply at once, there is no Save button; only Displays has "Apply" and "Keep Changes".

## Open a settings panel directly
~ which panel name list command go to settings page
gnome-control-center PANEL, with PANEL one of: wifi, network, bluetooth, display, sound, power, multitasking, background (Appearance), ubuntu (dock, desktop icons), applications, notifications, search, online-accounts, sharing, wellbeing, mouse, keyboard, color, printers, wacom, universal-access (Accessibility), privacy, system.
Sub-pages: system about, system datetime, system region, system users.

## Connect to Wi-Fi
~ wifi wireless network internet join password connection
gnome-control-center wifi lists the networks: click one. Or super+s, arrow on the Wi-Fi tile. A new network asks for its password: the user has to type it. Wired, VPN and proxy: gnome-control-center network.

## Bluetooth devices
~ pair headphones connect speaker mouse keyboard
gnome-control-center bluetooth. Switch at the top; put the device in pairing mode; click it in the list. Click a known device for Connect, Disconnect or Forget.

## Change the wallpaper, dark mode, accent colour
~ appearance background picture style light dark theme
gnome-control-center background: choose Light or Dark style, accent colour and wallpaper. Dark style is also a tile in quick settings (super+s). Dock size and place, desktop icons: gnome-control-center ubuntu.

## Screens, resolution, scale, night light
~ display monitor resolution refresh rate zoom scale arrangement primary night light
gnome-control-center display. Click a monitor, set Resolution, Refresh Rate, Scale. Drag the numbered boxes to arrange. Press "Apply", then "Keep Changes" within about 20 seconds, or it goes back. Night Light is on the same page.

## Sound output and input
~ audio speaker headphones microphone volume per app
gnome-control-center sound: Output Device, Input Device, volume, "Volume Levels" for each app.

## Power, battery, screen off, suspend
~ power mode performance balanced battery charge sleep dim blank
gnome-control-center power: power mode, battery charging, dim screen, automatic suspend, what the power button does. The screen lock delay is under privacy.

## Default apps and app permissions
~ default browser default program open with permission
gnome-control-center applications: "Default Apps" at the top; click an app for its permissions and storage.

## Printers, users, date, language, keyboard layout, about
~ time zone input source add printer account system info version
Printers: gnome-control-center printers. Users: system users. Date and time: system datetime. Language and formats: system region. Keyboard layout: keyboard (Input Sources). Laptop details and Ubuntu version: system about. Changing protected things asks for the user's password: leave that to the user.

<!-- Checked against: gnome-control-center --list, the Exec lines of the installed gnome-*-panel.desktop files, the app's shortcuts dialog, installed GNOME Help 50. -->
