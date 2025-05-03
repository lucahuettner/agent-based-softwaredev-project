package es.upm.emse.absd.team2;

import es.upm.emse.absd.Utils;

public class Team2Utils {
    public static int convertToMs(int gameHours) {
        int hourLengthInSeconds = Integer.parseInt(Utils.getConfigProperty("hour_length"));

        return gameHours * hourLengthInSeconds * 1000;
    }
}
