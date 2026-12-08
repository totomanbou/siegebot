package siegebot;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * 出ているボットの一覧と、Citizens の NPC の登録簿。読む側（{@link #all}・{@link #of}・{@link #get}・{@link #byEntity}・
 * {@link #ownedBy}・{@link #aliveLocations}）は各部品が使い、追加・削除は {@link BotManager} だけが行う。
 * {@link BotManager} やほかの部品には依存しない。メインスレッドからだけ呼ぶ。
 */
public final class BotRegistry {

    private final NPCRegistry npcRegistry;
    /** 名前を小文字にしたキー → ボット（出した順）。 */
    private final Map<String, SoldierBot> bots = new LinkedHashMap<>();

    public BotRegistry() {
        this.npcRegistry = CitizensAPI.createInMemoryNPCRegistry("siegebot");
    }

    // ---- 読む ----

    public Collection<SoldierBot> all() {
        return bots.values();
    }

    public List<SoldierBot> of(Side side) {
        List<SoldierBot> r = new ArrayList<>();
        for (SoldierBot b : bots.values()) {
            if (b.side == side) {
                r.add(b);
            }
        }
        return r;
    }

    public SoldierBot get(String name) {
        return name == null ? null : bots.get(name.toLowerCase(Locale.ROOT));
    }

    /** エンティティがボットならそのボット、違えば null。 */
    public SoldierBot byEntity(Entity e) {
        if (e == null || !npcRegistry.isNPC(e)) {
            return null;
        }
        NPC npc = npcRegistry.getNPC(e);
        for (SoldierBot b : bots.values()) {
            if (b.npc == npc) {
                return b;
            }
        }
        return null;
    }

    /** そのプレイヤーの専用のボット（出した順）。なければ空。 */
    public List<SoldierBot> ownedBy(UUID player) {
        List<SoldierBot> r = new ArrayList<>();
        if (player == null) {
            return r;
        }
        for (SoldierBot b : bots.values()) {
            if (player.equals(b.owner)) {
                r.add(b);
            }
        }
        return r;
    }

    /** 出ているボット（exclude に入っているものを除く）の今の位置。exclude は null 可。 */
    public List<Location> aliveLocations(Collection<SoldierBot> exclude) {
        List<Location> r = new ArrayList<>();
        for (SoldierBot b : bots.values()) {
            if (b.alive() && (exclude == null || !exclude.contains(b))) {
                r.add(b.npc.getEntity().getLocation());
            }
        }
        return r;
    }

    // ---- 書く（BotManager から） ----

    /** NPC を作るのに使う Citizens の登録簿。 */
    NPCRegistry npcRegistry() {
        return npcRegistry;
    }

    /** 名前（小文字にしてキーにする）でボットを加える。 */
    void put(String name, SoldierBot bot) {
        bots.put(name.toLowerCase(Locale.ROOT), bot);
    }

    /** 名前（小文字にしてキーにする）のボットを外して返す。いなければ null。 */
    SoldierBot remove(String name) {
        return bots.remove(name.toLowerCase(Locale.ROOT));
    }

    /** 全部外す。 */
    void clear() {
        bots.clear();
    }
}
