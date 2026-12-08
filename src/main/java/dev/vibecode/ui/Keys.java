package dev.vibecode.ui;

/** Human readable key names. Uses raw GLFW codes so the UI core stays engine free. */
public final class Keys {
    public static String name(int key) {
        if (key < 0) {
            return "Unbound";
        }
        if (key <= 2) {
            return switch (key) {
                case 0 -> "LMB";
                case 1 -> "RMB";
                default -> "MMB";
            };
        }
        if (key >= 65 && key <= 90) {
            return String.valueOf((char) key);
        }
        if (key >= 48 && key <= 57) {
            return String.valueOf((char) key);
        }
        return switch (key) {
            case 32 -> "Space";
            case 39 -> "Apostrophe";
            case 44 -> "Comma";
            case 45 -> "Minus";
            case 46 -> "Period";
            case 47 -> "Slash";
            case 59 -> "Semicolon";
            case 61 -> "Equals";
            case 91 -> "Bracket";
            case 92 -> "Backslash";
            case 96 -> "Grave";
            case 256 -> "Escape";
            case 257 -> "Enter";
            case 258 -> "Tab";
            case 259 -> "Backspace";
            case 260 -> "Insert";
            case 261 -> "Delete";
            case 262 -> "Right";
            case 263 -> "Left";
            case 264 -> "Down";
            case 265 -> "Up";
            case 266 -> "PgUp";
            case 267 -> "PgDn";
            case 268 -> "Home";
            case 269 -> "End";
            case 280 -> "Caps";
            case 290 -> "F1";
            case 291 -> "F2";
            case 292 -> "F3";
            case 293 -> "F4";
            case 294 -> "F5";
            case 295 -> "F6";
            case 296 -> "F7";
            case 297 -> "F8";
            case 298 -> "F9";
            case 299 -> "F10";
            case 300 -> "F11";
            case 301 -> "F12";
            case 340 -> "LShift";
            case 341 -> "LCtrl";
            case 342 -> "LAlt";
            case 343 -> "Super";
            case 344 -> "RShift";
            case 345 -> "RCtrl";
            case 346 -> "RAlt";
            case 348 -> "Menu";
            default -> "Key " + key;
        };
    }

    private Keys() {
    }
}
