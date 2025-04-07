package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.UIHelper;
import es.upm.emse.absd.Utils;
import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.SequentialBehaviour;
import jade.core.behaviours.WakerBehaviour;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;


import java.util.List;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

@Log
public class PhaseManager extends Agent {
    private static final String LOG_PREFIX = ANSI_CYAN + "PhaseManager: ";

    @Override
    protected void setup() {
        float durationRegistration = Float.parseFloat(Utils.getConfigProperty("duration_registration"));
        float durationMatch = Float.parseFloat(Utils.getConfigProperty("duration_match"));

        log.info(LOG_PREFIX + "duration_registration: " + durationRegistration
                + " duration_match: " + durationMatch);

        SequentialBehaviour phaseSequence = new SequentialBehaviour();

        // Registration Phase
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, (long) (durationRegistration * 1000)) {
            protected void onWake() {
                log.info(LOG_PREFIX + "Registration phase ended.");
                notifyRegistrationEnd();
            }
            public void onStart() {
                super.onStart();
                log.info(LOG_PREFIX + "Registration phase started.");
            }
        });

        // Match Phase
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, (long) (durationMatch * 1000)) {
            protected void onWake() {
                UIHelper.endGame();
                log.info(LOG_PREFIX + "Match phase ended.");
                notifyMatchEnd();
            }
            public void onStart() {
                super.onStart();
                UIHelper.startGame("test-map.json", List.of("test", "player2"));
                log.info(LOG_PREFIX + "Match phase started.");
            }
        });

        // Add the sequence to the agent
        addBehaviour(phaseSequence);

        //register in yellow pages
        registerInYellowPages();
    }

    private void registerInYellowPages() {
        // Register the service
        if (Utils.register(this, "PhaseManagerService")) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register Phase Manager service in Yellow Pages.");
        }
    }

    private void notifyRegistrationEnd() {
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(new AID("TribeController", AID.ISLOCALNAME));
        msg.addReceiver(new AID("RegistrationManager", AID.ISLOCALNAME));
        msg.setContent("End of registration phase");
        send(msg);
        log.info(LOG_PREFIX + "Sent end of registration phase notification.");
    }

    private void notifyMatchEnd() {
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(new AID("TribeController", AID.ISLOCALNAME));
        msg.setContent("End of match phase");
        send(msg);
        log.info(LOG_PREFIX + "Sent end of match phase notification.");
    }
}

