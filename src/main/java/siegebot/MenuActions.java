package siegebot;

import java.util.List;
import java.util.Set;
import org.bukkit.entity.Player;

/**
 * 指揮メニュー（{@link CommandMenu}）が、指示の選択と実行のために呼ぶ操作。{@link PlayerCommand} が実装する。
 * メニューが PlayerCommand を直接参照しないための窓口。
 */
interface MenuActions {

    /** 指示する相手に選べるボット: 今自分が指揮しているボット（自分のボットと、譲られて預かっているボット）。 */
    List<SoldierBot> candidates(Player p, Side side);

    /** 選んでいる相手のボット名（選んだ順）。空なら全員。 */
    Set<String> selectedNames(Player p, Side side);

    /** 指示する相手を、そのボット 1 体だけにする（null で全員）。 */
    void select(Player p, String botName);

    /** 指示する相手にそのボットを足す（選んでいれば外す）。 */
    void toggle(Player p, String botName);

    /** 指示が効くボット: 選んだ相手（全員か、選んだ 1 体・複数体）。 */
    List<SoldierBot> targets(Player p, Side side);

    /** 自分についてこさせる。構えは今のまま。 */
    void follow(Player p, Side side);

    /** 自分の所（足元の地面）へ瞬間移動させる。 */
    void callToMe(Player p, Side side);

    /** 戦闘をやめさせ、持ち場（ついてこいなら自分）へ戻らせる。 */
    void retreat(Player p, Side side);

    /** 視点の先（見ているブロックの、見ている面の手前）を守らせる。 */
    void holdLookPoint(Player p, Side side);

    /** 構えだけを変える。動き（追従・地点を守る）はそのまま。 */
    void setStance(Player p, Side side, Order.Stance stance);
}
