// Juno's name and a blue glow at the pointer, with a few words about the current step.
// qwen-chat-screen talks to it over the session bus. It draws, says which windows are open, and brings one to the front. It can't click or type.
//   Say(text, kind)  kind: "" a step, "click" also shows a ring, "idle" only if nothing else comes for a while, "end" the last words
//   Blind(on)        hides it all while a picture of the screen is taken, and answers once it is off the screen
//   Windows()        the open windows, the topmost last: app, title, place, screen, and which one has the keyboard
//   Front(id)        brings one of them to the front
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
  <method name="Windows"><arg type="s" direction="out" name="list"/></method>
  <method name="Front"><arg type="u" direction="in" name="id"/><arg type="b" direction="out" name="done"/></method>
  <method name="Blind"><arg type="b" direction="in" name="on"/></method>
</interface></node>`;
const GLOW = 120, RING = 64;

export default class JunoCursor extends Extension {
    enable() {
        this._timers = {};
        this._bus = Gio.DBusExportedObject.wrapJSObject(API, this);
        this._bus.export(Gio.DBus.session, '/local/qwen/Cursor');
    }

    disable() {
        this._bus?.unexport();
        this._bus = null;
        this._drop();
        this._timers = null;
    }

    // ---- what others may ask for ----
    SayAsync([text, kind], call) {
        const who = call.get_sender();
        if (who !== this._who)
            this._watch(who);
        this._ending = kind === 'end';
        this._stop('idle');
        const words = text.replace(/\s+/g, ' ').trim().slice(0, 90);
        if (kind === 'idle') {
            this._after('idle', 2200, () => this._words(words));
        } else {
            this._show();
            this._words(words);
            if (kind === 'click')
                this._ring();
        }
        call.return_value(null);
    }

    Windows() {
        const tracker = Shell.WindowTracker.get_default(), focus = global.display.focus_window;
        const kinds = [Meta.WindowType.NORMAL, Meta.WindowType.DIALOG, Meta.WindowType.MODAL_DIALOG, Meta.WindowType.UTILITY];
        return JSON.stringify(global.get_window_actors().map(a => a.meta_window).filter(w => w && kinds.includes(w.get_window_type()) && !w.is_skip_taskbar()).map(w => {
            const r = w.get_frame_rect(), m = Main.layoutManager.monitors[w.get_monitor()] ?? Main.layoutManager.primaryMonitor;
            return {
                id: w.get_id(), app: tracker.get_window_app(w)?.get_name() ?? w.get_wm_class() ?? '', title: (w.get_title() ?? '').slice(0, 90), front: w === focus,
                hidden: w.minimized || !w.showing_on_its_workspace(), at: [m.x, m.y],
                box: [(r.x - m.x) / m.width, (r.y - m.y) / m.height, (r.x + r.width - m.x) / m.width, (r.y + r.height - m.y) / m.height].map(v => Math.round(v * 1000)),
            };
        }));
    }

    Front(id) {
        const w = global.get_window_actors().map(a => a.meta_window).find(k => k?.get_id() === id);
        if (!w)
            return false;
        Main.overview.hide();
        Main.activateWindow(w);
        return true;
    }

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
            style: 'color: #ffffff; font-weight: 700; font-size: 13px; padding: 4px 11px 5px 9px; border-radius: 4px 14px 14px 14px; background-color: #2f7bff; box-shadow: 0 0 16px 3px rgba(58,134,255,0.75);',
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
        Main.uiGroup.add_child(this._root);
        this._tracker = global.backend.get_cursor_tracker();
        this._moved = this._tracker.connect('position-invalidated', () => this._follow(true));
        this._follow(false);
        this._root.ease({opacity: 255, duration: 220, mode: Clutter.AnimationMode.EASE_OUT_QUAD});
    }

    _follow(glide) {
        if (!this._root)
            return;
        const [x, y] = global.get_pointer();
        this._glow.set_position(x - GLOW / 2, y - GLOW / 2);
        const m = Main.layoutManager.monitors.find(k => x >= k.x && x < k.x + k.width && y >= k.y && y < k.y + k.height) ?? Main.layoutManager.primaryMonitor;
        const [, w] = this._tag.get_preferred_width(-1), [, h] = this._tag.get_preferred_height(-1);
        let tx = x + 20, ty = y + 22;   // below and to the right, on the other side near an edge of this screen
        if (tx + w > m.x + m.width - 6)
            tx = Math.max(m.x + 6, x - w - 14);
        if (ty + h > m.y + m.height - 6)
            ty = Math.max(m.y + 6, y - h - 14);
        const far = Math.abs(this._tag.x - tx) + Math.abs(this._tag.y - ty);
        this._tag.remove_transition('x');
        this._tag.remove_transition('y');
        if (glide && !this._blind && far > 40)
            this._tag.ease({x: tx, y: ty, duration: 170, mode: Clutter.AnimationMode.EASE_OUT_CUBIC});
        else
            this._tag.set_position(tx, ty);
    }

    _words(text) {
        if (!this._root)
            return;
        this._stop('quiet');
        const n = this._note;
        if (!text) {
            n.hide();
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

    _ring() {
        const [x, y] = global.get_pointer();
        const r = new St.Widget({
            reactive: false, width: RING, height: RING, x: x - RING / 2, y: y - RING / 2, scale_x: .2, scale_y: .2,
            style: `border-radius: ${RING / 2}px; border: 3px solid rgba(94,160,255,0.95);`,
        });
        r.set_pivot_point(.5, .5);
        this._root.insert_child_below(r, this._tag);
        r.ease({scale_x: 1.25, scale_y: 1.25, opacity: 0, duration: 420, mode: Clutter.AnimationMode.EASE_OUT_QUAD, onStopped: () => r.destroy()});
    }

    _leave(wait) {
        this._after('leave', wait, () => {
            if (!this._root)
                return;
            this._leaving = true;
            this._root.ease({opacity: 0, duration: 350, mode: Clutter.AnimationMode.EASE_IN_QUAD, onStopped: done => done && this._leaving && this._drop()});
        });
    }

    _drop() {
        for (const k of Object.keys(this._timers ?? {}))
            this._stop(k);
        this._answer?.();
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

    _watch(who) {
        if (this._watching)
            Gio.bus_unwatch_name(this._watching);
        this._stop('leave');
        this._who = who;
        this._watching = Gio.bus_watch_name(Gio.BusType.SESSION, who, Gio.BusNameWatcherFlags.NONE, null, () => {
            this._stop('idle');
            this._blind = false;
            if (this._root)
                this._root.visible = true;
            this._leave(this._ending ? 1800 : 0);
        });
    }

    // ---- one timer for each purpose ----
    _after(k, ms, go) {
        this._stop(k);
        this._timers[k] = GLib.timeout_add(GLib.PRIORITY_DEFAULT, ms, () => {
            delete this._timers[k];
            go();
            return GLib.SOURCE_REMOVE;
        });
    }

    _stop(k) {
        if (this._timers?.[k])
            GLib.source_remove(this._timers[k]);
        if (this._timers)
            delete this._timers[k];
    }
}
