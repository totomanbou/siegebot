package siegebot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BotTagsTest {

    @Test
    void ownerAndCommanderTagsKeepOrder() {
        List<String> tags = List.copyOf(BotTags.desiredTags(Side.ATTACK, UnitType.ARCHER, true, "Steve", "Alex"));
        assertEquals(List.of("siegebot", "siegebot.attack", "siegebot.archer", "siegebot.owner.Steve", "siegebot.cmd.Alex"), tags);
        List<String> def = List.copyOf(BotTags.desiredTags(Side.DEFEND, UnitType.SPEARMAN, true, "Steve", "Steve"));
        assertEquals(List.of("siegebot", "siegebot.defend", "siegebot.spearman", "siegebot.owner.Steve", "siegebot.cmd.Steve"), def);
        assertEquals("siegebot.soldier", List.copyOf(BotTags.desiredTags(Side.ATTACK, UnitType.SOLDIER, true, "a", "b")).get(2));
    }

    @Test
    void noOwnerGetsNoownerAndNoCommander() {
        List<String> tags = List.copyOf(BotTags.desiredTags(Side.DEFEND, UnitType.SOLDIER, false, null, null));
        assertEquals(List.of("siegebot", "siegebot.defend", "siegebot.soldier", "siegebot.noowner"), tags);
        // 持ち主がいなければ、名前や指揮者が渡されても owner・cmd のタグは付けない
        List<String> ignored = List.copyOf(BotTags.desiredTags(Side.DEFEND, UnitType.SOLDIER, false, "Steve", "Alex"));
        assertEquals(tags, ignored);
    }

    @Test
    void ownerWithUnknownNameHasNeitherOwnerNorNoowner() {
        List<String> tags = List.copyOf(BotTags.desiredTags(Side.ATTACK, UnitType.SOLDIER, true, null, null));
        assertEquals(List.of("siegebot", "siegebot.attack", "siegebot.soldier"), tags);
        assertFalse(tags.contains("siegebot.noowner"));
        List<String> empty = List.copyOf(BotTags.desiredTags(Side.ATTACK, UnitType.SOLDIER, true, "", ""));
        assertEquals(tags, empty);
    }

    @Test
    void ownerWithoutCommanderName() {
        List<String> tags = List.copyOf(BotTags.desiredTags(Side.ATTACK, UnitType.SOLDIER, true, "Steve", null));
        assertEquals(List.of("siegebot", "siegebot.attack", "siegebot.soldier", "siegebot.owner.Steve"), tags);
    }

    @Test
    void nullSideAndTypeAreSkipped() {
        List<String> tags = List.copyOf(BotTags.desiredTags(null, null, true, "Steve", "Alex"));
        assertEquals(List.of("siegebot", "siegebot.owner.Steve", "siegebot.cmd.Alex"), tags);
        assertEquals(List.of("siegebot", "siegebot.noowner"), List.copyOf(BotTags.desiredTags(null, null, false, null, null)));
    }

    @Test
    void namesAreSanitizedInsideTags() {
        List<String> tags = List.copyOf(BotTags.desiredTags(Side.ATTACK, UnitType.SOLDIER, true, "*Steve", "a b"));
        assertEquals("siegebot.owner._Steve", tags.get(3));
        assertEquals("siegebot.cmd.a_b", tags.get(4));
    }

    @Test
    void sanitizeReplacesUnsafeCharacters() {
        assertEquals("Steve_1", BotTags.sanitize("Steve_1"));
        assertEquals("a.b+c-d", BotTags.sanitize("a.b+c-d"));
        assertEquals("___", BotTags.sanitize("日本語"));
        assertEquals("a_b", BotTags.sanitize("a b"));
        assertEquals("a_b_c_d", BotTags.sanitize("a@b#c$d"));
        assertEquals("_Steve", BotTags.sanitize("*Steve")); // Bedrock の接頭辞のような記号
        assertNull(BotTags.sanitize(""));
        assertNull(BotTags.sanitize(null));
    }

    @Test
    void isOursMatchesOnlyOurPrefix() {
        assertTrue(BotTags.isOurs("siegebot"));
        assertTrue(BotTags.isOurs("siegebot.x"));
        assertTrue(BotTags.isOurs("siegebot.owner.Steve"));
        assertFalse(BotTags.isOurs("siegebotx"));
        assertFalse(BotTags.isOurs("other"));
        assertFalse(BotTags.isOurs("my.siegebot"));
        assertFalse(BotTags.isOurs(""));
        assertFalse(BotTags.isOurs(null));
    }

    @Test
    void everyDesiredTagIsOurs() {
        for (Side side : Side.values()) {
            for (UnitType type : UnitType.values()) {
                for (String t : BotTags.desiredTags(side, type, true, "日本語 name", "x y")) {
                    assertTrue(BotTags.isOurs(t), t);
                }
            }
        }
    }
}
