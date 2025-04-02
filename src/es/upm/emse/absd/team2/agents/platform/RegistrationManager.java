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

import static es.upm.emse.absd.Utils.ANSI_CYAN;
import static es.upm.emse.absd.Utils.ANSI_RED;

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
                ACLMessage msg = blockingReceive();
                if (msg.getContent().equals("End of registration phase")) {
                    log.info(this.getAgent().getLocalName() + " received end of registration notification");
                    isRegistrationPhase = false;
                } else {
                    block(); // Bloque le comportement jusqu'à l'arrivée d'un nouveau message
                }
            }
        });

        // process Registration request
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                MessageTemplate mt = MessageTemplate.and(
                        MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                        MessageTemplate.MatchOntology(OntologyWOA.getInstance().getName())
                );

                ACLMessage registrationMsg = myAgent.receive(mt);

                Register action = null;
                try {
                    action = (Register) getContentManager().extractContent(registrationMsg);
                } catch (Exception e) {
                    ACLMessage informMsg = new ACLMessage(ACLMessage.INFORM);
                    informMsg.setOntology(OntologyWOA.getInstance().getName());
                    send(informMsg);
                    return;
                }

                String tribeName = action.getTribeName();

                ACLMessage registrationReply = registrationMsg.createReply();
                registrationReply.setOntology(OntologyWOA.getInstance().getName());

                if (!isRegistrationPhase) {
                    registrationReply.setPerformative(ACLMessage.REFUSE);
                    registrationReply.setContent("Registration phase is closed.");
                }
                else if (!isValidTribeName(tribeName)) {
                    registrationReply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                    registrationReply.setContent("Invalid tribe name.");
                }
                else if (registeredUsers.contains(tribeName)) {
                    registrationReply.setPerformative(ACLMessage.FAILURE);
                    registrationReply.setContent("Tribe already registered.");
                }
                else {
                    //TODO use TribeAccountant for this?
                    registeredUsers.add(tribeName);

                    //Is registration already completed with this?
                    ACLMessage msg =new ACLMessage(ACLMessage.INFORM);
                    msg.addReceiver(new AID("TribeAccountant",AID.ISLOCALNAME));
                    msg.setContent(tribeName /* name of tribe accountant?*/);
                    send(msg);

                    registrationReply.setPerformative(ACLMessage.AGREE);
                    registrationReply.setContent("Registration accepted. You have been registered!");
                }

                send(registrationReply);
                block();
            }
        });

        registerInYellowPages();
    }

    private boolean isValidTribeName(String tribeName) {
        return tribeName != null &&
                tribeName.matches("Tribe\\d+");
    }

    private void registerInYellowPages() {
        if (Utils.register(this, "RegistrationManagerService")) {
            log.info("Registration Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Registration Manager service in Yellow Pages.");
        }
    }
}
