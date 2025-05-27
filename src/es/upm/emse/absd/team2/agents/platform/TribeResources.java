package es.upm.emse.absd.team2.agents.platform;

import jade.core.AID;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class TribeResources {
    float gold;
    float wood;
    float stone;
    float storageCapacity;
    int storeBuildingsCount = 0; // Number of store buildings constructed
    int townHallBuildingsCount = 0; // Number of town hall buildings constructed
    //TODO check if this is correct way to store units
    List<AID> units;

    public TribeResources(float gold, float wood, float stone, float storageCapacity) {
        this.gold = gold;
        this.wood = wood;
        this.stone = stone;
        this.storageCapacity = storageCapacity;
        this.units = new ArrayList<>();
    }
}
