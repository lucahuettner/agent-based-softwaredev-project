package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import jade.core.Agent;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_YELLOW;

@Log
public class UnitManager extends Agent {
    private static final String LOG_PREFIX = ANSI_YELLOW + "UnitManager: ";

    @Override
    protected void setup() {
        registerInYellowPages();
    }

    private void registerInYellowPages() {
        if (Utils.register(this, "UnitManager")) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }
}
