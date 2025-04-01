package es.upm.emse.absd.team2.agents.platform;

import es.upm.emse.absd.Utils;
import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import lombok.extern.java.Log;
import jade.lang.acl.ACLMessage;



import static es.upm.emse.absd.Utils.ANSI_CYAN;
import static es.upm.emse.absd.Utils.ANSI_RED;

@Log
public class RegistrationManager extends Agent {

    @Override
    protected void setup() {

        //receive end of registration phase notification
        addBehaviour(new CyclicBehaviour(){
            public void action() {
                ACLMessage msg = blockingReceive();
                if (msg.getContent().equals("End of registration phase")) {
                    log.info(this.getAgent().getLocalName() + " received end of registration notification");
                } else {
                    block(); // Bloque le comportement jusqu'à l'arrivée d'un nouveau message
                }
            }
        });

        addBehaviour(new OneShotBehaviour() {
            public void action() {
                ACLMessage msg =new ACLMessage(ACLMessage.INFORM);
                msg.addReceiver(new AID("TribeAccountant",AID.ISLOCALNAME));
                msg.setContent(/* Name of tribe, AID of tribe accountant*/ "hello");
                send(msg);
            }
        });


    }

    private void registerInYellowPages() {
        // Register the service
        if (Utils.register(this, "RegistrationManagerService")) {
            log.info("Registration Manager service registered in Yellow Pages.");
        } else {
            log.severe("Failed to register Registration Manager service in Yellow Pages.");
        }
    }
}

