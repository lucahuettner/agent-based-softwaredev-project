package es.upm.emse.absd.team2.agents.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.AllocateUnit;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

@Log
public class UnitController_Tribe extends Agent {
    private static final String LOG_PREFIX = Utils.ANSI_GREEN + "UnitController: ";
    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();
    private String tribeName = "Unknown";

    @Override
    protected void setup() {

        Object[] args = getArguments();
        if (args != null && args.length > 0 && args[0] instanceof String) {
            tribeName = (String) args[0];
        }

        getContentManager().registerLanguage(new SLCodec());
        getContentManager().registerOntology(OntologyWOA.getInstance());

        registerInYellowPages(tribeName);
        addBehaviour(new HandleAllocationMessages());

        log.info(LOG_PREFIX + "UnitController for tribe " + tribeName + " is ready.");
    }


    private void registerInYellowPages(String tribeName) {
        String serviceName = "UnitController_" + tribeName;
        if (Utils.register(this, serviceName)) {
            log.info(LOG_PREFIX + "Service registered in Yellow Pages as: " + serviceName);
        } else {
            log.severe(LOG_PREFIX + "Failed to register service in Yellow Pages.");
        }
    }
    private class HandleAllocationMessages extends CyclicBehaviour {
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.and(
                    MessageTemplate.MatchPerformative(ACLMessage.INFORM),
                    MessageTemplate.MatchConversationId("allocate-unit")
            );

            ACLMessage msg = myAgent.receive(mt);

            if (msg != null) {
                try {
                    Action action = (Action) getContentManager().extractContent(msg);
                    if (action.getAction() instanceof AllocateUnit) {
                        AllocateUnit allocation = (AllocateUnit) action.getAction();

                        log.info(LOG_PREFIX + "Received allocation for new unit at location: (" +
                                allocation.getInitialPosition().getXValue() + "," +
                                allocation.getInitialPosition().getYValue() + ")");
                        // You can now store or act on this position

                    }
                } catch (Exception e) {
                    log.severe(LOG_PREFIX + "Failed to parse allocation message: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                block();
            }
        }
    }
}

