package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.Register;
import jade.content.lang.Codec;
import jade.content.onto.OntologyException;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;


import java.util.ArrayList;
import java.util.List;

import static es.upm.emse.absd.Utils.*;

@Log
public class RegistrationManager extends Agent {

    private boolean isRegistrationPhase;
    private List<String> registeredUsers;

    public RegistrationManager() {
        this.isRegistrationPhase = true;
        this.registeredUsers = new ArrayList<>();
    }

    @Override
    protected void setup() {

        //receive end of registration phase notification
        addBehaviour(new CyclicBehaviour(){
            public void action() {
                MessageTemplate mt = MessageTemplate.and(
                        MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                        MessageTemplate.MatchContent("End of registration phase")  // Match the ontology set in the accountant
                );
                ACLMessage msg = receive(mt);
                if (msg != null) {
                    log.info(ANSI_GREEN + this.getAgent().getLocalName() + " received end of registration notification");
                    isRegistrationPhase = false;
                }
            }
        });

        addBehaviour(new CyclicBehaviour() {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.and(
                        MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                        MessageTemplate.MatchSender(new AID("TribeController", AID.ISLOCALNAME))
  // Match the ontology set in the accountant
                );
                ACLMessage msg = receive(mt);
                if (msg!=null) {
                    String content = msg.getContent();

                    //TODO change
                    ACLMessage registrationReply = msg.createReply();
                    registrationReply.setOntology(OntologyWOA.getInstance().getName());
                    registrationReply.addReceiver(new AID("TribeController",AID.ISLOCALNAME));

                    if (!isRegistrationPhase) {
                        registrationReply.setPerformative(ACLMessage.REFUSE);
                        registrationReply.setContent("Registration phase is closed.");
                    }
                    else if (!isValidTribeName(content)) {
                        registrationReply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                        registrationReply.setContent("Invalid tribe name.");
                    }
                    else if (registeredUsers.contains(content)) {
                        registrationReply.setPerformative(ACLMessage.FAILURE);
                        registrationReply.setContent("Tribe already registered.");
                    }
                    else {
                        //TODO use TribeAccountant for this?
                        registeredUsers.add(content);

                        //Is registration already completed with this?
                        ACLMessage reply = new ACLMessage(ACLMessage.INFORM);
                        reply.addReceiver(new AID("TribeAccountant", AID.ISLOCALNAME));
                        AID tribeAID = new AID(content, AID.ISLOCALNAME);
                        reply.setContent(tribeAID.getLocalName());
                        send(reply);

                        // Send information to UnitManager
                        AID tribeControllerAID = msg.getSender();
                        ACLMessage unitManagerMessage = new ACLMessage(ACLMessage.INFORM);
                        unitManagerMessage.addReceiver(new AID("UnitManager", AID.ISLOCALNAME));
                        unitManagerMessage.setContent("TribeName: " + content + ", TribeControllerAID: " + tribeControllerAID.getName());
                        send(unitManagerMessage);
                        log.info("Send identification of " + content + "and " + tribeControllerAID.getLocalName() + " to UnitManager");


                        registrationReply.setPerformative(ACLMessage.AGREE);
                        registrationReply.setContent("Registration accepted. You have been registered!");
                    }

                    send(registrationReply);
                }
            }
        });

        registerInYellowPages();
    }

    private boolean isValidTribeName(String tribeName) {
        return tribeName != null &&
                tribeName.matches("Tribe-\\d+");
    }

    private void registerInYellowPages() {
        if (Utils.register(this, "RegistrationManager")) {
            log.info("Registration Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Registration Manager service in Yellow Pages.");
        }
    }
}
