package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.UIHelper;
import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;

import es.upm.emse.absd.ontology.concepts.NewPhase;
import es.upm.emse.absd.team2.Team2Utils;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.core.behaviours.SequentialBehaviour;
import jade.core.behaviours.WakerBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.MessageTemplate;
import jade.proto.SubscriptionResponder;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;


import java.util.ArrayList;
import java.util.List;

import static es.upm.emse.absd.Utils.*;

@Log
public class PhaseManager extends Agent {
    private static final String LOG_PREFIX = ANSI_BLUE + "PhaseManager: ";
    private final List<SubscriptionResponder.Subscription> subscribers = new ArrayList<>();

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();

    @Override
    protected void setup() {

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        registerInYellowPages();

        int durationRegistration = Integer.parseInt(Utils.getConfigProperty("duration_registration"));
        int durationMatch = Integer.parseInt(Utils.getConfigProperty("duration_match"));

        log.info(LOG_PREFIX + "duration_registration: " + durationRegistration
                + " duration_match: " + durationMatch);

        SequentialBehaviour phaseSequence = new SequentialBehaviour();

        // Registration Phase
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, Team2Utils.convertToMs(durationRegistration)) {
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
        phaseSequence.addSubBehaviour(new WakerBehaviour(this, Team2Utils.convertToMs(durationMatch)) {
            protected void onWake() {
                UIHelper.endGame();
                log.info(LOG_PREFIX + "Match phase ended.");
                notifySubscribersMatchEnd();
            }
            public void onStart() {
                super.onStart();
                UIHelper.startGame(Utils.getConfigProperty("map_file"), List.of("test", "player2"));
                log.info(LOG_PREFIX + "Match phase started.");
            }
        });

        // Add the sequence to the agent
        addBehaviour(phaseSequence);

        MessageTemplate template = MessageTemplate.MatchPerformative(ACLMessage.SUBSCRIBE);
        addBehaviour(new SubscriptionResponder(this, template, new SubscriptionResponder.SubscriptionManager() {

            @Override
            public boolean register(SubscriptionResponder.Subscription s) {
                log.info(LOG_PREFIX + "Subscriber registered: " + s.getMessage().getSender().getLocalName());
                subscribers.add(s);
                ACLMessage reply = s.getMessage().createReply();
                reply.setPerformative(ACLMessage.AGREE);
                send(reply);
                return true;
            }

            @Override
            public boolean deregister(SubscriptionResponder.Subscription s) {
                return subscribers.remove(s);
            }
        }));
    }

    private void notifySubscribersRegistrationEnd() {
        NewPhase newPhase = new NewPhase();
        newPhase.setPhase(1);
        notifySubscribersOfNewPhase(newPhase);
    }

    private void notifySubscribersMatchEnd () {
        NewPhase newPhase = new NewPhase();
        newPhase.setPhase(2);
        notifySubscribersOfNewPhase(newPhase);
    }

    private void notifySubscribersOfNewPhase(NewPhase newPhase) {
        log.info(LOG_PREFIX + "Sending phase notification to " + subscribers.size() + " subscribers.");

        for (SubscriptionResponder.Subscription s : subscribers) {
            try {
                ACLMessage inform = s.getMessage().createReply();
                inform.setPerformative(ACLMessage.INFORM);
                inform.setOntology(ontologyWOA.getName());
                inform.setLanguage(codec.getName());

                getContentManager().fillContent(inform, new Action(s.getMessage().getSender(), newPhase));

                s.notify(inform);
            } catch (Exception e) {
                log.severe(LOG_PREFIX + "Error notifying subscribers of phase: " + newPhase.getPhase());
                e.printStackTrace();
            }
        }
        log.info(LOG_PREFIX + "Notified all subscribers of new phase: " + newPhase.getPhase());
    }

    private void registerInYellowPages() {
        if (Utils.register(this, PHASE_MANAGER)) {
            log.info(LOG_PREFIX + "service registered in Yellow Pages.");
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }

}

