// Copyright (c) 2026 AccelByte Inc. All Rights Reserved.
// This is licensed software from AccelByte Inc, for limitations
// and restrictions contact your company contract manager.

package net.accelbyte.matchmaking.function.grpc.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

/** Rulesets are read with the field names the Go, C# and Python apps use. */
public class GameRulesTests {

    private static final String RULESET = "{\"shipCountMin\":1,\"shipCountMax\":1,\"auto_backfill\":true,"
            + "\"alliance\":{\"min_number\":2,\"max_number\":2,\"player_min_number\":3,\"player_max_number\":4}}";

    @Test
    void snakeCaseRulesetsAreRead() {
        GameRules rules = new Gson().fromJson(RULESET, GameRules.class);

        assertTrue(rules.isAutoBackfill());
        assertEquals(2, rules.getAlliance().getMinNumber());
        assertEquals(2, rules.getAlliance().getMaxNumber());
        assertEquals(3, rules.getAlliance().getPlayerMinNumber());
        assertEquals(4, rules.getAlliance().getPlayerMaxNumber());
        // 2 teams of 3 to 4 players, not the 2-player default.
        assertEquals(6, rules.getMinPlayers());
        assertEquals(8, rules.getMaxPlayers());
    }

    @Test
    void anInvalidSnakeCaseAllianceIsInvalid() {
        GameRules rules = new Gson().fromJson("{\"alliance\":{\"min_number\":3,\"max_number\":1}}", GameRules.class);

        assertFalse(rules.getAlliance().isValid());
    }

    @Test
    void camelCaseRulesetsAreStillRead() {
        GameRules rules = new Gson().fromJson("{\"autoBackfill\":true,"
                + "\"alliance\":{\"minNumber\":2,\"maxNumber\":2,\"playerMinNumber\":3,\"playerMaxNumber\":4}}",
                GameRules.class);

        assertTrue(rules.isAutoBackfill());
        assertEquals(6, rules.getMinPlayers());
        assertEquals(8, rules.getMaxPlayers());
    }
}
