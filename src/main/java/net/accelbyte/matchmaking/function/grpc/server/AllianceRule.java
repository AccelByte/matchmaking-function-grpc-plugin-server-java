package net.accelbyte.matchmaking.function.grpc.server;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

/**
 * AllianceRule represents the alliance configuration for matchmaking.
 *
 * <p>Rulesets name these fields in snake_case, as the Go, C# and Python apps read them; the
 * camelCase names are accepted too.
 */
@Data
public class AllianceRule {
    @SerializedName(value = "min_number", alternate = "minNumber")
    private int minNumber;
    @SerializedName(value = "max_number", alternate = "maxNumber")
    private int maxNumber;
    @SerializedName(value = "player_min_number", alternate = "playerMinNumber")
    private int playerMinNumber;
    @SerializedName(value = "player_max_number", alternate = "playerMaxNumber")
    private int playerMaxNumber;

    /**
     * Validates the alliance rule configuration.
     * 
     * @return true if the rule is valid, false otherwise
     */
    public boolean isValid() {
        if (minNumber > maxNumber) {
            return false;
        }
        if (playerMinNumber > playerMaxNumber) {
            return false;
        }
        return true;
    }
}