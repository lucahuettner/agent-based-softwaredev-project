package es.upm.emse.absd.team2;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager.ResourceCost;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Team2Utils {
    //ConversationIds
    public static final String FORWARD_CONSTRUCT_BUILDING = "forwardConstructBuilding";
    public static final String INFORM_CONSTRUCTION_COMPLETE= "informConstructionComplete";
    public static final String FORWARD_MOVE_UNIT = "forwardMoveUnit";

    public static int convertToMs(int gameHours) {
        int hourLengthInSeconds = Integer.parseInt(Utils.getConfigProperty("hour_length"));

        return gameHours * hourLengthInSeconds * 1000;
    }

    private static final Pattern TRIBE_PATTERN = Pattern.compile("Tribe(\\d+)Controller");

    /**
     * Extracts the tribe number from agent names like:
     * - "Tribe2Controller"
     * - "UnitController_Tribe2Controller_unit1"
     *
     * @param name The agent name or localName
     * @return the tribe number as int
     * @throws IllegalArgumentException if the pattern is not matched
     */
    public static int extractTribeNumber(String name) {
        Matcher matcher = TRIBE_PATTERN.matcher(name);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        } else {
            throw new IllegalArgumentException("Could not extract tribe number from: " + name);
        }
    }

    public static ResourceCost getBuildingCost(String buildingType) {
        int wood = 0, gold = 0, stone = 0;
        if (buildingType.equals(Building.BuildingTypes.TOWN_HALL)) {
            wood = Integer.parseInt(Utils.getConfigProperty("cost_townhall_wood"));
            gold = Integer.parseInt(Utils.getConfigProperty("cost_townhall_gold"));
            stone = Integer.parseInt(Utils.getConfigProperty("cost_townhall_stone"));
        } else if (buildingType.equals(Building.BuildingTypes.STORE)) {
            wood = Integer.parseInt(Utils.getConfigProperty("cost_store_wood"));
            gold = Integer.parseInt(Utils.getConfigProperty("cost_store_gold"));
            stone = Integer.parseInt(Utils.getConfigProperty("cost_store_stone"));
        }
        return new ResourceCost(wood, gold, stone);
    }
}
