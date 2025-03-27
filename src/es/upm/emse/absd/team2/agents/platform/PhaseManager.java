package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import jade.core.Agent;
import jade.core.behaviours.SequentialBehaviour;
import jade.core.behaviours.WakerBehaviour;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.ANSI_CYAN;
import static es.upm.emse.absd.Utils.ANSI_RED;

@Log
public class PhaseManager extends Agent {

    @Override
    protected void setup() {
        float durationRegistration = Float.parseFloat(Utils.getConfigProperty("duration_registration"));
        float durationMatch = Float.parseFloat(Utils.getConfigProperty("duration_match"));

        log.info(ANSI_CYAN+ "duration_registration: " + durationRegistration
                + " duration_match: " + durationMatch);

        SequentialBehaviour phaseSequence = new SequentialBehaviour();

        // Registration Phase
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, (long) (durationRegistration * 1000)) {
            protected void onWake() {
                log.info(ANSI_RED + "Registration phase ended.");
            }
            public void onStart() {
                super.onStart();
                log.info(ANSI_RED + "Registration phase started.");
            }
        });

        // Match Phase
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, (long) (durationMatch * 1000)) {
            protected void onWake() {
                log.info(ANSI_RED + "Match phase ended.");
            }
            public void onStart() {
                super.onStart();
                log.info(ANSI_RED + "Match phase started.");
            }
        });

        // Add the sequence to the agent
        addBehaviour(phaseSequence);
    }
}
