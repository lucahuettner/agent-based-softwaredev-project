package es.upm.emse.absd.team2.agents.platform.behaviours.buildingManager;

public class ResourceCost {
    private int wood;
    private int gold;
    private int stone;

    public ResourceCost(int wood, int gold, int stone) {
        this.wood = wood;
        this.gold = gold;
        this.stone = stone;
    }

    public int getWood() {
        return wood;
    }

    public int getGold() {
        return gold;
    }

    public int getStone() {
        return stone;
    }

    @Override
    public String toString() {
        return "wood=" + wood + ", gold=" + gold + ", stone=" + stone;
    }
}

