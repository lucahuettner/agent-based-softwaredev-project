package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import jade.core.Agent;
import lombok.extern.java.Log;

import java.util.HashMap;
import java.util.Map;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

@Log
public class TribeAccountant extends Agent {

    private float initialStorage;
    private float initialStone;
    private float initialGold;
    private float initialWood;

    private Map<String, TribeResources> tribeResourcesMap = new HashMap<>();

    @Override
    protected void setup() {
        initialStorage = Float.parseFloat(Utils.getConfigProperty("initial_storage"));
        initialStone = Float.parseFloat(Utils.getConfigProperty("initial_stone"));
        initialGold = Float.parseFloat(Utils.getConfigProperty("initial_gold"));
        initialWood = Float.parseFloat(Utils.getConfigProperty("initial_wood"));

        log.info(ANSI_CYAN + "initialStorage: " + initialStorage);
        log.info(ANSI_CYAN + "initialStone: " + initialStone);
        log.info(ANSI_CYAN + "initialGold: " + initialGold);
        log.info(ANSI_CYAN + "initialWood: " + initialWood);

    }

    private void createTribeRecord(String tribeName) {
        TribeResources resources = new TribeResources(initialGold, initialWood, initialStone, initialStorage);
        tribeResourcesMap.put(tribeName, resources);
    }
}
