package es.upm.emse.absd.team1.tribe.model;
import lombok.Data;

@Data
public class ResourcesTribe {
    private float wood;
    private float gold;
    private float stone;
    private float storageCapacity;
    private float freezeWood;
    private float freezeGold;
    private float freezeStone;
    private int units;
    private int buildings;

    public ResourcesTribe(){
       wood = 0;
       gold = 0;
       stone = 0;
       storageCapacity = 0;
       freezeWood = 0;
       freezeStone = 0;
       freezeGold = 0;
       units = 0;
       buildings = 0;
    }
}
