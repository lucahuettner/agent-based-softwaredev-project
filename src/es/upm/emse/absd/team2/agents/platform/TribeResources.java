package es.upm.emse.absd.team2.agents.platform;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TribeResources {
    float gold;
    float wood;
    float stone;
    float storageCapacity;

    public TribeResources(float gold, float wood, float stone, float storageCapacity) {
        this.gold = gold;
        this.wood = wood;
        this.stone = stone;
        this.storageCapacity = storageCapacity;
    }
}
