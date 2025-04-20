package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.Register;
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
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;


import java.util.HashMap;
import java.util.Map;

import static es.upm.emse.absd.Utils.*;

@Log
public class RegistrationManager extends Agent {
    private static final String LOG_PREFIX = ANSI_RED + "RegistrationManager: ";

    private final Codec codec = new SLCodec();
    private final Ontology ontologyWOA = OntologyWOA.getInstance();
    private final Ontology ontologyTeam2 = OntologyTeam2.getInstance();

    private boolean isRegistrationPhase = true;
    private final Map<String, AID> registeredTribes = new HashMap<>();

    @Override
    protected void setup() {

        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontologyWOA);
        getContentManager().registerOntology(ontologyTeam2);

        registerInYellowPages();

        //receive end of registration phase notification
        addBehaviour(new CyclicBehaviour(){
            public void action() {
                MessageTemplate mt = MessageTemplate.and(
                        MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                        MessageTemplate.MatchContent("End of registration phase")  // Match the ontologyWOA set in the accountant
                );
                ACLMessage msg = receive(mt);
                if (msg != null) {
                    log.info(ANSI_GREEN + this.getAgent().getLocalName() + " received end of registration notification");
                    isRegistrationPhase = false;
                }
            }
        });

        // Handle registration requests
        addBehaviour(new HandleRegistrationRequestBehaviour());
    }

    private void registerInYellowPages() {
        if (Utils.register(this, "RegistrationManager")) {
            log.info("Registration Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Registration Manager service in Yellow Pages.");
        }
    }

    /**
     * Listen for registration requests and respond to them
     */
    private class HandleRegistrationRequestBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                    MessageTemplate.MatchOntology(ontologyWOA.getName())
            );
            ACLMessage msg = receive(mt);
            if (msg!=null) {
                try {
                    ContentElement content = getContentManager().extractContent(msg);

                    if (!(content instanceof Action action) || !(action.getAction() instanceof Register register)) {
                        ACLMessage notUnderstood = msg.createReply();
                        notUnderstood.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                        send(notUnderstood);
                        return;
                    }

                    String tribeName = msg.getSender().getLocalName();
                    AID tribeAID = msg.getSender();
                    log.info(LOG_PREFIX + "Received registration for tribe: " + tribeName);

                    if(!isRegistrationPhase) {
                        ACLMessage refuse = msg.createReply();
                        refuse.setPerformative(ACLMessage.REFUSE);
                        refuse.setContent("Registration phase is over");
                        log.warning(LOG_PREFIX + "Refused registration of " + tribeName
                                + ", registration phase is over");
                        send(refuse);
                        return;
                    }

                    ACLMessage agree = msg.createReply();
                    agree.setPerformative(ACLMessage.AGREE);
                    send(agree);
                    log.info(LOG_PREFIX + "Agreed registration of " + tribeName);

                    if (registeredTribes.containsKey(tribeName)) {
                        ACLMessage failure = msg.createReply();
                        failure.setPerformative(ACLMessage.FAILURE);
                        failure.setContent("Tribe already registered");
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
                    send(inform);
                    log.info(LOG_PREFIX + "Tribe " + tribeName + " successfully registered.");
                    sendInformToAccountant(tribeAID);
                    sendInformToMapManager(tribeAID);
                    provideForUnitManager(tribeAID);
                    sendInformToUnitManager(tribeName, tribeAID);

                } catch (Exception e) {
                    ACLMessage notUnderstood = msg.createReply();
                    notUnderstood.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                    send(notUnderstood);
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }

    private void sendInformToUnitManager(String tribeName, AID tribeAID) {
        AID[] unitManagers = Utils.searchDF(this, "UnitManager");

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
        AID[] accountants = Utils.searchDF(this, "TribeAccountant");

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
        AID[] mapManagers = Utils.searchDF(this, "MapManager");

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

    private void provideForUnitManager(AID tribeAID) {
        AID[] unitManagers = Utils.searchDF(this, "UnitManager");

        if (unitManagers != null && unitManagers.length > 0) {
            AID unitManager = unitManagers[0];

            InformRegistration informAction = new InformRegistration();
            informAction.setTribeAID(tribeAID);

            ACLMessage unitManagerMessage = new ACLMessage(ACLMessage.INFORM);
            unitManagerMessage.setOntology(ontologyTeam2.getName());
            unitManagerMessage.setLanguage(codec.getName());
            unitManagerMessage.addReceiver(unitManager);
            unitManagerMessage.setConversationId("provide-for-unit-manager-registration");

            try {
                getContentManager().fillContent(unitManagerMessage, new Action(unitManager, informAction));
                unitManagerMessage.setContent("TribeName: " + tribeAID.getLocalName() + ", TribeControllerAID: " + tribeAID.getName());
                //log.info("Send identification of " + content + "and " + tribeAID.getLocalName() + " to UnitManager");
                send(unitManagerMessage);
                log.info(LOG_PREFIX + "informed UnitManager about " + tribeAID.getLocalName());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
