package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.team2.HexGrid;
import jade.core.Agent;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_BLUE;

@Log
public class MapManager extends Agent {

    private static final String LOG_PREFIX = ANSI_BLUE + "MapManager: ";
    private HexGrid mainMap;
    private int mapHeight;
    private int mapWidth;

    @Override
    protected void setup() {
        registerInYellowPages();
        createEmptyMap();
    }

    private void createEmptyMap() {
        String[] dimensions = Utils.getConfigProperty("map_dimensions").split(",");
        mapHeight = Integer.parseInt(dimensions[0]);
        mapWidth = Integer.parseInt(dimensions[1]);

        mainMap = new HexGrid(mapHeight,mapWidth);
        mainMap.printGrid();
    }

    private void registerInYellowPages() {
        if (Utils.register(this, "MapManager")) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }
}
