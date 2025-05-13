package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.Register;
import es.upm.emse.absd.team2.helpers.PhaseSubscriptionHelper;
import es.upm.emse.absd.team2.ontology.OntologyTeam2;
import es.upm.emse.absd.team2.ontology.actions.InformRegistration;
import jade.content.ContentElement;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.SubscriptionInitiator;
import lombok.extern.java.Log;


import java.util.HashMap;
import java.util.Map;

import static es.upm.emse.absd.Utils.*;

@Log
public class RegistrationManager extends Agent {
    private static final String LOG_PREFIX = ANSI_GREEN + "RegistrationManager: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    private int currentPhase = 0;
    private final Map<String, AID> registeredTribes = new HashMap<>();

    @Override
    protected void setup() {

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();

        addBehaviour(new HandleRegistrationRequestBehaviour());

        PhaseSubscriptionHelper.subscribeToPhaseManager(
                this,
                ontologyWOA,
                codec,
                LOG_PREFIX,
                this::onPhaseChanged
        );

    }

    private void registerInYellowPages() {
        if (Utils.register(this, REGISTRATION_MANAGER)) {
            log.info("Registration Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Registration Manager service in Yellow Pages.");
        }
    }

    private void onPhaseChanged(int newPhase) {
        currentPhase = newPhase;
        log.info(LOG_PREFIX + "New phase received in onPhaseChanged: " + newPhase);

        switch (newPhase) {
            case 1:
                log.info(LOG_PREFIX + "Match phase started.");
                break;
            case 2:
                log.info(LOG_PREFIX + "Results phase started.");
                break;
            default:
                log.severe(LOG_PREFIX + "Unknown phase received: " + newPhase);
        }
    }

    /**
     * Listen for registration requests and respond to them
     */
    private class HandleRegistrationRequestBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.and(
                            MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                            MessageTemplate.MatchOntology(ontologyWOA.getName())
                    ),
                    MessageTemplate.MatchConversationId(Utils.REGISTER_REQUEST)
            );


            ACLMessage msg = receive(mt);
            if (msg!=null) {
                try {
                    ContentElement content = getContentManager().extractContent(msg);

                    if (!(content instanceof Action action) || !(action.getAction() instanceof Register register)) {
                        ACLMessage notUnderstood = msg.createReply();
                        notUnderstood.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                        notUnderstood.setConversationId(Utils.REGISTER_REQUEST);
                        send(notUnderstood);
                        return;
                    }

                    String tribeName = msg.getSender().getLocalName();
                    AID tribeAID = msg.getSender();
                    log.info(LOG_PREFIX + "Received registration for tribe: " + tribeName);

                    if(!isRegistrationPhase()) {
                        ACLMessage refuse = msg.createReply();
                        refuse.setPerformative(ACLMessage.REFUSE);
                        refuse.setContent("Registration phase is over");
                        refuse.setConversationId(Utils.REGISTER_REQUEST);
                        log.warning(LOG_PREFIX + "Refused registration of " + tribeName
                                + ", registration phase is over");
                        send(refuse);
                        return;
                    }

                    ACLMessage agree = msg.createReply();
                    agree.setPerformative(ACLMessage.AGREE);
                    agree.setConversationId(Utils.REGISTER_REQUEST);
                    send(agree);
                    log.info(LOG_PREFIX + "Agreed registration of " + tribeName);

                    if (registeredTribes.containsKey(tribeName)) {
                        ACLMessage failure = msg.createReply();
                        failure.setPerformative(ACLMessage.FAILURE);
                        failure.setContent("Tribe already registered");
                        failure.setConversationId(Utils.REGISTER_REQUEST);
                        log.warning(LOG_PREFIX + "Tribe " + tribeName + " already registered");
                        send(failure);
                        return;
                    }

                    // Register the tribe
                    registeredTribes.put(tribeName, tribeAID);

                    // Inform the tribe registration is successful
                    ACLMessage inform = msg.createReply();
                    inform.setPerformative(ACLMessage.INFORM);
                    inform.setContent("Tribe " + tribeName + " successfully registered.");
                    inform.setConversationId(Utils.REGISTER_REQUEST);
                    send(inform);
                    log.info(LOG_PREFIX + "Tribe " + tribeName + " successfully registered.");
                    sendInformToAccountant(tribeAID);
                    sendInformToMapManager(tribeAID);
                    sendInformToUnitManager(tribeName, tribeAID);

                } catch (Exception e) {
                    ACLMessage notUnderstood = msg.createReply();
                    notUnderstood.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                    notUnderstood.setConversationId(Utils.REGISTER_REQUEST);
                    send(notUnderstood);
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

    private boolean isRegistrationPhase() {
        return currentPhase == 0;
    }

    private void sendInformToUnitManager(String tribeName, AID tribeAID) {
        AID[] unitManagers = Utils.searchDF(this, UNIT_MANAGER);

        if (unitManagers != null && unitManagers.length > 0) {
            AID unitManager = unitManagers[0]; // Take the first found

            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(unitManager);
            msg.setConversationId("new-tribe-registration");

            // Send tribe name and AID in plain text format (e.g., separated by comma)
            msg.setContent("TribeName:" + tribeName + ",AID:" + tribeAID.getName());

            send(msg);
            log.info(LOG_PREFIX + "informed UnitManager about new tribe: " + tribeName);
        } else {
            log.severe(LOG_PREFIX + " could not find any UnitManager");
        }
    }

    private void sendInformToAccountant(AID tribeAID) {
        AID[] accountants = Utils.searchDF(this, TRIBE_ACCOUNTANT);

        if (accountants != null && accountants.length > 0) {
            AID accountant = accountants[0]; // Take the first match

            InformRegistration informAction = new InformRegistration();
            informAction.setTribeAID(tribeAID);

            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(accountant);
            msg.setOntology(ontologyTeam2.getName());
            msg.setLanguage(codec.getName());
            msg.setConversationId("inform-accountant-registration");

            try {
                getContentManager().fillContent(msg, new Action(accountant, informAction));
                send(msg);
                log.info(LOG_PREFIX + "informed TribeAccountant about " + tribeAID.getLocalName());
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            log.severe(LOG_PREFIX + " could not find any TribeAccountant");
        }
    }
    private void sendInformToMapManager(AID tribeAID) {
        AID[] mapManagers = Utils.searchDF(this, MAP_MANAGER);

        if (mapManagers != null && mapManagers.length > 0) {
            AID mapManager = mapManagers[0];

            InformRegistration informAction = new InformRegistration();
            informAction.setTribeAID(tribeAID);

            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.addReceiver(mapManager);
            msg.setOntology(ontologyTeam2.getName());
            msg.setLanguage(codec.getName());
            msg.setConversationId("inform-map-manager-registration");

            try {
                getContentManager().fillContent(msg, new Action(mapManager, informAction));
                send(msg);
                log.info(LOG_PREFIX + "informed MapManager about " + tribeAID.getLocalName());
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            log.severe(LOG_PREFIX + " could not find any MapManager");
        }
    }
}
