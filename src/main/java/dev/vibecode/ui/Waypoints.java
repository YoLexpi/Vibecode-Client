package dev.vibecode.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Saved places in the world, stored in plain properties so the list can be
 * copied or shared. The menu only ever deals with strings and doubles, which
 * keeps the whole interface renderable without a game.
 */
public final class Waypoints {
    public record Pos(double x, double y, double z, String dimension) {
    }

    public record Point(String name, double x, double y, double z, String dimension) {
        public double distanceTo(Pos pos) {
            double dx = x - pos.x();
            double dy = y - pos.y();
            double dz = z - pos.z();
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    /** Copies text to the system clipboard; supplied by the game layer. */
    public interface Clipboard {
        void copy(String text);
    }

    private static final List<Point> POINTS = new ArrayList<>();
    private static Pos position;
    private static Clipboard clipboard;
    private static Runnable changeHook = () -> {
    };

    public static void setChangeHook(Runnable hook) {
        changeHook = hook;
    }

    public static void setClipboard(Clipboard value) {
        clipboard = value;
    }

    public static void copy(String text) {
        if (clipboard != null && text != null) {
            clipboard.copy(text);
        }
    }

    public static Pos position() {
        return position;
    }

    /** Updated every tick; never triggers a config save. */
    public static void setPosition(Pos value) {
        position = value;
    }

    public static List<Point> all() {
        return new ArrayList<>(POINTS);
    }

    public static int count() {
        return POINTS.size();
    }

    /** Nearest place in the given world, or null. */
    public static Point nearest(Pos pos) {
        if (pos == null) {
            return null;
        }
        Point best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Point point : POINTS) {
            if (!point.dimension().equals(pos.dimension())) {
                continue;
            }
            double distance = point.distanceTo(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = point;
            }
        }
        return best;
    }

    /** Everything, nearest places in the current world first, then the rest. */
    public static List<Point> sorted() {
        List<Point> list = new ArrayList<>(POINTS);
        list.sort((a, b) -> {
            boolean aHere = position != null && a.dimension().equals(position.dimension());
            boolean bHere = position != null && b.dimension().equals(position.dimension());
            if (aHere != bHere) {
                return aHere ? -1 : 1;
            }
            if (aHere) {
                int byDistance = Double.compare(a.distanceTo(position), b.distanceTo(position));
                if (byDistance != 0) {
                    return byDistance;
                }
            }
            return a.name().compareToIgnoreCase(b.name());
        });
        return list;
    }

    public static boolean add(String name, Pos at) {
        String clean = clean(name);
        if (clean.isEmpty() || at == null) {
            return false;
        }
        POINTS.removeIf(point -> point.name().equalsIgnoreCase(clean));
        POINTS.add(new Point(clean, at.x(), at.y(), at.z(), at.dimension()));
        changeHook.run();
        return true;
    }

    public static boolean remove(String name) {
        boolean removed = POINTS.removeIf(point -> point.name().equalsIgnoreCase(name));
        if (removed) {
            changeHook.run();
        }
        return removed;
    }

    public static void load(Properties properties) {
        POINTS.clear();
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith("waypoint.")) {
                continue;
            }
            String name = key.substring("waypoint.".length());
            String[] parts = properties.getProperty(key, "").split(",");
            if (name.isBlank() || parts.length < 4) {
                continue;
            }
            try {
                POINTS.add(new Point(name,
                        Double.parseDouble(parts[0].trim()),
                        Double.parseDouble(parts[1].trim()),
                        Double.parseDouble(parts[2].trim()),
                        parts[3].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
    }

    public static void save(Properties properties) {
        for (Point point : POINTS) {
            properties.setProperty("waypoint." + point.name(),
                    point.x() + "," + point.y() + "," + point.z() + "," + point.dimension());
        }
    }

    /** Distance rounded for a HUD chip or list row. */
    public static String distanceText(double meters) {
        if (meters >= 1000.0) {
            return String.format(Locale.ROOT, "%.1f km", meters / 1000.0);
        }
        return Math.max(0L, Math.round(meters)) + " m";
    }

    /** One line a player can paste into chat. */
    public static String share(Point point) {
        return point.name() + ": " + Math.round(point.x()) + ", " + Math.round(point.y()) + ", "
                + Math.round(point.z()) + " (" + point.dimension() + ")";
    }

    /** Keeps a typed name usable as a property key and readable in the list. */
    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char ch : raw.trim().toCharArray()) {
            if (sb.length() >= 18) {
                break;
            }
            boolean allowed = Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_';
            if (allowed) {
                sb.append(ch);
            }
        }
        return sb.toString().trim();
    }

    private Waypoints() {
    }
}
