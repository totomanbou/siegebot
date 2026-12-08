package siegebot;

/** 複数のクラスが読む定数。ほかのクラスに依存しない（循環を作らないための一番下の層）。 */
final class Constants {

    private Constants() {
    }

    /** ボットの行動の判断の間隔（tick）。 */
    static final int BOT_TICK_PERIOD = 10;
    /** 盾の判断の間隔（tick）。 */
    static final int SHIELD_TICK_PERIOD = 2;
    /** 横隊の間隔（ブロック）。 */
    static final double FORMATION_SPACING = 1.6;
    /** 1 列に並べる最大の人数（これより多ければ 2 列以上）。 */
    static final int FORMATION_ROW_MAX = 5;
    /** 横隊の自分の位置にこの距離まで寄れば着いたとする（ブロック）。 */
    static final double FORMATION_ARRIVE = 0.6;
}
