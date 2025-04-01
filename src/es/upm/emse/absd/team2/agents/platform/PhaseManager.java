package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.SequentialBehaviour;
import jade.core.behaviours.WakerBehaviour;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;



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

        //Notify agent about end of registration
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, (long) (durationRegistration * 1000)) {
            protected void onWake() {
                ACLMessage msg =new ACLMessage(ACLMessage.INFORM);
                msg.addReceiver(new AID("TribeController",AID.ISLOCALNAME));
                msg.addReceiver(new AID("RegistrationManager",AID.ISLOCALNAME));
                msg.setContent("End of registration phase");
                send(msg);
            }
        });

        //notify agent about end of match
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, (long) (durationMatch * 1000)) {
            protected void onWake() {
                ACLMessage msg =new ACLMessage(ACLMessage.INFORM);
                msg.addReceiver(new AID("TribeController",AID.ISLOCALNAME));
                msg.setContent("End of match phase");
                send(msg);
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
            log.info("Phase Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Phase Manager service in Yellow Pages.");
        }
    }
}

