package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.Register;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.MessageTemplate;

import static es.upm.emse.absd.Utils.ANSI_GREEN;

@Log
public class TribeController extends Agent {


    @Override
    protected void setup() {
        log.info(getLocalName() + " started.");

        //send Registration Request to RegistrationManager
        Register registerAction = new Register(getLocalName());
        ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
        request.addReceiver(new AID("RegistrationManager", AID.ISLOCALNAME));
        request.setOntology(OntologyWOA.getInstance().getName());
        request.addReplyTo(getAID());

        try {
            getContentManager().fillContent(request, registerAction);
            send(request);
            System.out.println("Sent registration request for tribe");
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Add behaviour to receive initial resources
        addBehaviour(new ReceiveResourcesBehaviour());
        //Add behaviour to receive notification about end of registration/match
        addBehaviour(EoR);
        addBehaviour(EoM);

        addBehaviour(new ReceiveRegistrationResponse(request.getConversationId()));
        //Tribe Registration Process finished

    }

    private class ReceiveResourcesBehaviour extends CyclicBehaviour {
        @Override
        public void action() {
            // Listen for messages with the INFORM performative
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchOntology("InformInitialResources")  // Match the ontology set in the accountant
            );
            ACLMessage msg = receive(mt);

            if (msg != null) {
                log.info("Received message from: " + msg.getSender().getLocalName());
                log.info("Raw Message Content: " + msg.getContent());
                // Extract data from the message
                String[] content = msg.getContent().split(";");
                float gold = Float.parseFloat(content[1]);
                float wood = Float.parseFloat(content[2]);
                float stone = Float.parseFloat(content[3]);
                float storage = Float.parseFloat(content[4]);

                log.info("Received initial resources: Gold=" + gold + ", Wood=" + wood + ", Stone=" + stone + ", Storage=" + storage);
            }
            else {
                log.warning("No message received, blocking...");
                block(); // Wait until a message is received
            }

        }
    }


    private class ReceiveRegistrationResponse extends OneShotBehaviour {

        private String requestId;
        public ReceiveRegistrationResponse(String requestId) {
            this.requestId = requestId;
        }

        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchConversationId(requestId);
            ACLMessage response = blockingReceive(mt);

            // Process response
            if (response.getPerformative() == ACLMessage.AGREE || response.getPerformative() == ACLMessage.REFUSE) {
                log.info("SUCCESS: " + response.getContent());
            }
            else if (response.getPerformative() == ACLMessage.NOT_UNDERSTOOD) {
                log.severe(response.getContent());
            }
            else {
                log.warning(response.getContent());
            }

        }
    }

    CyclicBehaviour EoR = new CyclicBehaviour() {
        public void action() {
            ACLMessage msg = blockingReceive();
            if (msg.getContent().equals("End of registration phase")) {
                log.info(ANSI_GREEN + this.getAgent().getLocalName() + " received end of registration notification");
            }/* else {
                block(); // Bloque le comportement jusqu'à l'arrivée d'un nouveau message
            }*/
        }
    };

    CyclicBehaviour EoM = new CyclicBehaviour() {
        public void action() {
            ACLMessage msg = blockingReceive();
            if (msg.getContent().equals("End of match phase")) {
                log.info(ANSI_GREEN + this.getAgent().getLocalName() + " received end of match notification");
            } /*else {
                block(); // Bloque le comportement jusqu'à l'arrivée d'un nouveau message
            }*/
        }
    };
}
