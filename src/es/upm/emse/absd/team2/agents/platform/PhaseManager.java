package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.UIHelper;
import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.team2.agents.tribe.TribeController;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.Behaviour;
import jade.core.behaviours.SequentialBehaviour;
import jade.core.behaviours.WakerBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.MessageTemplate;
import jade.proto.SubscriptionResponder;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;


import java.util.ArrayList;
import java.util.List;

import static es.upm.emse.absd.Utils.ANSI_CYAN;
import static es.upm.emse.absd.Utils.deregister;

@Log
public class PhaseManager extends Agent {
    private static final String LOG_PREFIX = ANSI_CYAN + "PhaseManager: ";
    private List<SubscriptionResponder.Subscription> subscribers = new ArrayList<>();

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();

    @Override
    protected void setup() {

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);

        float durationRegistration = Float.parseFloat(Utils.getConfigProperty("duration_registration"));
        float durationMatch = Float.parseFloat(Utils.getConfigProperty("duration_match"));

        log.info(LOG_PREFIX + "duration_registration: " + durationRegistration
                + " duration_match: " + durationMatch);

        SequentialBehaviour phaseSequence = new SequentialBehaviour();

        // Registration Phase
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, (long) (durationRegistration * 1000)) {
            protected void onWake() {
                log.info(LOG_PREFIX + "Registration phase ended.");
                notifySubscribersRegistrationEnd();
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
                notifySubscribersMatchEnd();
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

        //TEST subscription

        MessageTemplate template = MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);
        addBehaviour(new SubscriptionResponder(this, template, new SubscriptionResponder.SubscriptionManager() {

            public boolean register(SubscriptionResponder.Subscription s) {
                System.out.println("Subscriber registered: " + s.getMessage().getSender().getLocalName());
                subscribers.add(s);
                return true;
            }

            public boolean deregister(SubscriptionResponder.Subscription s) {
                return subscribers.remove(s);
            }
        }));
    }

    private void notifySubscribersRegistrationEnd () {
        for (SubscriptionResponder.Subscription s : subscribers) {
            ACLMessage inform = s.getMessage().createReply();
            inform.setPerformative(ACLMessage.INFORM);
            inform.setContent("End of registration phase");
            s.notify(inform);
        }
        System.out.println("Notified all subscribers of end of registration phase");
    }

    private void registerInYellowPages() {
        // Register the service
        if (Utils.register(this, "PhaseManager")) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

/*    private void notifyRegistrationEnd() {
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(new AID("TribeController", AID.ISLOCALNAME));
        msg.addReceiver(new AID("RegistrationManager", AID.ISLOCALNAME));
        msg.setContent("End of registration phase");
        send(msg);
        log.info(LOG_PREFIX + "Sent end of registration phase notification.");
    }*/

    private void notifySubscribersMatchEnd () {;
        for (SubscriptionResponder.Subscription s : subscribers) {
            ACLMessage inform = s.getMessage().createReply();
            inform.setPerformative(ACLMessage.INFORM);
            inform.setContent("End of match phase");
            s.notify(inform);
        }
        System.out.println("Notified all subscribers of end of match phase");
    }

    /*private void notifyMatchEnd() {
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(new AID("TribeController", AID.ISLOCALNAME));
        msg.setContent("End of match phase");
        send(msg);
        log.info(LOG_PREFIX + "Sent end of match phase notification.");
    }*/


}

