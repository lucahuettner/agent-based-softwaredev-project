package es.upm.emse.absd.team2;

import es.upm.emse.absd.Utils;

public class Team2Utils {
    //ConversationIds
    public static final String FORWARD_CONSTRUCT_BUILDING = "forwardConstructBuilding";

    public static int convertToMs(int gameHours) {
        int hourLengthInSeconds = Integer.parseInt(Utils.getConfigProperty("hour_length"));

        return gameHours * hourLengthInSeconds * 1000;
    }
}
