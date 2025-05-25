package es.upm.emse.absd.team2;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager.ResourceCost;

public class Team2Utils {
    //ConversationIds
    public static final String FORWARD_CONSTRUCT_BUILDING = "forwardConstructBuilding";

    public static int convertToMs(int gameHours) {
        int hourLengthInSeconds = Integer.parseInt(Utils.getConfigProperty("hour_length"));

        return gameHours * hourLengthInSeconds * 1000;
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
        return new ResourceCost(wood, gold, stone);  // Your own class to hold these values
    }



}

