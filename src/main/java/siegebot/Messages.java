package siegebot;

import org.bukkit.command.CommandSender;

/** コマンドの返事の送り方。ほかのクラスに依存しない（循環を作らないための一番下の層）。 */
final class Messages {

    private static final String PREFIX = "[SiegeBot] ";

    private Messages() {
    }

    /** 「[SiegeBot] 」を付けて送り手に 1 行送る。 */
    static void msg(CommandSender sender, String text) {
        sender.sendMessage(PREFIX + text);
    }
}
