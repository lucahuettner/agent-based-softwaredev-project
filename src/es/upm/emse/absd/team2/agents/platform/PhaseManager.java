package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import jade.core.Agent;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

@Log
public class PhaseManager extends Agent {

    @Override
    protected void setup() {
        float durationRegistration = Float.parseFloat(Utils.getConfigProperty("duration_registration"));
        float durationMatch = Float.parseFloat(Utils.getConfigProperty("duration_match"));

        log.info(ANSI_CYAN+ "duration_registration: " + durationRegistration
                + " duration_match: " + durationMatch);
    }
}
