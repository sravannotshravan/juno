// Juno's name and a blue glow at the pointer, with a few words about the current step.
// qwen-chat-screen talks to it over the session bus. It draws, says which windows are open, and brings one to the front. It can't click or type.
//   Say(text, kind)  kind: "" a step, "idle" only if nothing else comes for a while, "wait" it is the user's turn, "end" the last words
//   Click(times)     plays the click at the pointer, once for each press. Only while the name is there
//   Blind(on)        hides it all while a picture of the screen is taken, and answers once it is off the screen
//   Windows()        the open windows, the topmost last: app, title, place, screen, and which one has the keyboard
//   Front(id)        brings one of them to the front
//   Takeover         a signal: the user has touched the real mouse, touchpad or keyboard. Whoever controls the screen has to let go
// When the program that spoke last goes away, everything fades out.
import Clutter from 'gi://Clutter';
import Gio from 'gi://Gio';
import GLib from 'gi://GLib';
import Meta from 'gi://Meta';
import Pango from 'gi://Pango';
import Shell from 'gi://Shell';
import St from 'gi://St';
import {Extension} from 'resource:///org/gnome/shell/extensions/extension.js';
import * as Main from 'resource:///org/gnome/shell/ui/main.js';

const API = `<node><interface name="local.qwen.Cursor">
  <method name="Say"><arg type="s" direction="in" name="text"/><arg type="s" direction="in" name="kind"/></method>
  <method name="Click"><arg type="u" direction="in" name="times"/></method>
  <method name="Windows"><arg type="s" direction="out" name="list"/></method>
  <method name="Front"><arg type="u" direction="in" name="id"/><arg type="b" direction="out" name="done"/></method>
  <signal name="Takeover"/>
  <method name="Blind"><arg type="b" direction="in" name="on"/></method>
</interface></node>`;
const GLOW = 120, RING = 100, DOT = 26, SPARKS = 8;   // nothing of the click goes further than 70 from the pointer: qwen-chat-screen leaves out that spot when it waits for the page
const NAME = 'color: #ffffff; font-weight: 700; font-size: 13px; padding: 4px 11px 5px 9px; background-color: #2f7bff; box-shadow: 0 0 16px 3px rgba(58,134,255,0.75);';
const YOURS = 'color: #241500; font-weight: 700; font-size: 13px; padding: 4px 11px 5px 9px; background-color: #ffb02e; box-shadow: 0 0 16px 3px rgba(255,176,46,0.7);';
const GRACE = 1500, NUDGE = 12;   // ms after a question or the start, when the hand is still on the mouse; and how far the mouse has to go, so that a shaking table is not a takeover

export default class JunoCursor extends Extension {
    // GNOME switches this on: listens to Juno and to the devices.
    enable() {
        this._timers = {};
        this._over = this._turnUser = false;
        this._hand = null;
        this._moves = [];
        this._movedAt = this._seen = 0;
        this._used_ = global.backend.connect('last-device-changed', (_, d) => this._used(d));
        this._bus = Gio.DBusExportedObject.wrapJSObject(API, this);
        this._bus.export(Gio.DBus.session, '/local/qwen/Cursor');
    }

    // GNOME switches this off: removes everything from the screen.
    disable() {
        global.backend.disconnect(this._used_);
        this._hand = null;
        this._bus?.unexport();
        this._bus = null;
        this._drop();
        this._timers = null;
    }

    // ---- what others may ask for ----
    // Shows the name at the pointer with a few words about the step.
    SayAsync([text, kind], call) {
        const who = call.get_sender();
        if (this._over && who === this._who) {   // it was told to let go
            call.return_value(null);
            return;
        }
        if (who !== this._who)
            this._watch(who);
        const turn = kind === 'wait';
        if (this._turnUser && !turn)
            this._from = this._now() + GRACE;
        this._turnUser = turn;
        this._ending = kind === 'end';
        this._stop('idle');
        const words = text.replace(/\s+/g, ' ').trim().slice(0, 90);
        if (kind === 'idle') {
            this._after('idle', 2200, () => this._words(words));
        } else {
            this._show();
            this._words(words);
        }
        call.return_value(null);
    }

    // Plays the click where the pointer is, up to three times.
    Click(times) {
        if (!this._root || this._leaving)
            return;
        const n = Math.max(1, Math.min(3, times));
        this._press();
        let left = n - 1;
        const again = () => {
            this._press();
            if (--left > 0)
                this._after('press', 110, again);
        };
        if (left > 0)
            this._after('press', 110, again);
    }

    // Lists the open windows: app, title, place, and which one has the keyboard.
    Windows() {
        const tracker = Shell.WindowTracker.get_default(), focus = global.display.focus_window;
        const kinds = [Meta.WindowType.NORMAL, Meta.WindowType.DIALOG, Meta.WindowType.MODAL_DIALOG, Meta.WindowType.UTILITY];
        return JSON.stringify(global.get_window_actors().map(a => a.meta_window).filter(w => w && kinds.includes(w.get_window_type()) && (!w.is_skip_taskbar() || w.get_transient_for())).map(w => {
            const r = w.get_frame_rect(), m = Main.layoutManager.monitors[w.get_monitor()] ?? Main.layoutManager.primaryMonitor;
            return {
                id: w.get_id(), app: tracker.get_window_app(w)?.get_name() ?? w.get_wm_class() ?? '', title: (w.get_title() ?? '').slice(0, 90), front: w === focus,
                hidden: w.minimized || !w.showing_on_its_workspace(), at: [m.x, m.y],
                box: [(r.x - m.x) / m.width, (r.y - m.y) / m.height, (r.x + r.width - m.x) / m.width, (r.y + r.height - m.y) / m.height].map(v => Math.round(v * 1000)),
            };
        }));
    }

    // Brings a window to the front.
    Front(id) {
        const w = global.get_window_actors().map(a => a.meta_window).find(k => k?.get_id() === id);
        if (!w)
            return false;
        Main.overview.hide();
        Main.activateWindow(w);
        return true;
    }

    // Hides the name and the glow while a picture is taken, and waits until the screen has been drawn without them.
    BlindAsync([on], call) {
        this._stop('blind');
        if (!this._root || this._blind === on) {
            call.return_value(null);
            return;
        }
        this._blind = on;
        this._root.visible = !on;
        if (!on) {
            call.return_value(null);
            return;
        }
        this._after('blind', 4000, () => {   // never stays hidden because someone forgot
            this._blind = false;
            if (this._root)
                this._root.visible = true;
        });
        let painted = 0;
        const answer = () => {
            if (painted)
                global.stage.disconnect(painted);
            painted = 0;
            this._stop('paint');
            this._answer = null;
            call.return_value(null);
        };
        this._answer = answer;
        painted = global.stage.connect('after-paint', answer);
        this._after('paint', 100, answer);
        global.stage.queue_redraw();
    }

    // ---- what is drawn ----
    // Puts the name and the glow on the screen.
    _show() {
        if (this._root) {
            if (this._leaving) {
                this._leaving = false;
                this._root.remove_all_transitions();
                this._root.ease({opacity: 255, duration: 150});
            }
            return;
        }
        this._root = new St.Widget({reactive: false, opacity: 0});
        this._glow = new St.Widget({
            reactive: false, width: GLOW, height: GLOW,
            style: `border-radius: ${GLOW / 2}px; background-gradient-direction: radial; background-gradient-start: rgba(58,134,255,0.62); background-gradient-end: rgba(58,134,255,0);`,
        });
        this._tag = new St.BoxLayout({orientation: Clutter.Orientation.VERTICAL, reactive: false, style: 'spacing: 6px;'});
        this._name = new St.Label({
            text: '✦ Juno', x_align: Clutter.ActorAlign.START,
            style: NAME,
        });
        this._note = new St.Label({
            x_align: Clutter.ActorAlign.START, visible: false,
            style: 'color: #eef4ff; font-size: 13px; padding: 5px 11px; border-radius: 12px; background-color: rgba(16,24,44,0.94); border: 1px solid rgba(94,156,255,0.65); box-shadow: 0 2px 10px 0 rgba(0,0,0,0.35);',
        });
        this._note.clutter_text.ellipsize = Pango.EllipsizeMode.END;
        this._note.style += 'max-width: 340px;';
        this._tag.add_child(this._name);
        this._tag.add_child(this._note);
        this._root.add_child(this._glow);
        this._root.add_child(this._tag);
        this._blind = false;
        this._leaving = false;
        this._side = null;
        this._from = this._now() + GRACE;
        this._moves = [];
        this._at = null;
        if (this._hand)
            this._look();
        Main.uiGroup.add_child(this._root);
        this._tracker = global.backend.get_cursor_tracker();
        this._moved = this._tracker.connect('position-invalidated', () => {
            const [x, y] = global.get_pointer(), now = this._now();
            this._moves = this._moves.filter(m => now - m.at < 400);
            this._moves.push({at: now, far: this._at ? Math.hypot(x - this._at[0], y - this._at[1]) : 0, yours: !!this._hand});
            this._at = [x, y];
            this._movedAt = now;
            this._follow(true);
        });
        this._follow(false);
        this._root.ease({opacity: 255, duration: 220, mode: Clutter.AnimationMode.EASE_OUT_QUAD});
    }

    // ---- the user's own hand ----
    // The time in thousandths of a second.
    _now() {
        return GLib.get_monotonic_time() / 1000;
    }

    // Real devices have a place under /dev/input. What Juno and other programs send comes from a virtual one.
    _real(d) {
        return !!d && (!!d.get_device_node() || !/^virtual /i.test(d.get_device_name() ?? ''));
    }

    // Whether Juno is using the screen now, so that a touch by the user counts as taking over.
    _inControl() {
        return !!this._root && !this._over && !this._leaving && !this._ending && !this._turnUser && this._now() >= this._from;
    }

    // GNOME says which device was used last, also over the windows of apps, where an extension sees no events.
    _used(d) {
        const now = this._now();
        this._hand = this._real(d) ? d : null;
        if (this._hand) {
            // The movement comes a moment before GNOME says whose it was. While Juno types, the two take turns.
            for (const m of this._moves)
                m.yours ||= now - m.at < 60;
            this._seen = this._now();
            this._judge(true);
            this._look();
        } else {
            for (const m of this._moves)
                m.yours &&= now - m.at > 30;
            this._stop('look');
        }
    }

    // As long as the user's device is the last one used: whether it is still being used.
    _look() {
        if (!this._root || this._over)
            return;
        this._after('look', 40, () => {
            // Only once GNOME had the chance to say that it was Juno's device.
            this._after('judge', 0, () => {
                if (!this._hand)
                    return;
                const now = this._now(), busy = now - global.backend.get_core_idle_monitor().get_idletime() > this._seen;
                this._judge(busy);
                this._seen = now;
                this._look();
            }, GLib.PRIORITY_DEFAULT_IDLE + 50);
        });
    }

    // Decides whether a movement came from the user: by the device, and by how far it went.
    _judge(busy) {
        const far = this._moves.reduce((a, m) => a + (m.yours && this._now() - m.at < 400 ? m.far : 0), 0), moved = this._movedAt > this._seen - 60;
        if (!this._inControl()) {
            this._moves = [];
            return;
        }
        if (!busy)
            return;
        // The mouse has to go some way. A click, a scroll, a key or a touch counts at once.
        if (this._hand.get_device_type() === Clutter.InputDeviceType.KEYBOARD_DEVICE || !moved || far >= NUDGE)
            this._takeover();
    }

    // The user took over: tells Juno to stop and shows Manual takeover.
    _takeover() {
        this._over = true;
        this._bus.emit_signal('Takeover', null);
        for (const k of ['idle', 'press', 'blind', 'look', 'judge'])
            this._stop(k);
        this._answer?.();
        this._blind = false;
        this._root.visible = true;
        this._glow.hide();
        Main.uiGroup.set_child_above_sibling(this._root, null);   // also over an open menu
        this._side = null;   // the name in the other colour
        this._words('Manual takeover');
        this._follow(true);
        this._leave(3000);
    }

    // Keeps the name next to the pointer, on the side that has room.
    _follow(glide) {
        if (!this._root)
            return;
        const [x, y] = global.get_pointer();
        this._glow.set_position(x - GLOW / 2, y - GLOW / 2);
        const m = Main.layoutManager.monitors.find(k => x >= k.x && x < k.x + k.width && y >= k.y && y < k.y + k.height) ?? Main.layoutManager.primaryMonitor;
        // Below and to the right, or on whichever side of the pointer has room on this screen. The name always stays next to the pointer.
        const [, w] = this._tag.get_preferred_width(-1), [, h] = this._tag.get_preferred_height(-1);
        const room = {right: m.x + m.width - 6 - (x + 20), left: x - 14 - (m.x + 6), below: m.y + m.height - 6 - (y + 22), above: y - 14 - (m.y + 6)};
        const left = w > room.right && room.left > room.right, above = h > room.below && room.above > room.below;
        this._turn(left, above);
        const tx = Math.max(m.x + 6, Math.min(left ? x - w - 14 : x + 20, m.x + m.width - 6 - w));
        const ty = Math.max(m.y + 6, Math.min(above ? y - h - 14 : y + 22, m.y + m.height - 6 - h));
        const far = Math.abs(this._tag.x - tx) + Math.abs(this._tag.y - ty);
        this._tag.remove_transition('x');
        this._tag.remove_transition('y');
        if (glide && !this._blind && far > 40)
            this._tag.ease({x: tx, y: ty, duration: 170, mode: Clutter.AnimationMode.EASE_OUT_CUBIC});
        else
            this._tag.set_position(tx, ty);
    }

    // Which way the tag hangs: the name on the pointer's side, its sharp corner towards the pointer.
    _turn(left, above) {
        const side = `${left} ${above}`;
        if (this._side === side)
            return;
        this._side = side;
        this._name.x_align = this._note.x_align = left ? Clutter.ActorAlign.END : Clutter.ActorAlign.START;
        this._tag.set_child_at_index(this._name, above ? 1 : 0);
        const c = [[false, false], [true, false], [true, true], [false, true]].map(([l, a]) => l === left && a === above ? '4px' : '14px').join(' ');
        this._name.style = `${this._over ? YOURS : NAME} border-radius: ${c};`;
    }

    // Shows other words, and lets them fade after a while.
    _words(text) {
        if (!this._root)
            return;
        this._stop('quiet');
        const n = this._note;
        if (!text) {
            n.hide();
            this._follow(true);
            return;
        }
        if (n.text !== text || !n.visible) {
            n.remove_all_transitions();
            n.text = text;
            n.show();
            n.opacity = 0;
            n.translation_y = 6;
            n.ease({opacity: 255, translation_y: 0, duration: 180, mode: Clutter.AnimationMode.EASE_OUT_QUAD});
            this._follow(true);
        }
    }

    // One press: the glow squeezes and springs back, a dot flashes, two rings and a few sparks fly out.
    _press() {
        if (!this._root)
            return;
        const [x, y] = global.get_pointer(), out = Clutter.AnimationMode.EASE_OUT_CUBIC;
        const add = (w, h, style, from, to) => {
            const a = new St.Widget({reactive: false, width: w, height: h, x: x - w / 2, y: y - h / 2, style, ...from});
            a.set_pivot_point(.5, .5);
            this._root.insert_child_below(a, this._tag);
            a.ease({mode: out, ...to, onStopped: () => a.destroy()});
        };
        const ring = (line, color) => `border-radius: ${RING / 2}px; border: ${line}px solid ${color};`;
        add(RING, RING, ring(5, 'rgba(47,123,255,1)'), {scale_x: .15, scale_y: .15}, {scale_x: 1.3, scale_y: 1.3, opacity: 0, duration: 520});
        add(RING, RING, ring(3, 'rgba(255,255,255,0.95)'), {scale_x: .1, scale_y: .1}, {scale_x: .85, scale_y: .85, opacity: 0, duration: 430, delay: 60});
        add(DOT, DOT, `border-radius: ${DOT / 2}px; background-color: rgba(255,255,255,0.95); box-shadow: 0 0 14px 5px rgba(58,134,255,0.9);`, {scale_x: .4, scale_y: .4}, {scale_x: 1.3, scale_y: 1.3, opacity: 0, duration: 300});
        for (let i = 0; i < SPARKS; i++) {
            const t = (i + .5) * 2 * Math.PI / SPARKS, c = Math.cos(t), s = Math.sin(t);
            add(12, 4, 'border-radius: 2px; background-color: #5ea0ff;', {rotation_angle_z: t * 180 / Math.PI, translation_x: c * 16, translation_y: s * 16}, {translation_x: c * 60, translation_y: s * 60, scale_x: .3, opacity: 0, duration: 460});
        }
        const g = this._glow;
        g.set_pivot_point(.5, .5);
        g.remove_all_transitions();
        g.set_scale(.55, .55);
        g.ease({scale_x: 1, scale_y: 1, duration: 420, mode: Clutter.AnimationMode.EASE_OUT_BACK});
    }

    // Lets everything fade away after a pause.
    _leave(wait) {
        this._after('leave', wait, () => {
            if (!this._root)
                return;
            this._leaving = true;
            this._root.ease({opacity: 0, duration: 350, mode: Clutter.AnimationMode.EASE_IN_QUAD, onStopped: done => done && this._leaving && this._drop()});
        });
    }

    // Removes everything at once and stops all timers.
    _drop() {
        for (const k of Object.keys(this._timers ?? {}))
            this._stop(k);
        this._answer?.();
        this._over = this._turnUser = false;
        if (this._moved)
            this._tracker.disconnect(this._moved);
        this._moved = 0;
        this._tracker = null;
        if (this._watching)
            Gio.bus_unwatch_name(this._watching);
        this._watching = 0;
        this._who = null;
        const r = this._root;
        this._root = this._glow = this._tag = this._name = this._note = null;
        this._leaving = this._blind = false;
        r?.destroy();
    }

    // Remembers which program talks to it, and cleans up when that program ends.
    _watch(who) {
        if (this._watching)
            Gio.bus_unwatch_name(this._watching);
        this._stop('leave');
        if (this._over) {   // it may go on: a new start
            this._over = false;
            this._side = null;
            this._from = this._now() + GRACE;
            this._glow?.show();
            if (this._hand)
                this._look();
            this._follow(false);
        }
        this._turnUser = false;
        this._who = who;
        this._watching = Gio.bus_watch_name(Gio.BusType.SESSION, who, Gio.BusNameWatcherFlags.NONE, null, () => {
            if (this._over)   // the words about it stay for their time
                return;
            this._stop('idle');
            this._blind = false;
            if (this._root)
                this._root.visible = true;
            this._leave(this._ending ? 1800 : 0);
        });
    }

    // ---- one timer for each purpose ----
    // Does something later, instead of what was planned under the same name.
    _after(k, ms, go, when = GLib.PRIORITY_DEFAULT) {
        this._stop(k);
        this._timers[k] = GLib.timeout_add(when, ms, () => {
            delete this._timers[k];
            go();
            return GLib.SOURCE_REMOVE;
        });
    }

    // Cancels something that was planned.
    _stop(k) {
        if (this._timers?.[k])
            GLib.source_remove(this._timers[k]);
        if (this._timers)
            delete this._timers[k];
    }
}
