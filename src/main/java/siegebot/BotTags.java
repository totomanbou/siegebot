package siegebot;

import java.util.LinkedHashSet;
import java.util.Set;
import org.bukkit.entity.Entity;

/**
 * ボットのエンティティに付けるスコアボードのタグ。バニラのセレクタ（{@code @e[tag=siegebot.attack]}）や
 * ほかのプラグインから、ボットを陣営・兵種・持ち主・指揮者で選べるようにする。
 * ボットのエンティティは保存されないので、{@link BotManager} が出した直後と毎回の行動で付け直す。
 *
 * <p>タグの種類（{@code siegebot} で始まるものだけを SiegeBot が管理し、ほかのタグには触れない）:
 * <ul>
 *   <li>{@code siegebot} … 全ボット</li>
 *   <li>{@code siegebot.attack} / {@code siegebot.defend} … 陣営</li>
 *   <li>{@code siegebot.soldier} / {@code siegebot.spearman} / {@code siegebot.archer} … 兵種</li>
 *   <li>{@code siegebot.owner.<名前>} / {@code siegebot.noowner} … 持ち主（いなければ noowner）</li>
 *   <li>{@code siegebot.cmd.<名前>} … 今の指揮者（持ち主のいないボットには付けない）</li>
 * </ul>
 */
final class BotTags {

    /** SiegeBot が付けるタグの接頭辞。 */
    static final String PREFIX = "siegebot";

    private BotTags() {
    }

    /**
     * 付けるべきタグの集合（この順）。Bukkit に依存しない。
     *
     * @param side          陣営（null なら陣営のタグは付けない）
     * @param type          兵種（null なら兵種のタグは付けない）
     * @param hasOwner      持ち主がいるか（false なら {@code siegebot.noowner}）
     * @param ownerName     持ち主の名前（hasOwner のときだけ使う。null・空（{@link #sanitize} 後）なら owner のタグは付けない）
     * @param commanderName 今の指揮者の名前（持ち主のいないボットには付けない。null・空なら付けない）
     */
    static Set<String> desiredTags(Side side, UnitType type, boolean hasOwner, String ownerName, String commanderName) {
        Set<String> tags = new LinkedHashSet<>();
        tags.add(PREFIX);
        if (side != null) {
            tags.add(PREFIX + "." + side.key());
        }
        if (type != null) {
            tags.add(PREFIX + "." + type.key());
        }
        if (!hasOwner) {
            tags.add(PREFIX + ".noowner");
        } else {
            String owner = sanitize(ownerName);
            if (owner != null) {
                tags.add(PREFIX + ".owner." + owner);
            }
            String cmd = sanitize(commanderName);
            if (cmd != null) {
                tags.add(PREFIX + ".cmd." + cmd);
            }
        }
        return tags;
    }

    /** タグに使える文字（{@code [A-Za-z0-9_.+-]}）以外を {@code _} に置き換える。null・空なら null（タグを付けない）。 */
    static String sanitize(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        return name.replaceAll("[^A-Za-z0-9_.+-]", "_");
    }

    /** SiegeBot が付けるタグか（{@code siegebot} そのもの、または {@code siegebot.} で始まるもの）。 */
    static boolean isOurs(String tag) {
        return tag != null && (tag.equals(PREFIX) || tag.startsWith(PREFIX + "."));
    }

    /**
     * エンティティのタグを desired に合わせる。{@link #isOurs} のタグのうち desired に無いものを外し、
     * 付いていないものを付ける。SiegeBot 以外のタグには触れない。変える必要がなければ何もしない。
     */
    static void apply(Entity e, Set<String> desired) {
        Set<String> current = e.getScoreboardTags();
        for (String t : Set.copyOf(current)) {
            if (isOurs(t) && !desired.contains(t)) {
                e.removeScoreboardTag(t);
            }
        }
        for (String t : desired) {
            if (!current.contains(t)) {
                e.addScoreboardTag(t);
            }
        }
    }
}
